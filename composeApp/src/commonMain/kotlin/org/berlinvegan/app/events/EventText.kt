package org.berlinvegan.app.events

import io.ktor.http.Url

private val LineBreaks = Regex("""<br\s*/?>|</(?:p|div|li|h\d|tr)>""", RegexOption.IGNORE_CASE)
private val Tags = Regex("""</?[a-zA-Z][^>]*>""")
private val Links = Regex("""<a\s[^>]*?href="([^"]*)"[^>]*>(.*?)</a>""", setOf(RegexOption.IGNORE_CASE))
private val BlankLines = Regex("""\n\s*\n\s*""")
internal val WebAddress = Regex("""https?://[^\s<>"]*[^\s<>".,;:!?)]""")

/**
 * Turns the simple HTML of Google Calendar into plain text. The target of a link stays visible, because
 * the text of most links is their address anyway.
 */
internal fun htmlToText(html: String): String = html
    .replace(Links) { link ->
        val target = link.groupValues[1].decodeEntities().withoutGoogleRedirect()
        val text = link.groupValues[2].replace(Tags, "").decodeEntities().trim()
        if (text.isEmpty() || WebAddress.matches(text)) target else "$text ($target)"
    }
    .replace(LineBreaks, "\n")
    .replace(Tags, "")
    .decodeEntities()
    .replace(BlankLines, "\n\n")
    .trim()

/** Google sends clicks through its own server first. */
private fun String.withoutGoogleRedirect(): String =
    if (startsWith("https://www.google.com/url?")) Url(this).parameters["q"] ?: this else this

private fun String.decodeEntities(): String = this
    .replace("&nbsp;", " ")
    .replace("&quot;", "\"")
    .replace("&#39;", "'")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    // Last, so "&amp;lt;" becomes "&lt;".
    .replace("&amp;", "&")
