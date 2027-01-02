package org.berlinvegan.app

import io.ktor.client.HttpClient
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.berlinvegan.app.articles.ArticlesRepository
import org.berlinvegan.app.articles.articleContent
import org.berlinvegan.app.events.EventsRepository
import org.berlinvegan.app.places.PlaceKind
import org.berlinvegan.app.places.PlacesRepository
import org.junit.Assume.assumeTrue

/**
 * Reads the current data of the website and the calendars. The app skips an entry that it cannot read, so otherwise
 * nobody would notice that the format has changed. Runs only with `make data-test`. The iOS app has the same test.
 */
class RealDataTest {
    private val now = berlinTime()
    private val client = HttpClient()

    @BeforeTest
    fun checkThatItIsWanted() = assumeTrue(System.getenv("REAL_DATA") != null)

    @Test
    fun readsAllPlaces() {
        val places = withoutSkipping { PlacesRepository(temporaryFileStore(), client).loadPlaces() }
        assertAtLeast(100, places.filter { it.kind == PlaceKind.Restaurant }, "restaurants")
        assertAtLeast(50, places.filter { it.kind == PlaceKind.Shop }, "shops")
    }

    @Test
    fun readsAllEvents() {
        val events = withoutSkipping { EventsRepository(temporaryFileStore(), client).loadEvents(now).items }
        assertAtLeast(50, events, "events")
    }

    @Test
    fun readsAllArticles() {
        val repository = ArticlesRepository(temporaryFileStore(), client)
        val articles = withoutSkipping { repository.loadArticles(now).items }
        assertAtLeast(150, articles, "articles")
        assertAtLeast(100, articles.filter { it.author != null && it.image != null }, "articles with author and image")
        articles.take(3).forEach { article ->
            val content = articleContent(withoutSkipping { repository.loadContent(article) }, mainPhoto = null)
            assertTrue(content.blocks.isNotEmpty(), "${article.link} is empty")
        }
    }

    /** The app writes a line for everything that it skips or that fails. */
    private fun <T> withoutSkipping(load: suspend () -> T): T {
        val output = ByteArrayOutputStream()
        val console = System.out
        System.setOut(PrintStream(output))
        val result = try {
            runBlocking { load() }
        } finally {
            System.setOut(console)
        }
        assertEquals("", output.toString())
        return result
    }

    private fun assertAtLeast(count: Int, items: List<*>, name: String) {
        println("${items.size} $name")
        assertTrue(items.size >= count, "Only ${items.size} $name")
    }
}
