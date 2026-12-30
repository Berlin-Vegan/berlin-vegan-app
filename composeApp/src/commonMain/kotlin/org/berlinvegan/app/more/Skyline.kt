package org.berlinvegan.app.more

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlinx.coroutines.launch
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.play_again
import org.berlinvegan.app.resources.skyline
import org.jetbrains.compose.resources.stringResource

/**
 * The skyline of Berlin with the logo, after the picture on the website. It draws itself when the page opens and after
 * a tap: first the city in one line, then the sun, the gate, the apple and the name. Then only the sun shimmers.
 * At night in Berlin, the moon and some stars take the place of the sun.
 *
 * If the user has switched off animations, the finished picture appears at once.
 */
@Composable
internal fun Skyline(isNight: Boolean) {
    // It does not start again when the user comes back from another page.
    var isDone by rememberSaveable { mutableStateOf(false) }
    val seconds = remember { Animatable(if (isDone) DURATION else 0f) }
    suspend fun play() {
        seconds.animateTo(DURATION, tween((DURATION * 1000).toInt(), easing = LinearEasing))
        isDone = true
    }
    LaunchedEffect(Unit) { if (!isDone) play() }
    val scope = rememberCoroutineScope()

    // It never ends, and with 15 pictures per second it needs much less energy.
    val shimmer by rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = 2 * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 2400, easing = { floor(it * SHIMMER_STEPS) / SHIMMER_STEPS }),
        ),
    )
    val letters = rememberLetters()
    val drawing = remember { SkylineDrawing() }
    val description = stringResource(Res.string.skyline)
    Spacer(
        Modifier
            .fillMaxWidth()
            .aspectRatio(WIDTH / HEIGHT)
            .clip(MaterialTheme.shapes.medium)
            .background(SkylineBackground)
            .clickable(onClickLabel = stringResource(Res.string.play_again)) {
                scope.launch {
                    seconds.snapTo(0f)
                    play()
                }
            }
            .semantics { contentDescription = description }
            .drawBehind {
                withTransform({
                    scale(size.width / WIDTH, pivot = Offset.Zero)
                    translate(-LEFT, -TOP)
                }) {
                    with(drawing) { draw(seconds.value, shimmer, isNight, letters) }
                }
            },
    )
}

/** The letters of the name in the units of the drawing, so the font size of the phone does not change them. */
@Composable
internal fun rememberLetters(): List<TextLayoutResult> {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(measurer, density) {
        val style = TextStyle(Color.White, with(density) { LETTER_SIZE.toSp() }, FontWeight.Bold)
        NAME.map { measurer.measure(it.toString(), style) }
    }
}

/** How far a part of an animation is, from 0 to 1. It runs for the [duration] from the [start] on. */
internal fun part(seconds: Float, start: Float, duration: Float, easing: Easing = EaseOut): Float {
    val progress = ((seconds - start) / duration).coerceIn(0f, 1f)
    // Browsers calculate with more digits, and EaseOutBack throws an error for a number like 0.9999999999999999.
    return if (progress > 0.9999f) 1f else easing.transform(progress)
}

internal class SkylineDrawing {
    private val city = Line(CITY)
    private val gate = GateOpenings.map { (left, right) -> Line("M$left,411V385H${right}V411") }
    private val moon = Line(MOON)
    private val apple = path(APPLE).apply { fillType = PathFillType.EvenOdd }
    private val leaf = path(LEAF)

    fun DrawScope.draw(seconds: Float, shimmer: Float, isNight: Boolean, letters: List<TextLayoutResult>) {
        fun part(start: Float, duration: Float, easing: Easing = EaseOut) = part(seconds, start, duration, easing)
        // Each ray and each star shimmers at another time than the one next to it.
        val wave = { i: Int -> part(3f, 0.7f) * sin(shimmer + i * 2.1f) }

        drawLine(city, SkylineLight, part(0f, 2f, EaseInOut))
        if (isNight) {
            drawLine(moon, SunColor, part(1.8f, 0.6f))
            drawStars(size = { part(2.2f + it * 0.08f, 0.3f) }, wave)
        } else {
            drawSun(circle = part(1.8f, 0.5f), rays = { part(2.2f + it * 0.04f, 0.3f) }, wave)
        }
        gate.forEachIndexed { i, line -> drawLine(line, SkylineLight, part(2.4f + i * 0.1f, 0.3f)) }
        drawApple(fall = part(2.95f, 0.55f, Overshoot), leafSize = part(3.35f, 0.4f, Overshoot))
        drawName(letters) { part(3.5f + it * 0.06f, 0.3f, Overshoot) }
    }

    /** The city at night with the logo, filled with a [color]. It is as wide as [width] and stands on [ground]. */
    fun DrawScope.drawAbove(
        ground: Float,
        width: Float,
        seconds: Float,
        color: Color,
        letters: List<TextLayoutResult>,
    ) = withTransform({
        translate(0f, ground)
        scale(width / WIDTH, pivot = Offset.Zero)
        translate(-LEFT, -GROUND)
    }) {
        drawRect(color, Offset(LEFT, GROUND), Size(WIDTH, HEIGHT))
        drawPath(city.whole, color)
        draw(seconds, seconds * 2.6f, isNight = true, letters)
    }

    /** The first [part] of the line, as if a pen had come that far. */
    private fun DrawScope.drawLine(line: Line, color: Color, part: Float) {
        if (part > 0f) drawPath(line.until(part), color, style = Pen)
    }

    /** The [waves] make each ray a bit longer and shorter. */
    private fun DrawScope.drawSun(circle: Float, rays: (Int) -> Float, waves: (Int) -> Float) {
        if (circle > 0f) {
            val corner = SunCenter - Offset(SUN_RADIUS, SUN_RADIUS)
            val size = Size(2 * SUN_RADIUS, 2 * SUN_RADIUS)
            drawArc(SunColor, startAngle = -90f, 360 * circle, useCenter = false, corner, size, style = Pen)
        }
        repeat(RAYS) { i ->
            val part = rays(i)
            if (part == 0f) return@repeat
            val angle = 2 * PI.toFloat() * i / RAYS - PI.toFloat() / 2
            val direction = Offset(cos(angle), sin(angle))
            val wave = waves(i)
            val start = SunCenter + direction * 50f
            val end = start + direction * ((18 + 6 * wave) * part)
            drawLine(SunColor, start, end, Pen.width, Pen.cap, alpha = 0.85f + 0.15f * wave)
        }
    }

    private fun DrawScope.drawStars(size: (Int) -> Float, waves: (Int) -> Float) {
        Stars.forEachIndexed { i, star ->
            val part = size(i)
            if (part == 0f) return@forEachIndexed
            val wave = waves(i)
            val radius = (7 + 2 * wave) * part
            for (arm in listOf(Offset(radius, 0f), Offset(0f, radius))) {
                drawLine(SkylineLight, star - arm, star + arm, strokeWidth = 4f, Pen.cap, alpha = 0.75f + 0.25f * wave)
            }
        }
    }

    private fun DrawScope.drawApple(fall: Float, leafSize: Float) {
        if (fall == 0f) return
        withTransform({
            translate(676f, 210f - 160 * (1 - fall))
            scale(0.25f, pivot = Offset.Zero)
        }) {
            drawPath(apple, Color.White)
            // The leaf grows out of the place where it touches the apple.
            withTransform({
                rotate(-50 * (1 - leafSize), LeafStem)
                scale(leafSize, LeafStem)
            }) { drawPath(leaf, LeafColor) }
        }
    }

    /** The name in an arc around the apple, each letter as wide as it is, so the gaps look the same. */
    private fun DrawScope.drawName(letters: List<TextLayoutResult>, size: (Int) -> Float) {
        val length = letters.sumOf { it.size.width } + LETTER_GAP * (letters.size - 1)
        var position = -length / 2
        letters.forEachIndexed { i, letter ->
            val width = letter.size.width
            val angle = (position + width / 2) / NAME_RADIUS
            position += width + LETTER_GAP
            val part = size(i)
            if (part == 0f) return@forEachIndexed
            withTransform({
                rotateRad(angle, NameCenter)
                translate(NameCenter.x, NameCenter.y - NAME_RADIUS)
                scale(part, pivot = Offset.Zero)
            }) {
                drawText(letter, topLeft = Offset(-width / 2f, LETTER_SIZE * 0.36f - letter.firstBaseline))
            }
        }
    }
}

/** A line that can also be drawn in part. */
private class Line(data: String) {
    val whole = path(data)
    private val measure = PathMeasure().apply { setPath(whole, forceClosed = false) }
    private val start = Path()

    fun until(part: Float): Path {
        if (part == 1f) return whole
        start.rewind()
        measure.getSegment(0f, measure.length * part, start, startWithMoveTo = true)
        return start
    }
}

internal fun path(data: String) = PathParser().parsePathString(data).toPath()

/** The time until the last letter is there. */
private const val DURATION = 4.5f

/** 36 steps in 2.4 seconds are 15 pictures per second. */
private const val SHIMMER_STEPS = 36

// The part of the drawing that is visible.
private const val LEFT = 210f
private const val TOP = 20f
private const val WIDTH = 1260f
private const val HEIGHT = 430f

/** The line on which the city stands. */
private const val GROUND = 411f

internal val SkylineBackground = Color(0xFF426600)
internal val SkylineLight = Color(0xFFFAFFE9)
private val SunColor = Color(0xFFFABC4D)
private val LeafColor = Color(0xFFC2F27D)

private val Pen = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val Overshoot = CubicBezierEasing(0.3f, 1.45f, 0.5f, 1f)

private val SunCenter = Offset(1320f, 150f)
private const val SUN_RADIUS = 34f
private const val RAYS = 12

/** A waxing moon, as it stands in the sky in the evening. */
private const val MOON = "M1305.6,110.5A42,42 0 1 1 1293,182.2A38,38 0 0 0 1305.6,110.5Z"
private val Stars = listOf(
    Offset(1235f, 75f),
    Offset(1400f, 95f),
    Offset(1150f, 150f),
    Offset(1255f, 205f),
    Offset(905f, 85f),
    Offset(660f, 110f),
    Offset(520f, 190f),
    Offset(400f, 90f),
)

private const val NAME = "BERLIN-VEGAN"
private val NameCenter = Offset(801.5f, 272f)
private const val NAME_RADIUS = 106f
private const val LETTER_SIZE = 36f
private const val LETTER_GAP = 10f

/** From left to right: Victory Column, Reichstag, Brandenburg Gate, TV Tower, Cathedral and Red City Hall. */
private const val CITY =
    "M230,411H288V390H309L312,353H327L330,270L325,262V256H332L330,241L327,226L335,235L345,227L340,243L337,256H342V262" +
        "L338,270L341,353H356L360,390H381V411H402V354H410V338H435V354H490A34,38 0 0 1 558,354H613V338H640V354H646" +
        "V411H678V375L672,364L678,358V342H765V335H838V342H925V358L931,364L925,375V411H1000Q1009,390 1010,340" +
        "L1012,257A20,20 0 0 1 1008,219V195L1012,188L1015.5,78L1019,188L1023,195V219A20,20 0 0 1 1019,257L1021,340" +
        "Q1022,390 1032,411H1051V358H1055V330A13,16 0 0 1 1081,330V358H1098V336H1103A28,33 0 0 1 1127,303V293" +
        "L1131,285L1135,293V303A28,33 0 0 1 1159,336H1163V358H1180V330A13,16 0 0 1 1206,330V358H1211V375H1315V391" +
        "H1338V336L1345,334L1348,327L1351,334L1358,336V391H1410V411H1450"

/** The left and the right side of each opening of the Brandenburg Gate. */
private val GateOpenings = listOf(692 to 722, 736 to 765, 779 to 823, 838 to 867, 881 to 910)

// The same shapes as in ic_launcher_foreground.xml in :androidApp, which this module cannot read.
private const val APPLE =
    "M479,96C547,93 606,114 646,160C675,193 689,226 689,265C689,318 660,370 630,415C606,450 556,470 502,470" +
        "C448,470 400,450 374,415C345,373 315,318 315,263C315,210 336,165 378,135C345,120 328,95 315,59" +
        "C345,47 372,41 400,41C440,41 462,68 479,96ZM489,115C530,113 576,130 576,153C576,166 535,171 502,171" +
        "C465,171 427,164 427,152C427,149 428,147 429,144C455,144 480,146 501,152C498,140 495,127 489,115Z"
private const val LEAF =
    "M315,59C345,47 372,41 400,41C440,41 462,68 479,96C489,112 495,130 501,152C480,146 455,144 429,144" +
        "C410,143 393,141 378,135C345,120 328,95 315,59Z"
private val LeafStem = Offset(501f, 152f)
