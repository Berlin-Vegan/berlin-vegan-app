package org.berlinvegan.app.places

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.floor
import kotlinx.coroutines.launch

/** Berlin has fewer than 10,000 places. */
private const val MAX_DIGITS = 4

/** The last digit stops last, as in a slot machine. */
private const val SHORTEST_ROLL_MILLIS = 350
private const val EXTRA_ROLL_MILLIS = 150

/** A [text] that contains the [count]. When it changes, each digit rolls to the new one. */
@Composable
internal fun RollingCount(
    text: String,
    count: Int,
    style: TextStyle = LocalTextStyle.current,
    color: Color = LocalContentColor.current,
) {
    val start = text.indexOf("$count")
    val length = "$count".length
    if (start < 0 || length > MAX_DIGITS) return Text(text, color = color, style = style)

    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val digits = remember(measurer, density, style) { List(10) { measurer.measure("$it", style) } }
    val digitWidth = digits.maxOf { it.size.width }
    val lineHeight = digits.first().size.height
    val baseline = digits.first().firstBaseline

    // The first one is for the last digit.
    val rolls = remember { List(MAX_DIGITS) { Animatable(count.digitAt(it).toFloat()) } }
    LaunchedEffect(count) {
        rolls.forEachIndexed { place, roll ->
            val digit = count.digitAt(place)
            val duration = SHORTEST_ROLL_MILLIS + EXTRA_ROLL_MILLIS * (length - 1 - place).coerceAtLeast(0)
            launch {
                // Always in the same direction, so 9 is followed by 0.
                roll.animateTo(roll.value + (digit - roll.value).mod(10f), tween(duration))
                roll.snapTo(digit.toFloat())
            }
        }
    }
    val visibleDigits by animateFloatAsState(length.toFloat())

    val rolling = with(density) {
        val size = Placeholder(
            (digitWidth * visibleDigits).toSp(), baseline.toSp(), PlaceholderVerticalAlign.AboveBaseline,
        )
        InlineTextContent(size) {
            Spacer(
                Modifier.fillMaxSize().drawBehind {
                    val top = this.size.height - baseline
                    clipRect(top = top, bottom = top + lineHeight) {
                        rolls.forEachIndexed { place, roll ->
                            val alpha = (visibleDigits - place).coerceIn(0f, 1f)
                            val current = floor(roll.value)
                            repeat(2) { next ->
                                val digit = digits[(current.toInt() + next).mod(10)]
                                val x = this.size.width - (place + 0.5f) * digitWidth - digit.size.width / 2f
                                val y = top + (current + next - roll.value) * lineHeight
                                drawText(digit, color, Offset(x, y), alpha)
                            }
                        }
                    }
                },
            )
        }
    }
    Text(
        text = buildAnnotatedString {
            append(text.take(start))
            appendInlineContent("count", "$count")
            append(text.drop(start + length))
        },
        color = color,
        style = style,
        inlineContent = mapOf("count" to rolling),
    )
}

/** Counted from the last digit. */
private fun Int.digitAt(place: Int): Int {
    var rest = this
    repeat(place) { rest /= 10 }
    return rest % 10
}
