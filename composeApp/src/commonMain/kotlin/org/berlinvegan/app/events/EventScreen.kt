package org.berlinvegan.app.events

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.ktor.http.encodeURLParameter
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.ActionButton
import org.berlinvegan.app.DetailScaffold
import org.berlinvegan.app.LoadFailedCard
import org.berlinvegan.app.LoadingCircle
import org.berlinvegan.app.ScreenPadding
import org.berlinvegan.app.Section
import org.berlinvegan.app.rememberUriOpener
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.action_add_to_calendar
import org.berlinvegan.app.resources.action_route
import org.berlinvegan.app.resources.action_website
import org.berlinvegan.app.resources.calendar_add_on
import org.berlinvegan.app.resources.directions
import org.berlinvegan.app.resources.event_location
import org.berlinvegan.app.resources.event_time
import org.berlinvegan.app.resources.events_load_failed
import org.berlinvegan.app.resources.language
import org.jetbrains.compose.resources.stringResource

/** Shows everything the calendar knows about one event. */
@Composable
fun EventScreen(viewModel: EventsViewModel, eventId: String, now: LocalDateTime, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Needed if Android has closed the app in the background and opens it again on this page.
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.load() }
    val event = state.events.find { it.id == eventId }
    if (event == null && !state.isLoading && !state.loadFailed) {
        // The event was moved or deleted.
        LaunchedEffect(Unit) { onBack() }
    }
    // The title is in the page itself, because many are too long for the bar.
    DetailScaffold(title = "", onBack = onBack) { padding, showNoAppFound ->
        when {
            event != null -> EventDetails(event, now.date, showNoAppFound, padding)
            state.loadFailed -> LoadFailedCard(
                onRetry = viewModel::load,
                modifier = Modifier.padding(padding).padding(ScreenPadding),
                message = Res.string.events_load_failed,
            )
            else -> LoadingCircle(Modifier.padding(padding))
        }
    }
}

@Composable
private fun EventDetails(
    event: Event,
    today: LocalDate,
    showNoAppFound: () -> Unit,
    contentPadding: PaddingValues,
) {
    val openUri = rememberUriOpener(showNoAppFound)
    val addToCalendar = rememberAddToCalendar()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding).padding(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(event.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        Section(stringResource(Res.string.event_time)) {
            Text(dateWithWeekday(event.start.date, today))
            Text(event.timeText(today))
        }
        event.location?.let { Section(stringResource(Res.string.event_location)) { SelectionContainer { Text(it) } } }
        Row {
            event.location?.let {
                ActionButton(Res.drawable.directions, Res.string.action_route, isMain = true) {
                    openUri("geo:0,0?q=${it.encodeURLParameter()}")
                }
            }
            event.website?.let {
                ActionButton(Res.drawable.language, Res.string.action_website) { openUri(it) }
            }
            ActionButton(Res.drawable.calendar_add_on, Res.string.action_add_to_calendar) {
                if (!addToCalendar(event)) showNoAppFound()
            }
        }
        event.description?.let { SelectionContainer { Text(withLinks(it, openUri)) } }
    }
}

@Composable
private fun withLinks(text: String, openUri: (String) -> Unit): AnnotatedString {
    val style = SpanStyle(MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)
    return buildAnnotatedString {
        var end = 0
        WebAddress.findAll(text).forEach { match ->
            append(text.substring(end, match.range.first))
            withLink(LinkAnnotation.Clickable(match.value, TextLinkStyles(style)) { openUri(match.value) }) {
                append(match.value)
            }
            end = match.range.last + 1
        }
        append(text.substring(end))
    }
}
