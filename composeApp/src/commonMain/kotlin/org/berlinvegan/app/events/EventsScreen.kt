package org.berlinvegan.app.events

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import org.berlinvegan.app.BottomBar
import org.berlinvegan.app.Hint
import org.berlinvegan.app.LoadFailedCard
import org.berlinvegan.app.LoadState
import org.berlinvegan.app.PagePaddingWithoutTop
import org.berlinvegan.app.PlaceholderCard
import org.berlinvegan.app.PlaceholderLine
import org.berlinvegan.app.RaisedCard
import org.berlinvegan.app.Section
import org.berlinvegan.app.SegmentedSwitch
import org.berlinvegan.app.SidePadding
import org.berlinvegan.app.TitleBar
import org.berlinvegan.app.TooltipIconButton
import org.berlinvegan.app.barBackground
import org.berlinvegan.app.dateWithWeekday
import org.berlinvegan.app.jumpToTop
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.event_has_description
import org.berlinvegan.app.resources.events_load_failed
import org.berlinvegan.app.resources.no_events
import org.berlinvegan.app.resources.no_events_on_day
import org.berlinvegan.app.resources.notes
import org.berlinvegan.app.resources.search
import org.berlinvegan.app.resources.search_events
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
    onSearch: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenSection: (Section) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.load() }
    // Each view starts at the top.
    val listState = rememberSaveable(state.showsMonth, saver = LazyListState.Saver) { LazyListState() }
    val showToday: () -> Unit = {
        viewModel.onDaySelected(now.date)
        listState.jumpToTop()
    }

    val viewSwitch = @Composable { modifier: Modifier ->
        SegmentedSwitch(
            options = listOf(false, true),
            selected = state.showsMonth,
            label = { showsMonth -> if (showsMonth) Res.string.view_month else Res.string.view_list },
            onSelect = viewModel::onViewSelected,
            modifier = modifier,
        )
    }
    // Large text leaves no space for it next to the title.
    val hasOwnRow = LocalWindowInfo.current.containerDpSize.width / LocalDensity.current.fontScale < WidthForOneRow

    Scaffold(
        topBar = {
            Column(Modifier.barBackground(listState)) {
                TitleBar(
                    title = stringResource(Res.string.tab_events),
                    content = listState,
                    actions = {
                        TooltipIconButton(Res.drawable.search, Res.string.search_events, onSearch)
                        if (!hasOwnRow) viewSwitch(Modifier.padding(end = 12.dp))
                    },
                )
                if (hasOwnRow) viewSwitch(Modifier.fillMaxWidth().padding(horizontal = SidePadding))
            }
        },
        bottomBar = { BottomBar(Section.Events, onOpenSection, onSelectAgain = showToday) },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            // Not part of the list, where it would appear above the visible part.
            if (state.loadState == LoadState.Failed && state.events.isNotEmpty()) {
                Hint(
                    text = stringResource(Res.string.stored_data),
                    modifier = Modifier.padding(start = SidePadding, top = 12.dp, end = SidePadding),
                )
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

/** With the normal font size. */
private val WidthForOneRow = 315.dp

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
    val change = remember { DayChange() }
    // Without scrolling, which would stutter on the way to a day far away.
    val showDay: (LocalDate) -> Unit = { day ->
        val position = headings.getValue(day)
        scope.launch {
            change.run(isForward = position > listState.firstVisibleItemIndex) {
                listState.requestScrollToItem(position)
            }
        }
    }
    Column {
        currentDay?.let { day ->
            DayStrip(
                currentDay = day,
                today = now.date,
                lastDay = headings.keys.last(),
                eventCount = { eventsByDay[it]?.size ?: 0 },
                onSelectDay = showDay,
                modifier = Modifier.barBackground(listState),
            )
        }
        EventsColumn(PagePaddingWithoutTop, listState, Modifier.clipToBounds().changing(change)) {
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

/** Fades the list out and in again at another day. A later day comes from below, an earlier one from above. */
private class DayChange {
    private val visibility = Animatable(1f)
    private var side = 0

    suspend fun run(isForward: Boolean, jump: () -> Unit) {
        val origin = if (isForward) 1 else -1
        side = -origin
        visibility.animateTo(0f, tween(durationMillis = 90))
        jump()
        side = origin
        visibility.animateTo(1f, tween(durationMillis = 220))
    }

    fun GraphicsLayerScope.apply() {
        alpha = visibility.value
        translationY = side * (1 - visibility.value) * ChangeDistance.toPx()
    }
}

private val ChangeDistance = 32.dp

private fun Modifier.changing(change: DayChange) = graphicsLayer { with(change) { apply() } }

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
    val dayPager = rememberDayPager(selectedDay, now.date, lastDay, viewModel::onDaySelected)
    // The whole page takes the swipe, because the events of a day often fill only a part of it.
    val swipe = Modifier.scrollable(
        state = dayPager,
        orientation = Orientation.Horizontal,
        reverseDirection = ScrollableDefaults.reverseDirection(
            LocalLayoutDirection.current,
            Orientation.Horizontal,
            reverseScrolling = false,
        ),
        flingBehavior = PagerDefaults.flingBehavior(dayPager),
    )
    val sidePadding = SidePadding
    // The days reach the edges of the screen while they move, so the padding is part of each item.
    EventsColumn(PaddingValues(vertical = 16.dp), listState, swipe) {
        loadFailedCard(state, viewModel, Modifier.padding(horizontal = sidePadding))
        item(key = "month") {
            Box(Modifier.padding(horizontal = sidePadding).nestedScroll(KeepsHorizontalScroll)) {
                MonthGrid(
                    selectedDay = selectedDay,
                    today = now.date,
                    lastDay = lastDay,
                    eventCounts = eventCounts,
                    onSelectDay = viewModel::onDaySelected,
                )
            }
        }
        item(key = "days") {
            HorizontalPager(
                state = dayPager,
                contentPadding = PaddingValues(horizontal = sidePadding),
                // Keeps the days before and after this one out of sight.
                pageSpacing = sidePadding,
                verticalAlignment = Alignment.Top,
                userScrollEnabled = false,
            ) { page ->
                val day = now.date.plus(DatePeriod(days = page))
                val events = remember(upcoming, day) { upcoming.filter { it.isOn(day) } }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayHeading(day, now.date)
                    events.forEach { EventCard(it, now.date, onOpenEvent) }
                    if (events.isEmpty() && (state.loadState == LoadState.Ready || state.events.isNotEmpty())) {
                        Text(stringResource(Res.string.no_events_on_day))
                    }
                }
            }
        }
    }
}

/** One page for each day from [today] to the end of the last month. A page that has come to rest is selected. */
@Composable
private fun rememberDayPager(
    selectedDay: LocalDate,
    today: LocalDate,
    lastDay: LocalDate,
    onSelectDay: (LocalDate) -> Unit,
): PagerState {
    val selectedPage = today.daysUntil(selectedDay)
    // The saved page counts from today, so on the next day it would be another one.
    val pager = key(today) {
        rememberPagerState(selectedPage) { today.daysUntil(lastDay.firstOfMonth.plus(DatePeriod(months = 1))) }
    }
    val showDay by rememberUpdatedState { page: Int ->
        if (page != selectedPage) onSelectDay(today.plus(DatePeriod(days = page)))
    }
    LaunchedEffect(pager) {
        snapshotFlow { pager.currentPage.takeIf { pager.isAtRest } }.filterNotNull().collect { showDay(it) }
    }
    // A tap in the month shows its day at once. Only a swipe moves the days.
    LaunchedEffect(selectedPage) { if (pager.currentPage != selectedPage) pager.scrollToPage(selectedPage) }
    return pager
}

/** Without it, a swipe beyond the first or last month would go on to the days. */
private val KeepsHorizontalScroll = object : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) =
        available.copy(y = 0f)

    override suspend fun onPostFling(consumed: Velocity, available: Velocity) = available.copy(y = 0f)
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

private fun LazyListScope.loadFailedCard(
    state: EventsUiState,
    viewModel: EventsViewModel,
    modifier: Modifier = Modifier,
) {
    if (state.loadState == LoadState.Failed && state.events.isEmpty()) {
        item(key = "problem") {
            LoadFailedCard(Res.string.events_load_failed, viewModel::load, modifier.padding(top = 16.dp))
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

@Composable
internal fun EventPlaceholder() = PlaceholderCard {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        PlaceholderLine(MaterialTheme.typography.titleMedium, width = 0.7f)
        PlaceholderLine(MaterialTheme.typography.bodyMedium, width = 0.4f)
        PlaceholderLine(MaterialTheme.typography.bodyMedium, width = 0.8f)
    }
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
