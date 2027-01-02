package org.berlinvegan.app.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.dp
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.berlinvegan.app.hasNoAnimations
import org.berlinvegan.app.map.pinIcon
import org.berlinvegan.app.more.part
import org.berlinvegan.app.places.VeganStatus
import org.berlinvegan.app.rememberSeconds
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.my_location
import org.berlinvegan.app.resources.nearby_card_action
import org.berlinvegan.app.resources.nearby_card_text
import org.berlinvegan.app.resources.nearby_searching
import org.berlinvegan.app.resources.open_nearby
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The search runs at least this long, so the user sees all of it even if the position is there at once. */
private val ShortestSearch = 2.3.seconds

/** After this time without a position, the start screen says so. */
private val LongestSearch = 10.seconds

/** Right after the answer of the user, Android says "no" for a moment. This is longer than that. */
private val AnswerTime = 0.5.seconds

/** All pins are there, and the waves have not started. For users without animations. */
private const val STILL_PICTURE = -1f
private const val WAVE_SECONDS = 1.3f
private val CircleRadius = 28.dp
private val WaveDistance = 110.dp

/** Where the tips of the pins are, as parts of the size of the card, and when they appear. */
private val Pins = listOf(
    Triple(0.2f, 0.45f, 0.7f),
    Triple(0.79f, 0.38f, 1f),
    Triple(0.7f, 0.92f, 1.3f),
)

internal enum class NearbyPhase { Asking, Searching, JustOver, Over }

/**
 * The way from the question for the position to the places nearby. It is also over if there was nothing to ask, because
 * the user has already decided. [maySearch] is true after a "yes" to the question of this screen.
 */
@Composable
internal fun rememberNearbyPhase(isUndecided: Boolean, maySearch: Boolean, hasResult: Boolean): NearbyPhase {
    var isOver by rememberSaveable { mutableStateOf(false) }
    var isJustOver by remember { mutableStateOf(false) }
    // Without a pause after the answer, the card would disappear and come back.
    var isAnswerNew by remember { mutableStateOf(false) }
    LaunchedEffect(isUndecided) {
        if (!isUndecided) delay(AnswerTime)
        isAnswerNew = isUndecided
    }
    val currentHasResult by rememberUpdatedState(hasResult)
    LaunchedEffect(maySearch) {
        if (!maySearch || isOver) return@LaunchedEffect
        withTimeoutOrNull(LongestSearch) {
            if (!currentCoroutineContext().hasNoAnimations) delay(ShortestSearch)
            snapshotFlow { currentHasResult }.first { it }
        }
        isJustOver = true
        isOver = true
        // Later, the places are there at once when they come back to the screen.
        delay(1.seconds)
        isJustOver = false
    }
    return when {
        maySearch && !isOver -> NearbyPhase.Searching
        isUndecided || (isAnswerNew && !isOver) -> NearbyPhase.Asking
        isJustOver -> NearbyPhase.JustOver
        else -> NearbyPhase.Over
    }
}

/**
 * Asks for the position. After the permission, [isSearching] turns the button into the position of the user, with waves
 * around it and the pins of the map. The card keeps its size, so nothing below it moves.
 */
@Composable
internal fun NearbyCard(isSearching: Boolean, onAction: () -> Unit) {
    var card by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var button by remember { mutableStateOf(Rect.Zero) }
    Box(Modifier.onGloballyPositioned { card = it }) {
        InfoCard(
            icon = Res.drawable.my_location,
            title = stringResource(Res.string.open_nearby),
            text = stringResource(Res.string.nearby_card_text),
            action = stringResource(Res.string.nearby_card_action),
            onAction = onAction,
            contentModifier = if (isSearching) {
                Modifier.graphicsLayer { alpha = 0f }.clearAndSetSemantics {}
            } else {
                Modifier
            },
            buttonModifier = Modifier.onGloballyPositioned {
                card?.takeIf { card -> card.isAttached }?.let { card -> button = card.localBoundingBoxOf(it) }
            },
        )
        if (isSearching) SearchPicture(button, Modifier.matchParentSize())
    }
}

@Composable
private fun SearchPicture(button: Rect, modifier: Modifier) {
    val seconds = rememberSeconds(STILL_PICTURE)
    val description = stringResource(Res.string.nearby_searching)
    val color = MaterialTheme.colorScheme.primary
    val iconColor = MaterialTheme.colorScheme.onPrimary
    val icon = painterResource(Res.drawable.my_location)
    val pin = rememberVectorPainter(remember { pinIcon(VeganStatus.FullyVegan) })
    Spacer(
        modifier
            .clearAndSetSemantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            }
            .clipToBounds()
            .drawBehind {
                val time = seconds.floatValue
                drawWaves(time, color)
                drawButton(time, button, color)
                drawIcon(time, icon, iconColor)
                drawPins(time, pin)
            },
    )
}

private fun progress(time: Float, start: Float, duration: Float, easing: Easing) =
    if (time == STILL_PICTURE) 1f else part(time, start, duration, easing)

private fun DrawScope.drawWaves(time: Float, color: Color) {
    repeat(2) { wave ->
        val waves = (time - 0.4f) / WAVE_SECONDS - wave / 2f
        if (waves < 0) return@repeat
        val progress = EaseOut.transform(waves % 1)
        drawCircle(
            color = color,
            radius = CircleRadius.toPx() + WaveDistance.toPx() * progress,
            alpha = 0.6f * (1 - progress),
            style = Stroke(2.dp.toPx()),
        )
    }
}

/** The button becomes a circle in the middle of the card. */
private fun DrawScope.drawButton(time: Float, button: Rect, color: Color) {
    val shape = lerp(button, Rect(center, CircleRadius.toPx()), progress(time, 0f, 0.45f, EaseInOut))
    drawRoundRect(color, shape.topLeft, shape.size, CornerRadius(shape.minDimension / 2))
}

private fun DrawScope.drawIcon(time: Float, icon: Painter, color: Color) {
    val side = 28.dp.toPx()
    at(center.x, center.y, size = progress(time, 0.3f, 0.35f, EaseOutBack)) {
        translate(-side / 2, -side / 2) {
            with(icon) { draw(Size(side, side), colorFilter = ColorFilter.tint(color)) }
        }
    }
}

/** They fall a bit and grow out of their tips, as if they landed on a map. */
private fun DrawScope.drawPins(time: Float, pin: Painter) {
    val pinSize = pin.intrinsicSize
    Pins.forEach { (x, y, start) ->
        val growth = progress(time, start, 0.45f, EaseOutBack)
        if (growth <= 0f) return@forEach
        val height = 14.dp.toPx() * (1 - growth).coerceAtLeast(0f)
        at(size.width * x, size.height * y - height, size = growth) {
            translate(-pinSize.width / 2, -pinSize.height) { with(pin) { draw(pinSize) } }
        }
    }
}

/** The places that were found come in from below, one after the other. */
@Composable
internal fun SlidingIn(index: Int, isActive: Boolean, content: @Composable () -> Unit) {
    // It is remembered, so an animation that has started also ends when the card is not active any more.
    val progress = remember { Animatable(if (isActive) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (progress.value == 1f) return@LaunchedEffect
        // Without animations, they are there at once.
        if (!currentCoroutineContext().hasNoAnimations) delay(index * 100L)
        progress.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow))
    }
    Box(
        Modifier.graphicsLayer {
            alpha = progress.value.coerceIn(0f, 1f)
            translationY = 48.dp.toPx() * (1 - progress.value)
        },
    ) { content() }
}
