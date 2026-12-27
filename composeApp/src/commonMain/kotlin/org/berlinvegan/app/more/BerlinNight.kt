package org.berlinvegan.app.more

import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Instant
import org.berlinvegan.app.places.radians

/**
 * Whether the sun is below the horizon in Berlin. This is the short formula for the position of the sun from the
 * Astronomical Almanac. Its sunrise and sunset are right to about a minute.
 */
internal fun isNightInBerlin(time: Instant): Boolean {
    val days = (time - NoonOfJanuary2000).inWholeSeconds / 86_400.0
    val anomaly = radians(357.528 + 0.9856003 * days)
    val longitude = radians(280.460 + 0.9856474 * days + 1.915 * sin(anomaly) + 0.020 * sin(2 * anomaly))
    val tilt = radians(23.439)
    val rightAscension = atan2(cos(tilt) * sin(longitude), cos(longitude))
    val declination = asin(sin(tilt) * sin(longitude))
    val hourAngle = radians(280.46062 + 360.98564737 * days + BERLIN_LONGITUDE) - rightAscension
    val latitude = radians(BERLIN_LATITUDE)
    val height = asin(sin(latitude) * sin(declination) + cos(latitude) * cos(declination) * cos(hourAngle))
    return height < HeightAtSunset
}

private val NoonOfJanuary2000 = Instant.parse("2000-01-01T12:00:00Z")
private const val BERLIN_LATITUDE = 52.52
private const val BERLIN_LONGITUDE = 13.405

/** The upper edge of the sun touches the horizon. The air bends the light, so the sun is already a bit lower. */
private val HeightAtSunset = radians(-0.833)
