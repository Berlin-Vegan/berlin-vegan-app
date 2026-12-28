package org.berlinvegan.app.places

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.ActionButton
import org.berlinvegan.app.DetailScaffold
import org.berlinvegan.app.MainPhoto
import org.berlinvegan.app.MissingContent
import org.berlinvegan.app.PhotoRow
import org.berlinvegan.app.Section
import org.berlinvegan.app.SidePadding
import org.berlinvegan.app.mapsUri
import org.berlinvegan.app.rememberPhotoViewer
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.accessibility
import org.berlinvegan.app.resources.accessible
import org.berlinvegan.app.resources.action_call
import org.berlinvegan.app.resources.action_email
import org.berlinvegan.app.resources.action_review
import org.berlinvegan.app.resources.action_route
import org.berlinvegan.app.resources.action_website
import org.berlinvegan.app.resources.address
import org.berlinvegan.app.resources.call
import org.berlinvegan.app.resources.closed
import org.berlinvegan.app.resources.deck
import org.berlinvegan.app.resources.directions
import org.berlinvegan.app.resources.features
import org.berlinvegan.app.resources.language
import org.berlinvegan.app.resources.mail
import org.berlinvegan.app.resources.no_accessible_toilet
import org.berlinvegan.app.resources.no_wheelchair
import org.berlinvegan.app.resources.not_accessible
import org.berlinvegan.app.resources.open_all_day
import org.berlinvegan.app.resources.open_time
import org.berlinvegan.app.resources.opening_hours
import org.berlinvegan.app.resources.opening_hours_unknown
import org.berlinvegan.app.resources.places_load_failed
import org.berlinvegan.app.resources.public_transport
import org.berlinvegan.app.resources.rate_review
import org.berlinvegan.app.resources.seats
import org.berlinvegan.app.resources.seats_indoor
import org.berlinvegan.app.resources.seats_outdoor
import org.berlinvegan.app.resources.table_restaurant
import org.berlinvegan.app.resources.wc
import org.berlinvegan.app.resources.weekdays
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** Shows everything the source knows about one place. */
@Composable
fun PlaceScreen(viewModel: PlacesViewModel, placeId: String, now: LocalDateTime, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val place = state.places.find { it.id == placeId }
    val scrollState = rememberScrollState()
    DetailScaffold(
        title = place?.name.orEmpty(),
        onBack = onBack,
        scrollState = scrollState,
        actions = {
            if (place != null) FavoriteButton(placeId in state.favorites) { viewModel.onFavoriteToggled(placeId) }
        },
    ) { padding, _ ->
        if (place != null) {
            PlaceDetails(place, now, scrollState, padding)
        } else {
            MissingContent(
                loadState = state.loadState,
                message = Res.string.places_load_failed,
                onRetry = viewModel::load,
                onBack = onBack,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

/** The page shows these in a section of their own and not as labels. */
private val featuresWithSection =
    setOf(PlaceFeature.WheelchairAccessible, PlaceFeature.AccessibleToilet, PlaceFeature.OutdoorSeats)

@Composable
private fun PlaceDetails(
    place: Place,
    now: LocalDateTime,
    scrollState: ScrollState,
    contentPadding: PaddingValues,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(scrollState).padding(contentPadding).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        val showPhoto = rememberPhotoViewer(place.photos)
        place.photos.firstOrNull()?.let {
            MainPhoto(it, place.id, place.photos.size, showPhoto, Modifier.padding(horizontal = SidePadding))
        }
        Column(
            Modifier.padding(horizontal = SidePadding),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = place.summary(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            place.description()?.let { SelectionContainer { Text(it, style = MaterialTheme.typography.bodyLarge) } }
            Actions(place)
            Section(stringResource(Res.string.address)) {
                SelectionContainer { Text(place.address) }
            }
            place.publicTransport?.let { Section(stringResource(Res.string.public_transport)) { Text(it) } }
            Section(stringResource(Res.string.opening_hours)) {
                place.openingHours.statusAt(now)?.let { OpeningStatusText(it) }
                if (now.date.isPublicHolidayInBerlin()) HolidayHint()
                OpeningTimes(place.openingHours)
            }
            if (place.seatsIndoor != null || place.seatsOutdoor != null) {
                Section(stringResource(Res.string.seats)) { Seats(place.seatsIndoor, place.seatsOutdoor) }
            }
            Accessibility(place)
            val otherFeatures = place.features - featuresWithSection
            if (otherFeatures.isNotEmpty()) {
                Section(stringResource(Res.string.features)) { Features(otherFeatures) }
            }
        }
        if (place.photos.size > 1) {
            PhotoRow(place.photos, PaddingValues(horizontal = SidePadding), showPhoto, skipped = 1)
        }
    }
}

/** One row with a round button for everything the [place] has. */
@Composable
private fun Actions(place: Place) {
    val links = LocalUriHandler.current
    Row {
        ActionButton(Res.drawable.directions, Res.string.action_route, isMain = true) {
            links.openUri(mapsUri(place.coordinates, place.name))
        }
        place.phone?.let {
            ActionButton(Res.drawable.call, Res.string.action_call) { links.openUri(phoneUri(it)) }
        }
        place.website?.let {
            ActionButton(Res.drawable.language, Res.string.action_website) { links.openUri(it) }
        }
        place.email?.let {
            ActionButton(Res.drawable.mail, Res.string.action_email) { links.openUri("mailto:$it") }
        }
        place.reviewUrl?.let {
            ActionButton(Res.drawable.rate_review, Res.string.action_review) { links.openUri(it) }
        }
    }
}

@Composable
private fun OpeningTimes(hours: OpeningHours) {
    val weekdays = stringArrayResource(Res.array.weekdays)
    if (hours.hasTimes && weekdays.size == OpeningHours.DAYS_PER_WEEK) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            hours.grouped().forEach { (firstDay, lastDay, time) ->
                Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
                    val first = weekdays[firstDay]
                    val days = if (firstDay == lastDay) first else "$first–${weekdays[lastDay]}"
                    Text(days, Modifier.widthIn(min = 96.dp))
                    Text(openingTime(time))
                }
            }
        }
    } else if (!hours.hasTimes && hours.note == null) {
        Text(stringResource(Res.string.opening_hours_unknown))
    }
    hours.note?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

@Composable
private fun openingTime(time: OpeningTime?): String = when {
    time == null -> stringResource(Res.string.closed)
    time.isAllDay -> stringResource(Res.string.open_all_day)
    else -> stringResource(Res.string.open_time, time.start.toString(), time.end.toString())
}

@Composable
private fun Features(features: Set<PlaceFeature>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        features.forEach { feature ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Text(
                    text = stringResource(feature.label),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun Seats(indoor: Int?, outdoor: Int?) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        indoor?.let { IconText(Res.drawable.table_restaurant, stringResource(Res.string.seats_indoor, it)) }
        outdoor?.let { IconText(Res.drawable.deck, stringResource(Res.string.seats_outdoor, it)) }
    }
}

/** What the source says about wheelchairs, or nothing if it is unknown. */
@Composable
private fun Accessibility(place: Place) {
    val lines = buildList {
        if (PlaceFeature.WheelchairAccessible in place.features) {
            add(Res.drawable.accessible to PlaceFeature.WheelchairAccessible.label)
        }
        if (PlaceFeature.WheelchairAccessible in place.missingFeatures) {
            add(Res.drawable.not_accessible to Res.string.no_wheelchair)
        }
        if (PlaceFeature.AccessibleToilet in place.features) {
            add(Res.drawable.wc to PlaceFeature.AccessibleToilet.label)
        }
        // Nobody needs to know this about a place without a way in.
        if (PlaceFeature.AccessibleToilet in place.missingFeatures &&
            PlaceFeature.WheelchairAccessible !in place.missingFeatures
        ) {
            add(Res.drawable.wc to Res.string.no_accessible_toilet)
        }
    }
    if (lines.isEmpty()) return
    Section(stringResource(Res.string.accessibility)) {
        lines.forEach { (icon, text) -> IconText(icon, stringResource(text)) }
    }
}

@Composable
private fun IconText(icon: DrawableResource, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text)
    }
}

/** The description in the system language, or in the other one if it is missing. */
@Composable
private fun Place.description(): String? =
    if (LocalLocale.current.language == "de") {
        descriptionGerman ?: descriptionEnglish
    } else {
        descriptionEnglish ?: descriptionGerman
    }
