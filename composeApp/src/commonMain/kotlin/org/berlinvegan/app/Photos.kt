package org.berlinvegan.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.photo_description
import org.jetbrains.compose.resources.stringResource

private val PhotoRowHeight = 220.dp
internal val PhotoCorner = 12.dp
internal val PhotoShape = RoundedCornerShape(PhotoCorner)

/** For a photo at the top of a [RaisedCard], which has the same corners and also clips the photo. */
internal val CardPhotoShape = RoundedCornerShape(topStart = PhotoCorner, topEnd = PhotoCorner)

/** For a photo next to the text. */
internal val SmallImageSize = 80.dp
internal val SmallImageShape = RoundedCornerShape(8.dp)

/**
 * The photo at the top of a page, the first of [count]. It is as wide as on the card in the list, so it
 * does not get smaller on the way here. The [id] belongs to the [movingPhoto].
 */
@Composable
internal fun MainPhoto(photo: Photo, id: Any, count: Int, onClick: (Photo, Rect) -> Unit, modifier: Modifier) {
    Column(modifier) {
        PhotoImage(
            photo = photo,
            contentDescription = stringResource(Res.string.photo_description, 1, count),
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9).movingPhoto(id, cardShape = null),
            onClick = { area -> onClick(photo, area) },
        )
        PhotoCaption(photo)
    }
}

/** Photos of the same height that the user can swipe to the side. Leaves out the first [skipped] ones. */
@Composable
internal fun PhotoRow(
    photos: List<Photo>,
    contentPadding: PaddingValues,
    onClick: (Photo, Rect) -> Unit,
    skipped: Int = 0,
) {
    LazyRow(contentPadding = contentPadding, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(photos.drop(skipped)) { index, photo ->
            Column {
                val width = PhotoRowHeight * photo.aspectRatio
                PhotoImage(
                    photo = photo,
                    contentDescription = stringResource(Res.string.photo_description, skipped + index + 1, photos.size),
                    modifier = Modifier.size(width, PhotoRowHeight),
                    onClick = { area -> onClick(photo, area) },
                )
                PhotoCaption(photo, Modifier.width(width))
            }
        }
    }
}

/** [onClick] gets the area of the photo on the screen. */
@Composable
internal fun PhotoImage(photo: Photo, contentDescription: String?, modifier: Modifier, onClick: (Rect) -> Unit) {
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    WebImage(
        url = photo.url,
        contentDescription = contentDescription,
        modifier = Modifier
            .clip(PhotoShape)
            .then(modifier)
            .onPlaced { coordinates = it }
            .clickable(role = Role.Button) {
                coordinates?.let { onClick(Rect(it.positionOnScreen(), it.size.toSize())) }
            },
        previewUrl = photo.previewUrl,
    )
}

/**
 * Fills its area, which is gray until the image is loaded. If another page has shown the image in a smaller size, or the
 * one of [previewUrl], that one is there first.
 */
@Composable
internal fun WebImage(url: String, contentDescription: String?, modifier: Modifier, previewUrl: String = url) {
    val context = LocalPlatformContext.current
    val request = remember(context, url, previewUrl) {
        val isKnown = SingletonImageLoader.get(context).memoryCache?.get(MemoryCache.Key(url)) != null
        ImageRequest.Builder(context).data(url).placeholderMemoryCacheKey(if (isKnown) url else previewUrl).build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

@Composable
internal fun PhotoCaption(photo: Photo, modifier: Modifier = Modifier) {
    photo.caption?.let {
        Text(
            text = it,
            modifier = modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
