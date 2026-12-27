package org.berlinvegan.app

import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.layout.times
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import net.engawapg.lib.zoomable.ZoomState
import net.engawapg.lib.zoomable.zoomable
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.close
import org.berlinvegan.app.resources.close_photo
import org.berlinvegan.app.resources.photo_description
import org.jetbrains.compose.resources.stringResource

/** For a dialog that also covers the area behind the bars of the system. */
internal expect val FullScreenDialog: DialogProperties

/** Returns a function that shows one of the [photos] on the full screen. It grows from its area on the page. */
@Composable
internal fun rememberPhotoViewer(photos: List<Photo>): (Photo, Rect) -> Unit {
    var shown by rememberSaveable { mutableStateOf<Int?>(null) }
    var origin by remember { mutableStateOf<Rect?>(null) }
    shown?.takeIf { it in photos.indices }?.let { PhotoViewer(photos, it, origin, onClose = { shown = null }) }
    return { photo, area ->
        origin = area
        shown = photos.indexOf(photo)
    }
}

/**
 * The user can swipe to the other photos, and zoom in with two fingers or a double tap. Pulling the photo down closes
 * the viewer, as in other apps for photos.
 */
@Composable
private fun PhotoViewer(photos: List<Photo>, first: Int, origin: Rect?, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(first) { photos.size }
    val growth = remember { PhotoGrowth(origin) }
    // By page and not by photo, so the open photo keeps its zoom when the text of an article brings more photos.
    val zooms = remember { mutableMapOf<Int, ZoomState>() }
    fun zoomOf(page: Int) = zooms.getOrPut(page) { ZoomState() }
    val isZoomedIn by remember { derivedStateOf { zoomOf(pager.currentPage).scale != 1f } }
    val shrink: () -> Unit = {
        scope.launch {
            growth.shrink(isOriginal = pager.currentPage == first && !isZoomedIn)
            onClose()
        }
    }
    Dialog(onDismissRequest = shrink, properties = FullScreenDialog) {
        LaunchedEffect(pager.settledPage) {
            zooms.toMap().forEach { (page, zoom) -> if (page != pager.settledPage) zoom.reset() }
        }
        val pull = remember { Pull() }
        Box(Modifier.fillMaxSize().drawBehind { drawRect(Color.Black, alpha = pull.visibility * growth.progress) }) {
            HorizontalPager(
                state = pager,
                // The same gesture moves a photo that is zoomed in.
                modifier = Modifier.fillMaxSize().growing(growth).pullDown(pull, enabled = !isZoomedIn, onClose),
            ) { page ->
                val description = stringResource(Res.string.photo_description, page + 1, photos.size)
                ZoomablePhoto(photos[page], description, zoomOf(page)) { ratio ->
                    if (page == first) growth.start(scope, ratio)
                }
            }
            val fading = Modifier.graphicsLayer { alpha = pull.visibility * growth.progress }
            TooltipIconButton(
                icon = Res.drawable.close,
                label = Res.string.close_photo,
                onClick = shrink,
                modifier = fading.align(Alignment.TopStart).safeDrawingPadding().padding(4.dp),
                colors = IconButtonDefaults.iconButtonColors(Overlay, Color.White),
            )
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

/** Lets a photo grow from the [origin], its area on the screen, to the full screen. Without one it is there at once. */
private class PhotoGrowth(private val origin: Rect?) {
    private val animation = Animatable(if (origin == null) 1f else 0f)
    private var isStarted = origin == null
    private var isOriginal by mutableStateOf(true)
    private var ratio = 1f
    var coordinates: LayoutCoordinates? = null

    /** From 0 to 1. */
    val progress get() = animation.value

    /** Of the photo itself. */
    val alpha get() = if (isOriginal && origin != null) 1f else progress

    /** Waits for the photo, because only then its [ratio] of width to height is certain. */
    fun start(scope: CoroutineScope, ratio: Float) {
        this.ratio = ratio
        if (isStarted) return
        isStarted = true
        scope.launch { animation.animateTo(1f, tween(GROWTH_MILLIS)) }
    }

    /** Back to the page. Another photo than the [isOriginal] one has no area there, so it only fades out. */
    suspend fun shrink(isOriginal: Boolean) {
        this.isOriginal = isOriginal
        animation.animateTo(0f, tween(GROWTH_MILLIS))
    }

    fun ContentDrawScope.draw() {
        val start = coordinates?.takeIf { it.isAttached }?.let { origin?.translate(-it.positionOnScreen()) }
        when {
            progress == 1f -> drawContent()
            !isStarted -> return
            !isOriginal || start == null -> drawContent()
            else -> {
                // The page shows only a part of the photo. The rest appears while it grows.
                val photo = Size(ratio, 1f)
                val fitted = photo * ContentScale.Fit.computeScaleFactor(photo, size)
                val area = lerp(start, Rect(center - fitted.center, fitted), progress)
                val scale = lerp(ContentScale.Crop.computeScaleFactor(fitted, start.size).scaleX, 1f, progress)
                val corner = CornerRadius(PhotoCorner.toPx() * (1 - progress))
                val shape = Path().apply { addRoundRect(RoundRect(area, corner)) }
                withTransform({
                    clipPath(shape)
                    translate(area.center.x - center.x, area.center.y - center.y)
                    scale(scale, scale)
                }) { this@draw.drawContent() }
            }
        }
    }
}

private const val GROWTH_MILLIS = 300

private fun Modifier.growing(growth: PhotoGrowth): Modifier =
    onPlaced { growth.coordinates = it }
        .graphicsLayer { alpha = growth.alpha }
        .drawWithContent { with(growth) { draw() } }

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
private fun ZoomablePhoto(
    photo: Photo,
    contentDescription: String,
    zoom: ZoomState,
    onRatioKnown: (Float) -> Unit,
) {
    fun ratioOf(painter: Painter?): Float {
        val size = painter?.intrinsicSize?.takeIf { it.isSpecified && !it.isEmpty() }
        return if (size == null) photo.aspectRatio else size.width / size.height
    }
    AsyncImage(
        // The small photo from the page is there until the large one is loaded in full size. Large ones do not stay in
        // memory, because a few of them would push out all photos of the other pages.
        model = ImageRequest.Builder(LocalPlatformContext.current)
            .data(photo.largeUrl)
            .placeholderMemoryCacheKey(photo.url)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .size(coil3.size.Size.ORIGINAL)
            .build(),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        onState = { state ->
            if (state is AsyncImagePainter.State.Success) zoom.setContentSize(state.painter.intrinsicSize)
            if (state !is AsyncImagePainter.State.Empty) onRatioKnown(ratioOf(state.painter))
        },
        modifier = Modifier.fillMaxSize().zoomable(zoom),
    )
}
