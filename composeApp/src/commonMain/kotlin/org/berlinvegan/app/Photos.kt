package org.berlinvegan.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.photo_description
import org.jetbrains.compose.resources.stringResource

/** The [largeUrl] is for the full screen, where the user can zoom in. */
data class Photo(
    val url: String,
    val width: Int,
    val height: Int,
    val caption: String? = null,
    val largeUrl: String = url,
) {
    val aspectRatio: Float get() = width.toFloat() / height
}

private val PhotoRowHeight = 220.dp
internal val PhotoCorner = 12.dp
private val PhotoShape = RoundedCornerShape(PhotoCorner)

/** Photos of the same height that the user can swipe to the side. The [firstModifier] is only for the first one. */
@Composable
internal fun PhotoRow(
    photos: List<Photo>,
    contentPadding: PaddingValues,
    onClick: (Photo, Rect) -> Unit,
    firstModifier: Modifier = Modifier,
) {
    LazyRow(contentPadding = contentPadding, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(photos) { index, photo ->
            Column {
                val width = PhotoRowHeight * photo.aspectRatio
                PhotoImage(
                    photo = photo,
                    contentDescription = stringResource(Res.string.photo_description, index + 1, photos.size),
                    modifier = Modifier.size(width, PhotoRowHeight).then(if (index == 0) firstModifier else Modifier),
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
        modifier = modifier
            .onPlaced { coordinates = it }
            .clip(PhotoShape)
            .clickable(role = Role.Button) {
                coordinates?.let { onClick(Rect(it.positionOnScreen(), it.size.toSize())) }
            },
    )
}

/** Fills its area, which is gray until the image is loaded. If a smaller one was on another page, it is there first. */
@Composable
internal fun WebImage(url: String, contentDescription: String?, modifier: Modifier) {
    AsyncImage(
        model = ImageRequest.Builder(LocalPlatformContext.current).data(url).placeholderMemoryCacheKey(url).build(),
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
