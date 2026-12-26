package org.berlinvegan.app.events

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.abs
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import org.berlinvegan.app.BottomBar
import org.berlinvegan.app.Hint
import org.berlinvegan.app.LoadFailedCard
import org.berlinvegan.app.LoadState
import org.berlinvegan.app.RaisedCard
import org.berlinvegan.app.Section
import org.berlinvegan.app.SegmentedSwitch
import org.berlinvegan.app.dateWithWeekday
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.event_has_description
import org.berlinvegan.app.resources.events_load_failed
import org.berlinvegan.app.resources.no_events
import org.berlinvegan.app.resources.no_events_on_day
import org.berlinvegan.app.resources.notes
import org.berlinvegan.app.resources.stored_data
import org.berlinvegan.app.resources.tab_events
import org.berlinvegan.app.resources.today
import org.berlinvegan.app.resources.today_short
import org.berlinvegan.app.resources.view_list
import org.berlinvegan.app.resources.view_month
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The events of the next year, as a list or as a month with the events of one day. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EventsScreen(
    viewModel: EventsViewModel,
    now: LocalDateTime,
    onOpenEvent: (String) -> Unit,
    onOpenSection: (Section) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.load() }
    // Each view starts at the top.
    val listState = rememberSaveable(state.showsMonth, saver = LazyListState.Saver) { LazyListState() }
    val scope = rememberCoroutineScope()
    val showToday: () -> Unit = {
        viewModel.onDaySelected(now.date)
        scope.launch { listState.animateScrollToItem(0) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.tab_events)) },
                actions = {
                    SegmentedSwitch(
                        options = listOf(false, true),
                        selected = state.showsMonth,
                        label = { showsMonth -> if (showsMonth) Res.string.view_month else Res.string.view_list },
                        onSelect = viewModel::onViewSelected,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                },
            )
        },
        bottomBar = { BottomBar(Section.Events, onOpenSection, onSelectAgain = showToday) },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            // Not part of the list, where it would appear above the visible part.
            if (state.loadState == LoadState.Failed && state.events.isNotEmpty()) {
                Hint(stringResource(Res.string.stored_data), Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp))
            }
            PullToRefreshBox(
                isRefreshing = state.loadState == LoadState.Loading,
                onRefresh = { viewModel.load(force = true) },
            ) {
                if (state.showsMonth) {
                    MonthView(state, now, viewModel, listState, onOpenEvent)
                } else {
                    ListView(state, now, viewModel, listState, onOpenEvent)
                }
            }
        }
    }
}

@Composable
private fun ListView(
    state: EventsUiState,
    now: LocalDateTime,
    viewModel: EventsViewModel,
    listState: LazyListState,
    onOpenEvent: (String) -> Unit,
) {
    val eventsByDay = remember(state.events, now) { state.events.upcomingByDay(now) }
    // Each day takes one position in the list for its heading and one for each event.
    val headings = remember(eventsByDay) {
        var position = 0
        eventsByDay.mapValues { (_, events) -> position.also { position += events.size + 1 } }
    }
    val currentDay by remember(headings) {
        derivedStateOf { headings.entries.lastOrNull { it.value <= listState.firstVisibleItemIndex }?.key }
    }
    val scope = rememberCoroutineScope()
    val showDay: (LocalDate) -> Unit = { day ->
        scope.launch { listState.animateScrollToItem(headings.getValue(day)) }
    }
    Column {
        currentDay?.let { day ->
            DayStrip(
                currentDay = day,
                today = now.date,
                lastDay = headings.keys.last(),
                eventCount = { eventsByDay[it]?.size ?: 0 },
                onSelectDay = showDay,
            )
        }
        EventsColumn(PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp), listState) {
            loadFailedCard(state, viewModel)
            eventsByDay.forEach { (day, events) ->
                stickyHeader(key = day.toString()) {
                    DayHeading(day, now.date, Modifier.background(MaterialTheme.colorScheme.background))
                }
                items(events, key = { it.id }) { EventCard(it, now.date, onOpenEvent) }
            }
            if (eventsByDay.isEmpty() && state.loadState == LoadState.Ready) {
                item { Text(stringResource(Res.string.no_events), Modifier.padding(top = 16.dp)) }
            }
        }
    }
}

@Composable
private fun MonthView(
    state: EventsUiState,
    now: LocalDateTime,
    viewModel: EventsViewModel,
    listState: LazyListState,
    onOpenEvent: (String) -> Unit,
) {
    val upcoming = remember(state.events, now) { state.events.filter { it.end > now } }
    val eventCounts = remember(upcoming) {
        upcoming.flatMap { it.start.date..it.lastDay }.groupingBy { it }.eachCount()
    }
    val selectedDay = maxOf(state.selectedDay ?: now.date, now.date)
    val lastDay = eventCounts.keys.maxOrNull() ?: now.date
    val swipe = Modifier.onHorizontalSwipe { step ->
        val day = selectedDay.plus(DatePeriod(days = step))
        if (day in now.date..lastDay) viewModel.onDaySelected(day)
    }
    EventsColumn(PaddingValues(16.dp), listState, swipe) {
        loadFailedCard(state, viewModel)
        item(key = "month") {
            MonthGrid(
                selectedDay = selectedDay,
                today = now.date,
                lastDay = lastDay,
                eventCounts = eventCounts,
                onSelectDay = viewModel::onDaySelected,
            )
        }
        item(key = "day") { DayHeading(selectedDay, now.date) }
        val events = upcoming.filter { it.isOn(selectedDay) }
        items(events, key = { it.id }) { EventCard(it, now.date, onOpenEvent) }
        if (events.isEmpty() && (state.loadState == LoadState.Ready || state.events.isNotEmpty())) {
            item { Text(stringResource(Res.string.no_events_on_day)) }
        }
    }
}

@Composable
private fun EventsColumn(
    contentPadding: PaddingValues,
    state: LazyListState,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = state,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

private val MinSwipe = 48.dp

/** Calls [onSwipe] with 1 for a swipe to the left, which means forward, and with -1 for one to the right. */
@Composable
private fun Modifier.onHorizontalSwipe(onSwipe: (step: Int) -> Unit): Modifier {
    val minSwipe = with(LocalDensity.current) { MinSwipe.toPx() }
    var distance by remember { mutableFloatStateOf(0f) }
    return draggable(
        state = rememberDraggableState { distance += it },
        orientation = Orientation.Horizontal,
        onDragStarted = { distance = 0f },
        onDragStopped = { if (abs(distance) >= minSwipe) onSwipe(if (distance < 0) 1 else -1) },
    )
}

private fun LazyListScope.loadFailedCard(state: EventsUiState, viewModel: EventsViewModel) {
    if (state.loadState == LoadState.Failed && state.events.isEmpty()) {
        item(key = "problem") {
            LoadFailedCard(Res.string.events_load_failed, viewModel::load, Modifier.padding(top = 16.dp))
        }
    }
}

@Composable
private fun DayHeading(day: LocalDate, today: LocalDate, modifier: Modifier = Modifier) {
    val date = dateWithWeekday(day, today)
    Text(
        text = if (day == today) stringResource(Res.string.today, date) else date,
        modifier = modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
    )
}

/** Shows only the time, or also the [day] if no heading above the card names it. */
@Composable
internal fun EventCard(event: Event, today: LocalDate, onOpen: (String) -> Unit, day: LocalDate? = null) {
    RaisedCard(onClick = { onOpen(event.id) }) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(event.title, style = MaterialTheme.typography.titleMedium)
                val dayText = day?.let {
                    if (it == today) stringResource(Res.string.today_short) else dateWithWeekday(it, today)
                }
                Text(
                    text = listOfNotNull(dayText, event.timeText(today)).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                event.location?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // Most events have none, so there is little more to see on their page.
            if (event.description != null) {
                Icon(
                    painter = painterResource(Res.drawable.notes),
                    contentDescription = stringResource(Res.string.event_has_description),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
