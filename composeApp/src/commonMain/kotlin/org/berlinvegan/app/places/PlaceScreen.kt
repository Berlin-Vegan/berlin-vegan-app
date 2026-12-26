package org.berlinvegan.app.places

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.LoadFailedCard
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.action_call
import org.berlinvegan.app.resources.action_email
import org.berlinvegan.app.resources.action_review
import org.berlinvegan.app.resources.action_route
import org.berlinvegan.app.resources.action_website
import org.berlinvegan.app.resources.address
import org.berlinvegan.app.resources.arrow_back
import org.berlinvegan.app.resources.back
import org.berlinvegan.app.resources.closed
import org.berlinvegan.app.resources.features
import org.berlinvegan.app.resources.no_app_found
import org.berlinvegan.app.resources.open_all_day
import org.berlinvegan.app.resources.open_time
import org.berlinvegan.app.resources.opening_hours
import org.berlinvegan.app.resources.opening_hours_unknown
import org.berlinvegan.app.resources.photo_description
import org.berlinvegan.app.resources.public_transport
import org.berlinvegan.app.resources.weekdays
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

private val ScreenPadding = 16.dp

/** Shows everything the source knows about one [place], or a loading state while it is null. */
@OptIn(ExperimentalMaterial3Api::class)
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
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val noAppFound = stringResource(Res.string.no_app_found)
    val openUri: (String) -> Unit = { uri ->
        try {
            uriHandler.openUri(uri)
        } catch (e: IllegalArgumentException) {
            println("No app for ${uri.substringBefore(':')} links: $e")
            scope.launch { snackbar.showSnackbar(noAppFound) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(place?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(Res.drawable.arrow_back), stringResource(Res.string.back))
                    }
                },
                actions = { if (place != null) FavoriteButton(isFavorite, onToggleFavorite) },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        when {
            place != null -> PlaceDetails(place, now, openUri, padding)
            loadFailed -> LoadFailedCard(onRetry, Modifier.padding(padding).padding(ScreenPadding))
            else -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator() }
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

@Composable
private fun Actions(place: Place, openUri: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { openUri(place.mapsUri) }) { Text(stringResource(Res.string.action_route)) }
        listOfNotNull(
            place.phone?.let { Res.string.action_call to phoneUri(it) },
            place.website?.let { Res.string.action_website to it },
            place.email?.let { Res.string.action_email to "mailto:$it" },
            place.reviewUrl?.let { Res.string.action_review to it },
        ).forEach { (label, uri) ->
            OutlinedButton(onClick = { openUri(uri) }) { Text(stringResource(label)) }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        content()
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
