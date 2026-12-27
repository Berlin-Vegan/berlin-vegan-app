package org.berlinvegan.app.map

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.LoadFailedCard
import org.berlinvegan.app.LoadState
import org.berlinvegan.app.places.PlacesList
import org.berlinvegan.app.places.PlacesListHeading
import org.berlinvegan.app.places.PlacesViewModel
import org.berlinvegan.app.places.SearchHeader
import org.berlinvegan.app.places.SelectedPlacePanel
import org.berlinvegan.app.places.SheetHandle
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.places_load_failed
import org.berlinvegan.app.search.RecentSearchesViewModel
import org.berlinvegan.app.search.SearchKind
import org.maplibre.compose.location.HeadingRequest
import org.maplibre.compose.location.rememberDefaultHeadingProvider
import org.maplibre.compose.location.rememberLocationState

/** The list appears over this distance at the bottom, and the map disappears over it at the top. */
private val FadeDistance = 64.dp

/** A few frames, in which the screen appears. */
private val MapStartDelay = 100.milliseconds

/** Without the keyboard, so the map does not move when it opens. The bar of the app is at the bottom. */
internal val mapInsets: WindowInsets
    @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)

/**
 * The map with the search on top. The list of the same places is a sheet that can be pulled over the map.
 * [isCovered] is true while another screen lies on top. [onOpenPlace] also gets whether the tapped card has a photo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    viewModel: PlacesViewModel,
    recentSearchesViewModel: RecentSearchesViewModel,
    now: LocalDateTime,
    isCovered: Boolean,
    onOpenPlace: (placeId: String, withPhoto: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val visiblePlaces = remember(state, viewModel.query, now) { state.visiblePlaces(viewModel.query, now) }
    val recentSearches by recentSearchesViewModel.searches.collectAsStateWithLifecycle()
    val rememberSearch = { recentSearchesViewModel.add(SearchKind.Map, viewModel.query) }
    val openPlace: (String) -> Unit = {
        rememberSearch()
        onOpenPlace(it, false)
    }
    val locationState = rememberLocationState(
        headingProvider = rememberDefaultHeadingProvider(),
        headingRequest = HeadingRequest { minimumInterval = HeadingInterval },
        // Saves power. The last position stays known.
        enabled = !isCovered,
    )
    val position = sortPosition(locationState)
    val insets = mapInsets
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val selectedPlace = visiblePlaces.find { it.id == state.selectedPlaceId }
    // True from the tap on the location button until the map has moved to the user.
    var isLocating by remember { mutableStateOf(false) }
    val locate = {
        isLocating = true
        locationState.requestPermissionIfPossible()
    }

    val scaffoldState = rememberBottomSheetScaffoldState()
    val sheetState = scaffoldState.bottomSheetState
    val isListOpen = sheetState.targetValue == SheetValue.Expanded
    var headerHeight by remember { mutableStateOf(0.dp) }
    var handleHeight by remember { mutableStateOf(0.dp) }
    var headingHeight by remember { mutableStateOf(0.dp) }
    val listHeaderHeight = handleHeight + headingHeight
    var panelHeight by remember { mutableStateOf(0.dp) }
    // In pixels from the top of the window.
    var sheetAreaTop by remember { mutableFloatStateOf(0f) }
    var sheetAreaBottom by remember { mutableFloatStateOf(0f) }
    var listTop by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    // Zero until the first layout. The sheet starts with its height, only later changes are animated.
    val peekHeight = if (listHeaderHeight == 0.dp && panelHeight == 0.dp) {
        0.dp
    } else {
        animateDpAsState(if (selectedPlace == null) listHeaderHeight else panelHeight).value
    }

    // The sheet shows either the list or the selected place.
    LaunchedEffect(isListOpen) {
        if (isListOpen) viewModel.onPlaceSelected(null)
    }
    // The map stays below the other screens. Without this, the keyboard would stay on top of them.
    // Not while this screen is built below another one, because that would take the focus from the search there.
    if (!isCovered) DisposableEffect(Unit) { onDispose { focusManager.clearFocus() } }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = !isCovered && (isListOpen || selectedPlace != null),
        onBackCompleted = {
            if (isListOpen) scope.launch { sheetState.partialExpand() } else viewModel.onPlaceSelected(null)
        },
    )

    // Starting the map takes time and data, so it waits until the user has opened this screen and sees it.
    var isMapStarted by remember { mutableStateOf(false) }
    LaunchedEffect(isCovered) {
        if (!isCovered) {
            delay(MapStartDelay)
            isMapStarted = true
        }
    }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (isMapStarted) {
            PlacesMap(
                places = visiblePlaces,
                selectedPlace = selectedPlace,
                onPlaceSelected = {
                    isLocating = false
                    focusManager.clearFocus()
                    viewModel.onPlaceSelected(it)
                },
                onOpenPlace = openPlace,
                locationState = locationState,
                centerOnUser = isLocating,
                onCenteredOnUser = { isLocating = false },
                contentPadding = insets.asPaddingValues(),
                headerHeight = headerHeight,
                sheetHeight = peekHeight,
                panelHeight = panelHeight,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Hides the map behind the search when the list reaches it.
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer {
                    val gap = listTop - listHeaderHeight.toPx() - sheetAreaTop
                    alpha = (1 - gap / FadeDistance.toPx()).coerceIn(0f, 1f)
                }
                .background(MaterialTheme.colorScheme.background)
                // Keeps taps between the filters away from the hidden map.
                .then(if (isListOpen) Modifier.pointerInput(Unit) {} else Modifier),
        )
        if (state.loadState == LoadState.Loading && state.places.isEmpty()) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        }
        Column(Modifier.windowInsetsPadding(insets)) {
            Column(
                Modifier.onSizeChanged { headerHeight = with(density) { it.height.toDp() } }.padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchHeader(
                    viewModel = viewModel,
                    state = state,
                    resultCount = visiblePlaces.size,
                    today = now.date,
                    recentSearches = recentSearches[SearchKind.Map].orEmpty(),
                    onClearRecentSearches = { recentSearchesViewModel.clear(SearchKind.Map) },
                    onSearch = {
                        rememberSearch()
                        scope.launch { sheetState.expand() }
                    },
                )
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.loadState == LoadState.Failed && state.places.isEmpty()) {
                        LoadFailedCard(Res.string.places_load_failed, viewModel::load)
                    }
                    if (isLocating) LocationProblemCard(locationState)
                }
            }
            // The space below the search. The open list fills it.
            BottomSheetScaffold(
                // Without its height, the location button would be at the bottom for a moment.
                modifier = Modifier.alpha(if (peekHeight == 0.dp) 0f else 1f),
                scaffoldState = scaffoldState,
                sheetPeekHeight = peekHeight,
                sheetSwipeEnabled = selectedPlace == null,
                sheetContainerColor = MaterialTheme.colorScheme.background,
                sheetShadowElevation = 8.dp,
                containerColor = Color.Transparent,
                sheetDragHandle = if (selectedPlace == null) {
                    {
                        SheetHandle(Modifier.onSizeChanged { handleHeight = with(density) { it.height.toDp() } })
                    }
                } else {
                    null
                },
                sheetContent = {
                    if (selectedPlace == null) {
                        PlacesListHeading(
                            count = visiblePlaces.size,
                            isSortedByDistance = position != null,
                            onSortByDistance = locate,
                            modifier = Modifier
                                .onSizeChanged { headingHeight = with(density) { it.height.toDp() } }
                                .pointerInput(sheetState) {
                                    detectTapGestures {
                                        scope.launch {
                                            if (sheetState.currentValue == SheetValue.Expanded) {
                                                sheetState.partialExpand()
                                            } else {
                                                sheetState.expand()
                                            }
                                        }
                                    }
                                }
                                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        )
                        PlacesList(
                            viewModel = viewModel,
                            state = state,
                            visiblePlaces = visiblePlaces,
                            position = position,
                            now = now,
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            onOpenPlace = {
                                rememberSearch()
                                onOpenPlace(it.id, it.photos.isNotEmpty())
                            },
                            // Invisible while the list is closed, otherwise a cut line of text shows at the bottom.
                            // This also counts while the sheet still shrinks after a selected place.
                            modifier = Modifier
                                .onGloballyPositioned { listTop = it.positionInWindow().y }
                                .graphicsLayer {
                                    val closedTop = sheetAreaBottom - (peekHeight - listHeaderHeight).toPx()
                                    val pulled = closedTop - listTop
                                    alpha = (pulled / FadeDistance.toPx()).coerceIn(0f, 1f)
                                },
                        )
                    } else {
                        SelectedPlacePanel(
                            place = selectedPlace,
                            distance = position?.distanceTo(selectedPlace.coordinates),
                            now = now,
                            isFavorite = selectedPlace.id in state.favorites,
                            onToggleFavorite = { viewModel.onFavoriteToggled(selectedPlace.id) },
                            onOpen = { openPlace(selectedPlace.id) },
                            onClose = { viewModel.onPlaceSelected(null) },
                            modifier = Modifier
                                .onSizeChanged { panelHeight = with(density) { it.height.toDp() } },
                        )
                        Spacer(Modifier.fillMaxSize())
                    }
                },
            ) { sheetPadding ->
                Box(
                    Modifier.fillMaxSize()
                        .onGloballyPositioned {
                            sheetAreaTop = it.positionInWindow().y
                            sheetAreaBottom = sheetAreaTop + it.size.height
                        }
                        .padding(sheetPadding)
                        .padding(end = 16.dp, bottom = 48.dp),
                ) {
                    LocationButton(
                        isWaiting = isLocating && locationState.isWaitingForPosition,
                        onClick = locate,
                        modifier = Modifier.align(Alignment.BottomEnd),
                    )
                }
            }
        }
    }
}
