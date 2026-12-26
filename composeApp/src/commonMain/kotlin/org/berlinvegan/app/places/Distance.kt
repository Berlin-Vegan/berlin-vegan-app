package org.berlinvegan.app.places

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val EARTH_RADIUS_METERS = 6_371_000.0

data class Coordinates(val latitude: Double, val longitude: Double) {

    /** Straight line in meters (haversine formula). */
    fun distanceTo(other: Coordinates): Double {
        val a = sin(radians(other.latitude - latitude) / 2).pow(2) +
            cos(radians(latitude)) * cos(radians(other.latitude)) *
            sin(radians(other.longitude - longitude) / 2).pow(2)
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(a))
    }

    private fun radians(degrees: Double) = degrees * PI / 180
}

/** The nearest place first, or by name while the user's [position] is unknown. */
fun List<Place>.sortedFor(position: Coordinates?): List<Place> =
    if (position == null) sortedBy { it.name.simplified() } else sortedBy { it.coordinates.distanceTo(position) }
