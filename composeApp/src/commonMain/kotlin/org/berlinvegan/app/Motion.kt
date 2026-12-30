package org.berlinvegan.app

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.currentCoroutineContext
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.play_again
import org.jetbrains.compose.resources.stringResource

/** Whether the user has switched off animations. Those of Compose then end at once by themselves. */
internal val CoroutineContext.hasNoAnimations: Boolean get() = this[MotionDurationScale]?.scaleFactor == 0f

/** The time since the start of the [round]. If the user has switched off animations, it stays at [stillPicture]. */
@Composable
internal fun rememberSeconds(stillPicture: Float, round: Int = 0, onTime: (Float) -> Float = { it }): FloatState {
    val seconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(round) {
        if (currentCoroutineContext().hasNoAnimations) {
            seconds.floatValue = stillPicture
            return@LaunchedEffect
        }
        val start = withFrameNanos { it }
        while (true) withFrameNanos { seconds.floatValue = onTime((it - start) / 1e9f) }
    }
    return seconds
}

/** A tap starts the animation again. Without animations, there is nothing to start, also not for TalkBack. */
@Composable
internal fun Modifier.playsAgain(onPlay: () -> Unit): Modifier =
    if (rememberCoroutineScope().coroutineContext.hasNoAnimations) {
        this
    } else {
        clickable(onClickLabel = stringResource(Res.string.play_again), onClick = onPlay)
    }
