package org.berlinvegan.app.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.style.LibraryActionBadges
import com.mikepenz.aboutlibraries.ui.compose.variant.LibraryDetailMode
import org.berlinvegan.app.DetailScaffold
import org.berlinvegan.app.LinkGroup
import org.berlinvegan.app.LinkItem
import org.berlinvegan.app.PagePadding
import org.berlinvegan.app.ScreenPadding
import org.berlinvegan.app.SegmentedRow
import org.berlinvegan.app.SidePadding
import org.berlinvegan.app.feedbackLink
import org.berlinvegan.app.item
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.about_app
import org.berlinvegan.app.resources.action_website
import org.berlinvegan.app.resources.app_title
import org.berlinvegan.app.resources.app_version
import org.berlinvegan.app.resources.feedback
import org.berlinvegan.app.resources.license
import org.berlinvegan.app.resources.licenses
import org.berlinvegan.app.resources.link_feedback
import org.berlinvegan.app.resources.map
import org.berlinvegan.app.resources.map_sources
import org.berlinvegan.app.resources.source_code
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AboutScreen(
    version: String,
    system: String,
    isNight: Boolean,
    onOpenPage: (WebsitePage) -> Unit,
    onOpenMapSources: () -> Unit,
    onOpenLicenses: () -> Unit,
    onBack: () -> Unit,
) {
    val scrollState = rememberScrollState()
    DetailScaffold(stringResource(Res.string.about_app), onBack, scrollState) { padding, _ ->
        val links = LocalUriHandler.current
        fun pageItem(page: WebsitePage) = LinkItem(page.icon, page.label) { onOpenPage(page) }
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(scrollState).padding(PagePadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Skyline(isNight)
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(Res.string.app_title),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = stringResource(Res.string.app_version, version),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LinkGroup(
                links.item(Res.drawable.feedback, Res.string.link_feedback, feedbackLink(version, system)),
                pageItem(WebsitePage.Privacy),
                pageItem(WebsitePage.Imprint),
                LinkItem(Res.drawable.map, Res.string.map_sources, onClick = onOpenMapSources),
                LinkItem(Res.drawable.license, Res.string.licenses, onClick = onOpenLicenses),
            )
        }
    }
}

/** The libraries in the app with their licenses. "make licenses" writes the file. */
@Composable
internal fun LicensesScreen(onBack: () -> Unit) {
    val listState = rememberLazyListState()
    DetailScaffold(stringResource(Res.string.licenses), onBack, listState) { padding, _ ->
        val allLibraries by produceLibraries { Res.readBytes("files/libraries.json").decodeToString() }
        val libraries = remember(allLibraries) { allLibraries?.withoutRepetition() }
        LibrariesContainer(
            libraries = libraries,
            modifier = Modifier.fillMaxSize(),
            lazyListState = listState,
            contentPadding = padding + PaddingValues(bottom = ScreenPadding),
            actionLabels = LibraryActionBadges(
                source = stringResource(Res.string.source_code),
                website = stringResource(Res.string.action_website),
                // The button would open a website. The sheet shows the text without a connection.
                licenseEnabled = false,
            ),
            detailMode = LibraryDetailMode.Sheet,
            libraryRow = { index, library, _, showDetails, _ ->
                LibraryRow(library, index, libraries?.libraries.orEmpty().size, showDetails)
            },
        )
    }
}

/**
 * Many parts of Compose come twice, from Google and from JetBrains. On Android the package of JetBrains only leads
 * to the one of Google, whose ID comes first.
 */
private fun Libs.withoutRepetition() =
    copy(libraries = libraries.sortedBy { it.uniqueId }.distinctBy { it.name }.sortedBy { it.name.lowercase() })

/** Only the name and the license. A tap shows the author and the text of the license. */
@Composable
private fun LibraryRow(library: Library, index: Int, count: Int, onClick: () -> Unit) {
    SegmentedRow(
        index = index,
        count = count,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = SidePadding).padding(bottom = ListItemDefaults.SegmentedGap),
        trailingContent = {
            Text(
                text = library.licenses.joinToString { it.spdxId ?: it.name },
                modifier = Modifier.widthIn(max = 128.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    ) { Text(library.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}
