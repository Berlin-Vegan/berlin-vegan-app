package org.berlinvegan.app.events

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.plus
import org.berlinvegan.app.DateTexts
import org.berlinvegan.app.RaisedCard
import org.berlinvegan.app.TooltipIconButton
import org.berlinvegan.app.rememberDateTexts
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.chevron_left
import org.berlinvegan.app.resources.chevron_right
import org.berlinvegan.app.resources.next_month
import org.berlinvegan.app.resources.previous_month
import org.berlinvegan.app.resources.weekdays
import org.jetbrains.compose.resources.stringArrayResource

private const val DAYS_PER_WEEK = 7

internal val LocalDate.firstOfMonth: LocalDate get() = LocalDate(year, month, 1)

/**
 * The month of the [selectedDay]. The user swipes to other months, up to the one of the [lastDay]. The color and
 * the dots show how many events a day has. Days before [today] are over.
 */
@Composable
internal fun MonthGrid(
    selectedDay: LocalDate,
    today: LocalDate,
    lastDay: LocalDate,
    eventCounts: Map<LocalDate, Int>,
    onSelectDay: (LocalDate) -> Unit,
) {
    val thisMonth = today.firstOfMonth
    // The saved page counts from this month, so in the next month it would be another one.
    val pager = key(thisMonth) {
        rememberPagerState(thisMonth.monthsUntil(selectedDay.firstOfMonth)) {
            thisMonth.monthsUntil(lastDay.firstOfMonth) + 1
        }
    }
    fun month(page: Int) = thisMonth.plus(DatePeriod(months = page))

    // Another month selects its first day, so the events below belong to the month.
    val showMonth by rememberUpdatedState { page: Int ->
        if (month(page) != selectedDay.firstOfMonth) onSelectDay(maxOf(month(page), today))
    }
    LaunchedEffect(pager) {
        snapshotFlow { pager.currentPage.takeIf { pager.isAtRest } }.filterNotNull().collect { showMonth(it) }
    }
    // The selected day can also change below the month.
    val selectedPage = thisMonth.monthsUntil(selectedDay.firstOfMonth)
    LaunchedEffect(selectedPage) { if (pager.targetPage != selectedPage) pager.animateScrollToPage(selectedPage) }

    val texts = rememberDateTexts()
    // The whole card takes the swipe, also the name of the month.
    val swipe = Modifier.scrollable(
        state = pager,
        orientation = Orientation.Horizontal,
        reverseDirection = ScrollableDefaults.reverseDirection(
            LocalLayoutDirection.current,
            Orientation.Horizontal,
            reverseScrolling = false,
        ),
        flingBehavior = PagerDefaults.flingBehavior(pager),
    )
    RaisedCard {
        Column(swipe.padding(8.dp).animateContentSize()) {
            MonthHeader(texts.month(month(pager.currentPage)), pager)
            WeekdayRow()
            HorizontalPager(
                state = pager,
                // The months next to this one are ready before the user swipes, otherwise the swipe stutters.
                beyondViewportPageCount = 1,
                pageSpacing = 16.dp,
                verticalAlignment = Alignment.Top,
                userScrollEnabled = false,
            ) { page ->
                if (isNeeded(pager, page)) {
                    val weeks = remember(thisMonth, page) { weeksOf(month(page)) }
                    Weeks(weeks, selectedDay, today, eventCounts, texts, onSelectDay)
                }
            }
        }
    }
}

/**
 * Whether a page is exactly in its place. The scroll of the pager also counts as finished for a moment when the finger
 * lets go and the page still moves on. Work at that moment would make the swipe stutter.
 */
internal val PagerState.isAtRest: Boolean get() = !isScrollInProgress && currentPageOffsetFraction == 0f

/** Building a month takes several frames. One that is still out of sight waits until the swipe is over. */
@Composable
private fun isNeeded(pager: PagerState, page: Int): Boolean {
    fun check() = pager.isAtRest || abs(pager.getOffsetDistanceInPages(page)) < 1
    var isNeeded by remember { mutableStateOf(Snapshot.withoutReadObservation { check() }) }
    LaunchedEffect(Unit) {
        snapshotFlow { check() }.first { it }
        isNeeded = true
    }
    return isNeeded
}

@Composable
private fun MonthHeader(month: String, pager: PagerState) {
    val scope = rememberCoroutineScope()

    // The target counts, so that quick taps skip several months.
    fun showPage(page: Int) = scope.launch { pager.animateScrollToPage(page) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TooltipIconButton(
            icon = Res.drawable.chevron_left,
            label = Res.string.previous_month,
            onClick = { showPage(pager.targetPage - 1) },
            enabled = pager.targetPage > 0,
        )
        Text(
            text = month,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        TooltipIconButton(
            icon = Res.drawable.chevron_right,
            label = Res.string.next_month,
            onClick = { showPage(pager.targetPage + 1) },
            enabled = pager.targetPage < pager.pageCount - 1,
        )
    }
}

@Composable
private fun WeekdayRow() {
    Row(Modifier.padding(vertical = 4.dp).clearAndSetSemantics {}) {
        stringArrayResource(Res.array.weekdays).forEach {
            Text(
                text = it,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Weeks(
    weeks: List<List<LocalDate?>>,
    selectedDay: LocalDate,
    today: LocalDate,
    eventCounts: Map<LocalDate, Int>,
    texts: DateTexts,
    onSelectDay: (LocalDate) -> Unit,
) {
    Column {
        weeks.forEach { week ->
            Row {
                week.forEach { day ->
                    Box(Modifier.weight(1f)) {
                        if (day != null) {
                            DayCell(
                                day = day,
                                today = today,
                                isSelected = day == selectedDay,
                                enabled = day >= today,
                                eventCount = eventCounts[day] ?: 0,
                                texts = texts,
                                onSelect = { onSelectDay(day) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(1.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The days of a month in rows from Monday to Sunday. Null stands for a day of another month. */
private fun weeksOf(firstDay: LocalDate): List<List<LocalDate?>> {
    val monday = firstDay.minus(DatePeriod(days = firstDay.dayOfWeek.isoDayNumber - 1))
    val end = firstDay.plus(DatePeriod(months = 1))
    return generateSequence(monday) { it.plus(DatePeriod(days = 1)) }
        .chunked(DAYS_PER_WEEK) { week -> week.map { day -> day.takeIf { it.month == firstDay.month } } }
        .take((monday.daysUntil(end) + DAYS_PER_WEEK - 1) / DAYS_PER_WEEK)
        .toList()
}
