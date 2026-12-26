package org.berlinvegan.app.map

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import org.berlinvegan.app.places.VeganStatus

/** Drop with its tip at the bottom center, so it can be anchored to a coordinate. */
private const val DROP =
    "M52,151L27,98C21,85 5,73 5,50A47,47 0,0 1,99 50C99,73 83,85 77,98z"

/** The letter V for fully vegan places. */
private const val LETTER_V = "M24,31H41L52.5,66L64,31H81L60,83H45z"

/**
 * The pins of the map on berlin-vegan.de, redrawn as vectors. The color shows the vegan status.
 * Fully vegan places also have a letter, so they can be told apart without seeing the color.
 */
fun pinIcon(status: VeganStatus): ImageVector =
    ImageVector.Builder(
        name = "Pin$status",
        defaultWidth = 25.dp,
        defaultHeight = 37.dp,
        viewportWidth = 104f,
        viewportHeight = 154f,
    )
        .addPath(
            pathData = addPathNodes(DROP),
            fill = SolidColor(status.pinColor),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 5f,
            strokeLineJoin = StrokeJoin.Round,
        )
        .apply {
            if (status == VeganStatus.FullyVegan) {
                addPath(pathData = addPathNodes(LETTER_V), fill = SolidColor(Color.White))
            }
        }
        .build()

private val VeganStatus.pinColor
    get() = when (this) {
        VeganStatus.FullyVegan -> Color(0xFF5A7F19)
        VeganStatus.Vegetarian -> Color(0xFFF87801)
        VeganStatus.Omnivore -> Color(0xFFDE131A)
    }
