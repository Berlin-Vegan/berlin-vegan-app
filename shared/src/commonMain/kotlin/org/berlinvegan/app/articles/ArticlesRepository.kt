package org.berlinvegan.app.articles

import com.fleeksoft.ksoup.Ksoup
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import org.berlinvegan.app.Daily
import org.berlinvegan.app.FileStore
import org.berlinvegan.app.LenientJson
import org.berlinvegan.app.WEBSITE
import org.berlinvegan.app.ignoringErrors
import org.berlinvegan.app.readJson
import org.berlinvegan.app.writeJson

private const val API_URL = "$WEBSITE/wp-json/wp/v2"

/** The most that the server allows. */
private const val PAGE_SIZE = 100
private const val FILE_NAME = "posts.json"

/**
 * Loads the list of all articles and the text of single ones. Both stay in [files], so the app shows the
 * list and every article that was open before without a connection.
 */
class ArticlesRepository(private val files: FileStore, private val client: HttpClient) {

    /** The articles from the last successful download. */
    suspend fun storedArticles(): Daily<Article>? = files.readJson(FILE_NAME)

    /** If only the images or the authors fail, the articles keep those that are already known. */
    suspend fun loadArticles(now: LocalDateTime): Daily<Article> = withContext(Dispatchers.Default) {
        val loadedAuthors = async { loadAuthors() }
        val posts = loadPosts()
        val stored = storedArticles()?.items.orEmpty()
        val storedImages = stored.mapNotNull { it.image }.associateBy { it.id }
        // The answer of the server is large, so the app asks only for images that it does not know yet.
        val knownImages = storedImages.filterValues { it.smallUrl != null }.keys
        val newImages = (posts.mapNotNull { it.imageId }.toSet() - knownImages)
            .chunked(PAGE_SIZE)
            .map { async { loadImages(it) } }
            .awaitAll()
        val images = storedImages + newImages.filterNotNull().flatten().associateBy { it.id }
        val authors = loadedAuthors.await()
        val storedAuthors = stored.associate { it.id to it.author }
        val articles = posts.map { post ->
            post.toArticle(if (authors == null) storedAuthors[post.id] else authors[post.author], images[post.imageId])
        }
        val isComplete = null !in newImages && authors != null
        val loaded = Daily(now.date.takeIf { isComplete }, articles)
        ignoringErrors("Storing articles") { files.writeJson(FILE_NAME, loaded) }
        loaded
    }

    /** The text as HTML. It is downloaded again only after somebody has edited the article. */
    suspend fun loadContent(article: Article): String {
        // The first line of the file says which version it is, the rest is the text.
        val fileName = "article-${article.id}.html"
        val stored = ignoringErrors("Reading $fileName") { files.read(fileName) }
        if (stored?.substringBefore('\n') == article.modified) return stored.substringAfter('\n')

        val content = ignoringErrors("Loading $fileName") { loadText("posts/${article.id}") }
        if (content == null) return checkNotNull(stored) { "$fileName is not available" }.substringAfter('\n')
        ignoringErrors("Storing $fileName") { files.write(fileName, "${article.modified}\n$content") }
        return content
    }

    /** The text of a page of the website as HTML. It is never stored, so the user always reads the current one. */
    suspend fun loadPage(id: Int): String = loadText("pages/$id")

    private suspend fun loadText(path: String): String =
        client.get("$API_URL/$path") { parameter("_fields", "content.rendered") }
            .decoded<PostContent>().content.rendered

    /** A post can come twice if somebody publishes another one between two pages. */
    private suspend fun loadPosts(): List<Post> = buildList {
        var page = 1
        do {
            val response = client.get("$API_URL/posts") {
                parameter("_fields", "id,date,modified,link,title.rendered,author,featured_media")
                parameter("per_page", PAGE_SIZE)
                parameter("page", page)
            }
            addAll(response.decoded<List<Post>>())
            val pageCount = response.headers["X-WP-TotalPages"]?.toIntOrNull() ?: 1
        } while (page++ < pageCount)
    }.distinctBy { it.id }

    /** The public names by ID, or null if they are not available. */
    private suspend fun loadAuthors(): Map<Int, String>? = ignoringErrors("Loading authors") {
        val response = client.get("$API_URL/users") {
            parameter("_fields", "id,name")
            parameter("per_page", PAGE_SIZE)
        }
        response.decoded<List<Author>>().associate { it.id to it.name }
    }

    /** At most [PAGE_SIZE] images, or null if they are not available. */
    private suspend fun loadImages(ids: List<Int>): List<ArticleImage>? = ignoringErrors("Loading images") {
        val response = client.get("$API_URL/media") {
            parameter("_fields", "id,source_url,media_details")
            parameter("per_page", PAGE_SIZE)
            parameter("include", ids.joinToString(","))
        }
        response.decoded<List<Image>>().map { it.toArticleImage() }
    }

    private suspend inline fun <reified T> HttpResponse.decoded(): T {
        check(status.isSuccess()) { "${call.request.url}: $status" }
        return LenientJson.decodeFromString(bodyAsText())
    }
}

@Serializable
private class Html(val rendered: String)

@Serializable
private class PostContent(val content: Html)

@Serializable
private class Author(val id: Int, val name: String)

@Serializable
private class Post(
    val id: Int,
    val date: LocalDateTime,
    val modified: String,
    val link: String,
    val title: Html,
    val author: Int,
    @SerialName("featured_media") private val image: Int,
) {
    val imageId: Int? get() = image.takeIf { it != 0 }

    fun toArticle(author: String?, image: ArticleImage?) = Article(
        id = id,
        title = Ksoup.parse(title.rendered).text(),
        date = date.date,
        modified = modified,
        link = link,
        author = author,
        image = image,
    )
}

@Serializable
private class Image(
    val id: Int,
    @SerialName("source_url") private val originalUrl: String,
    @SerialName("media_details") private val details: Details,
) {
    /**
     * The size "medium" of the website is 900 pixels wide, the size "thumbnail" 500 pixels at most. Originals can have
     * more than 1 MB.
     */
    fun toArticleImage(): ArticleImage {
        val url = sizeUrl("medium") ?: originalUrl
        return ArticleImage(id, url, largeUrl = originalUrl, smallUrl = sizeUrl("thumbnail") ?: url)
    }

    private fun sizeUrl(name: String): String? =
        (details.sizes as? JsonObject)?.get(name)?.let { LenientJson.decodeFromJsonElement<Size>(it).url }

    /** Without any sizes the server sends an empty list instead of an object. */
    @Serializable
    class Details(val sizes: JsonElement? = null)

    @Serializable
    class Size(@SerialName("source_url") val url: String)
}
