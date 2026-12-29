package org.berlinvegan.app

import io.ktor.http.encodeURLParameter
import org.berlinvegan.app.places.Coordinates

/** iOS does not know addresses with "geo:". These open Apple Maps. */
actual fun mapsUri(coordinates: Coordinates, name: String): String =
    with(coordinates) { "https://maps.apple.com/?ll=$latitude,$longitude&q=${name.encodeURLParameter()}" }

actual fun mapsSearchUri(address: String): String = "https://maps.apple.com/?q=${address.encodeURLParameter()}"
