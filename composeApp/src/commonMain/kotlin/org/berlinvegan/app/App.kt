package org.berlinvegan.app

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable
import org.berlinvegan.app.events.EventScreen
import org.berlinvegan.app.events.EventsRepository
import org.berlinvegan.app.events.EventsScreen
import org.berlinvegan.app.events.EventsViewModel
import org.berlinvegan.app.map.MapScreen
import org.berlinvegan.app.places.FavoritesRepository
import org.berlinvegan.app.places.PlaceScreen
import org.berlinvegan.app.places.PlacesRepository
import org.berlinvegan.app.places.PlacesViewModel

@Serializable
private object MapRoute

@Serializable
private data class PlaceRoute(val placeId: String)

@Serializable
private object EventsRoute

@Serializable
private data class EventRoute(val eventId: String)

@Composable
fun App(
    placesRepository: PlacesRepository,
    favoritesRepository: FavoritesRepository,
    eventsRepository: EventsRepository,
) {
    // All screens use the same places and filters.
    val viewModel = viewModel { PlacesViewModel(placesRepository, favoritesRepository) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val now by currentBerlinTime()
    // Looks for changes whenever the user comes back, for example after a time without a connection.
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.load() }
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val isMapCovered = currentEntry?.destination?.hasRoute<MapRoute>() == false
    val openPlace: (String) -> Unit = { navController.navigate(PlaceRoute(it)) { launchSingleTop = true } }
    val eventsViewModel = viewModel { EventsViewModel(eventsRepository) }
    val openEvents = {
        navController.navigate(EventsRoute) {
            launchSingleTop = true
            restoreState = true
        }
    }
    val openMap: () -> Unit = { navController.popBackStack<MapRoute>(inclusive = false, saveState = true) }

    BerlinVeganTheme {
        Box(Modifier.fillMaxSize()) {
            // The map stays below all other screens. Inside the NavHost it would be removed and
            // drawn again on the way back, which flickers. Screen readers skip it while it is covered.
            Column(if (isMapCovered) Modifier.clearAndSetSemantics {} else Modifier) {
                MapScreen(
                    viewModel = viewModel,
                    state = state,
                    now = now,
                    isCovered = isMapCovered,
                    onOpenPlace = openPlace,
                    // The bar below already keeps the distance to the buttons of the system.
                    modifier = Modifier.weight(1f).consumeWindowInsets(
                        WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
                    ),
                )
                BottomBar(showsEvents = false, onOpenMap = {}, onOpenEvents = openEvents)
            }
            NavHost(
                navController = navController,
                startDestination = MapRoute,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                composable<MapRoute> {}
                composable<PlaceRoute>(
                    enterTransition = { slideInHorizontally { it } },
                    popExitTransition = { slideOutHorizontally { it } },
                ) { entry ->
                    val placeId = entry.toRoute<PlaceRoute>().placeId
                    val place = state.places.find { it.id == placeId }
                    // Does nothing on a second tap during the animation.
                    val closePlace = { navController.popBackStack<PlaceRoute>(inclusive = true) }
                    if (place == null && !state.isLoading && !state.loadFailed) {
                        // The website has removed the place.
                        LaunchedEffect(Unit) { closePlace() }
                    }
                    PlaceScreen(
                        place = place,
                        now = now,
                        isFavorite = placeId in state.favorites,
                        onToggleFavorite = { viewModel.onFavoriteToggled(placeId) },
                        loadFailed = state.loadFailed,
                        onRetry = viewModel::load,
                        onBack = { closePlace() },
                    )
                }
                composable<EventsRoute> {
                    EventsScreen(
                        viewModel = eventsViewModel,
                        now = now,
                        onOpenEvent = { navController.navigate(EventRoute(it)) { launchSingleTop = true } },
                        bottomBar = { showToday ->
                            BottomBar(showsEvents = true, onOpenMap = openMap, onOpenEvents = showToday)
                        },
                    )
                }
                composable<EventRoute>(
                    enterTransition = { slideInHorizontally { it } },
                    popExitTransition = { slideOutHorizontally { it } },
                ) { entry ->
                    EventScreen(
                        viewModel = eventsViewModel,
                        eventId = entry.toRoute<EventRoute>().eventId,
                        now = now,
                        onBack = { navController.popBackStack<EventRoute>(inclusive = true) },
                    )
                }
            }
        }
    }
}

/** Changes once a minute while the app is visible. */
@Composable
private fun currentBerlinTime() = LocalLifecycleOwner.current.let { owner ->
    produceState<LocalDateTime>(berlinTime(), owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = berlinTime()
                delay((60 - value.second).seconds)
            }
        }
    }
}
