package org.berlinvegan.app

import androidx.compose.ui.platform.UriHandler
import io.ktor.http.encodeURLParameter

private val GeoUri = Regex("""geo:([-\d.]+),([-\d.]+)\?q=(.*)""")

/** Computers have no app for addresses with "geo:". OpenStreetMap shows these places on its website instead. */
internal class MapLinks(private val browser: UriHandler) : UriHandler {
    override fun openUri(uri: String) = browser.openUri(webAddress(uri))
}

/** Turns the address of a place into one of the website of OpenStreetMap. Other addresses stay as they are. */
internal fun webAddress(uri: String): String {
    val (latitude, longitude, query) = GeoUri.matchEntire(uri)?.destructured ?: return uri
    // Events have only the text of an address, without coordinates.
    return if (latitude == "0" && longitude == "0") {
        "https://www.openstreetmap.org/search?query=$query"
    } else {
        "https://www.openstreetmap.org/directions?to=" + "$latitude,$longitude".encodeURLParameter()
    }
}
