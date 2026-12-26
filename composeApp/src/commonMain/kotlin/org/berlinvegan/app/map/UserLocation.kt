package org.berlinvegan.app.map

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.berlinvegan.app.MessageCard
import org.berlinvegan.app.raised
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.center_on_location
import org.berlinvegan.app.resources.location_denied
import org.berlinvegan.app.resources.location_off
import org.berlinvegan.app.resources.my_location
import org.berlinvegan.app.resources.open_settings
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.maplibre.compose.location.LocationPermission
import org.maplibre.compose.location.LocationState
import org.maplibre.compose.location.LocationTrackingStatus
import org.maplibre.compose.location.LocationUnavailableReason
import org.maplibre.compose.location.rememberSystemSettingsLauncher

internal val LocationState.isWaitingForPosition: Boolean
    get() = permission is LocationPermission.Granted && !isTurnedOff && lastLocation == null

/** Location is switched off for the whole device. */
private val LocationState.isTurnedOff: Boolean
    get() = (status as? LocationTrackingStatus.Unavailable)?.reason == LocationUnavailableReason.ServicesDisabled

/** Android does not show its question any more. Only the system settings can change that. */
private val LocationState.isDeniedForGood: Boolean
    get() = (permission as? LocationPermission.NotGranted)?.canRequest == false

internal fun LocationState.requestPermissionIfPossible() {
    if (permission !is LocationPermission.Granted && !isDeniedForGood) requestPermission()
}

@Composable
internal fun LocationButton(isWaiting: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SmallFloatingActionButton(
        onClick = onClick,
        modifier = modifier,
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

/** Explains why there is no position and leads to the right settings. Empty if nothing is wrong. */
@Composable
internal fun LocationProblemCard(state: LocationState) {
    val settings = rememberSystemSettingsLauncher()
    val openSettings = stringResource(Res.string.open_settings)
    when {
        state.isDeniedForGood ->
            MessageCard(
                message = stringResource(Res.string.location_denied),
                action = openSettings,
                onAction = { settings.openApplicationSettings() },
            )
        state.isTurnedOff ->
            MessageCard(
                message = stringResource(Res.string.location_off),
                action = openSettings,
                onAction = { settings.openLocationServicesSettings() },
            )
    }
}
