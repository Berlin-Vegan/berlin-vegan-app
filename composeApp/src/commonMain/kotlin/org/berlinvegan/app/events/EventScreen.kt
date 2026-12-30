package org.berlinvegan.app.events

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.ActionButton
import org.berlinvegan.app.DetailScaffold
import org.berlinvegan.app.MainPhoto
import org.berlinvegan.app.MissingContent
import org.berlinvegan.app.PagePadding
import org.berlinvegan.app.Section
import org.berlinvegan.app.dateWithWeekday
import org.berlinvegan.app.linkStyles
import org.berlinvegan.app.mapsSearchUri
import org.berlinvegan.app.rememberPhotoViewer
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.action_add_to_calendar
import org.berlinvegan.app.resources.action_facebook_event
import org.berlinvegan.app.resources.action_route
import org.berlinvegan.app.resources.calendar_add_on
import org.berlinvegan.app.resources.directions
import org.berlinvegan.app.resources.event_location
import org.berlinvegan.app.resources.event_organizer
import org.berlinvegan.app.resources.event_time
import org.berlinvegan.app.resources.events_load_failed
import org.berlinvegan.app.resources.facebook
import org.jetbrains.compose.resources.stringResource

/** Shows everything the calendar knows about one event. */
@Composable
fun EventScreen(viewModel: EventsViewModel, eventId: String, now: LocalDateTime, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val event = state.events.find { it.id == eventId }
    val scrollState = rememberScrollState()
    // The title is in the page itself, because many are too long for the bar.
    DetailScaffold(title = "", onBack, scrollState) { padding, showNoAppFound ->
        if (event != null) {
            EventDetails(event, now.date, showNoAppFound, scrollState, padding)
        } else {
            MissingContent(
                loadState = state.loadState,
                message = Res.string.events_load_failed,
                onRetry = viewModel::load,
                onBack = onBack,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun EventDetails(
    event: Event,
    today: LocalDate,
    showNoAppFound: () -> Unit,
    scrollState: ScrollState,
    contentPadding: PaddingValues,
) {
    val links = LocalUriHandler.current
    val addToCalendar = rememberAddToCalendar()
    Column(
        Modifier.fillMaxSize().verticalScroll(scrollState).padding(contentPadding).padding(PagePadding),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (event.isOwnStammtisch) {
            MainPhoto(StammtischPhoto, event.id, count = 1, rememberPhotoViewer(listOf(StammtischPhoto)), Modifier)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (event.isOwnStammtisch) StammtischLabel()
            Text(event.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        }
        Section(stringResource(Res.string.event_time)) {
            Text(dateWithWeekday(event.start.date, today))
            Text(event.timeText(today))
        }
        event.location?.let { Section(stringResource(Res.string.event_location)) { SelectionContainer { Text(it) } } }
        event.websitePage?.let { Section(stringResource(Res.string.event_organizer)) { Text(link(it)) } }
        Row {
            event.location?.let {
                ActionButton(Res.drawable.directions, Res.string.action_route, isMain = true) {
                    links.openUri(mapsSearchUri(it))
                }
            }
            event.facebookPage?.let {
                ActionButton(Res.drawable.facebook, Res.string.action_facebook_event) { links.openUri(it) }
            }
            ActionButton(Res.drawable.calendar_add_on, Res.string.action_add_to_calendar) {
                if (!addToCalendar(event)) showNoAppFound()
            }
        }
        event.description?.let { SelectionContainer { Text(withLinks(it)) } }
    }
}

@Composable
private fun link(address: String): AnnotatedString {
    val styles = linkStyles()
    return buildAnnotatedString { appendLink(address, styles) }
}

@Composable
private fun withLinks(text: String): AnnotatedString {
    val styles = linkStyles()
    return buildAnnotatedString {
        var end = 0
        WebAddress.findAll(text).forEach { match ->
            append(text.substring(end, match.range.first))
            appendLink(match.value, styles)
            end = match.range.last + 1
        }
        append(text.substring(end))
    }
}

private fun AnnotatedString.Builder.appendLink(address: String, styles: TextLinkStyles) {
    withLink(LinkAnnotation.Url(address, styles)) { append(address) }
}
