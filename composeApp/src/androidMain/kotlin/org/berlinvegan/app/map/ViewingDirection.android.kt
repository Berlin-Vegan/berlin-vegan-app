package org.berlinvegan.app.map

import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView
import org.maplibre.spatialk.units.Rotation
import org.maplibre.spatialk.units.extensions.degrees

@Composable
internal actual fun screenRotation(): Rotation = when (LocalView.current.display?.rotation) {
    Surface.ROTATION_90 -> 90.degrees
    Surface.ROTATION_180 -> 180.degrees
    Surface.ROTATION_270 -> 270.degrees
    else -> 0.degrees
}
