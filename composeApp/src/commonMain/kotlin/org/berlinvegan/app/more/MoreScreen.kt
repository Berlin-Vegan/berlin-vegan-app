package org.berlinvegan.app.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.berlinvegan.app.BottomBar
import org.berlinvegan.app.Link
import org.berlinvegan.app.LinkGroup
import org.berlinvegan.app.LinkItem
import org.berlinvegan.app.PagePaddingWithoutTop
import org.berlinvegan.app.Section
import org.berlinvegan.app.heading
import org.berlinvegan.app.item
import org.berlinvegan.app.jumpToTop
import org.berlinvegan.app.rememberNoAppMessage
import org.berlinvegan.app.rememberUriHandler
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.about_app
import org.berlinvegan.app.resources.code
import org.berlinvegan.app.resources.developer
import org.berlinvegan.app.resources.info
import org.berlinvegan.app.resources.more_about
import org.berlinvegan.app.resources.more_on_the_way
import org.berlinvegan.app.resources.more_take_part

/** Everything around the app that has no section of its own. */
@Composable
internal fun MoreScreen(
    developerOptions: DeveloperOptions,
    onOpenDeveloper: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSection: (Section) -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    val links = rememberUriHandler(rememberNoAppMessage(snackbar))
    val listState = rememberLazyListState()

    Scaffold(
        bottomBar = {
            BottomBar(
                current = Section.More,
                onSelect = onOpenSection,
                onSelectAgain = {
                    developerOptions.onMoreTapped()
                    listState.jumpToTop()
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            state = listState,
            contentPadding = PagePaddingWithoutTop,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            heading(Res.string.more_take_part)
            item {
                LinkGroup(
                    links.item(Link.ReportPlace),
                    links.item(Link.ReportEvent),
                    links.item(Link.JoinTeam),
                    links.item(Link.Donate),
                )
            }
            heading(Res.string.more_on_the_way)
            item { LinkGroup(links.item(Link.CityMap), links.item(Link.GoogleMaps)) }
            heading(Res.string.more_about)
            item {
                val developer = LinkItem(Res.drawable.code, Res.string.developer, onClick = onOpenDeveloper)
                LinkGroup(
                    listOfNotNull(
                        links.item(Link.Contact),
                        developer.takeIf { developerOptions.isUnlocked },
                        LinkItem(Res.drawable.info, Res.string.about_app, onClick = onOpenAbout),
                    ),
                )
            }
        }
    }
}
