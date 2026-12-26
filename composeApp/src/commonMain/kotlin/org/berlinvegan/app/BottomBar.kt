package org.berlinvegan.app

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.event
import org.berlinvegan.app.resources.map
import org.berlinvegan.app.resources.tab_events
import org.berlinvegan.app.resources.tab_map
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Switches between the sections of the app. */
@Composable
internal fun BottomBar(showsEvents: Boolean, onOpenMap: () -> Unit, onOpenEvents: () -> Unit) {
    NavigationBar {
        Item(Res.drawable.map, Res.string.tab_map, !showsEvents, onOpenMap)
        Item(Res.drawable.event, Res.string.tab_events, showsEvents, onOpenEvents)
    }
}

@Composable
private fun RowScope.Item(icon: DrawableResource, label: StringResource, selected: Boolean, onClick: () -> Unit) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(painterResource(icon), contentDescription = null) },
        label = { Text(stringResource(label)) },
    )
}
