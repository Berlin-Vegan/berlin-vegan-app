package org.berlinvegan.app.places

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.CardPhotoShape
import org.berlinvegan.app.Hint
import org.berlinvegan.app.LoadState
import org.berlinvegan.app.PlaceholderBox
import org.berlinvegan.app.PlaceholderCard
import org.berlinvegan.app.PlaceholderLine
import org.berlinvegan.app.RaisedCard
import org.berlinvegan.app.SmallImageShape
import org.berlinvegan.app.SmallImageSize
import org.berlinvegan.app.SmallLabel
import org.berlinvegan.app.WebImage
import org.berlinvegan.app.cardArea
import org.berlinvegan.app.movingPhoto
import org.berlinvegan.app.raised
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.add_location_alt
import org.berlinvegan.app.resources.all_places
import org.berlinvegan.app.resources.holiday_hint
import org.berlinvegan.app.resources.location_on
import org.berlinvegan.app.resources.nearby
import org.berlinvegan.app.resources.place_count
import org.berlinvegan.app.resources.place_new
import org.berlinvegan.app.resources.show_details
import org.berlinvegan.app.resources.sort_by_distance
import org.berlinvegan.app.resources.sorted_by_distance
import org.berlinvegan.app.resources.sorted_by_name
import org.berlinvegan.app.resources.stored_data
import org.berlinvegan.app.resources.suggest_place_action
import org.berlinvegan.app.resources.suggest_place_text
import org.berlinvegan.app.resources.suggest_place_title
import org.jetbrains.compose.resources.painterResource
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
    onSuggestPlace: () -> Unit,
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
        // The form of the website does not take shops.
        if (state.kind == PlaceKind.Restaurant && state.places.isNotEmpty()) {
            item(key = "suggest-place") { SuggestPlaceCard(onSuggestPlace) }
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
            SmallPhoto(place, Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp))
            PlaceSummary(place, distance, now, isFavorite, onToggleFavorite)
        }
    }
}

@Composable
private fun SmallPhoto(place: Place, modifier: Modifier) {
    place.photos.firstOrNull()?.let {
        WebImage(
            url = it.url,
            contentDescription = null,
            modifier = modifier
                .size(SmallImageSize)
                .clip(SmallImageShape)
                .movingPhoto(place.id, SmallImageShape),
        )
    }
}

/** The photo is above the text, or small and next to it if the card [isCompact], as for articles. */
@Composable
internal fun PlaceListItem(
    place: Place,
    distance: Double?,
    now: LocalDateTime,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    isCompact: Boolean = false,
) {
    RaisedCard(onClick = onClick) {
        if (isCompact) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SmallPhoto(place, Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp))
                PlaceSummary(
                    place, distance, now, isFavorite, onToggleFavorite,
                    startPadding = if (place.photos.isEmpty()) 16.dp else 12.dp,
                    nameStyle = MaterialTheme.typography.titleMedium,
                )
            }
        } else {
            place.photos.firstOrNull()?.let { photo ->
                val modifier = Modifier.fillMaxWidth().height(160.dp).movingPhoto(place.id, CardPhotoShape)
                WebImage(photo.url, contentDescription = null, modifier)
            }
            PlaceSummary(place, distance, now, isFavorite, onToggleFavorite)
        }
    }
}

/** A compact entry with a photo. */
@Composable
internal fun PlacePlaceholder() = PlaceholderCard {
    Row(
        Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaceholderBox(Modifier.size(SmallImageSize).clip(SmallImageShape))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PlaceholderLine(MaterialTheme.typography.titleMedium, width = 0.7f)
            PlaceholderLine(MaterialTheme.typography.bodyMedium, width = 0.7f)
            PlaceholderLine(MaterialTheme.typography.labelLarge, width = 0.5f)
        }
    }
}

@Composable
private fun PlaceSummary(
    place: Place,
    distance: Double?,
    now: LocalDateTime,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    startPadding: Dp = 16.dp,
    nameStyle: TextStyle = placeNameStyle,
) {
    val isShop = place.kind == PlaceKind.Shop
    val isFullyVegan = place.veganStatus == VeganStatus.FullyVegan
    Column(Modifier.padding(start = startPadding, top = 4.dp, bottom = 16.dp)) {
        Row(Modifier.padding(end = 4.dp)) {
            // The space on top puts the name at the height of the heart.
            Row(
                Modifier.weight(1f).padding(top = 12.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NameAndCategory(
                    name = place.name,
                    nameStyle = nameStyle,
                    category = if (isFullyVegan) place.categoryText() else place.summary(),
                    // Most shops also have a vegan status here, which is too long for one line.
                    inOneLine = !isShop,
                    modifier = Modifier.weight(1f, fill = false).alignByBaseline(),
                )
                val labelModifier = Modifier.alignByBaseline()
                if (place.isNew(now.date)) SmallLabel(stringResource(Res.string.place_new), labelModifier)
                // All restaurants are fully vegan, so it only says something about a shop.
                if (isFullyVegan && isShop) SmallLabel(stringResource(place.veganStatus.label), labelModifier)
            }
            FavoriteButton(isFavorite, onToggleFavorite)
        }
        Column(Modifier.padding(end = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StreetAndDistance(place.street, distance)
            place.openingHours.statusAt(now)?.let { OpeningStatusText(it) }
        }
    }
}

/** The category is behind the name if [inOneLine] is true and both fit into one line, otherwise it is below. */
@Composable
private fun NameAndCategory(
    name: String,
    nameStyle: TextStyle,
    category: String,
    inOneLine: Boolean,
    modifier: Modifier,
) {
    val categoryStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val twoLines = @Composable { linesModifier: Modifier ->
        Column(linesModifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, style = nameStyle)
            Text(category, style = categoryStyle)
        }
    }
    if (!inOneLine) return twoLines(modifier)

    val line = buildAnnotatedString {
        append(name)
        withStyle(categoryStyle.toSpanStyle()) { append(" · $category") }
    }
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val width = measurer.measure(line, nameStyle, softWrap = false).size.width
        if (width <= constraints.maxWidth) Text(line, style = nameStyle, maxLines = 1) else twoLines(Modifier)
    }
}

private val placeNameStyle: TextStyle
    @Composable get() = MaterialTheme.typography.titleMedium.copy(
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
    )

/** A long street gets shorter, so the distance is always visible. */
@Composable
private fun StreetAndDistance(street: String, distance: Double?) {
    val style = MaterialTheme.typography.bodyMedium
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(Res.drawable.location_on),
            contentDescription = null,
            modifier = Modifier.padding(end = 4.dp).size(18.dp),
            tint = color,
        )
        Text(
            text = street,
            modifier = Modifier.weight(1f, fill = false),
            color = color,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (distance != null) Text(" · ${distanceText(distance)}", color = color, style = style, maxLines = 1)
    }
}

/** The end of the list, also if a search or a filter finds nothing. */
@Composable
private fun SuggestPlaceCard(onSuggest: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(
                    painter = painterResource(Res.drawable.add_location_alt),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(Res.string.suggest_place_title),
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(stringResource(Res.string.suggest_place_text), style = MaterialTheme.typography.bodyMedium)
                }
            }
            Button(
                onClick = onSuggest,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.raised,
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Text(stringResource(Res.string.suggest_place_action))
            }
        }
    }
}

@Composable
internal fun HolidayHint() = Hint(stringResource(Res.string.holiday_hint))

/** With a dot in front if the place is open. */
@Composable
internal fun OpeningStatusText(status: OpeningStatus) {
    val color = when (status) {
        is OpeningStatus.Open -> MaterialTheme.colorScheme.secondary
        is OpeningStatus.Closed -> MaterialTheme.colorScheme.tertiary
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (status is OpeningStatus.Open) Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(status.text(), color = color, style = MaterialTheme.typography.labelLarge)
    }
}
