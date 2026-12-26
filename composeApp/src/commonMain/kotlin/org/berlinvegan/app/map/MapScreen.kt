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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.LoadFailedCard
import org.berlinvegan.app.places.Coordinates
import org.berlinvegan.app.places.PlacesList
import org.berlinvegan.app.places.PlacesListHeading
import org.berlinvegan.app.places.PlacesUiState
import org.berlinvegan.app.places.PlacesViewModel
import org.berlinvegan.app.places.SearchHeader
import org.berlinvegan.app.places.SelectedPlacePanel
import org.berlinvegan.app.places.SheetHandle
import org.maplibre.compose.location.HeadingRequest
import org.maplibre.compose.location.LocationState
import org.maplibre.compose.location.rememberDefaultHeadingProvider
import org.maplibre.compose.location.rememberLocationState

/** The list appears over this distance at the bottom, and the map disappears over it at the top. */
private val FadeDistance = 64.dp

/** The list is sorted again only after this distance, so it does not move while the user reads it. */
private const val SORT_AGAIN_METERS = 50.0

/** Without the keyboard, so the map does not move when it opens. */
internal val mapInsets: WindowInsets
    @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)

/**
 * The map with the search on top. The list of the same places is a sheet that can be pulled over the map.
 * [isCovered] is true while another screen lies on top.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    viewModel: PlacesViewModel,
    state: PlacesUiState,
    now: LocalDateTime,
    isCovered: Boolean,
    onOpenPlace: (String) -> Unit,
) {
    val visiblePlaces = remember(state, viewModel.query, now) { state.visiblePlaces(viewModel.query, now) }
    val locationState = rememberLocationState(
        headingProvider = rememberDefaultHeadingProvider(),
        headingRequest = HeadingRequest { minimumInterval = HeadingInterval },
        // Saves power. The last position stays known.
        enabled = !isCovered,
    )
    val position = sortPosition(locationState)
    val insets = mapInsets
    val bottomInset = insets.asPaddingValues().calculateBottomPadding()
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
    val peekHeight by animateDpAsState(
        if (selectedPlace == null) listHeaderHeight + bottomInset else panelHeight,
    )

    // The sheet shows either the list or the selected place.
    LaunchedEffect(isListOpen) {
        if (isListOpen) viewModel.onPlaceSelected(null)
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = !isCovered && (isListOpen || selectedPlace != null),
        onBackCompleted = {
            if (isListOpen) scope.launch { sheetState.partialExpand() } else viewModel.onPlaceSelected(null)
        },
    )

    // Hides the covered map from screen readers.
    Box(Modifier.fillMaxSize().then(if (isCovered) Modifier.clearAndSetSemantics {} else Modifier)) {
        PlacesMap(
            places = visiblePlaces,
            selectedPlace = selectedPlace,
            onPlaceSelected = {
                isLocating = false
                focusManager.clearFocus()
                viewModel.onPlaceSelected(it)
            },
            onOpenPlace = onOpenPlace,
            locationState = locationState,
            centerOnUser = isLocating,
            onCenteredOnUser = { isLocating = false },
            contentPadding = insets.asPaddingValues(),
            headerHeight = headerHeight,
            sheetHeight = (peekHeight - bottomInset).coerceAtLeast(0.dp),
            panelHeight = panelHeight,
            modifier = Modifier.fillMaxSize(),
        )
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
        if (state.isLoading && state.places.isEmpty()) CircularProgressIndicator(Modifier.align(Alignment.Center))
        Column(Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))) {
            Column(
                Modifier.onSizeChanged { headerHeight = with(density) { it.height.toDp() } }.padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchHeader(
                    viewModel = viewModel,
                    state = state,
                    resultCount = visiblePlaces.size,
                    onSearch = { scope.launch { sheetState.expand() } },
                )
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.loadFailed && state.places.isEmpty()) LoadFailedCard(onRetry = viewModel::load)
                    if (isLocating) LocationProblemCard(locationState)
                }
            }
            // The space below the search. The open list fills it.
            BottomSheetScaffold(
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
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                bottom = bottomInset + 16.dp,
                            ),
                            onOpenPlace = onOpenPlace,
                            // Invisible while the list is closed, otherwise a cut line of text shows at the bottom.
                            modifier = Modifier
                                .onGloballyPositioned { listTop = it.positionInWindow().y }
                                .graphicsLayer {
                                    val pulled = sheetAreaBottom - bottomInset.toPx() - listTop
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
                            onOpen = { onOpenPlace(selectedPlace.id) },
                            onClose = { viewModel.onPlaceSelected(null) },
                            modifier = Modifier
                                .onSizeChanged { panelHeight = with(density) { it.height.toDp() } }
                                .padding(bottom = bottomInset),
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

@Composable
private fun sortPosition(locationState: LocationState): Coordinates? {
    val current = locationState.lastLocation?.position?.let { Coordinates(it.latitude, it.longitude) }
    var used by remember { mutableStateOf(current) }
    LaunchedEffect(current) {
        val previous = used
        if (current != null && (previous == null || previous.distanceTo(current) > SORT_AGAIN_METERS)) used = current
    }
    return used
}
