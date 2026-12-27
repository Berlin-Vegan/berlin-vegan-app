package org.berlinvegan.app

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.event
import org.berlinvegan.app.resources.event_filled
import org.berlinvegan.app.resources.home
import org.berlinvegan.app.resources.home_filled
import org.berlinvegan.app.resources.map
import org.berlinvegan.app.resources.map_filled
import org.berlinvegan.app.resources.menu_book
import org.berlinvegan.app.resources.menu_book_filled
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

/** The sections of the app. The current one shows its [selectedIcon], which is filled. */
internal enum class Section(val icon: DrawableResource, val selectedIcon: DrawableResource, val label: StringResource) {
    Home(Res.drawable.home, Res.drawable.home_filled, Res.string.tab_home),
    Map(Res.drawable.map, Res.drawable.map_filled, Res.string.tab_map),
    Events(Res.drawable.event, Res.drawable.event_filled, Res.string.tab_events),
    Magazine(Res.drawable.menu_book, Res.drawable.menu_book_filled, Res.string.tab_magazine),

    /** The three dots look the same in both styles. */
    More(Res.drawable.more_horiz, Res.drawable.more_horiz, Res.string.tab_more),
}

/** Switches between the sections of the app. [onSelectAgain] is called for a tap on the [current] one. */
@Composable
internal fun BottomBar(current: Section, onSelect: (Section) -> Unit, onSelectAgain: () -> Unit = {}) {
    NavigationBar {
        Section.entries.forEach { section ->
            val isSelected = section == current
            NavigationBarItem(
                selected = isSelected,
                onClick = { if (isSelected) onSelectAgain() else onSelect(section) },
                icon = {
                    Icon(
                        painter = painterResource(if (isSelected) section.selectedIcon else section.icon),
                        contentDescription = null,
                    )
                },
                label = { SectionLabel(section) },
            )
        }
    }
}

/** Grows only a little with the font size of the phone, because five labels share the width. */
@Composable
private fun SectionLabel(section: Section) {
    val density = LocalDensity.current
    val limited = if (density.fontScale > MAX_LABEL_SCALE) Density(density.density, MAX_LABEL_SCALE) else density
    CompositionLocalProvider(LocalDensity provides limited) {
        Text(stringResource(section.label), softWrap = false, overflow = TextOverflow.Visible)
    }
}

private const val MAX_LABEL_SCALE = 1.3f

/** For a tap on the section that is already open. Without an animation, which would stutter in a long list. */
internal fun LazyListState.jumpToTop() = requestScrollToItem(0)
