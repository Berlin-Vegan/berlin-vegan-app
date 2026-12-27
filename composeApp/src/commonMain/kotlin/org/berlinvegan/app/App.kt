package org.berlinvegan.app

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.focusGroup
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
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
import org.berlinvegan.app.more.AboutScreen
import org.berlinvegan.app.more.LicensesScreen
import org.berlinvegan.app.more.MapSourcesScreen
import org.berlinvegan.app.more.MoreScreen
import org.berlinvegan.app.more.WebsitePage
import org.berlinvegan.app.more.WebsitePageScreen
import org.berlinvegan.app.places.FavoritesRepository
import org.berlinvegan.app.places.PlaceScreen
import org.berlinvegan.app.places.PlacesRepository
import org.berlinvegan.app.places.PlacesViewModel
import org.berlinvegan.app.search.RecentSearchesViewModel
import org.berlinvegan.app.search.SearchScreen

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
private data class SearchRoute(val eventsOnly: Boolean)

@Serializable
private object MagazineRoute

@Serializable
private data class ArticleRoute(val articleId: Int)

@Serializable
private object MoreRoute

@Serializable
private object AboutRoute

/** The name of a [WebsitePage]. */
@Serializable
private data class WebsitePageRoute(val name: String)

@Serializable
private object MapSourcesRoute

@Serializable
private object LicensesRoute

private val Section.route: Any
    get() = when (this) {
        Section.Home -> HomeRoute
        Section.Map -> MapRoute
        Section.Events -> EventsRoute
        Section.Magazine -> MagazineRoute
        Section.More -> MoreRoute
    }

/** Lets the start screen appear without a stutter. */
private val MapScreenDelay = 1.seconds

/** Calls [onReady] when the start screen shows the stored data. */
@Composable
fun App(
    placesRepository: PlacesRepository,
    favoritesRepository: FavoritesRepository,
    eventsRepository: EventsRepository,
    articlesRepository: ArticlesRepository,
    searchFiles: FileStore,
    version: String,
    onReady: () -> Unit = {},
) {
    // All screens use the same places and filters, events and articles.
    val placesViewModel = viewModel { PlacesViewModel(placesRepository, favoritesRepository) }
    val eventsViewModel = viewModel { EventsViewModel(eventsRepository) }
    val articlesViewModel = viewModel { ArticlesViewModel(articlesRepository) }
    val recentSearchesViewModel = viewModel { RecentSearchesViewModel(searchFiles) }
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
    // Building the screen of the map takes time, so it happens below the start screen. The section then opens at once.
    var isHomeReady by remember { mutableStateOf(false) }
    var isMapScreenBuilt by remember { mutableStateOf(false) }
    LaunchedEffect(isMapCovered, isHomeReady) {
        if (isMapCovered) {
            if (!isHomeReady) return@LaunchedEffect
            delay(MapScreenDelay)
        }
        isMapScreenBuilt = true
    }

    val openSection: (Section) -> Unit = { section ->
        navController.navigate(section.route) {
            popUpTo<HomeRoute> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val openPage: (Any) -> Unit = { route -> navController.navigate(route) { launchSingleTop = true } }
    val openPlace: (String) -> Unit = { openPage(PlaceRoute(it)) }
    val openEvent: (String) -> Unit = { openPage(EventRoute(it)) }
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
                            onSearch = { openPage(SearchRoute(eventsOnly = false)) },
                            onOpenPlace = openPlace,
                            onOpenEvent = openEvent,
                            onOpenArticle = openArticle,
                            onOpenSection = openSection,
                            onRetry = loadAll,
                            onReady = {
                                isHomeReady = true
                                onReady()
                            },
                        )
                    }
                    composable<SearchRoute> { entry ->
                        SearchScreen(
                            eventsOnly = entry.toRoute<SearchRoute>().eventsOnly,
                            placesViewModel = placesViewModel,
                            eventsViewModel = eventsViewModel,
                            articlesViewModel = articlesViewModel,
                            recentSearchesViewModel = recentSearchesViewModel,
                            now = now,
                            onOpenPlace = openPlace,
                            onOpenEvent = openEvent,
                            onOpenArticle = openArticle,
                            onRetry = loadAll,
                            onBack = { navController.popBackStack<SearchRoute>(inclusive = true) },
                        )
                    }
                    composable<MapRoute> {}
                    detailPage<PlaceRoute>(navController) { route, onBack ->
                        PlaceScreen(
                            viewModel = placesViewModel,
                            placeId = route.placeId,
                            now = now,
                            onBack = onBack,
                        )
                    }
                    composable<EventsRoute> {
                        EventsScreen(
                            viewModel = eventsViewModel,
                            now = now,
                            onSearch = { openPage(SearchRoute(eventsOnly = true)) },
                            onOpenEvent = openEvent,
                            onOpenSection = openSection,
                        )
                    }
                    detailPage<EventRoute>(navController) { route, onBack ->
                        EventScreen(
                            viewModel = eventsViewModel,
                            eventId = route.eventId,
                            now = now,
                            onBack = onBack,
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
                    detailPage<ArticleRoute>(navController) { route, onBack ->
                        ArticleScreen(
                            viewModel = articlesViewModel,
                            articleId = route.articleId,
                            today = now.date,
                            onBack = onBack,
                        )
                    }
                    composable<MoreRoute> {
                        MoreScreen(
                            onOpenAbout = { openPage(AboutRoute) },
                            onOpenSection = openSection,
                        )
                    }
                    detailPage<AboutRoute>(navController) { _, onBack ->
                        AboutScreen(
                            version = version,
                            onOpenPage = { openPage(WebsitePageRoute(it.name)) },
                            onOpenMapSources = { openPage(MapSourcesRoute) },
                            onOpenLicenses = { openPage(LicensesRoute) },
                            onBack = onBack,
                        )
                    }
                    detailPage<WebsitePageRoute>(navController) { route, onBack ->
                        WebsitePageScreen(
                            page = WebsitePage.valueOf(route.name),
                            viewModel = articlesViewModel,
                            onBack = onBack,
                        )
                    }
                    detailPage<MapSourcesRoute>(navController) { _, onBack ->
                        MapSourcesScreen(onBack = onBack)
                    }
                    detailPage<LicensesRoute>(navController) { _, onBack ->
                        LicensesScreen(onBack = onBack)
                    }
                }
                if (isMapScreenBuilt) {
                    // The map stays below all other screens. Inside the NavHost it would be removed and
                    // drawn again on the way back, which flickers. Screen readers skip it while it is covered.
                    // It comes after the NavHost here, so its handling of the back gesture wins.
                    val semantics = if (isMapCovered) Modifier.clearAndSetSemantics {} else Modifier
                    // Otherwise the hidden search could take the focus and open the keyboard.
                    val focus = Modifier
                        .focusProperties { onEnter = { if (isMapCovered) cancelFocusChange() } }
                        .focusGroup()
                    Column(Modifier.zIndex(-1f).then(semantics).then(focus)) {
                        MapScreen(
                            viewModel = placesViewModel,
                            recentSearchesViewModel = recentSearchesViewModel,
                            now = now,
                            isCovered = isMapCovered,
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

/** A page that slides in from the side. On the way back, the page below it stays in place. */
private inline fun <reified T : Any> NavGraphBuilder.detailPage(
    navController: NavController,
    noinline content: @Composable (route: T, onBack: () -> Unit) -> Unit,
) = composable<T>(
    enterTransition = { slideInHorizontally { it } },
    // Without this, the page below would slide in too.
    popEnterTransition = { EnterTransition.None },
    popExitTransition = { slideOutHorizontally { it } },
) { entry ->
    val route = entry.toRoute<T>()
    // Names the page to close: an article can lie on top of another one, and a second tap must not close more.
    content(route) { navController.popBackStack(route, inclusive = true) }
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
