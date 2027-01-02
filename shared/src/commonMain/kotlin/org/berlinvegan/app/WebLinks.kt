package org.berlinvegan.app

import io.ktor.http.encodeURLParameter

const val WEBSITE = "https://www.berlin-vegan.de"

private val SafeSchemes = setOf("https", "http", "mailto", "tel", "geo")

/** Many people can write into the calendars. So a link must not reach into other apps, or open a file. */
fun isSafeLink(uri: String): Boolean = uri.substringBefore(':', "").lowercase() in SafeSchemes

/**
 * An email to the team with the [version] of the app and the [system] of the phone below the space for the text. The
 * user sees both and can delete them.
 */
fun feedbackLink(version: String, system: String): String =
    "mailto:bvapp@berlin-vegan.de?body=" + "\r\n\r\nBerlin-Vegan $version, $system".encodeURLParameter()
