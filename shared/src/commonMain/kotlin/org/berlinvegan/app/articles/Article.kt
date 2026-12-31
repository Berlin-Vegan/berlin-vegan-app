package org.berlinvegan.app.articles

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import org.berlinvegan.app.containsWords
import org.berlinvegan.app.simplified

/** A post on the website without its text, which the app loads when the user opens it. */
@Serializable
data class Article(
    val id: Int,
    val title: String,
    val date: LocalDate,
    /** Changes whenever somebody edits the article. */
    val modified: String,
    val link: String,
    val author: String? = null,
    val image: ArticleImage? = null,
) {
    /** Everything that the search looks at, see [matchesQuery]. */
    internal val searchText: String by lazy { listOfNotNull(title, author).joinToString("\n").simplified() }
}

/**
 * The [url] is wide enough for a phone, the [largeUrl] is the full size. The [smallUrl] is for rows. It is null in
 * lists that an older version of the app has stored.
 */
@Serializable
data class ArticleImage(val id: Int, val url: String, val largeUrl: String, val smallUrl: String? = null)

/** True if every word of [query] is in the title or the name of the author. */
fun Article.matchesQuery(query: String): Boolean = searchText.containsWords(query)

/** Without the reviews of restaurants. The website has them in a part of its own, which is in their links. */
fun List<Article>.withoutReviews(): List<Article> = filter { "/rezension/" !in it.link }

/** The article behind a [link] on the website, no matter how the link is written. */
fun List<Article>.findByLink(link: String): Article? = link.path().let { path -> find { it.link.path() == path } }

private fun String.path() =
    substringBefore('#').substringBefore('?').substringAfter("://").removePrefix("www.").trimEnd('/')
