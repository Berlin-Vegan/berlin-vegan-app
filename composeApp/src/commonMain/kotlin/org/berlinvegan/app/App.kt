package org.berlinvegan.app

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.navigation.NavBackStackEntry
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
import org.berlinvegan.app.more.DeveloperOptions
import org.berlinvegan.app.more.DeveloperScreen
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

/** Without a photo that grows into this page, the whole page grows. */
@Serializable
private data class PlaceRoute(val placeId: String, val origin: String, val hasPhoto: Boolean)

@Serializable
private object EventsRoute

/** Only the page of the Stammtisch has an [origin], see [ArticleRoute]. Other events have no photo. */
@Serializable
private data class EventRoute(val eventId: String, val origin: String? = null)

@Serializable
private data class SearchRoute(val eventsOnly: Boolean)

@Serializable
private object MagazineRoute

/** The [origin] is the page whose card was tapped. The photo of the card grows into this page, see [MovingPhotos]. */
@Serializable
private data class ArticleRoute(val articleId: Int, val origin: String? = null)

@Serializable
private object MoreRoute

@Serializable
private object DeveloperRoute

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

private typealias PageChange = AnimatedContentTransitionScope<NavBackStackEntry>

private val SectionFade = tween<Float>(durationMillis = 200)

/** How a page opens. It closes in the reverse way, also with the back gesture. */
private enum class PageMove(val open: EnterTransition, val close: ExitTransition) {
    Fade(fadeIn(SectionFade), fadeOut(SectionFade)),

    /** For pages opened from a card. They must not move, because the photo moves from the card. */
    FadeSlowly(fadeIn(), fadeOut()),

    /** For pages opened from a card without a photo. */
    Grow(fadeIn() + scaleIn(initialScale = 0.8f), fadeOut() + scaleOut(targetScale = 0.8f)),
    None(EnterTransition.None, ExitTransition.None),
    Slide(slideInHorizontally { it }, slideOutHorizontally { it }),
}

private val NavBackStackEntry.move: PageMove
    get() = when {
        Section.entries.any { destination.hasRoute(it.route::class) } -> PageMove.Fade
        destination.hasRoute<SearchRoute>() -> PageMove.None
        destination.hasRoute<ArticleRoute>() && toRoute<ArticleRoute>().origin != null -> PageMove.FadeSlowly
        destination.hasRoute<EventRoute>() && toRoute<EventRoute>().origin != null -> PageMove.FadeSlowly
        destination.hasRoute<PlaceRoute>() ->
            if (toRoute<PlaceRoute>().hasPhoto) PageMove.FadeSlowly else PageMove.Grow
        else -> PageMove.Slide
    }

// The page below stays as it is. Only next to the map it has to fade too: the page of the map is empty, because the map
// lies below all pages.

private val NavBackStackEntry.isMap get() = destination.hasRoute<MapRoute>()

private fun PageChange.stayBelow(): ExitTransition =
    if (targetState.isMap) fadeOut(SectionFade) else ExitTransition.KeepUntilTransitionsFinished

private fun PageChange.appearBelow(): EnterTransition =
    if (initialState.isMap) fadeIn(SectionFade) else EnterTransition.None

/** Of the places in the list and the panel on the map. */
private const val MAP_ORIGIN = "map"

/** Lets the start screen appear without a stutter. */
private val MapScreenDelay = 1.seconds

/**
 * Calls [onReady] when the start screen shows the stored data, and [onDesignChange] at the start and whenever the app
 * changes between light and dark. The bars of the system must follow it. The app in the store has no developer options.
 */
@Composable
fun App(
    placesRepository: PlacesRepository,
    favoritesRepository: FavoritesRepository,
    eventsRepository: EventsRepository,
    articlesRepository: ArticlesRepository,
    searchFiles: FileStore,
    version: String,
    system: String,
    hasDeveloperOptions: Boolean = true,
    onReady: () -> Unit = {},
    onDesignChange: (isDark: Boolean) -> Unit = {},
) {
    // All screens use the same places and filters, events and articles.
    val placesViewModel = viewModel { PlacesViewModel(placesRepository, favoritesRepository) }
    val eventsViewModel = viewModel { EventsViewModel(eventsRepository) }
    val articlesViewModel = viewModel { ArticlesViewModel(articlesRepository) }
    val recentSearchesViewModel = viewModel { RecentSearchesViewModel(searchFiles) }
    val developerOptions = viewModel { DeveloperOptions() }
    val time by currentBerlinTime()
    val now = developerOptions.dateFor(time)
    val isDark = developerOptions.isDark(isSystemInDarkTheme())
    LaunchedEffect(isDark) { onDesignChange(isDark) }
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

    // The map is not part of its page, but its photos move together with the page. Null while the page is not there.
    var mapPage by remember { mutableStateOf<AnimatedVisibilityScope?>(null) }

    val openSection: (Section) -> Unit = { section ->
        navController.navigate(section.route) {
            popUpTo<HomeRoute> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val openPage: (Any) -> Unit = { route -> navController.navigate(route) { launchSingleTop = true } }
    fun openPlace(placeId: String, origin: String) {
        val place = placesViewModel.uiState.value.places.find { it.id == placeId }
        openPage(PlaceRoute(placeId, origin, hasPhoto = !place?.photos.isNullOrEmpty()))
    }
    val openEvent: (String) -> Unit = { openPage(EventRoute(it)) }
    fun openArticle(articleId: Int, origin: String? = null) {
        // An article can open another one, so launchSingleTop would replace it. This only ignores a second tap.
        val top = navController.currentBackStackEntry?.takeIf { it.destination.hasRoute<ArticleRoute>() }
        if (top?.toRoute<ArticleRoute>()?.articleId == articleId) return
        navController.navigate(ArticleRoute(articleId, origin))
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

    LanguageOverride(developerOptions.language.code) {
        BerlinVeganTheme(isDark) {
            CompositionLocalProvider(LocalUriHandler provides links) {
                Box(Modifier.fillMaxSize()) {
                    MovingPhotosLayout {
                        NavHost(
                            navController = navController,
                            startDestination = HomeRoute,
                            modifier = Modifier.fillMaxSize(),
                            enterTransition = { targetState.move.open },
                            exitTransition = { stayBelow() },
                            popEnterTransition = { appearBelow() },
                            popExitTransition = { initialState.move.close },
                            // The page follows the back gesture in the same way. By default, it would get smaller.
                            predictivePopEnterTransition = { appearBelow() },
                            predictivePopExitTransition = { initialState.move.close },
                        ) {
                            composable<HomeRoute> { entry ->
                                MovingPhotos(this, entry.id) {
                                    HomeScreen(
                                        placesViewModel = placesViewModel,
                                        eventsViewModel = eventsViewModel,
                                        articlesViewModel = articlesViewModel,
                                        now = now,
                                        isNight = developerOptions.isNight(now),
                                        titleStyle = developerOptions.homeTitle,
                                        onSearch = { openPage(SearchRoute(eventsOnly = false)) },
                                        onOpenPlace = { openPlace(it, origin = entry.id) },
                                        onOpenEvent = openEvent,
                                        onOpenArticle = { openArticle(it, origin = entry.id) },
                                        onOpenSection = openSection,
                                        onRetry = loadAll,
                                        onReady = {
                                            isHomeReady = true
                                            onReady()
                                        },
                                    )
                                }
                            }
                            composable<SearchRoute> { entry ->
                                MovingPhotos(this, entry.id) {
                                    SearchScreen(
                                        eventsOnly = entry.toRoute<SearchRoute>().eventsOnly,
                                        placesViewModel = placesViewModel,
                                        eventsViewModel = eventsViewModel,
                                        articlesViewModel = articlesViewModel,
                                        recentSearchesViewModel = recentSearchesViewModel,
                                        now = now,
                                        onOpenPlace = { openPlace(it, origin = entry.id) },
                                        onOpenEvent = openEvent,
                                        onOpenArticle = { openArticle(it, origin = entry.id) },
                                        onRetry = loadAll,
                                        onBack = { navController.popBackStack<SearchRoute>(inclusive = true) },
                                    )
                                }
                            }
                            composable<MapRoute> {
                                DisposableEffect(Unit) {
                                    mapPage = this@composable
                                    onDispose { if (mapPage === this@composable) mapPage = null }
                                }
                            }
                            detailPage<PlaceRoute>(navController) { route, onBack ->
                                MovingPhotos(this, route.origin) {
                                    PlaceScreen(
                                        viewModel = placesViewModel,
                                        placeId = route.placeId,
                                        now = now,
                                        onBack = onBack,
                                    )
                                }
                            }
                            composable<EventsRoute> { entry ->
                                MovingPhotos(this, entry.id) {
                                    EventsScreen(
                                        viewModel = eventsViewModel,
                                        now = now,
                                        onSearch = { openPage(SearchRoute(eventsOnly = true)) },
                                        onOpenEvent = { event ->
                                            openPage(EventRoute(event.id, entry.id.takeIf { event.isOwnStammtisch }))
                                        },
                                        onOpenSection = openSection,
                                    )
                                }
                            }
                            detailPage<EventRoute>(navController) { route, onBack ->
                                MovingPhotos(this, route.origin) {
                                    EventScreen(
                                        viewModel = eventsViewModel,
                                        eventId = route.eventId,
                                        now = now,
                                        onBack = onBack,
                                    )
                                }
                            }
                            composable<MagazineRoute> { entry ->
                                MovingPhotos(this, entry.id) {
                                    MagazineScreen(
                                        viewModel = articlesViewModel,
                                        onOpenArticle = { openArticle(it, origin = entry.id) },
                                        onOpenSection = openSection,
                                    )
                                }
                            }
                            detailPage<ArticleRoute>(navController) { route, onBack ->
                                MovingPhotos(this, route.origin) {
                                    ArticleScreen(
                                        viewModel = articlesViewModel,
                                        articleId = route.articleId,
                                        onBack = onBack,
                                    )
                                }
                            }
                            composable<MoreRoute> {
                                MoreScreen(
                                    hasDeveloperOptions = hasDeveloperOptions,
                                    onOpenDeveloper = { openPage(DeveloperRoute) },
                                    onOpenAbout = { openPage(AboutRoute) },
                                    onOpenSection = openSection,
                                )
                            }
                            detailPage<DeveloperRoute>(navController) { _, onBack ->
                                DeveloperScreen(developerOptions, onBack)
                            }
                            detailPage<AboutRoute>(navController) { _, onBack ->
                                AboutScreen(
                                    version = version,
                                    system = system,
                                    isNight = developerOptions.isNight(now),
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
                                MovingPhotos(mapPage, MAP_ORIGIN) {
                                    MapScreen(
                                        viewModel = placesViewModel,
                                        now = now,
                                        isCovered = isMapCovered,
                                        onOpenPlace = { openPlace(it, MAP_ORIGIN) },
                                        // The bar below already keeps the distance to the buttons of the system.
                                        modifier = Modifier.weight(1f).consumeWindowInsets(
                                            WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
                                        ),
                                    )
                                }
                                BottomBar(Section.Map, openSection)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A page about one thing, with a way back. */
private inline fun <reified T : Any> NavGraphBuilder.detailPage(
    navController: NavController,
    noinline content: @Composable AnimatedContentScope.(route: T, onBack: () -> Unit) -> Unit,
) = composable<T> { entry ->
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
