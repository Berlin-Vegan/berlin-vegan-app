package org.berlinvegan.app

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Size
import net.engawapg.lib.zoomable.ZoomState
import net.engawapg.lib.zoomable.zoomable
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.close
import org.berlinvegan.app.resources.close_photo
import org.berlinvegan.app.resources.photo_description
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** For a dialog that also covers the area behind the bars of the system. */
internal expect val FullScreenDialog: DialogProperties

/** Returns a function that shows one of the [photos] on the full screen. */
@Composable
internal fun rememberPhotoViewer(photos: List<Photo>): (Photo) -> Unit {
    var shown by rememberSaveable { mutableStateOf<Int?>(null) }
    shown?.takeIf { it in photos.indices }?.let { PhotoViewer(photos, it, onClose = { shown = null }) }
    return { shown = photos.indexOf(it) }
}

/**
 * The user can swipe to the other photos, and zoom in with two fingers or a double tap. Pulling the photo down closes
 * the viewer, as in other apps for photos.
 */
@Composable
private fun PhotoViewer(photos: List<Photo>, first: Int, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = FullScreenDialog) {
        val pager = rememberPagerState(first) { photos.size }
        // By page and not by photo, so the open photo keeps its zoom when the text of an article brings more photos.
        val zooms = remember { mutableMapOf<Int, ZoomState>() }
        fun zoomOf(page: Int) = zooms.getOrPut(page) { ZoomState() }
        val isZoomedIn by remember { derivedStateOf { zoomOf(pager.currentPage).scale != 1f } }
        LaunchedEffect(pager.settledPage) {
            zooms.toMap().forEach { (page, zoom) -> if (page != pager.settledPage) zoom.reset() }
        }
        val pull = remember { Pull() }
        Box(Modifier.fillMaxSize().drawBehind { drawRect(Color.Black, alpha = pull.visibility) }) {
            HorizontalPager(
                state = pager,
                // The same gesture moves a photo that is zoomed in.
                modifier = Modifier.fillMaxSize().pullDown(pull, enabled = !isZoomedIn, onClose),
            ) { page ->
                val description = stringResource(Res.string.photo_description, page + 1, photos.size)
                ZoomablePhoto(photos[page], description, zoomOf(page))
            }
            val fading = Modifier.graphicsLayer { alpha = pull.visibility }
            IconButton(
                onClick = onClose,
                modifier = fading.align(Alignment.TopStart).safeDrawingPadding().padding(4.dp),
                colors = IconButtonDefaults.iconButtonColors(Overlay, Color.White),
            ) {
                Icon(painterResource(Res.drawable.close), stringResource(Res.string.close_photo))
            }
            // While an article loads again it has fewer photos, and the pager notices that only after the composition.
            photos.getOrNull(pager.currentPage)?.caption?.let {
                Text(
                    text = it,
                    modifier = fading.align(Alignment.BottomCenter).fillMaxWidth().background(Overlay)
                        .safeDrawingPadding().padding(ScreenPadding),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** Keeps white text and icons readable on a bright photo. */
private val Overlay = Color.Black.copy(alpha = 0.5f)

/** How far the user has to pull the photo down before letting go, and the speed per second that is enough too. */
private val CloseDistance = 40.dp
private val CloseSpeed = 400.dp

/** How far the user has pulled the photo down. */
private class Pull {
    var distance by mutableFloatStateOf(0f)
    var height by mutableIntStateOf(1)

    /** Of everything but the photo. The page behind the viewer appears while the user pulls. */
    val visibility get() = (1 - 2 * distance / height).coerceAtLeast(0f)
}

/** The content follows the finger. When the user lets go, it leaves the screen or goes back. */
@Composable
private fun Modifier.pullDown(pull: Pull, enabled: Boolean, onClose: () -> Unit): Modifier {
    val density = LocalDensity.current
    val state = rememberDraggableState { change -> pull.distance = (pull.distance + change).coerceAtLeast(0f) }
    return onSizeChanged { pull.height = it.height }
        .draggable(
            state = state,
            orientation = Orientation.Vertical,
            enabled = enabled,
            onDragStopped = { speed ->
                val closeSpeed = with(density) { CloseSpeed.toPx() }
                val isFar = pull.distance > with(density) { CloseDistance.toPx() }
                val closes = speed > closeSpeed || (isFar && speed > -closeSpeed)
                val target = if (closes) pull.height.toFloat() else 0f
                // The next touch takes over, because it has a higher priority.
                state.drag {
                    animate(pull.distance, target, animationSpec = tween()) { value, _ ->
                        dragBy(value - pull.distance)
                    }
                }
                if (closes) onClose()
            },
        )
        .graphicsLayer {
            translationY = pull.distance
            val scale = 1 - 0.3f * pull.distance / size.height
            scaleX = scale
            scaleY = scale
        }
}

@Composable
private fun ZoomablePhoto(photo: Photo, contentDescription: String, zoom: ZoomState) {
    AsyncImage(
        // The small photo from the page is there until the large one is loaded in full size. Large ones do not stay in
        // memory, because a few of them would push out all photos of the other pages.
        model = ImageRequest.Builder(LocalPlatformContext.current)
            .data(photo.largeUrl)
            .placeholderMemoryCacheKey(photo.url)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .size(Size.ORIGINAL)
            .build(),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        onSuccess = { zoom.setContentSize(it.painter.intrinsicSize) },
        modifier = Modifier.fillMaxSize().zoomable(zoom),
    )
}
