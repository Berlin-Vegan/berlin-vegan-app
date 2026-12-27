package org.berlinvegan.app

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

private class PhotoMove(
    val transition: SharedTransitionScope,
    val visibility: AnimatedVisibilityScope,
    val origin: String,
)

private val LocalPhotoMove = compositionLocalOf<PhotoMove?> { null }

/**
 * Lets photos with a [movingPhoto] grow from the page with the cards into the page of the article or place, and back.
 * Both pages name the same [origin], so photos do not move between two pages with cards. Without an [origin] or
 * [visibility], nothing moves.
 */
@Composable
internal fun SharedTransitionScope.MovingPhotos(
    visibility: AnimatedVisibilityScope?,
    origin: String?,
    content: @Composable () -> Unit,
) {
    val move = remember(this, visibility, origin) {
        if (visibility != null && origin != null) PhotoMove(this, visibility, origin) else null
    }
    CompositionLocalProvider(LocalPhotoMove provides move, content)
}

/** The [id] is the one of the article or place. Belongs after the size of the photo and before its shape. */
@Composable
internal fun Modifier.movingPhoto(id: Any): Modifier {
    val move = LocalPhotoMove.current ?: return this
    return with(move.transition) {
        sharedElement(
            sharedContentState = rememberSharedContentState("${move.origin}/$id"),
            animatedVisibilityScope = move.visibility,
            // On the way it is outside its card, which rounds the corners otherwise.
            clipInOverlayDuringTransition = remember(this) { OverlayClip(PhotoShape) },
        )
    }
}
