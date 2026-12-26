package org.berlinvegan.app.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.BottomBar
import org.berlinvegan.app.LoadFailedCard
import org.berlinvegan.app.LoadState
import org.berlinvegan.app.LoadingCircle
import org.berlinvegan.app.RaisedCard
import org.berlinvegan.app.ScreenPadding
import org.berlinvegan.app.Section
import org.berlinvegan.app.articles.ArticleCard
import org.berlinvegan.app.articles.ArticlesViewModel
import org.berlinvegan.app.events.EventCard
import org.berlinvegan.app.events.EventsViewModel
import org.berlinvegan.app.events.upcomingByDay
import org.berlinvegan.app.map.rememberUserPosition
import org.berlinvegan.app.places.HolidayHint
import org.berlinvegan.app.places.PlaceListItem
import org.berlinvegan.app.places.PlacesViewModel
import org.berlinvegan.app.places.isPublicHolidayInBerlin
import org.berlinvegan.app.places.openNearby
import org.berlinvegan.app.raised
import org.berlinvegan.app.rememberNoAppMessage
import org.berlinvegan.app.rememberUriHandler
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.add_location_alt
import org.berlinvegan.app.resources.all_articles
import org.berlinvegan.app.resources.all_events
import org.berlinvegan.app.resources.app_title
import org.berlinvegan.app.resources.chevron_right
import org.berlinvegan.app.resources.donate
import org.berlinvegan.app.resources.donation_text
import org.berlinvegan.app.resources.donation_title
import org.berlinvegan.app.resources.home_load_failed
import org.berlinvegan.app.resources.link_city_map
import org.berlinvegan.app.resources.link_google_maps
import org.berlinvegan.app.resources.link_report_place
import org.berlinvegan.app.resources.map
import org.berlinvegan.app.resources.new_articles
import org.berlinvegan.app.resources.next_events
import org.berlinvegan.app.resources.open_nearby
import org.berlinvegan.app.resources.pin_drop
import org.berlinvegan.app.resources.search
import org.berlinvegan.app.resources.search_hint
import org.berlinvegan.app.resources.volunteer_activism
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** How many places and articles the start screen shows of each. */
private const val ITEM_COUNT = 4
private const val EVENT_COUNT = 3

private const val WEBSITE = "https://www.berlin-vegan.de"
private const val DONATION_URL = "$WEBSITE/team/spenden-an-berlin-vegan/"

private enum class Link(val icon: DrawableResource, val label: StringResource, val url: String) {
    CityMap(Res.drawable.map, Res.string.link_city_map, "$WEBSITE/essen-und-trinken/berlin-vegan-stadtplan/"),
    GoogleMaps(Res.drawable.pin_drop, Res.string.link_google_maps, "$WEBSITE/berlin-vegan-liste-fuer-google-maps/"),
    ReportPlace(
        Res.drawable.add_location_alt,
        Res.string.link_report_place,
        "https://data.berlin-vegan.de/gastro-submit/",
    ),
}

/** A short selection from all sections. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreen(
    placesViewModel: PlacesViewModel,
    eventsViewModel: EventsViewModel,
    articlesViewModel: ArticlesViewModel,
    now: LocalDateTime,
    onSearch: () -> Unit,
    onOpenPlace: (String) -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenArticle: (Int) -> Unit,
    onOpenSection: (Section) -> Unit,
    onRetry: () -> Unit,
) {
    val places by placesViewModel.uiState.collectAsStateWithLifecycle()
    val events by eventsViewModel.uiState.collectAsStateWithLifecycle()
    val articles by articlesViewModel.uiState.collectAsStateWithLifecycle()
    val position = rememberUserPosition()
    val nearby = remember(places.places, position, now) {
        position?.let { places.places.openNearby(it, now) }.orEmpty().take(ITEM_COUNT)
    }
    val nextEvents = remember(events.events, now) {
        events.events.upcomingByDay(now).flatMap { (day, onDay) -> onDay.map { day to it } }.take(EVENT_COUNT)
    }
    val snackbar = remember { SnackbarHostState() }
    val links = rememberUriHandler(rememberNoAppMessage(snackbar))
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showTop: () -> Unit = { scope.launch { listState.animateScrollToItem(0) } }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(Res.string.app_title)) }) },
        bottomBar = { BottomBar(Section.Home, onOpenSection, onSelectAgain = showTop) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            state = listState,
            contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, bottom = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "search") { SearchButton(onSearch) }
            // Without stored data a part of the screen is missing.
            val missing = listOf(
                places.loadState to places.places,
                events.loadState to events.events,
                articles.loadState to articles.articles,
            ).filter { (_, items) -> items.isEmpty() }.map { (state, _) -> state }
            when {
                LoadState.Failed in missing -> item(key = "problem") {
                    LoadFailedCard(Res.string.home_load_failed, onRetry)
                }
                LoadState.Loading in missing -> item(key = "loading") { LoadingCircle(Modifier.padding(16.dp)) }
            }
            if (nearby.isNotEmpty() && position != null) {
                heading(Res.string.open_nearby)
                if (now.date.isPublicHolidayInBerlin()) item(key = "holiday") { HolidayHint() }
                items(nearby, key = { "place-${it.id}" }) { place ->
                    PlaceListItem(
                        place = place,
                        distance = position.distanceTo(place.coordinates),
                        now = now,
                        isFavorite = place.id in places.favorites,
                        onToggleFavorite = { placesViewModel.onFavoriteToggled(place.id) },
                        onClick = { onOpenPlace(place.id) },
                        showsPhoto = false,
                    )
                }
            }
            if (nextEvents.isNotEmpty()) {
                heading(Res.string.next_events, Res.string.all_events) { onOpenSection(Section.Events) }
                items(nextEvents, key = { (_, event) -> "event-${event.id}" }) { (day, event) ->
                    EventCard(event, now.date, onOpenEvent, day)
                }
            }
            if (articles.articles.isNotEmpty()) {
                heading(Res.string.new_articles, Res.string.all_articles) { onOpenSection(Section.Magazine) }
                itemsIndexed(
                    items = articles.articles.take(ITEM_COUNT),
                    key = { _, article -> "article-${article.id}" },
                ) { index, article -> ArticleCard(article, now.date, isLarge = index == 0, onOpenArticle) }
            }
            item(key = "links") { Links(links::openUri, Modifier.padding(top = 12.dp)) }
            item(key = "donation") { DonationCard { links.openUri(DONATION_URL) } }
        }
    }
}

/** Looks like the search field above the map, which it opens. */
@Composable
private fun SearchButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.raised,
        shadowElevation = 2.dp,
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(Res.drawable.search), contentDescription = null)
            Text(
                text = stringResource(Res.string.search_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The title of a part, with a button if there [action] is more to see. */
private fun LazyListScope.heading(title: StringResource, action: StringResource? = null, onAction: () -> Unit = {}) {
    item(key = title.key) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(title),
                modifier = Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            if (action != null) TextButton(onClick = onAction) { Text(stringResource(action)) }
        }
    }
}

@Composable
private fun Links(openUri: (String) -> Unit, modifier: Modifier) {
    RaisedCard(modifier) {
        Link.entries.forEach { link ->
            Row(
                Modifier
                    .clickable(role = Role.Button) { openUri(link.url) }
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(link.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(link.label), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Icon(painterResource(Res.drawable.chevron_right), contentDescription = null)
            }
        }
    }
}

@Composable
private fun DonationCard(onDonate: () -> Unit) {
    RaisedCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.volunteer_activism),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(Res.string.donation_title),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(stringResource(Res.string.donation_text), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onDonate) { Text(stringResource(Res.string.donate)) }
        }
    }
}
