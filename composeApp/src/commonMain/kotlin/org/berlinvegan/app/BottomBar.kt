package org.berlinvegan.app

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.event
import org.berlinvegan.app.resources.home
import org.berlinvegan.app.resources.map
import org.berlinvegan.app.resources.menu_book
import org.berlinvegan.app.resources.more_horiz
import org.berlinvegan.app.resources.tab_events
import org.berlinvegan.app.resources.tab_home
import org.berlinvegan.app.resources.tab_magazine
import org.berlinvegan.app.resources.tab_map
import org.berlinvegan.app.resources.tab_more
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal enum class Section(val icon: DrawableResource, val label: StringResource) {
    Home(Res.drawable.home, Res.string.tab_home),
    Map(Res.drawable.map, Res.string.tab_map),
    Events(Res.drawable.event, Res.string.tab_events),
    Magazine(Res.drawable.menu_book, Res.string.tab_magazine),
    More(Res.drawable.more_horiz, Res.string.tab_more),
}

/** Switches between the sections of the app. [onSelectAgain] is called for a tap on the [current] one. */
@Composable
internal fun BottomBar(current: Section, onSelect: (Section) -> Unit, onSelectAgain: () -> Unit = {}) {
    NavigationBar {
        Section.entries.forEach { section ->
            NavigationBarItem(
                selected = section == current,
                onClick = { if (section == current) onSelectAgain() else onSelect(section) },
                icon = { Icon(painterResource(section.icon), contentDescription = null) },
                label = { Text(stringResource(section.label)) },
            )
        }
    }
}

/** For a tap on the section that is already open. Without an animation, which would stutter in a long list. */
internal fun LazyListState.jumpToTop() = requestScrollToItem(0)
