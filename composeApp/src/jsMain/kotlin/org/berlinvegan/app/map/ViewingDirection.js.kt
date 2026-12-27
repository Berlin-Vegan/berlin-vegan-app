package org.berlinvegan.app.map

import androidx.compose.runtime.Composable
import org.maplibre.spatialk.units.Rotation
import org.maplibre.spatialk.units.extensions.degrees

/** Only matters together with a compass, which the map does not use in the browser. */
@Composable
internal actual fun screenRotation(): Rotation = 0.degrees
