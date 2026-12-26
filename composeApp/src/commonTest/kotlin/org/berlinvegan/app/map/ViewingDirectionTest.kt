package org.berlinvegan.app.map

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import org.maplibre.compose.location.HeadingMeasurement
import org.maplibre.compose.location.HeadingReference
import org.maplibre.spatialk.units.Bearing
import org.maplibre.spatialk.units.Rotation
import org.maplibre.spatialk.units.extensions.degrees
import org.maplibre.spatialk.units.extensions.inDegrees

class ViewingDirectionTest {
    private fun heading(degrees: Int, reference: HeadingReference, accuracy: Rotation? = null) = HeadingMeasurement(
        bearing = Bearing.North + degrees.degrees,
        reference = reference,
        accuracy = accuracy,
        measuredAt = Instant.fromEpochSeconds(0),
    )

    private fun assertDirection(expected: Double, actual: Bearing) =
        assertEquals(expected, Bearing.North.clockwiseRotationTo(actual).inDegrees, absoluteTolerance = 0.001)

    @Test
    fun correctsOnlyMagneticNorth() {
        assertDirection(95.0, heading(90, HeadingReference.MagneticNorth).viewingDirection(0.degrees))
        assertDirection(90.0, heading(90, HeadingReference.TrueNorth).viewingDirection(0.degrees))
    }

    @Test
    fun followsTheScreenInLandscapeAndAcrossNorth() {
        assertDirection(40.0, heading(310, HeadingReference.TrueNorth).viewingDirection(90.degrees))
    }

    @Test
    fun coneShowsTheAccuracyWithinLimits() {
        fun cone(accuracy: Rotation?) = heading(0, HeadingReference.TrueNorth, accuracy).coneAngle().inDegrees
        assertEquals(30.0, cone(null), absoluteTolerance = 0.001)
        assertEquals(20.0, cone(3.degrees), absoluteTolerance = 0.001)
        assertEquals(45.0, cone(45.degrees), absoluteTolerance = 0.001)
        assertEquals(60.0, cone(180.degrees), absoluteTolerance = 0.001)
    }
}
