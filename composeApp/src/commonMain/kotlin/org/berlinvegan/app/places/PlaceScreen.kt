package org.berlinvegan.app.places

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.DetailScaffold
import org.berlinvegan.app.LoadFailedCard
import org.berlinvegan.app.LoadingCircle
import org.berlinvegan.app.ScreenPadding
import org.berlinvegan.app.Section
import org.berlinvegan.app.rememberUriOpener
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.action_call
import org.berlinvegan.app.resources.action_email
import org.berlinvegan.app.resources.action_review
import org.berlinvegan.app.resources.action_route
import org.berlinvegan.app.resources.action_website
import org.berlinvegan.app.resources.address
import org.berlinvegan.app.resources.call
import org.berlinvegan.app.resources.closed
import org.berlinvegan.app.resources.directions
import org.berlinvegan.app.resources.features
import org.berlinvegan.app.resources.language
import org.berlinvegan.app.resources.mail
import org.berlinvegan.app.resources.open_all_day
import org.berlinvegan.app.resources.open_time
import org.berlinvegan.app.resources.opening_hours
import org.berlinvegan.app.resources.opening_hours_unknown
import org.berlinvegan.app.resources.photo_description
import org.berlinvegan.app.resources.public_transport
import org.berlinvegan.app.resources.rate_review
import org.berlinvegan.app.resources.weekdays
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** Shows everything the source knows about one [place], or a loading state while it is null. */
@Composable
fun PlaceScreen(
    place: Place?,
    now: LocalDateTime,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    loadFailed: Boolean,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    DetailScaffold(
        title = place?.name.orEmpty(),
        onBack = onBack,
        actions = { if (place != null) FavoriteButton(isFavorite, onToggleFavorite) },
    ) { padding, showNoAppFound ->
        when {
            place != null -> PlaceDetails(place, now, rememberUriOpener(showNoAppFound), padding)
            loadFailed -> LoadFailedCard(onRetry, Modifier.padding(padding).padding(ScreenPadding))
            else -> LoadingCircle(Modifier.padding(padding))
        }
    }
}

@Composable
private fun PlaceDetails(
    place: Place,
    now: LocalDateTime,
    openUri: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (place.photos.isNotEmpty()) Photos(place.photos)
        Column(
            Modifier.padding(horizontal = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = place.summary(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            place.description()?.let { SelectionContainer { Text(it, style = MaterialTheme.typography.bodyLarge) } }
            Actions(place, openUri)
            Section(stringResource(Res.string.address)) {
                SelectionContainer { Text(place.address) }
            }
            place.publicTransport?.let { Section(stringResource(Res.string.public_transport)) { Text(it) } }
            Section(stringResource(Res.string.opening_hours)) {
                place.openingHours.statusAt(now)?.let { OpeningStatusText(it) }
                if (now.date.isPublicHolidayInBerlin()) HolidayHint()
                OpeningTimes(place.openingHours)
            }
            if (place.features.isNotEmpty()) {
                Section(stringResource(Res.string.features)) { Features(place.features) }
            }
        }
    }
}

@Composable
private fun Photos(photos: List<Photo>) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(photos) { index, photo ->
            AsyncImage(
                model = photo.url,
                contentDescription = stringResource(Res.string.photo_description, index + 1, photos.size),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .height(220.dp)
                    .aspectRatio(photo.width.toFloat() / photo.height, matchHeightConstraintsFirst = true)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
        }
    }
}

/** One row with a round button for everything the [place] has. The most important one stands out. */
@Composable
private fun Actions(place: Place, openUri: (String) -> Unit) {
    Row {
        val modifier = Modifier.weight(1f, fill = false).width(80.dp)
        ActionButton(Res.drawable.directions, Res.string.action_route, modifier, isMain = true) {
            openUri(place.mapsUri)
        }
        place.phone?.let {
            ActionButton(Res.drawable.call, Res.string.action_call, modifier) { openUri(phoneUri(it)) }
        }
        place.website?.let {
            ActionButton(Res.drawable.language, Res.string.action_website, modifier) { openUri(it) }
        }
        place.email?.let {
            ActionButton(Res.drawable.mail, Res.string.action_email, modifier) { openUri("mailto:$it") }
        }
        place.reviewUrl?.let {
            ActionButton(Res.drawable.rate_review, Res.string.action_review, modifier) { openUri(it) }
        }
    }
}

@Composable
private fun ActionButton(
    icon: DrawableResource,
    label: StringResource,
    modifier: Modifier,
    isMain: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = if (isMain) colors.primary else colors.secondaryContainer,
            contentColor = if (isMain) colors.onPrimary else colors.onSecondaryContainer,
        ) {
            Icon(painterResource(icon), contentDescription = null, Modifier.padding(14.dp))
        }
        // Five buttons next to each other leave little room for a large font.
        Text(
            text = stringResource(label),
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 12.sp, stepSize = 0.5.sp),
            maxLines = 1,
            style = MaterialTheme.typography.labelMedium,
        )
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

/** The description in the system language, or in the other one if it is missing. */
private fun Place.description(): String? =
    if (Locale.current.language == "de") {
        descriptionGerman ?: descriptionEnglish
    } else {
        descriptionEnglish ?: descriptionGerman
    }
