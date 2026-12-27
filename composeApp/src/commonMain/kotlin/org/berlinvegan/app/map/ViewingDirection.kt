package org.berlinvegan.app.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshotFlow
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.distinctUntilChanged
import org.maplibre.compose.location.HeadingMeasurement
import org.maplibre.compose.location.HeadingReference
import org.maplibre.compose.location.LocationState
import org.maplibre.spatialk.units.Bearing
import org.maplibre.spatialk.units.Rotation
import org.maplibre.spatialk.units.extensions.degrees

/** Time between two compass readings. The default of one second looks jerky. */
internal val HeadingInterval = 100.milliseconds

/** A compass is never quite still. Without this limit, the map would draw all the time and use a lot of power. */
private val VisibleTurn = 3.degrees

/** In Berlin a compass points about 5 degrees east of true north. */
private val BerlinDeclination = 5.degrees

/** Half the angle of the cone if the device does not report how accurate its compass is. */
private val DefaultConeAngle = 30.degrees

/** A smaller angle would be hard to see, a larger one would no longer show a direction. */
private val ConeAngleRange = 20.degrees..60.degrees

/** Clockwise angle from the top of the device to the top of the screen, for example 90 degrees in landscape. */
@Composable
internal expect fun screenRotation(): Rotation

/**
 * The direction in which the top of the screen points, clockwise from true north. The compass
 * measures the top of the device, which is a side of the screen in landscape.
 */
internal fun HeadingMeasurement.viewingDirection(screenRotation: Rotation): Bearing {
    val declination = if (reference == HeadingReference.MagneticNorth) BerlinDeclination else 0.degrees
    return bearing + declination + screenRotation
}

/** Half the angle of the cone. A less accurate compass gives a wider cone. */
internal fun HeadingMeasurement.coneAngle(): Rotation = accuracy?.coerceIn(ConeAngleRange) ?: DefaultConeAngle

/** The last measurement that differs visibly from the one before. */
@Composable
internal fun LocationState.visibleHeading(): State<HeadingMeasurement?> = produceState(lastHeading, this) {
    snapshotFlow { lastHeading }.distinctUntilChanged { old, new -> new.looksLike(old) }.collect { value = it }
}

internal fun HeadingMeasurement?.looksLike(other: HeadingMeasurement?): Boolean {
    if (this == null || other == null) return this == other
    return bearing.smallestRotationTo(other.bearing).absoluteValue < VisibleTurn &&
        (coneAngle() - other.coneAngle()).absoluteValue < VisibleTurn
}
