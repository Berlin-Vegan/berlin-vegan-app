package org.berlinvegan.app

const val WEBSITE = "https://www.berlin-vegan.de"

private val SafeSchemes = setOf("https", "http", "mailto", "tel", "geo")

/** Many people can write into the calendars. So a link must not reach into other apps, or open a file. */
fun isSafeLink(uri: String): Boolean = uri.substringBefore(':', "").lowercase() in SafeSchemes
