package org.berlinvegan.app.home

import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlinx.coroutines.currentCoroutineContext
import org.berlinvegan.app.more.SkylineBackground
import org.berlinvegan.app.more.SkylineDrawing
import org.berlinvegan.app.more.SkylineLight
import org.berlinvegan.app.more.part
import org.berlinvegan.app.more.rememberLetters
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.play_again
import org.berlinvegan.app.resources.world_vegan_day_text_day
import org.berlinvegan.app.resources.world_vegan_day_text_night
import org.berlinvegan.app.resources.world_vegan_day_title_day
import org.berlinvegan.app.resources.world_vegan_day_title_night
import org.jetbrains.compose.resources.stringResource

/**
 * A greeting on World Vegan Day. By day, animals walk on a blooming earth. After sunset, vegetables light up as
 * fireworks above the skyline of Berlin. A tap starts it again.
 */
@Composable
internal fun WorldVeganDayCard(isNight: Boolean) {
    var round by remember { mutableIntStateOf(0) }
    val seconds = rememberSeconds(round)
    val picture = if (isNight) rememberFireworks(seconds) else rememberEarth(seconds)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardDefaults.shape)
            .background(SkylineBackground)
            .clickable(onClickLabel = stringResource(Res.string.play_again)) { round++ },
    ) {
        Spacer(
            Modifier.fillMaxWidth().aspectRatio(WIDTH / HEIGHT).clip(CardDefaults.shape).drawBehind {
                scale(size.width / WIDTH, pivot = Offset.Zero) { picture() }
            },
        )
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = stringResource(
                    if (isNight) Res.string.world_vegan_day_title_night else Res.string.world_vegan_day_title_day,
                ),
                color = SkylineLight,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(
                    if (isNight) Res.string.world_vegan_day_text_night else Res.string.world_vegan_day_text_day,
                ),
                color = SkylineLight,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** The time since the start of the [round]. If the user has switched off animations, it stands still. */
@Composable
private fun rememberSeconds(round: Int): FloatState {
    val seconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(round) {
        if (currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) {
            seconds.floatValue = STILL_PICTURE
            return@LaunchedEffect
        }
        val start = withFrameNanos { it }
        // The picture changes only with a new value. 30 per second are enough and need less energy.
        while (true) withFrameNanos { seconds.floatValue = floor((it - start) / 1e9f * 30) / 30 }
    }
    return seconds
}

@Composable
private fun rememberEarth(seconds: FloatState): DrawScope.() -> Unit =
    remember(seconds) { { drawEarth(seconds.floatValue) } }

/** Prepares the skyline only for the night, because that takes time at the start of the app. */
@Composable
private fun rememberFireworks(seconds: FloatState): DrawScope.() -> Unit {
    val letters = rememberLetters()
    val skyline = remember { SkylineDrawing() }
    return remember(seconds, letters) { { drawFireworks(seconds.floatValue, skyline, letters) } }
}

private fun DrawScope.drawEarth(seconds: Float) {
    drawRect(DaySky, size = Size(WIDTH, HEIGHT))
    at(292f, 40f, seconds * 0.15f, part(seconds, 0.4f, 0.8f, EaseOutBack)) {
        repeat(10) { at(0f, 0f, it * FULL_TURN / 10) { line(0f, -22f, 0f, -28f, 3f, SunRay) } }
        dot(0f, 0f, 16f, Yellow)
    }
    at((seconds * 7) % 420 - 60, 34f) { cloud() }
    at((seconds * 5 + 210) % 420 - 60, 62f, size = 0.7f) { cloud() }

    at(WIDTH / 2, 268f, size = part(seconds, 0f, 0.8f, EaseOutBack)) {
        val turn = -seconds * 0.16f
        Plants.forEachIndexed { i, plant ->
            val growth = part(seconds, 0.7f + i * 0.09f, 0.6f, EaseOutBack)
            if (growth == 0f) return@forEachIndexed
            at(0f, 0f, turn + plant.angle) {
                val y = 2 - EARTH_RADIUS - plant.height * growth
                at(0f, y, sin(seconds * 2 + i) * 0.06f, growth * 1.15f, plant.draw)
            }
        }
        dot(0f, 0f, EARTH_RADIUS, Water)
        clipPath(Earth) {
            Continents.forEach { (angle, height, width, depth) ->
                at(0f, 0f, turn + angle) {
                    dot(0f, -height, width, Land, depth)
                    dot(20f, 22 - height, width * 0.5f, DarkLand, depth * 0.6f)
                }
            }
        }
        drawCircle(Land, EARTH_RADIUS - 2, Offset.Zero, style = Stroke(5f))
        Animals.forEachIndexed { i, animal -> drawWalk(animal, i, seconds) }
    }
}

/** The animal comes from the left, then walks on the spot while the earth turns below it. */
private fun DrawScope.drawWalk(animal: DrawScope.(Float) -> Unit, i: Int, seconds: Float) {
    val arrival = part(seconds, 1.6f + i * 0.35f, 1.6f)
    if (arrival == 0f) return
    val start = -1.1f
    val place = -0.6f + i * 0.4f
    at(0f, 0f, start + (place - start) * arrival + sin(seconds * 0.5f + i) * 0.03f) {
        val hop = abs(sin(seconds * 6 + i)) * 1.6f
        at(0f, -EARTH_RADIUS - 1 - hop, size = 1.2f) { animal(seconds * 7 + i) }
        if (seconds < 3.4f) return@at
        val rise = (seconds * 0.45f + i * 0.27f) % 1
        // The heart grows at first and gets smaller on its way up.
        at(8 + sin(rise * 7 + i) * 5, -EARTH_RADIUS - 46 - rise * 42, size = 1.4f * sin(rise * PI.toFloat())) {
            heart(HeartColor)
        }
    }
}

private fun DrawScope.drawFireworks(seconds: Float, skyline: SkylineDrawing, letters: List<TextLayoutResult>) {
    drawRect(NightSky, size = Size(WIDTH, HEIGHT))
    repeat(34) {
        val light = 0.35f + 0.5f * abs(sin(seconds * 1.3f + it))
        dot(it * 97 % WIDTH, it * 41f % 130, 0.9f, SkylineLight.copy(alpha = light))
    }
    repeat(ROCKETS) { drawRocket(it, seconds - 1.5f - it * 0.7f) }
    with(skyline) { drawAbove(GROUND, WIDTH, seconds, CityColor, letters) }
    repeat(2 * Animals.size) {
        val hop = abs(sin(seconds * 4 + it * 1.7f)) * 5 * part(seconds, 0.5f, 0.5f)
        at(20f + it * 43, 206 - hop, sin(seconds * 3 + it) * 0.12f, 0.8f) { Animals[it % Animals.size](seconds * 5) }
    }
}

/** Rises, bursts into ten vegetables and comes again at another place. */
private fun DrawScope.drawRocket(i: Int, seconds: Float) {
    if (seconds < 0) return
    val period = ROCKETS * 0.7f
    val round = floor(seconds / period).toInt()
    val time = seconds % period
    val x = 45f + (i * 83 + round * 47) % 250
    val y = 34f + (i * 37 + round * 29) % 44
    val (color, draw) = Sparks[(i + round) % Sparks.size]
    if (time < RISING) {
        val height = GROUND + (y - GROUND) * part(time, 0f, RISING)
        line(x, height + 14, x, height, 2.4f, color)
        dot(x, height, 2.2f, Color.White)
        return
    }
    val burst = (time - RISING) / 2.2f
    if (burst >= 1) return
    if (burst < 0.12f) dot(x, y, 20 * (1 - burst / 0.12f), Color(0xFFFFF6D0))
    val distance = EaseOut.transform(burst) * 54
    val fall = burst * burst * 26
    val size = ((1 - burst) / 0.4f).coerceAtMost(1f)
    repeat(10) {
        val angle = it * FULL_TURN / 10 + i
        at(x + cos(angle) * distance, y + sin(angle) * distance + fall, angle + burst * 3, 0.85f * size, draw)
        val inner = distance * 0.62f
        dot(x + cos(angle + 0.3f) * inner, y + sin(angle + 0.3f) * inner + fall, 1.7f * size, color)
    }
}

/** What grows on the edge of the earth. The [height] keeps vegetables above the ground. */
private class Plant(val angle: Float, val height: Float = 0f, val draw: DrawScope.() -> Unit)

private val Plants = listOf(
    Plant(0f) { appleTree() },
    Plant(0.5f) { flower(Pink) },
    Plant(0.95f, 11f) { carrot() },
    Plant(1.35f) { flower(Color.White) },
    Plant(1.8f) { appleTree() },
    Plant(2.3f, 11f) { avocado() },
    Plant(2.7f) { flower(Pink) },
    Plant(3.1f) { appleTree() },
    Plant(3.6f, 11f) { tomato() },
    Plant(4f) { flower(Purple) },
    Plant(4.5f) { appleTree() },
    Plant(4.95f, 11f) { eggplant() },
    Plant(5.4f) { flower(Color.White) },
    Plant(5.85f, 11f) { carrot() },
)

private data class Continent(val angle: Float, val height: Float, val width: Float, val depth: Float)

private val Continents = listOf(
    Continent(0f, 118f, 58f, 34f),
    Continent(1.1f, 125f, 44f, 30f),
    Continent(2.1f, 115f, 60f, 32f),
    Continent(3.2f, 122f, 48f, 36f),
    Continent(4.2f, 118f, 56f, 30f),
    Continent(5.2f, 124f, 46f, 34f),
)

private val Animals = listOf<DrawScope.(Float) -> Unit>({ cow(it) }, { dog(it) }, { pig(it) }, { hen(it) })

/** What the fireworks are made of, with the color of the light. */
private val Sparks = listOf<Pair<Color, DrawScope.() -> Unit>>(
    Color(0xFFFFB24A) to { carrot() },
    Color(0xFFFF7A70) to { tomato() },
    Color(0xFFC9A2F5) to { eggplant() },
    Color(0xFFCFE68A) to { avocado() },
    Color(0xFFF79AC0) to { heart() },
    Color(0xFFA7D564) to { leaf() },
)

// The size of the drawing in its own units.
private const val WIDTH = 340f
private const val HEIGHT = 210f

private const val EARTH_RADIUS = 150f
private val Earth = Path().apply { addOval(Rect(Offset.Zero, EARTH_RADIUS)) }

/** Where the city stands. */
private const val GROUND = 171f
private const val ROCKETS = 7
private const val RISING = 0.8f

/** A moment at which everything is visible. */
private const val STILL_PICTURE = 6f

private val DaySky = Color(0xFFBFE6F2)
private val SunRay = Color(0xFFFFC93C)
private val Water = Color(0xFF4BA7CC)
private val Land = Color(0xFF7CBB3F)
private val DarkLand = Color(0xFF6AA832)
private val HeartColor = Color(0xFFE8447A)
private val Purple = Color(0xFFB58CF0)
private val NightSky = Color(0xFF14250A)
private val CityColor = Color(0xFF29450A)
