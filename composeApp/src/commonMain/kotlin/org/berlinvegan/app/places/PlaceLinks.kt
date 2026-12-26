package org.berlinvegan.app.places

import io.ktor.http.encodeURLParameter

/** Opens the place in the installed maps app. */
internal val Place.mapsUri: String
    get() = with(coordinates) { "geo:$latitude,$longitude?q=$latitude,$longitude(${name.encodeURLParameter()})" }

/** Drops spaces and brackets, and the "(0)" that must not be dialed after a country code. */
internal fun phoneUri(phone: String): String {
    val number = if (phone.trimStart().startsWith("+")) phone.replace("(0)", "") else phone
    return "tel:" + number.filter { it in '0'..'9' || it == '+' }
}
