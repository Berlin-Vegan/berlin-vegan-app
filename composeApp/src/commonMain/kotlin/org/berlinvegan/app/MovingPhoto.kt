package org.berlinvegan.app

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp

/** The same for the photo, its corners and its [ListClip], which would hide a photo above the list otherwise. */
private const val MOVE_STIFFNESS = Spring.StiffnessMediumLow

/** What the pages know about each other. */
private class PhotoMoves {
    var window = Rect.Zero

    /** The visible part of the list with the cards, for each origin. */
    val cardAreas = mutableMapOf<String, Rect>()

    /** The shape of each photo on its card. */
    val cardShapes = mutableMapOf<String, RoundedCornerShape>()

    /** For each photo on the page of its article or place, see [opennessOf]. */
    val openness = mutableStateMapOf<String, State<Float>>()

    /** 1 while the page of the article or place is open, 0 while it is not. */
    fun opennessOf(key: String): Float = openness[key]?.value ?: 0f
}

private class PhotoMove(
    val transition: SharedTransitionScope,
    val visibility: AnimatedVisibilityScope,
    val origin: String,
    val moves: PhotoMoves,
)

private val LocalPhotoMoves = staticCompositionLocalOf<PhotoMoves> { error("Outside of MovingPhotosLayout") }
private val LocalPhotoMove = compositionLocalOf<PhotoMove?> { null }

/** Contains all pages with [MovingPhotos]. It fills the window. */
@Composable
internal fun MovingPhotosLayout(content: @Composable SharedTransitionScope.() -> Unit) {
    val moves = remember { PhotoMoves() }
    CompositionLocalProvider(LocalPhotoMoves provides moves) {
        SharedTransitionLayout(Modifier.onGloballyPositioned { moves.window = it.boundsInRoot() }, content)
    }
}

/**
 * Lets photos with a [movingPhoto] grow from the page with the cards into the page of the article or place, and back.
 * Both pages name the same [origin], so photos do not move between two pages with cards. Without an [origin] or
 * [visibility], nothing moves. The list with the cards needs a [cardArea].
 */
@Composable
internal fun SharedTransitionScope.MovingPhotos(
    visibility: AnimatedVisibilityScope?,
    origin: String?,
    content: @Composable () -> Unit,
) {
    val moves = LocalPhotoMoves.current
    val move = remember(this, visibility, origin, moves) {
        if (visibility != null && origin != null) PhotoMove(this, visibility, origin, moves) else null
    }
    CompositionLocalProvider(LocalPhotoMove provides move, content)
}

/**
 * Belongs to the list with the cards. A moving photo is on top of everything, so without this it would cover the bars
 * around the list, which then appear suddenly at the end.
 */
@Composable
internal fun Modifier.cardArea(): Modifier {
    val move = LocalPhotoMove.current ?: return this
    return onGloballyPositioned { move.moves.cardAreas[move.origin] = it.boundsInRoot() }
}

/**
 * The [id] is the one of the article or place. The [cardShape] is the one that the photo has on its card, null on the
 * page of the article or place. Belongs after the size of the photo and after its own clip. On the way it gets its
 * corners here, which change from the ones on the card to the [PhotoShape] of the page.
 */
@Composable
internal fun Modifier.movingPhoto(id: Any, cardShape: RoundedCornerShape?): Modifier {
    val move = LocalPhotoMove.current ?: return this
    val moves = move.moves
    val key = "${move.origin}/$id"
    if (cardShape != null) {
        SideEffect { moves.cardShapes[key] = cardShape }
    } else {
        // Not for every page, because a page stays until its animations are over.
        val openness = move.visibility.transition.animateFloat({ spring(stiffness = MOVE_STIFFNESS) }) {
            if (it == EnterExitState.Visible) 1f else 0f
        }
        DisposableEffect(moves, key, openness) {
            moves.openness[key] = openness
            onDispose { if (moves.openness[key] === openness) moves.openness.remove(key) }
        }
    }
    return with(move.transition) {
        sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = move.visibility,
            boundsTransform = { _, _ ->
                spring(stiffness = MOVE_STIFFNESS, visibilityThreshold = Rect.VisibilityThreshold)
            },
            clipInOverlayDuringTransition = remember(move, key) { ListClip(move, key) },
        ).graphicsLayer {
            clip = isTransitionActive
            shape = PhotoShape.lerp(moves.cardShapes[key] ?: PhotoShape, 1 - moves.opennessOf(key)) as Shape
        }
    }
}

/**
 * On the way the photo is outside its list, which hides the rest of it otherwise. On its own page the photo can be
 * outside the area of the list, so the limits change as well.
 *
 * Compose uses this clip one frame late. So it must not depend on the position of the photo, and the photo needs some
 * distance to the limits while it moves.
 */
private class ListClip(private val move: PhotoMove, private val key: String) : SharedTransitionScope.OverlayClip {
    private val path = Path()

    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path? {
        val moves = move.moves
        val area = moves.cardAreas[move.origin] ?: return null
        val openness = moves.opennessOf(key)
        // Close to the list, the bottom stays almost where it is, so the photo does not cover the bar there.
        val bottom = lerp(area.bottom, moves.window.bottom, openness * openness)
        path.reset()
        path.addRect(lerp(area, moves.window, minOf(openness * 2, 1f)).copy(bottom = bottom))
        return path
    }
}
