package org.berlinvegan.app.articles

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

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
)

/** The [url] is wide enough for a phone, the [largeUrl] is the full size. */
@Serializable
data class ArticleImage(val id: Int, val url: String, val largeUrl: String)

/** The article behind a [link] on the website, no matter how the link is written. */
fun List<Article>.findByLink(link: String): Article? = link.path().let { path -> find { it.link.path() == path } }

private fun String.path() =
    substringBefore('#').substringBefore('?').substringAfter("://").removePrefix("www.").trimEnd('/')
