package org.berlinvegan.app

import io.ktor.http.encodeURLParameter
import org.berlinvegan.app.places.Coordinates

internal actual fun mapsUri(coordinates: Coordinates, name: String): String =
    with(coordinates) { "geo:$latitude,$longitude?q=$latitude,$longitude(${name.encodeURLParameter()})" }

internal actual fun mapsSearchUri(address: String): String = "geo:0,0?q=${address.encodeURLParameter()}"
