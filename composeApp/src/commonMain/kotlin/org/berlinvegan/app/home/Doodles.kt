package org.berlinvegan.app.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.berlinvegan.app.more.path

// Small drawings for the card on World Vegan Day. Animals and plants stand on the point 0, 0. Vegetables, hearts and
// clouds have it in their center.

internal const val FULL_TURN = 2 * PI.toFloat()

/** Moves the point 0, 0 to [x], [y] and draws from there, turned by [angle]. */
internal inline fun DrawScope.at(x: Float, y: Float, angle: Float = 0f, size: Float = 1f, draw: DrawScope.() -> Unit) =
    withTransform({
        translate(x, y)
        rotateRad(angle, Offset.Zero)
        scale(size, size, Offset.Zero)
    }, draw)

internal fun DrawScope.dot(x: Float, y: Float, radius: Float, color: Color, radiusY: Float = radius) =
    drawOval(color, Offset(x - radius, y - radiusY), Size(2 * radius, 2 * radiusY))

internal fun DrawScope.line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, color: Color) =
    drawLine(color, Offset(x1, y1), Offset(x2, y2), width, StrokeCap.Round)

internal fun DrawScope.heart(color: Color = Pink) = drawPath(Heart, color)

internal fun DrawScope.leaf(color: Color = LightGreen) {
    drawPath(Leaf, color)
    line(0f, -2f, 0f, -14f, 1f, Color.White.copy(alpha = 0.45f))
}

internal fun DrawScope.carrot() {
    drawPath(Carrot, Orange)
    line(-3f, 1f, 1f, 1f, 1.2f, Color(0xFFC96A10))
    for (angle in listOf(-0.5f, 0f, 0.5f)) at(0f, -5f, angle, 0.55f) { leaf(MiddleGreen) }
}

internal fun DrawScope.tomato() {
    dot(0f, 0f, 8f, Red, 7.2f)
    dot(-3f, -2.5f, 1.8f, Color(0xFFF58F86))
    for (angle in listOf(-1.1f, 0f, 1.1f)) at(0f, -5f, angle, 0.32f) { leaf(DarkGreen) }
}

internal fun DrawScope.eggplant() {
    dot(0f, 3f, 6f, Color(0xFF6B3FA0), 10f)
    dot(-2f, 1f, 1.5f, Color(0xFF9A74C8), 4f)
    at(0f, -5f, size = 0.45f) { leaf(DarkGreen) }
}

internal fun DrawScope.avocado() {
    dot(0f, 2f, 8f, Color(0xFF3F6B1D), 10f)
    dot(0f, 2.5f, 6.2f, Color(0xFFDDEB9A), 8f)
    dot(0f, 5f, 3.4f, Brown)
}

internal fun DrawScope.flower(color: Color) {
    line(0f, 0f, 0f, -14f, 2f, Color(0xFF3F7A1E))
    repeat(5) {
        val angle = it * FULL_TURN / 5
        dot(cos(angle) * 4.4f, -17 + sin(angle) * 4.4f, 3.3f, color)
    }
    dot(0f, -17f, 2.6f, Yellow)
}

internal fun DrawScope.appleTree() {
    line(0f, 0f, 0f, -14f, 4f, Brown)
    dot(0f, -24f, 12f, Color(0xFF5C9A2A))
    dot(-7f, -18f, 8f, MiddleGreen)
    dot(7f, -19f, 8f, DarkGreen)
    dot(-3f, -25f, 1.8f, Red)
    dot(5f, -22f, 1.8f, Red)
    dot(1f, -31f, 1.8f, Red)
}

internal fun DrawScope.cloud() {
    dot(0f, 0f, 10f, Color.White, 7f)
    dot(10f, -3f, 9f, Color.White)
    dot(20f, 0f, 10f, Color.White, 7f)
}

/** The [step] is the angle of the walk: the legs swing once per full turn. */
internal fun DrawScope.cow(step: Float) {
    legs(step, height = 9f, width = 3.2f, Brown, -11f, -4f, 5f, 12f)
    line(-15f, -20f, -20f, -13f, 2f, Brown)
    drawPath(CowBody, Color.White)
    dot(-7f, -19f, 5f, Brown, 4f)
    dot(5f, -13f, 4f, Brown, 3f)
    line(17f, -33f, 16f, -37f, 2f, Horn)
    line(23f, -33f, 25f, -37f, 2f, Horn)
    dot(12f, -31f, 3.6f, Brown, 2f)
    dot(20f, -28f, 6.6f, Color.White, 7f)
    dot(23f, -24f, 5f, Color(0xFFF5B5B0), 3.6f)
    dot(21f, -30f, 1.2f, Eye)
    dot(25f, -24f, 0.8f, Color(0xFFA05A55))
}

internal fun DrawScope.pig(step: Float) {
    val dark = Color(0xFFEE9AA6)
    val light = Color(0xFFF7B0BA)
    legs(step, height = 7f, width = 3.4f, Color(0xFFC4586B), -8f, -3f, 5f, 9f)
    drawArc(dark, 0f, 286f, false, Offset(-18.6f, -17.6f), Size(5.2f, 5.2f), style = Stroke(1.6f))
    dot(0f, -14f, 14f, light, 9.5f)
    dot(13f, -19f, 7f, light)
    drawPath(PigEar, dark)
    dot(18.5f, -17.5f, 3f, Color(0xFFEE8493), 2.6f)
    dot(14f, -21f, 1.1f, Eye)
}

internal fun DrawScope.dog(step: Float) {
    val fur = Color(0xFFDDA15E)
    legs(step, height = 8f, width = 2.8f, Color(0xFF9C642C), -9f, -4f, 5f, 10f)
    // It wags its tail.
    line(-11f, -17f, -17f + sin(step * 2) * 2.5f, -25f, 3f, DarkBrown)
    dot(0f, -14f, 13f, fur, 6.5f)
    dot(9f, -12f, 4f, Color.White, 5f)
    dot(14f, -23f, 6.8f, fur)
    dot(19f, -20.5f, 4.5f, Color.White, 3.2f)
    dot(22.5f, -22f, 1.7f, DarkBrown, 1.4f)
    dot(10.5f, -21.5f, 2.8f, DarkBrown, 5.5f)
    dot(16f, -25f, 1.2f, Eye)
    line(8f, -16.5f, 14f, -15.5f, 2f, Red)
}

internal fun DrawScope.hen(step: Float) {
    legs(step, height = 5f, width = 1.8f, Color(0xFFC2600C), -2f, 3f)
    drawPath(HenBody, Color.White)
    dot(-2f, -10f, 4f, Color(0xFFEFE8DA), 3f)
    dot(6f, -21f, 4.4f, Color.White)
    dot(4.5f, -26f, 1.9f, Red)
    dot(7.5f, -26f, 1.9f, Red)
    drawPath(Beak, Orange)
    dot(7f, -22f, 0.9f, Eye)
}

/** Their [color] must stand out from the sky and the ground of both scenes by brightness, not only by hue. */
private fun DrawScope.legs(step: Float, height: Float, width: Float, color: Color, vararg positions: Float) =
    positions.forEachIndexed { i, x ->
        val foot = x + sin(step + i * PI.toFloat()) * 3.5f
        line(x, -height, foot, 0f, width, color)
    }

internal val Pink = Color(0xFFF06FA0)
internal val LightGreen = Color(0xFF8CC63F)
internal val Yellow = Color(0xFFFFD54A)
private val MiddleGreen = Color(0xFF6FAE2E)
private val DarkGreen = Color(0xFF4F8A1E)
private val Orange = Color(0xFFF08A24)
private val Red = Color(0xFFE5463C)
private val Brown = Color(0xFF8A5A2B)
private val DarkBrown = Color(0xFF3B2F2A)
private val Horn = Color(0xFFD9B77A)
private val Eye = Color(0xFF222222)

private val Heart = path("M0,6C-12,-3 -6,-11 0,-5C6,-11 12,-3 0,6Z")
private val Leaf = path("M0,0Q-9,-9 0,-20Q9,-9 0,0Z")
private val Carrot = path("M-6,-4Q0,-8 6,-4L0,15Z")
private val CowBody = path("M-8,-25H8A8,8 0 0 1 16,-17V-15A8,8 0 0 1 8,-7H-8A8,8 0 0 1 -16,-15V-17A8,8 0 0 1 -8,-25Z")
private val PigEar = path("M8,-24L11,-29L14,-24Z")
private val HenBody = path("M-14,-19Q-10,-3 2,-4Q11,-5 9,-20H3Q0,-13 -14,-19Z")
private val Beak = path("M10,-22L14.5,-20.4L10,-19Z")
