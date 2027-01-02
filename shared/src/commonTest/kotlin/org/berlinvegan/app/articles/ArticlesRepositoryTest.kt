package org.berlinvegan.app.articles

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.Daily
import org.berlinvegan.app.temporaryFileStore
import org.berlinvegan.app.writeJson

private val Now = LocalDateTime(2026, 12, 26, 12, 0)

class ArticlesRepositoryTest {

    private var isOnline = true
    private var areImagesOnline = true
    private var areAuthorsOnline = true
    private var newestImage = 8

    /** The part of each request that matters here. Some of them run at the same time, so their order can change. */
    private val requests = mutableListOf<String>()
    private val mutex = Mutex()

    private val files = temporaryFileStore()

    private fun post(id: Int, title: String, image: Int) =
        """{"id":$id,"date":"2026-12-21T10:00:00","modified":"2026-12-22T10:00:00",
            "link":"https://www.berlin-vegan.de/rezension/post-$id/","title":{"rendered":"$title"},
            "author":$id,"featured_media":$image}"""

    private val repository = ArticlesRepository(
        files,
        HttpClient(
            MockEngine { request ->
                val parameters = request.url.parameters
                val path = request.url.encodedPath.substringAfter("/wp/v2/")
                mutex.withLock { requests += "$path ${parameters["page"] ?: parameters["include"] ?: ""}".trim() }
                when {
                    !isOnline || (path == "media" && !areImagesOnline) || (path == "users" && !areAuthorsOnline) ->
                        respondError(HttpStatusCode.ServiceUnavailable)
                    path == "media" -> respond(
                        """[{"id":7,"source_url":"original-7","media_details":{"sizes":{
                        "medium":{"source_url":"medium-7"},"thumbnail":{"source_url":"small-7"}}}},
                        {"id":8,"source_url":"original-8","media_details":{"sizes":[]}}]""",
                    )
                    path == "users" -> respond("""[{"id":2,"name":"Kim"},{"id":3,"name":"Alex"}]""")
                    path == "posts" && parameters["page"] == "1" ->
                        respond("[${post(3, "Eat &#038; drink", 7)}]", headers = headersOf("X-WP-TotalPages", "2"))
                    // Post 3 comes twice, as if somebody had published another one between the two requests.
                    path == "posts" -> respond(
                        listOf(post(3, "Eat", 7), post(2, "Walk", newestImage), post(1, "Old", 0)).toString(),
                        headers = headersOf("X-WP-TotalPages", "2"),
                    )
                    else -> respond("""{"content":{"rendered":"<p>First</p>\n<p>Second</p>"}}""")
                }
            },
        ),
    )

    @Test
    fun loadsAllPagesWithTheirImages() = runTest {
        val loaded = repository.loadArticles(Now)

        assertEquals(LocalDate(2026, 12, 26), loaded.loadedOn)
        assertEquals(listOf("Eat & drink", "Walk", "Old"), loaded.items.map { it.title })
        assertEquals(listOf("medium-7", "original-8", null), loaded.items.map { it.image?.url })
        assertEquals(listOf("Alex", "Kim", null), loaded.items.map { it.author })
        assertEquals("original-7", loaded.items.first().image?.largeUrl)
        assertEquals(listOf("small-7", "original-8", null), loaded.items.map { it.image?.smallUrl })
        assertEquals(loaded, repository.storedArticles())
        assertEquals(listOf("media 7,8", "posts 1", "posts 2", "users"), requests.sorted())
    }

    @Test
    fun asksOnlyForNewImages() = runTest {
        repository.loadArticles(Now)
        requests.clear()

        repository.loadArticles(Now)
        assertEquals(listOf("posts 1", "posts 2", "users"), requests.sorted())

        newestImage = 9
        requests.clear()
        repository.loadArticles(Now)
        assertTrue("media 9" in requests)
    }

    @Test
    fun asksAgainForImagesWithoutASmallSize() = runTest {
        val loaded = repository.loadArticles(Now)
        // An older version of the app has stored the list.
        val old = loaded.items.map { it.copy(image = it.image?.copy(smallUrl = null)) }
        files.writeJson("posts.json", Daily(loaded.loadedOn, old))
        areImagesOnline = false
        assertEquals(old, repository.loadArticles(Now).items)

        areImagesOnline = true
        assertEquals(loaded, repository.loadArticles(Now))
    }

    @Test
    fun showsArticlesWithoutImagesIfOnlyTheseFail() = runTest {
        areImagesOnline = false
        val incomplete = repository.loadArticles(Now)
        assertEquals(listOf<String?>(null, null, null), incomplete.items.map { it.image?.url })
        // Otherwise the images would be missing until the next day.
        assertNull(incomplete.loadedOn)
        assertEquals(incomplete, repository.storedArticles())

        areImagesOnline = true
        val complete = repository.loadArticles(Now)
        assertEquals("medium-7", complete.items.first().image?.url)
        assertEquals(Now.date, complete.loadedOn)
    }

    @Test
    fun keepsTheKnownAuthorsIfOnlyTheseFail() = runTest {
        repository.loadArticles(Now)
        areAuthorsOnline = false

        val incomplete = repository.loadArticles(Now)
        assertEquals(listOf("Alex", "Kim", null), incomplete.items.map { it.author })
        assertNull(incomplete.loadedOn)
    }

    @Test
    fun alwaysLoadsTheCurrentTextOfAPage() = runTest {
        repeat(2) { assertEquals("<p>First</p>\n<p>Second</p>", repository.loadPage(5)) }
        assertEquals(listOf("pages/5", "pages/5"), requests)

        isOnline = false
        assertFailsWith<IllegalStateException> { repository.loadPage(5) }
    }

    @Test
    fun keepsTheTextUntilTheArticleChanges() = runTest {
        val article = repository.loadArticles(Now).items.first()
        val text = "<p>First</p>\n<p>Second</p>"
        requests.clear()

        assertEquals(text, repository.loadContent(article))
        assertEquals(text, repository.loadContent(article))
        assertEquals(listOf("posts/3"), requests)

        val edited = article.copy(modified = "2026-12-23T10:00:00")
        assertEquals(text, repository.loadContent(edited))
        assertEquals(2, requests.size)

        // An old version is better than none.
        isOnline = false
        assertEquals(text, repository.loadContent(edited.copy(modified = "2026-12-24T10:00:00")))
        assertFailsWith<IllegalStateException> { repository.loadContent(article.copy(id = 4)) }
    }

    @Test
    fun findsAnArticleByItsTitleAndAuthor() = runTest {
        val article = repository.loadArticles(Now).items.first().copy(title = "Veganes Café", author = "Kim")

        assertTrue(article.matchesQuery("kim cafe"))
        assertFalse(article.matchesQuery("kim sushi"))
    }

    @Test
    fun findsAnArticleByItsLink() = runTest {
        val articles = repository.loadArticles(Now).items

        assertEquals(3, articles.findByLink("https://www.berlin-vegan.de/rezension/post-3/")?.id)
        assertEquals(3, articles.findByLink("http://berlin-vegan.de/rezension/post-3?ref=1#top")?.id)
        assertNull(articles.findByLink("https://www.berlin-vegan.de/rezension/"))
    }

    @Test
    fun leavesOutTheReviews() = runTest {
        val review = repository.loadArticles(Now).items.first()
        val article = review.copy(link = "https://www.berlin-vegan.de/blog/walk/")

        assertEquals(listOf(article), listOf(review, article).withoutReviews())
    }
}
