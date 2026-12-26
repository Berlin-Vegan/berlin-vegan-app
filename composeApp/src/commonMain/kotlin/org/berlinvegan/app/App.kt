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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable
import org.berlinvegan.app.articles.ArticleScreen
import org.berlinvegan.app.articles.ArticlesRepository
import org.berlinvegan.app.articles.ArticlesViewModel
import org.berlinvegan.app.articles.MagazineScreen
import org.berlinvegan.app.articles.findByLink
import org.berlinvegan.app.events.EventScreen
import org.berlinvegan.app.events.EventsRepository
import org.berlinvegan.app.events.EventsScreen
import org.berlinvegan.app.events.EventsViewModel
import org.berlinvegan.app.home.HomeScreen
import org.berlinvegan.app.map.MapScreen
import org.berlinvegan.app.places.FavoritesRepository
import org.berlinvegan.app.places.PlaceScreen
import org.berlinvegan.app.places.PlacesRepository
import org.berlinvegan.app.places.PlacesViewModel

@Serializable
private object HomeRoute

@Serializable
private object MapRoute

@Serializable
private data class PlaceRoute(val placeId: String)

@Serializable
private object EventsRoute

@Serializable
private data class EventRoute(val eventId: String)

@Serializable
private object MagazineRoute

@Serializable
private data class ArticleRoute(val articleId: Int)

private val Section.route: Any
    get() = when (this) {
        Section.Home -> HomeRoute
        Section.Map -> MapRoute
        Section.Events -> EventsRoute
        Section.Magazine -> MagazineRoute
    }

@Composable
fun App(
    placesRepository: PlacesRepository,
    favoritesRepository: FavoritesRepository,
    eventsRepository: EventsRepository,
    articlesRepository: ArticlesRepository,
) {
    // All screens use the same places and filters, events and articles.
    val placesViewModel = viewModel { PlacesViewModel(placesRepository, favoritesRepository) }
    val eventsViewModel = viewModel { EventsViewModel(eventsRepository) }
    val articlesViewModel = viewModel { ArticlesViewModel(articlesRepository) }
    val now by currentBerlinTime()
    val loadAll = {
        placesViewModel.load()
        eventsViewModel.load()
        articlesViewModel.load()
    }
    // Looks for changes whenever the user comes back, for example after a time without a connection.
    LifecycleEventEffect(Lifecycle.Event.ON_START) { loadAll() }

    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val isMapCovered = currentEntry?.destination?.hasRoute<MapRoute>() != true
    // Starting the map takes time and data, so the app waits until the user opens it.
    var wasMapOpened by remember { mutableStateOf(false) }
    LaunchedEffect(isMapCovered) { if (!isMapCovered) wasMapOpened = true }
    // True from the tap on the search of the start screen until the search above the map is ready.
    var isSearchRequested by remember { mutableStateOf(false) }

    val openSection: (Section) -> Unit = { section ->
        navController.navigate(section.route) {
            popUpTo<HomeRoute> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val openPlace: (String) -> Unit = { navController.navigate(PlaceRoute(it)) { launchSingleTop = true } }
    val openEvent: (String) -> Unit = { navController.navigate(EventRoute(it)) { launchSingleTop = true } }
    val openArticle: (Int) -> Unit = { articleId ->
        // An article can open another one, so launchSingleTop would replace it. This only ignores a second tap.
        val top = navController.currentBackStackEntry?.takeIf { it.destination.hasRoute<ArticleRoute>() }
        if (top?.toRoute<ArticleRoute>()?.articleId != articleId) navController.navigate(ArticleRoute(articleId))
    }

    // Every link to an article of the website opens in the app.
    val browser = LocalUriHandler.current
    val links = remember(browser, navController) {
        object : UriHandler {
            override fun openUri(uri: String) {
                val article = articlesViewModel.uiState.value.articles.findByLink(uri)
                if (article != null) openArticle(article.id) else browser.openUri(uri)
            }
        }
    }

    BerlinVeganTheme {
        CompositionLocalProvider(LocalUriHandler provides links) {
            Box(Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier.fillMaxSize(),
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
                    popEnterTransition = { EnterTransition.None },
                    popExitTransition = { ExitTransition.None },
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            placesViewModel = placesViewModel,
                            eventsViewModel = eventsViewModel,
                            articlesViewModel = articlesViewModel,
                            now = now,
                            onSearch = {
                                isSearchRequested = true
                                openSection(Section.Map)
                            },
                            onOpenPlace = openPlace,
                            onOpenEvent = openEvent,
                            onOpenArticle = openArticle,
                            onOpenSection = openSection,
                            onRetry = loadAll,
                        )
                    }
                    composable<MapRoute> {}
                    detailPage<PlaceRoute> { entry ->
                        PlaceScreen(
                            viewModel = placesViewModel,
                            placeId = entry.toRoute<PlaceRoute>().placeId,
                            now = now,
                            // Does nothing on a second tap during the animation.
                            onBack = { navController.popBackStack<PlaceRoute>(inclusive = true) },
                        )
                    }
                    composable<EventsRoute> {
                        EventsScreen(
                            viewModel = eventsViewModel,
                            now = now,
                            onOpenEvent = openEvent,
                            onOpenSection = openSection,
                        )
                    }
                    detailPage<EventRoute> { entry ->
                        EventScreen(
                            viewModel = eventsViewModel,
                            eventId = entry.toRoute<EventRoute>().eventId,
                            now = now,
                            onBack = { navController.popBackStack<EventRoute>(inclusive = true) },
                        )
                    }
                    composable<MagazineRoute> {
                        MagazineScreen(
                            viewModel = articlesViewModel,
                            today = now.date,
                            onOpenArticle = openArticle,
                            onOpenSection = openSection,
                        )
                    }
                    detailPage<ArticleRoute> { entry ->
                        val route = entry.toRoute<ArticleRoute>()
                        ArticleScreen(
                            viewModel = articlesViewModel,
                            articleId = route.articleId,
                            today = now.date,
                            // An article can lie on top of another one, so this names the one to close.
                            onBack = { navController.popBackStack(route, inclusive = true) },
                        )
                    }
                }
                if (wasMapOpened) {
                    // The map stays below all other screens. Inside the NavHost it would be removed and
                    // drawn again on the way back, which flickers. Screen readers skip it while it is covered.
                    // It comes after the NavHost here, so its handling of the back gesture wins.
                    val semantics = if (isMapCovered) Modifier.clearAndSetSemantics {} else Modifier
                    Column(Modifier.zIndex(-1f).then(semantics)) {
                        MapScreen(
                            viewModel = placesViewModel,
                            now = now,
                            isCovered = isMapCovered,
                            isSearchRequested = isSearchRequested,
                            onSearchStarted = { isSearchRequested = false },
                            onOpenPlace = openPlace,
                            // The bar below already keeps the distance to the buttons of the system.
                            modifier = Modifier.weight(1f).consumeWindowInsets(
                                WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
                            ),
                        )
                        BottomBar(Section.Map, openSection)
                    }
                }
            }
        }
    }
}

/** A page that slides in from the side. */
private inline fun <reified T : Any> NavGraphBuilder.detailPage(
    noinline content: @Composable (NavBackStackEntry) -> Unit,
) = composable<T>(
    enterTransition = { slideInHorizontally { it } },
    popExitTransition = { slideOutHorizontally { it } },
) { content(it) }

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
