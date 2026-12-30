package org.berlinvegan.app.map

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import org.berlinvegan.app.WithTooltip
import org.berlinvegan.app.hasNoAnimations
import org.berlinvegan.app.isDark
import org.berlinvegan.app.places.Bounce
import org.berlinvegan.app.places.Place
import org.berlinvegan.app.places.VeganStatus
import org.berlinvegan.app.raised
import org.berlinvegan.app.resources.Res
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.expressions.ast.Expression
import org.maplibre.compose.expressions.dsl.asNumber
import org.maplibre.compose.expressions.dsl.asString
import org.maplibre.compose.expressions.dsl.case
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.convertToString
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.format
import org.maplibre.compose.expressions.dsl.image
import org.maplibre.compose.expressions.dsl.not
import org.maplibre.compose.expressions.dsl.span
import org.maplibre.compose.expressions.dsl.step
import org.maplibre.compose.expressions.dsl.switch
import org.maplibre.compose.expressions.value.ImageValue
import org.maplibre.compose.expressions.value.SymbolAnchor
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.LocationIndicatorDefaults
import org.maplibre.compose.layers.LocationIndicatorLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.location.LocationState
import org.maplibre.compose.map.LocalMapState
import org.maplibre.compose.map.MapEvent
import org.maplibre.compose.map.MapState
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.overlay.AttributionDefaults
import org.maplibre.compose.overlay.AttributionLinks
import org.maplibre.compose.overlay.CompassDefaults
import org.maplibre.compose.overlay.DisappearingCompassButton
import org.maplibre.compose.overlay.ExpandingAttributionButton
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.GeoJsonSource
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.style.TransitionOptions
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.Feature.Companion.containsProperty
import org.maplibre.spatialk.geojson.Feature.Companion.getStringProperty
import org.maplibre.spatialk.geojson.Geometry
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position

internal val BerlinCenter = Position(longitude = 13.405, latitude = 52.508)
private const val PLACES_LAYER = "places"
private const val GROUPS_LAYER = "place-groups"
private const val SELECTED_LAYER = "selected-place"
private const val SELECTED_PIN_SCALE = 1.5f
private const val USER_ZOOM = 14.0

/** The map needs a bit less to show a new symbol. */
private val SymbolFadeTime = 500.milliseconds

/** The map shows its picture some frames late. On a slow phone, they take longer than [SymbolFadeTime]. */
private const val FRAMES_UNTIL_MAP_SHOWS = 10

/** Smallest distance between a selected pin and what covers the map below it. */
private val PinMargin = 24.dp

/** The filters at the end of the header react to touches in 48 dp, but are only 32 dp high. */
private val ChipTouchMargin = 8.dp

/** Height of the button that names the sources of the map. */
internal val AttributionSize = 40.dp

/** OpenFreeMap leaves it to the app whether it appears here. The page about the map names it. */
private val OptionalSource = Regex("""<a [^>]*>OpenFreeMap</a>\s*""")

/** The shortest time that the guidelines of OpenStreetMap allow. */
private val AttributionTime = 5.seconds
private val UserLocationBlue = Color(0xFF1A73E8)

/** MapLibre sets this property on a group of pins. It holds the number of places in the group. */
private const val POINT_COUNT = "point_count"

@Composable
fun PlacesMap(
    places: List<Place>,
    selectedPlace: Place?,
    onPlaceSelected: (String?) -> Unit,
    onOpenPlace: (String) -> Unit,
    locationState: LocationState,
    centerOnUser: Boolean,
    onCenteredOnUser: () -> Unit,
    contentPadding: PaddingValues,
    headerHeight: Dp,
    coveredHeight: Dp,
    attributionPadding: PaddingValues,
    attributionLift: () -> Dp,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val style = if (colors.isDark) "map-style-dark.json" else "map-style-light.json"
    // Remembered, because getUri opens the file each time.
    val baseStyle = remember(style) { BaseStyle.Uri(Res.getUri("files/$style")) }
    val placesData = remember(places) { GeoJsonData.Features(places.toGeoJson()) }
    val growth = remember(selectedPlace?.id) { PinGrowth() }
    val selectedData = remember(selectedPlace, growth.isInMap) {
        GeoJsonData.Features(listOfNotNull(selectedPlace.takeIf { growth.isInMap }).toGeoJson())
    }

    // The map reports a tap about 300 ms late. If a pin was hit, the map may already have moved by then.
    var lastTapHitPin by remember { mutableStateOf(false) }
    val mapState = rememberMapState(
        baseStyle = baseStyle,
        initialCameraPosition = CameraPosition(center = BerlinCenter, zoom = 11.0),
    ) {
        PlaceLayers(placesData, colors, isGroupTap = { !lastTapHitPin })
        UserLocationLayer(locationState, centerOnUser, onCenteredOnUser)
        SelectedPlaceLayer(selectedData)
    }

    if (selectedPlace != null) LaunchedEffect(growth) { growth.run() }

    // The panel and the buttons above it would cover a pin near the bottom, so the pin moves to the center.
    LaunchedEffect(selectedPlace?.id, coveredHeight) {
        val pin = selectedPlace?.coordinates?.toPosition() ?: return@LaunchedEffect
        val mapHeight = mapState.viewport?.size?.height ?: return@LaunchedEffect
        val pinTip = mapState.screenLocationFromPosition(pin)?.y ?: return@LaunchedEffect
        if (mapHeight - pinTip < coveredHeight + PinMargin) mapState.moveCamera(center = pin)
    }

    MaplibreMap(
        modifier = modifier.blurredTop(
            height = contentPadding.calculateTopPadding() + headerHeight - ChipTouchMargin,
            tint = colors.background.copy(alpha = 0.3f),
        ),
        state = mapState,
        uiOptions = DrawnByCompose,
        viewportInsets = contentPadding,
        interactions = MapInteractions {
            callbacks {
                click {
                    onUnhandled {
                        if (!lastTapHitPin) onPlaceSelected(null)
                        ClickResult.Consume
                    }
                }
            }
        },
        overlay = {
            MapCover(mapState)
            if (selectedPlace != null && growth.isAboveMap) {
                GrowingPin(
                    status = selectedPlace.veganStatus,
                    scale = { growth.scale.value },
                    modifier = Modifier.placedAt(selectedPlace.coordinates.toPosition(), Alignment.BottomCenter),
                )
            }
            // Below the map controls, so a tap on a control does not reach a pin behind it.
            PlaceTapArea(
                mapState = mapState,
                selectedId = selectedPlace?.id,
                onTap = { hitPin -> lastTapHitPin = hitPin },
                onPlaceSelected = onPlaceSelected,
                onOpenPlace = onOpenPlace,
            )
            // Not the default controls, because the search and the buttons would cover them.
            Box(Modifier.fillMaxSize().padding(contentPadding).padding(attributionPadding)) {
                MapAttribution(
                    Modifier.align(Alignment.BottomEnd).offset { IntOffset(0, -attributionLift().roundToPx()) },
                )
            }
            Box(
                Modifier.fillMaxSize()
                    .padding(contentPadding)
                    .padding(top = headerHeight, end = 16.dp),
            ) {
                WithTooltip(CompassDefaults.contentDescription(), Modifier.align(Alignment.TopEnd)) {
                    DisappearingCompassButton()
                }
            }
        },
    )
}

/**
 * Lets a selected pin spring to its size. The map changes the size of its own symbols only a few times per second, so
 * a picture above the map does it. Then the map takes over, because its pin sticks better to the ground while it moves.
 */
private class PinGrowth {
    val scale = Animatable(1f)
    var isInMap by mutableStateOf(false)
        private set
    var isAboveMap by mutableStateOf(true)
        private set

    suspend fun run() {
        scale.animateTo(SELECTED_PIN_SCALE, Bounce)
        isInMap = true
        delay(SymbolFadeTime)
        repeat(FRAMES_UNTIL_MAP_SHOWS) { withFrameNanos {} }
        isAboveMap = false
    }
}

@Composable
private fun GrowingPin(status: VeganStatus, scale: () -> Float, modifier: Modifier) {
    Image(
        painter = rememberVectorPainter(remember(status) { pinIcon(status) }),
        contentDescription = null,
        modifier = modifier.graphicsLayer {
            transformOrigin = TransformOrigin(0.5f, 1f)
            scaleX = scale()
            scaleY = scale()
        },
    )
}

/** Hides the map until its first frame. Before that, its area is black for a moment. */
@Composable
private fun MapCover(mapState: MapState) {
    var isMapDrawn by remember(mapState) { mutableStateOf(false) }
    LaunchedEffect(mapState) {
        mapState.events.first { it is MapEvent.FrameRendered }
        isMapDrawn = true
    }
    AnimatedVisibility(visible = !isMapDrawn, exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
    }
}

/** Names the sources of the map. After a few seconds or a move of the map, only the button to show them stays. */
@Composable
private fun MapAttribution(modifier: Modifier) {
    var isTextVisible by remember { mutableStateOf(false) }
    // MapLibre always uses dark text on white.
    val style = AttributionDefaults.expandedStyle().copy(
        containerColor = MaterialTheme.colorScheme.raised,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )
    ExpandingAttributionButton(
        modifier = modifier,
        toggleButton = { toggle ->
            LaunchedEffect(Unit) {
                delay(AttributionTime)
                if (isTextVisible) toggle()
            }
            val label = AttributionDefaults.contentDescription()
            WithTooltip(label) {
                // As large as the location button above it. Compose still reacts to touches in 48 dp.
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides AttributionSize) {
                    IconButton(onClick = toggle, modifier = Modifier.size(AttributionSize)) {
                        Icon(AttributionDefaults.icon(), label, tint = style.contentColor)
                    }
                }
            }
        },
        expandedContent = { sources, textStyle ->
            DisposableEffect(Unit) {
                isTextVisible = true
                onDispose { isTextVisible = false }
            }
            // The last argument lets the text break into lines. Otherwise, a narrow phone cuts off its end.
            AttributionLinks(
                sources.map { it.replace(OptionalSource, "") },
                Modifier, textStyle, AttributionDefaults.LinkStyles, 8.dp, true,
            )
        },
        expandedStyle = style,
        // Keeps the background, so the button stands out from the map.
        collapsedStyle = style,
    )
}

/**
 * Selects a pin as soon as the finger lifts. Another tap on the selected pin opens the place.
 *
 * The click callbacks of the map come about 300 ms later because the map first waits for a double tap.
 * Touches still reach the map, so its gestures work.
 */
@Composable
private fun PlaceTapArea(
    mapState: MapState,
    selectedId: String?,
    onTap: (hitPin: Boolean) -> Unit,
    onPlaceSelected: (String?) -> Unit,
    onOpenPlace: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val currentOnPinTap by rememberUpdatedState { id: String, isDoubleTap: Boolean ->
        when {
            id != selectedId -> onPlaceSelected(id)
            // A double tap zooms in. Its second tap must not open the place that the first one selected.
            !isDoubleTap -> onOpenPlace(id)
        }
    }
    Box(
        Modifier.fillMaxSize().pointerInput(mapState) {
            var lastTapMillis = 0L
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation() }
                if (up != null && (up.position - down.position).getDistance() <= viewConfiguration.touchSlop) {
                    val offset = DpOffset(up.position.x.toDp(), up.position.y.toDp())
                    val isDoubleTap = down.uptimeMillis - lastTapMillis < viewConfiguration.doubleTapTimeoutMillis
                    lastTapMillis = up.uptimeMillis
                    scope.launch {
                        val id = mapState.placeIdAt(offset)
                        onTap(id != null)
                        if (id != null) currentOnPinTap(id, isDoubleTap)
                    }
                }
            }
        },
    )
}

/** The place whose pin is at [offset]. Null if there is no pin or if a group is there. */
private suspend fun MapState.placeIdAt(offset: DpOffset): String? {
    // The selected pin is larger than the others and lies on top of pins and groups.
    val features = queryRenderedFeatures(offset, setOf(SELECTED_LAYER))
        .ifEmpty { queryRenderedFeatures(offset, setOf(PLACES_LAYER, GROUPS_LAYER)) }
    if (features.any { it.containsProperty(POINT_COUNT) }) return null
    return features.firstOrNull()?.getStringProperty(PLACE_ID)
}

/** Single pins, and a circle with a number where pins would overlap. */
@Composable
private fun PlaceLayers(places: GeoJsonData, colors: ColorScheme, isGroupTap: () -> Boolean) {
    val mapState = checkNotNull(LocalMapState.current)
    val scope = rememberCoroutineScope()
    val source = rememberGeoJsonSource(places) {
        cluster = true
        clusterRadius = 44
        clusterMaxZoom = 14
    }
    val isGroup = feature.has(POINT_COUNT)

    SymbolLayer(
        id = PLACES_LAYER,
        source = source,
        filter = !isGroup,
        iconImage = pinImage(),
        iconAnchor = const(SymbolAnchor.Bottom),
        iconAllowOverlap = const(true),
        // The name only appears where it covers neither another name nor another pin.
        textField = format(span(feature[PLACE_NAME].asString())),
        textOptional = const(true),
        textFont = const(listOf("Noto Sans Bold")),
        textSize = const(12.sp),
        textColor = const(colors.onSurface),
        textHaloColor = const(colors.background),
        textHaloWidth = const(1.5.dp),
        textAnchor = const(SymbolAnchor.Top),
        // PlaceTapArea has already selected the place. Without this, the map would report a tap on nothing.
        onClick = { ClickResult.Consume },
    )
    CircleLayer(
        id = GROUPS_LAYER,
        source = source,
        filter = isGroup,
        radius = step(feature[POINT_COUNT].asNumber(), const(18.dp), 10 to const(22.dp), 30 to const(27.dp)),
        color = const(colors.primary),
        strokeColor = const(colors.raised),
        strokeWidth = const(2.dp),
        onClick = { features ->
            if (isGroupTap()) scope.launch { mapState.zoomIntoGroup(source, features.first()) }
            ClickResult.Consume
        },
    )
    SymbolLayer(
        id = "place-group-counts",
        source = source,
        filter = isGroup,
        textField = format(span(feature[POINT_COUNT].convertToString())),
        textFont = const(listOf("Noto Sans Bold")),
        textSize = const(14.sp),
        textColor = const(colors.onPrimary),
        textAllowOverlap = const(true),
        // About the size of the circle, so it does not cover the name of a place.
        textPadding = const(12.dp),
    )
}

/**
 * The usual blue dot with a cone in the viewing direction. If [center] is set, the map moves there as
 * soon as the position is known.
 */
@Composable
private fun UserLocationLayer(state: LocationState, center: Boolean, onCentered: () -> Unit) {
    val mapState = checkNotNull(LocalMapState.current)
    val scope = rememberCoroutineScope()
    val position = state.lastLocation?.position
    val heading by state.visibleHeading()

    LocationIndicatorLayer(
        id = "user-location",
        location = position,
        accuracyRadius = state.lastLocation?.horizontalAccuracy,
        bearing = heading?.viewingDirection(screenRotation()),
        bearingAccuracy = heading?.coneAngle(),
        accuracyRadiusColor = UserLocationBlue.copy(alpha = 0.15f),
        accuracyRadiusBorderColor = UserLocationBlue.copy(alpha = 0.4f),
        topImage = LocationIndicatorDefaults.topImage(color = UserLocationBlue),
        bearingAccuracyColor = const(UserLocationBlue.copy(alpha = 0.5f)),
        // The cone is enough, no extra arrow at the dot.
        bearingImage = null,
        bearingTransition = TransitionOptions(duration = HeadingInterval * 2),
    )

    LaunchedEffect(center, position != null) {
        if (center && position != null) {
            onCentered()
            // Outlives this effect, which ends when the caller resets the flag.
            scope.launch { mapState.moveCamera(position, USER_ZOOM) }
        }
    }
}

/** Has its own source, so the selected pin stays visible when its neighbors are grouped. */
@Composable
private fun SelectedPlaceLayer(selectedPlace: GeoJsonData) {
    SymbolLayer(
        id = SELECTED_LAYER,
        source = rememberGeoJsonSource(selectedPlace),
        iconImage = pinImage(),
        iconSize = const(SELECTED_PIN_SCALE),
        iconAnchor = const(SymbolAnchor.Bottom),
        iconAllowOverlap = const(true),
        iconIgnorePlacement = const(true),
        // PlaceTapArea has already handled the tap. Without this, it would also reach a group below.
        onClick = { ClickResult.Consume },
    )
}

/** The pin that matches the vegan status of a place. */
@Composable
private fun pinImage(): Expression<ImageValue> {
    val fullyVegan = image(rememberVectorPainter(remember { pinIcon(VeganStatus.FullyVegan) }))
    val vegetarian = image(rememberVectorPainter(remember { pinIcon(VeganStatus.Vegetarian) }))
    val omnivore = image(rememberVectorPainter(remember { pinIcon(VeganStatus.Omnivore) }))
    return switch(
        feature[PLACE_VEGAN_STATUS].asString(),
        case(VeganStatus.FullyVegan.name, fullyVegan),
        case(VeganStatus.Vegetarian.name, vegetarian),
        fallback = omnivore,
    )
}

/** Moves the camera to the zoom level at which the group splits. */
private suspend fun MapState.zoomIntoGroup(source: GeoJsonSource, group: Feature<Geometry, JsonObject?>) {
    val handle = style.sources[source] ?: return
    val zoom = handle.getClusterExpansionZoom(group) ?: return
    val center = (group.geometry as? Point)?.coordinates ?: return
    moveCamera(center, zoom)
}

/** The map does not know whether the user has switched off animations. Without them, it jumps. */
private suspend fun MapState.moveCamera(center: Position, zoom: Double? = null) {
    if (currentCoroutineContext().hasNoAnimations) {
        setCameraPosition(cameraPosition.copy(center = center, zoom = zoom ?: cameraPosition.zoom))
    } else {
        animateCamera(CameraUpdate(center = center, zoom = zoom))
    }
}
