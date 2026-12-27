package org.berlinvegan.app.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.BackButton
import org.berlinvegan.app.LoadFailedCard
import org.berlinvegan.app.LoadState
import org.berlinvegan.app.LoadingCircle
import org.berlinvegan.app.ScreenPadding
import org.berlinvegan.app.SearchTextField
import org.berlinvegan.app.articles.ArticleCard
import org.berlinvegan.app.articles.ArticlesViewModel
import org.berlinvegan.app.articles.matchesQuery
import org.berlinvegan.app.events.EventCard
import org.berlinvegan.app.events.EventsViewModel
import org.berlinvegan.app.events.matchesQuery
import org.berlinvegan.app.events.upcoming
import org.berlinvegan.app.heading
import org.berlinvegan.app.map.rememberRoughLocationState
import org.berlinvegan.app.map.sortPosition
import org.berlinvegan.app.places.PlaceListItem
import org.berlinvegan.app.places.PlacesViewModel
import org.berlinvegan.app.places.matchesQuery
import org.berlinvegan.app.places.sortedFor
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.events_load_failed
import org.berlinvegan.app.resources.home_load_failed
import org.berlinvegan.app.resources.no_recent_searches
import org.berlinvegan.app.resources.nothing_found
import org.berlinvegan.app.resources.places
import org.berlinvegan.app.resources.search_all_hint
import org.berlinvegan.app.resources.search_events_hint
import org.berlinvegan.app.resources.show_all
import org.berlinvegan.app.resources.tab_events
import org.berlinvegan.app.resources.tab_magazine
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** How many results of each kind are visible until the user asks for all of them. */
private const val FIRST_RESULTS = 5

/** Searches the places, events and articles, or [eventsOnly]. The results stay on this page. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchScreen(
    eventsOnly: Boolean,
    placesViewModel: PlacesViewModel,
    eventsViewModel: EventsViewModel,
    articlesViewModel: ArticlesViewModel,
    recentSearchesViewModel: RecentSearchesViewModel,
    now: LocalDateTime,
    onOpenPlace: (String) -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenArticle: (Int) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    val places by placesViewModel.uiState.collectAsStateWithLifecycle()
    val events by eventsViewModel.uiState.collectAsStateWithLifecycle()
    val articles by articlesViewModel.uiState.collectAsStateWithLifecycle()
    // Only places are sorted by distance.
    val position = if (eventsOnly) null else sortPosition(rememberRoughLocationState())
    var query by rememberSaveable { mutableStateOf("") }
    val isBlank = query.isBlank()
    val sortedPlaces = remember(places.places, position) {
        if (eventsOnly) emptyList() else places.places.sortedFor(position)
    }
    val foundPlaces = remember(sortedPlaces, query) {
        if (isBlank) emptyList() else sortedPlaces.filter { it.matchesQuery(query) }
    }
    val upcomingEvents = remember(events.events, now) { events.events.upcoming(now) }
    val foundEvents = remember(upcomingEvents, query) {
        if (isBlank) emptyList() else upcomingEvents.filter { (_, event) -> event.matchesQuery(query) }
    }
    val foundArticles = remember(articles.articles, query) {
        if (isBlank || eventsOnly) emptyList() else articles.articles.filter { it.matchesQuery(query) }
    }
    val kind = if (eventsOnly) SearchKind.Events else SearchKind.Everything
    val recentSearches by recentSearchesViewModel.searches.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    // The user has found something, so the search was a good one.
    fun <T> remembering(onOpen: (T) -> Unit): (T) -> Unit = {
        recentSearchesViewModel.add(kind, query)
        // Otherwise the keyboard covers the opened page for a moment.
        focusManager.clearFocus()
        onOpen(it)
    }

    val listState = rememberLazyListState()
    val focus = remember { FocusRequester() }
    // Not on the way back from a result, where the keyboard would cover the others.
    LaunchedEffect(Unit) { if (query.isEmpty()) focus.requestFocus() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    SearchTextField(
                        query = query,
                        onQueryChanged = {
                            query = it
                            // Otherwise the list follows its first item, and new results above it stay hidden.
                            listState.requestScrollToItem(0)
                        },
                        hint = stringResource(
                            if (eventsOnly) Res.string.search_events_hint else Res.string.search_all_hint,
                        ),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        onSearch = { recentSearchesViewModel.add(kind, query) },
                    )
                },
                navigationIcon = { BackButton(onBack) },
            )
        },
    ) { padding ->
        // A new search starts with the first results again.
        var expanded by rememberSaveable(query) { mutableStateOf(emptyList<String>()) }

        fun <T> LazyListScope.results(
            title: StringResource,
            found: List<T>,
            key: (T) -> String,
            card: @Composable LazyItemScope.(T) -> Unit,
        ) {
            if (found.isEmpty()) return
            val showsAll = eventsOnly || title.key in expanded || found.size <= FIRST_RESULTS
            heading(title, Res.string.show_all.takeUnless { showsAll }) { expanded = expanded + title.key }
            items(if (showsAll) found else found.take(FIRST_RESULTS), key = key, itemContent = card)
        }

        LazyColumn(
            modifier = Modifier.imePadding().fillMaxSize(),
            state = listState,
            contentPadding = padding + PaddingValues(start = ScreenPadding, end = ScreenPadding, bottom = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isBlank) {
                item(key = "recent") {
                    val searches = recentSearches[kind].orEmpty()
                    if (searches.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.no_recent_searches),
                            modifier = Modifier.padding(top = 16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        RecentSearches(
                            searches = searches,
                            onSelect = {
                                query = it
                                focusManager.clearFocus()
                                recentSearchesViewModel.add(kind, it)
                            },
                            onClear = { recentSearchesViewModel.clear(kind) },
                        )
                    }
                }
                return@LazyColumn
            }
            val eventsPart = events.loadState to events.events
            val isMissing = if (eventsOnly) {
                missingParts(listOf(eventsPart), Res.string.events_load_failed, onRetry)
            } else {
                val parts = listOf(places.loadState to places.places, eventsPart, articles.loadState to articles.articles)
                missingParts(parts, Res.string.home_load_failed, onRetry)
            }
            if (!isMissing && foundPlaces.isEmpty() && foundEvents.isEmpty() && foundArticles.isEmpty()) {
                item(key = "nothing") {
                    Text(stringResource(Res.string.nothing_found), Modifier.padding(top = 16.dp))
                }
            }
            results(Res.string.places, foundPlaces, key = { "place-${it.id}" }) { place ->
                PlaceListItem(
                    place = place,
                    distance = position?.distanceTo(place.coordinates),
                    now = now,
                    isFavorite = place.id in places.favorites,
                    onToggleFavorite = { placesViewModel.onFavoriteToggled(place.id) },
                    onClick = { remembering(onOpenPlace)(place.id) },
                    showsPhoto = false,
                )
            }
            results(Res.string.tab_events, foundEvents, key = { (_, event) -> "event-${event.id}" }) { (day, event) ->
                EventCard(event, now.date, remembering(onOpenEvent), day)
            }
            results(Res.string.tab_magazine, foundArticles, key = { "article-${it.id}" }) { article ->
                ArticleCard(article, now.date, isLarge = false, remembering(onOpenArticle))
            }
        }
    }
}

/** Says that a part without any data is loading or could not be loaded. False if nothing is missing. */
private fun LazyListScope.missingParts(
    parts: List<Pair<LoadState, List<*>>>,
    message: StringResource,
    onRetry: () -> Unit,
): Boolean {
    val missing = parts.filter { (_, items) -> items.isEmpty() }.map { (state, _) -> state }
    when {
        LoadState.Failed in missing -> item(key = "problem") { LoadFailedCard(message, onRetry) }
        LoadState.Loading in missing -> item(key = "loading") { LoadingCircle(Modifier.padding(16.dp)) }
        else -> return false
    }
    return true
}
