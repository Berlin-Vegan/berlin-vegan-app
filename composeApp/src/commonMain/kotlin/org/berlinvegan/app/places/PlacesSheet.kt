package org.berlinvegan.app.places

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.CardPhotoShape
import org.berlinvegan.app.Hint
import org.berlinvegan.app.LoadState
import org.berlinvegan.app.PlaceholderCard
import org.berlinvegan.app.PlaceholderLine
import org.berlinvegan.app.RaisedCard
import org.berlinvegan.app.SmallImageShape
import org.berlinvegan.app.SmallImageSize
import org.berlinvegan.app.WebImage
import org.berlinvegan.app.cardArea
import org.berlinvegan.app.movingPhoto
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.all_places
import org.berlinvegan.app.resources.holiday_hint
import org.berlinvegan.app.resources.nearby
import org.berlinvegan.app.resources.place_count
import org.berlinvegan.app.resources.place_new
import org.berlinvegan.app.resources.show_details
import org.berlinvegan.app.resources.sort_by_distance
import org.berlinvegan.app.resources.sorted_by_distance
import org.berlinvegan.app.resources.sorted_by_name
import org.berlinvegan.app.resources.stored_data
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Shorter drags in the panel count as an accident. */
private val MinSwipe = 40.dp

/** The same places as on the map, the nearest first if the [position] of the user is known. */
@Composable
internal fun PlacesList(
    viewModel: PlacesViewModel,
    state: PlacesUiState,
    visiblePlaces: List<Place>,
    position: Coordinates?,
    now: LocalDateTime,
    contentPadding: PaddingValues,
    onOpenPlace: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val places = remember(visiblePlaces, position) { visiblePlaces.sortedFor(position) }
    // Starts at the top after a new search. Coming back from a place keeps the scroll position.
    val listState = rememberSaveable(
        viewModel.query, state.kind, state.filter, position != null,
        saver = LazyListState.Saver,
    ) { LazyListState() }

    LazyColumn(
        modifier = modifier.fillMaxSize().cardArea(),
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (now.date.isPublicHolidayInBerlin()) item(key = "holiday") { HolidayHint() }
        if (state.loadState == LoadState.Failed && state.places.isNotEmpty()) {
            item(key = "stored-data") { Hint(stringResource(Res.string.stored_data)) }
        }
        items(places, key = { it.id }) { place ->
            PlaceListItem(
                place = place,
                distance = position?.distanceTo(place.coordinates),
                now = now,
                isFavorite = place.id in state.favorites,
                onToggleFavorite = { viewModel.onFavoriteToggled(place.id) },
                onClick = { onOpenPlace(place.id) },
            )
        }
    }
}

/** Lower than the handle from Material, which takes 48 dp away from the map. */
@Composable
internal fun SheetHandle(modifier: Modifier = Modifier) {
    Box(
        modifier
            .padding(top = 12.dp, bottom = 8.dp)
            .size(width = 32.dp, height = 4.dp)
            .background(MaterialTheme.colorScheme.outline, CircleShape),
    )
}

/** Always visible, also while the list is closed. */
@Composable
internal fun PlacesListHeading(
    count: Int,
    isSortedByDistance: Boolean,
    onSortByDistance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(if (isSortedByDistance) Res.string.nearby else Res.string.all_places),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            val order = stringResource(
                if (isSortedByDistance) Res.string.sorted_by_distance else Res.string.sorted_by_name,
            )
            RollingCount(
                text = "${pluralStringResource(Res.plurals.place_count, count, count)}, $order",
                count = count,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!isSortedByDistance) {
            TextButton(onClick = onSortByDistance) { Text(stringResource(Res.string.sort_by_distance)) }
        }
    }
}

/**
 * The place that is selected on the map. A swipe up opens its page, a swipe down closes the panel. It has
 * no handle, because it does not follow the finger like the list.
 */
@Composable
internal fun SelectedPlacePanel(
    place: Place,
    distance: Double?,
    now: LocalDateTime,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnOpen by rememberUpdatedState(onOpen)
    val currentOnClose by rememberUpdatedState(onClose)
    Column(
        Modifier
            .pointerInput(place.id) {
                var dragged = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = {
                        when {
                            dragged <= -MinSwipe.toPx() -> currentOnOpen()
                            dragged >= MinSwipe.toPx() -> currentOnClose()
                        }
                    },
                ) { _, amount -> dragged += amount }
            }
            .clickable(onClickLabel = stringResource(Res.string.show_details), onClick = onOpen)
            .then(modifier)
            .cardArea()
            .padding(vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            place.photos.firstOrNull()?.let {
                WebImage(
                    url = it.url,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = 16.dp, top = 12.dp, bottom = 12.dp)
                        .size(SmallImageSize)
                        .clip(SmallImageShape)
                        .movingPhoto(place.id, SmallImageShape),
                )
            }
            PlaceSummary(place, distance, now, isFavorite, onToggleFavorite)
        }
    }
}

@Composable
internal fun PlaceListItem(
    place: Place,
    distance: Double?,
    now: LocalDateTime,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    showsPhoto: Boolean = true,
) {
    RaisedCard(onClick = onClick) {
        place.photos.firstOrNull()?.takeIf { showsPhoto }?.let { photo ->
            val modifier = Modifier.fillMaxWidth().height(160.dp).movingPhoto(place.id, CardPhotoShape)
            WebImage(photo.url, contentDescription = null, modifier)
        }
        PlaceSummary(place, distance, now, isFavorite, onToggleFavorite)
    }
}

/** An entry without a photo. */
@Composable
internal fun PlacePlaceholder() = PlaceholderCard {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        PlaceholderLine(MaterialTheme.typography.titleMedium, width = 0.5f)
        PlaceholderLine(MaterialTheme.typography.bodyMedium, width = 0.6f)
        PlaceholderLine(MaterialTheme.typography.bodyMedium, width = 0.7f)
        PlaceholderLine(MaterialTheme.typography.bodyMedium, width = 0.4f)
    }
}

@Composable
private fun PlaceSummary(
    place: Place,
    distance: Double?,
    now: LocalDateTime,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
) {
    Row(Modifier.padding(start = 16.dp, top = 8.dp, end = 4.dp, bottom = 12.dp)) {
        Column(Modifier.weight(1f).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(place.name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium)
                if (place.isNew(now.date)) {
                    Badge(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Text(stringResource(Res.string.place_new), Modifier.padding(horizontal = 4.dp))
                    }
                }
            }
            Text(
                text = place.summary(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = listOfNotNull(distance?.let { distanceText(it) }, place.street).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            place.openingHours.statusAt(now)?.let { OpeningStatusText(it) }
        }
        FavoriteButton(isFavorite, onToggleFavorite)
    }
}

@Composable
internal fun HolidayHint() = Hint(stringResource(Res.string.holiday_hint))

@Composable
internal fun OpeningStatusText(status: OpeningStatus) {
    Text(
        text = status.text(),
        style = MaterialTheme.typography.labelLarge,
        color = when (status) {
            is OpeningStatus.Open -> MaterialTheme.colorScheme.secondary
            is OpeningStatus.Closed -> MaterialTheme.colorScheme.tertiary
        },
    )
}
