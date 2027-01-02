package org.berlinvegan.app

import io.ktor.http.encodeURLParameter
import org.berlinvegan.app.places.Coordinates

/** Opens a place in the maps app. */
fun mapsUri(coordinates: Coordinates, name: String): String =
    with(coordinates) { "geo:$latitude,$longitude?q=$latitude,$longitude(${name.encodeURLParameter()})" }

/** Searches an [address] in the maps app. */
fun mapsSearchUri(address: String): String = "geo:0,0?q=${address.encodeURLParameter()}"
