package org.berlinvegan.app.map

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.time.Duration.Companion.seconds
import org.berlinvegan.app.MessageCard
import org.berlinvegan.app.WithTooltip
import org.berlinvegan.app.places.Coordinates
import org.berlinvegan.app.raised
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.center_on_location
import org.berlinvegan.app.resources.location_denied
import org.berlinvegan.app.resources.location_off
import org.berlinvegan.app.resources.my_location
import org.berlinvegan.app.resources.open_settings
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.maplibre.compose.location.LocationAccuracy
import org.maplibre.compose.location.LocationPermission
import org.maplibre.compose.location.LocationRequest
import org.maplibre.compose.location.LocationState
import org.maplibre.compose.location.LocationTrackingStatus
import org.maplibre.compose.location.LocationUnavailableReason
import org.maplibre.compose.location.rememberLocationState
import org.maplibre.compose.location.rememberSystemSettingsLauncher
import org.maplibre.spatialk.units.extensions.meters

internal val LocationState.isWaitingForPosition: Boolean
    get() = isPermitted && !isTurnedOff && lastLocation == null

internal val LocationState.isPermitted: Boolean get() = permission is LocationPermission.Granted

/** Location is switched off for the whole device. */
private val LocationState.isTurnedOff: Boolean
    get() = (status as? LocationTrackingStatus.Unavailable)?.reason == LocationUnavailableReason.ServicesDisabled

/** Android does not show its question any more. Only the system settings can change that. */
private val LocationState.isDeniedForGood: Boolean
    get() = (permission as? LocationPermission.NotGranted)?.canRequest == false

/** Nobody has said no yet, as far as Android tells. After two times "no" and a new start, it does not tell. */
internal val LocationState.isPermissionOpen: Boolean
    get() = when (val permission = permission) {
        is LocationPermission.NotDetermined -> true
        is LocationPermission.NotGranted -> permission.canRequest != false && !permission.shouldShowRationale
        else -> false
    }

internal val LocationState.hasProblem: Boolean get() = isDeniedForGood || isTurnedOff

internal fun LocationState.requestPermissionIfPossible() {
    if (permission !is LocationPermission.Granted && !isDeniedForGood) requestPermission()
}

@Composable
internal fun LocationButton(isWaiting: Boolean, onClick: () -> Unit) {
    WithTooltip(stringResource(Res.string.center_on_location)) {
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = MaterialTheme.colorScheme.raised,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            if (isWaiting) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Icon(painterResource(Res.drawable.my_location), stringResource(Res.string.center_on_location))
            }
        }
    }
}

/** Explains why there is no position and leads to the right settings if it can. Empty if nothing is wrong. */
@Composable
internal fun LocationProblemCard(state: LocationState) {
    val settings = rememberSystemSettingsLauncher()
    val openSettings = stringResource(Res.string.open_settings)
    when {
        state.isDeniedForGood ->
            MessageCard(
                message = stringResource(Res.string.location_denied),
                action = openSettings.takeIf { settings.canOpenApplicationSettings },
                onAction = { settings.openApplicationSettings() },
            )
        state.isTurnedOff ->
            MessageCard(
                message = stringResource(Res.string.location_off),
                action = openSettings.takeIf { settings.canOpenLocationServicesSettings },
                onAction = { settings.openLocationServicesSettings() },
            )
    }
}

/** The list is sorted again only after this distance, so it does not move while the user reads it. */
private const val SORT_AGAIN_METERS = 50.0

private val CoordinatesSaver = listSaver<Coordinates?, Double>(
    save = { if (it == null) emptyList() else listOf(it.latitude, it.longitude) },
    restore = { (latitude, longitude) -> Coordinates(latitude, longitude) },
)

/**
 * The position for lists, or null while it is unknown. It is saved, because a list that is sorted later than its
 * scroll position is restored would show another part.
 */
@Composable
internal fun sortPosition(locationState: LocationState): Coordinates? {
    val current = locationState.lastLocation?.position?.let { Coordinates(it.latitude, it.longitude) }
    var used by rememberSaveable(stateSaver = CoordinatesSaver) { mutableStateOf(current) }
    LaunchedEffect(current) {
        val previous = used
        if (current != null && (previous == null || previous.distanceTo(current) > SORT_AGAIN_METERS)) used = current
    }
    return used
}

/** Saves power compared to the blue dot on the map. */
private val RoughPosition = LocationRequest {
    accuracy = LocationAccuracy.Balanced
    minimumInterval = 10.seconds
    minimumDistance = SORT_AGAIN_METERS.meters
}

/** For pages without a map. It never asks for the permission on its own. */
@Composable
internal fun rememberRoughLocationState(): LocationState = rememberLocationState(request = RoughPosition)
