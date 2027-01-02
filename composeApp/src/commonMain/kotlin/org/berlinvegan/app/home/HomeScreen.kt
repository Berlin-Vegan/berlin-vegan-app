package org.berlinvegan.app.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.BottomBar
import org.berlinvegan.app.Link
import org.berlinvegan.app.LoadFailedCard
import org.berlinvegan.app.LoadState
import org.berlinvegan.app.PagePaddingWithoutTop
import org.berlinvegan.app.RaisedCard
import org.berlinvegan.app.Section
import org.berlinvegan.app.TitleBar
import org.berlinvegan.app.articles.ArticleCard
import org.berlinvegan.app.articles.ArticlePlaceholder
import org.berlinvegan.app.articles.ArticlesViewModel
import org.berlinvegan.app.cardArea
import org.berlinvegan.app.events.EventCard
import org.berlinvegan.app.events.EventPlaceholder
import org.berlinvegan.app.events.EventsViewModel
import org.berlinvegan.app.events.upcoming
import org.berlinvegan.app.heading
import org.berlinvegan.app.isDark
import org.berlinvegan.app.jumpToTop
import org.berlinvegan.app.map.LocationProblemCard
import org.berlinvegan.app.map.hasProblem
import org.berlinvegan.app.map.isPermissionOpen
import org.berlinvegan.app.map.isPermitted
import org.berlinvegan.app.map.isWaitingForPosition
import org.berlinvegan.app.map.rememberRoughLocationState
import org.berlinvegan.app.map.requestPermissionIfPossible
import org.berlinvegan.app.map.sortPosition
import org.berlinvegan.app.more.HomeTitleStyle
import org.berlinvegan.app.open
import org.berlinvegan.app.places.HolidayHint
import org.berlinvegan.app.places.PlaceListItem
import org.berlinvegan.app.places.PlacePlaceholder
import org.berlinvegan.app.places.PlacesViewModel
import org.berlinvegan.app.places.isNew
import org.berlinvegan.app.places.isPublicHolidayInBerlin
import org.berlinvegan.app.places.openNearby
import org.berlinvegan.app.raised
import org.berlinvegan.app.rememberNoAppMessage
import org.berlinvegan.app.rememberUriHandler
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.all_articles
import org.berlinvegan.app.resources.all_events
import org.berlinvegan.app.resources.donate
import org.berlinvegan.app.resources.donation_text
import org.berlinvegan.app.resources.donation_title
import org.berlinvegan.app.resources.home_load_failed
import org.berlinvegan.app.resources.location_not_found
import org.berlinvegan.app.resources.map
import org.berlinvegan.app.resources.map_card_new
import org.berlinvegan.app.resources.map_card_text
import org.berlinvegan.app.resources.map_card_title
import org.berlinvegan.app.resources.new_articles
import org.berlinvegan.app.resources.next_events
import org.berlinvegan.app.resources.nothing_open_nearby
import org.berlinvegan.app.resources.open_nearby
import org.berlinvegan.app.resources.place_count
import org.berlinvegan.app.resources.search
import org.berlinvegan.app.resources.search_all_hint
import org.berlinvegan.app.resources.stored_data
import org.berlinvegan.app.resources.volunteer_activism
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** How many places, events and articles the start screen shows. */
private const val PLACE_COUNT = 4
private const val EVENT_COUNT = 3
private const val ARTICLE_COUNT = 2

/** After this time without a position, the screen does without the places nearby. */
private val LocatingTime = 5.seconds

/** A short selection from all sections. */
@Composable
internal fun HomeScreen(
    placesViewModel: PlacesViewModel,
    eventsViewModel: EventsViewModel,
    articlesViewModel: ArticlesViewModel,
    now: LocalDateTime,
    isNight: Boolean,
    titleStyle: HomeTitleStyle,
    onSearch: () -> Unit,
    onOpenPlace: (String) -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenArticle: (Int) -> Unit,
    onOpenSection: (Section) -> Unit,
    onRetry: () -> Unit,
    onReady: () -> Unit,
) {
    val places by placesViewModel.uiState.collectAsStateWithLifecycle()
    val events by eventsViewModel.uiState.collectAsStateWithLifecycle()
    val articles by articlesViewModel.uiState.collectAsStateWithLifecycle()
    val locationState = rememberRoughLocationState()
    val position = sortPosition(locationState)
    val isLocating = position == null && locationState.isWaitingForPosition && !isOver(LocatingTime)
    // Only after a tap on the card, the screen says why there are no places.
    var hasAskedForLocation by rememberSaveable { mutableStateOf(false) }
    val maySearch = hasAskedForLocation && locationState.isPermitted && !locationState.hasProblem
    val isLoadingPlaces = places.places.isEmpty() && places.loadState == LoadState.Loading
    val nearbyPhase = rememberNearbyPhase(
        isUndecided = position == null && locationState.isPermissionOpen,
        maySearch = maySearch,
        hasResult = position != null && !isLoadingPlaces,
    )
    val nearby = remember(places.places, position, now) {
        position?.let { places.places.openNearby(it, now) }.orEmpty().take(PLACE_COUNT)
    }
    val nextEvents = remember(events.events, now) {
        events.events.upcoming(now).take(EVENT_COUNT)
    }
    val snackbar = remember { SnackbarHostState() }
    val links = rememberUriHandler(rememberNoAppMessage(snackbar))
    val listState = rememberLazyListState()

    // Everything that is stored appears at once.
    val isRestored = places.isRestored && events.isRestored && articles.isRestored
    if (isRestored && !isLocating) LaunchedEffect(Unit) { onReady() }

    val parts = listOf(
        places.loadState to places.places,
        events.loadState to events.events,
        articles.loadState to articles.articles,
    )
    StoredDataMessage(parts.any { (state, items) -> state == LoadState.Failed && items.isNotEmpty() }, snackbar)

    Scaffold(
        topBar = { TitleBar({ HomeTitle(titleStyle) }, listState, isCentered = titleStyle.isCentered) },
        bottomBar = { BottomBar(Section.Home, onOpenSection, onSelectAgain = listState::jumpToTop) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).cardArea(),
            state = listState,
            contentPadding = PagePaddingWithoutTop,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "search") { SearchButton(onSearch) }
            if (!isRestored) return@LazyColumn
            if (parts.any { (state, items) -> state == LoadState.Failed && items.isEmpty() }) {
                item(key = "problem") { LoadFailedCard(Res.string.home_load_failed, onRetry) }
            }
            // One large card is enough. The bar at the bottom also leads to the map.
            if (now.date.isWorldVeganDay()) {
                item(key = "world-vegan-day") { WorldVeganDayCard(isNight) }
            } else {
                item(key = "map") {
                    MapCard(
                        placeCount = places.places.size,
                        newCount = places.places.count { it.isNew(now.date) },
                        onClick = { onOpenSection(Section.Map) },
                    )
                }
            }
            if (nearbyPhase == NearbyPhase.Asking || nearbyPhase == NearbyPhase.Searching) {
                item(key = "nearby-card") {
                    NearbyCard(
                        isSearching = nearbyPhase == NearbyPhase.Searching,
                        onAction = {
                            hasAskedForLocation = true
                            locationState.requestPermissionIfPossible()
                        },
                    )
                }
            } else if (nearby.isNotEmpty() && position != null) {
                heading(Res.string.open_nearby)
                if (now.date.isPublicHolidayInBerlin()) item(key = "holiday") { HolidayHint() }
                itemsIndexed(nearby, key = { _, place -> "place-${place.id}" }) { index, place ->
                    SlidingIn(index, isActive = nearbyPhase == NearbyPhase.JustOver) {
                        PlaceListItem(
                            place = place,
                            distance = position.distanceTo(place.coordinates),
                            now = now,
                            isFavorite = place.id in places.favorites,
                            onToggleFavorite = { placesViewModel.onFavoriteToggled(place.id) },
                            onClick = { onOpenPlace(place.id) },
                        )
                    }
                }
            } else if (isLocating || (position != null && isLoadingPlaces)) {
                heading(Res.string.open_nearby)
                items(PLACE_COUNT, key = { "place-placeholder-$it" }) { PlacePlaceholder() }
            } else if (hasAskedForLocation && locationState.hasProblem) {
                item(key = "location-problem") { LocationProblemCard(locationState) }
            } else if (hasAskedForLocation && position != null && places.places.isNotEmpty()) {
                heading(Res.string.open_nearby)
                item(key = "nothing-open") { Text(stringResource(Res.string.nothing_open_nearby)) }
            } else if (maySearch && position == null) {
                heading(Res.string.open_nearby)
                item(key = "no-position") { Text(stringResource(Res.string.location_not_found)) }
            }
            if (nextEvents.isNotEmpty()) {
                heading(Res.string.next_events, Res.string.all_events) { onOpenSection(Section.Events) }
                items(nextEvents, key = { (_, event) -> "event-${event.id}" }) { (day, event) ->
                    EventCard(event, now.date, onOpenEvent, day)
                }
            } else if (events.events.isEmpty() && events.loadState == LoadState.Loading) {
                heading(Res.string.next_events)
                items(EVENT_COUNT, key = { "event-placeholder-$it" }) { EventPlaceholder() }
            }
            if (articles.blogArticles.isNotEmpty()) {
                heading(Res.string.new_articles, Res.string.all_articles) { onOpenSection(Section.Magazine) }
                itemsIndexed(
                    items = articles.blogArticles.take(ARTICLE_COUNT),
                    key = { _, article -> "article-${article.id}" },
                ) { index, article -> ArticleCard(article, isLarge = index == 0, onOpenArticle) }
            } else if (articles.loadState == LoadState.Loading) {
                heading(Res.string.new_articles)
                items(ARTICLE_COUNT, key = { "article-placeholder-$it" }) { ArticlePlaceholder(isLarge = it == 0) }
            }
            item(key = "donation") {
                InfoCard(
                    icon = Res.drawable.volunteer_activism,
                    title = stringResource(Res.string.donation_title),
                    text = stringResource(Res.string.donation_text),
                    action = stringResource(Res.string.donate),
                    onAction = { links.open(Link.Donate) },
                )
            }
        }
    }
}

/** True after this [time] on the screen. It is saved, so the wait does not start again after a look at another page. */
@Composable
private fun isOver(time: Duration): Boolean {
    var isOver by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(time) {
        delay(time)
        isOver = true
    }
    return isOver
}

/** Says once per failure that the content may be old. A message in the list would move the content. */
@Composable
private fun StoredDataMessage(isShown: Boolean, snackbar: SnackbarHostState) {
    val message = stringResource(Res.string.stored_data)
    // Saved, so that it does not come again after a look at another page.
    var wasShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isShown) {
        val isNew = isShown && !wasShown
        wasShown = isShown
        if (isNew) snackbar.showSnackbar(message)
    }
}

/** Looks like a text field, but opens the page with the search. */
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
                text = stringResource(Res.string.search_all_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Leads to the map and says how much there is to discover, once that is known. The only card in green, as in the design. */
@Composable
private fun MapCard(placeCount: Int, newCount: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    // In the dark theme, the primary colors are light and would shine too much on such a large area.
    val gradient = if (colors.isDark) {
        listOf(colors.primaryContainer, colors.secondaryContainer)
    } else {
        listOf(colors.primary, colors.secondary)
    }
    Surface(
        onClick = onClick,
        modifier = Modifier.semantics { role = Role.Button },
        shape = CardDefaults.shape,
        contentColor = colors.onPrimaryContainer,
        shadowElevation = 4.dp,
    ) {
        Row(
            Modifier.background(Brush.linearGradient(gradient)).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    // Keeps its space while it is empty.
                    modifier = Modifier.alpha(if (placeCount == 0) 0f else 1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (placeCount == 0) ""
                        else pluralStringResource(Res.plurals.place_count, placeCount, placeCount),
                        modifier = Modifier
                            .background(colors.onPrimaryContainer, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        color = gradient.first(),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    if (newCount > 0) {
                        Text(
                            text = stringResource(Res.string.map_card_new, newCount),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                Text(
                    text = stringResource(Res.string.map_card_title),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(stringResource(Res.string.map_card_text), style = MaterialTheme.typography.bodyMedium)
            }
            Icon(
                painter = painterResource(Res.drawable.map),
                contentDescription = null,
                modifier = Modifier
                    .background(LocalContentColor.current.copy(alpha = 0.15f), CircleShape)
                    .padding(12.dp)
                    .size(28.dp),
            )
        }
    }
}

@Composable
internal fun InfoCard(
    icon: DrawableResource,
    title: String,
    text: String,
    action: String,
    onAction: () -> Unit,
    contentModifier: Modifier = Modifier,
    buttonModifier: Modifier = Modifier,
) {
    RaisedCard {
        Column(contentModifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = title,
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(text, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onAction, modifier = buttonModifier.align(Alignment.CenterHorizontally)) { Text(action) }
        }
    }
}
