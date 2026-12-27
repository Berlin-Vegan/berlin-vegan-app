package org.berlinvegan.app

import org.berlinvegan.app.places.Coordinates

/** Opens a place in the maps app. */
internal expect fun mapsUri(coordinates: Coordinates, name: String): String

/** Searches an [address] in the maps app. */
internal expect fun mapsSearchUri(address: String): String
