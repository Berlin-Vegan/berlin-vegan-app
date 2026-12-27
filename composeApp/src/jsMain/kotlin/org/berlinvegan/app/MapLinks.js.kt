package org.berlinvegan.app

import io.ktor.http.encodeURLParameter
import org.berlinvegan.app.places.Coordinates

/** Computers have no app for addresses with "geo:". The website of OpenStreetMap shows the way instead. */
internal actual fun mapsUri(coordinates: Coordinates, name: String): String =
    "https://www.openstreetmap.org/directions?to=" +
        with(coordinates) { "$latitude,$longitude" }.encodeURLParameter()

internal actual fun mapsSearchUri(address: String): String =
    "https://www.openstreetmap.org/search?query=${address.encodeURLParameter()}"
