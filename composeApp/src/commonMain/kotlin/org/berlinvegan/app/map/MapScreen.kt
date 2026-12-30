package org.berlinvegan.app.map

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.Link
import org.berlinvegan.app.LoadFailedCard
import org.berlinvegan.app.LoadState
import org.berlinvegan.app.SidePadding
import org.berlinvegan.app.open
import org.berlinvegan.app.places.Place
import org.berlinvegan.app.places.PlacesList
import org.berlinvegan.app.places.PlacesViewModel
import org.berlinvegan.app.places.RollingCount
import org.berlinvegan.app.places.SearchHeader
import org.berlinvegan.app.places.SelectedPlacePanel
import org.berlinvegan.app.places.rememberPlacesListState
import org.berlinvegan.app.rememberNoAppMessage
import org.berlinvegan.app.rememberUriHandler
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.format_list_bulleted
import org.berlinvegan.app.resources.map
import org.berlinvegan.app.resources.place_count
import org.berlinvegan.app.resources.places_load_failed
import org.berlinvegan.app.resources.tab_map
import org.berlinvegan.app.resources.view_list
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.maplibre.compose.location.HeadingRequest
import org.maplibre.compose.location.rememberDefaultHeadingProvider
import org.maplibre.compose.location.rememberLocationState

/** A few frames, in which the screen appears. */
private val MapStartDelay = 100.milliseconds

/** Without the keyboard, so the map does not move when it opens. The bar of the app is at the bottom. */
internal val mapInsets: WindowInsets
    @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)

/**
 * The map with the search on top. A button changes between the map and a list of the same places.
 * [isCovered] is true while another screen lies on top.
 */
@Composable
fun MapScreen(
    viewModel: PlacesViewModel,
    now: LocalDateTime,
    isCovered: Boolean,
    onOpenPlace: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val visiblePlaces = remember(state, viewModel.query, now) { state.visiblePlaces(viewModel.query, now) }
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
    val selectedPlace = visiblePlaces.find { it.id == state.selectedPlaceId }
    // True from the tap on the location button until the map has moved to the user.
    var isLocating by remember { mutableStateOf(false) }
    val locate = {
        isLocating = true
        locationState.requestPermissionIfPossible()
    }

    var isListOpen by rememberSaveable { mutableStateOf(false) }
    val showList = { show: Boolean ->
        focusManager.clearFocus()
        isListOpen = show
        if (show) viewModel.onPlaceSelected(null)
    }
    // 0 while only the map is visible, 1 while the list covers it.
    val listOpenness = animateFloatAsState(if (isListOpen) 1f else 0f, ListSlide)
    val isListVisible by remember { derivedStateOf { isListOpen || listOpenness.value > 0f } }
    // Kept here, so the list is at the same position after a look at the map.
    val listState = rememberPlacesListState(viewModel.query, state, isSortedByDistance = position != null)
    val snackbar = remember { SnackbarHostState() }
    val links = rememberUriHandler(rememberNoAppMessage(snackbar))
    var headerHeight by remember { mutableStateOf(0.dp) }
    var listButtonWidth by remember { mutableStateOf(0.dp) }
    var controlsHeight by remember { mutableStateOf(0.dp) }
    var panelHeight by remember { mutableStateOf(0.dp) }
    // What the panel takes right now, also while it slides in or out.
    var visiblePanelHeight by remember { mutableStateOf(0.dp) }

    // The map stays below the other screens. Without this, the keyboard would stay on top of them.
    // Not while this screen is built below another one, because that would take the focus from the search there.
    if (!isCovered) DisposableEffect(Unit) { onDispose { focusManager.clearFocus() } }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = !isCovered && (isListOpen || selectedPlace != null),
        onBackCompleted = {
            if (isListOpen) showList(false) else viewModel.onPlaceSelected(null)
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
                onOpenPlace = onOpenPlace,
                locationState = locationState,
                centerOnUser = isLocating,
                onCenteredOnUser = { isLocating = false },
                contentPadding = insets.asPaddingValues(),
                headerHeight = headerHeight,
                coveredHeight = controlsHeight + panelHeight,
                // Next to the button for the list and below the one for the location.
                attributionPadding = PaddingValues(start = listButtonWidth + 32.dp, end = 20.dp, bottom = 16.dp),
                // Read while the map draws. Otherwise, a sliding panel would build this screen again for each frame.
                attributionLift = { visiblePanelHeight },
                // TalkBack would still find the map behind the list.
                modifier = Modifier.fillMaxSize()
                    .then(if (isListOpen) Modifier.clearAndSetSemantics {} else Modifier)
                    // Saves the work for the map and its blur while the list covers it.
                    .drawWithContent { if (listOpenness.value < 1f) drawContent() },
            )
        }
        // Hides the map, also behind the search. It stays there, so it keeps its position.
        if (isListVisible) {
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer {
                        val distance = 1 - listOpenness.value
                        translationY = size.height * distance
                        shape = RoundedCornerShape(ListCorner * (distance * 10).coerceAtMost(1f))
                        clip = true
                    }
                    .background(MaterialTheme.colorScheme.background)
                    // Keeps taps between the filters away from the hidden map.
                    .pointerInput(Unit) {},
            )
        }
        if (state.loadState == LoadState.Loading && state.places.isEmpty()) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        }
        Column(Modifier.windowInsetsPadding(insets)) {
            Column(
                Modifier.onSizeChanged { headerHeight = it.height.toDp(density) }.padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchHeader(
                    viewModel = viewModel,
                    state = state,
                    resultCount = visiblePlaces.size,
                    today = now.date,
                )
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.loadState == LoadState.Failed && state.places.isEmpty()) {
                        LoadFailedCard(Res.string.places_load_failed, viewModel::load)
                    }
                    if (isLocating) LocationProblemCard(locationState)
                }
            }
            // The space below the search.
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (isListVisible) {
                    PlacesList(
                        viewModel = viewModel,
                        state = state,
                        visiblePlaces = visiblePlaces,
                        position = position,
                        now = now,
                        listState = listState,
                        openness = { listOpenness.value },
                        contentPadding = PaddingValues(
                            start = SidePadding, end = SidePadding, top = 16.dp, bottom = controlsHeight,
                        ),
                        onSortByDistance = locate,
                        onOpenPlace = onOpenPlace,
                        onSuggestPlace = { links.open(Link.ReportPlace) },
                    )
                }
                Column(
                    Modifier.align(Alignment.BottomCenter),
                ) {
                    SnackbarHost(snackbar)
                    Row(
                        Modifier.fillMaxWidth()
                            .onSizeChanged { controlsHeight = it.height.toDp(density) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Box(Modifier.onSizeChanged { listButtonWidth = it.width.toDp(density) }) {
                            MapOrListButton(visiblePlaces.size, isListOpen, onClick = { showList(!isListOpen) })
                        }
                        if (!isListOpen) {
                            // Leaves space for the sources of the map, which PlacesMap shows.
                            Box(Modifier.padding(bottom = AttributionSize + 8.dp)) {
                                LocationButton(
                                    isWaiting = isLocating && locationState.isWaitingForPosition,
                                    onClick = locate,
                                )
                            }
                        }
                    }
                    Box(Modifier.onSizeChanged { visiblePanelHeight = it.height.toDp(density) }) {
                        if (!isListOpen) {
                            SlidingPanel(selectedPlace) { place ->
                                SelectedPlacePanel(
                                    place = place,
                                    distance = position?.distanceTo(place.coordinates),
                                    now = now,
                                    isFavorite = place.id in state.favorites,
                                    onToggleFavorite = { viewModel.onFavoriteToggled(place.id) },
                                    onOpen = { onOpenPlace(place.id) },
                                    onClose = { viewModel.onPlaceSelected(null) },
                                    modifier = Modifier
                                        .onSizeChanged { panelHeight = it.height.toDp(density) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Int.toDp(density: Density): Dp = with(density) { toDp() }

/** Takes about 250 ms and comes to rest without a bounce. */
private val ListSlide = spring<Float>(stiffness = 700f)

/** The corners at the top of the list while it slides over the map. */
private val ListCorner = 28.dp

/** The number of places is the same in both views. The icon shows the view that a tap opens. */
@Composable
private fun MapOrListButton(count: Int, isListOpen: Boolean, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        // The shape of the location button on the other side. Its color would not stand out from the cards of the list.
        shape = FloatingActionButtonDefaults.smallShape,
        elevation = ButtonDefaults.filledTonalButtonElevation(defaultElevation = 6.dp),
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
    ) {
        Icon(
            painterResource(if (isListOpen) Res.drawable.map else Res.drawable.format_list_bulleted),
            // The number of places alone does not say what the button does.
            stringResource(if (isListOpen) Res.string.tab_map else Res.string.view_list),
            Modifier.size(ButtonDefaults.IconSize),
        )
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        RollingCount(pluralStringResource(Res.plurals.place_count, count, count), count)
    }
}

/** Slides up from the bottom while there is a [place], and down with the last one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlidingPanel(place: Place?, content: @Composable (Place) -> Unit) {
    var lastPlace by remember { mutableStateOf(place) }
    if (place != null) lastPlace = place
    AnimatedVisibility(
        visible = place != null,
        enter = expandVertically(expandFrom = Alignment.Top),
        exit = shrinkVertically(shrinkTowards = Alignment.Top),
    ) {
        Surface(
            Modifier.fillMaxWidth(),
            shape = BottomSheetDefaults.ExpandedShape,
            color = MaterialTheme.colorScheme.background,
            shadowElevation = 8.dp,
        ) {
            lastPlace?.let { content(it) }
        }
    }
}
