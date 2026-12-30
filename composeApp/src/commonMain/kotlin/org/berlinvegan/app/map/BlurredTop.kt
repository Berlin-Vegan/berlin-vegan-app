package org.berlinvegan.app.map

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.maplibre.compose.map.MapUiOptions

private val BlurRadius = 6.dp

/** The blur becomes weaker over this height, so it has no edge. */
private val BlurEnd = 32.dp

/** Lets Compose draw the map itself. Otherwise, it cannot blur the map. */
internal expect val DrawnByCompose: MapUiOptions

/**
 * Blurs the content down to [height], as the iOS app does behind its search and filters. Android 11 and older
 * cannot blur and only show the [tint].
 */
internal fun Modifier.blurredTop(height: Dp, tint: Color): Modifier = drawWithCache {
    val area = IntSize(size.width.toInt(), height.roundToPx().coerceAtMost(size.height.toInt()))
    if (area.width <= 0 || area.height <= 0) return@drawWithCache onDrawWithContent { drawContent() }
    val fade = Brush.verticalGradient(
        listOf(Color.Black, Color.Transparent), startY = area.height - BlurEnd.toPx(), endY = area.height.toFloat(),
    )
    val sharp = obtainGraphicsLayer()
    val blurred = obtainGraphicsLayer().apply {
        renderEffect = BlurRadius.toPx().let { BlurEffect(it, it, TileMode.Clamp) }
        // The fade must only reach this layer and not the sharp map below, also without the effect.
        compositingStrategy = CompositingStrategy.Offscreen
    }
    // This part runs for each frame of the map.
    onDrawWithContent {
        sharp.record { this@onDrawWithContent.drawContent() }
        drawLayer(sharp)
        blurred.record(area) {
            drawLayer(sharp)
            drawRect(tint)
            drawRect(fade, blendMode = BlendMode.DstIn)
        }
        drawLayer(blurred)
    }
}
