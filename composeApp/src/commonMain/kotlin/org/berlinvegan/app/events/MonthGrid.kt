package org.berlinvegan.app.events

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
import org.berlinvegan.app.RaisedCard
import org.berlinvegan.app.eventLevels
import org.berlinvegan.app.isDark
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.chevron_left
import org.berlinvegan.app.resources.chevron_right
import org.berlinvegan.app.resources.next_month
import org.berlinvegan.app.resources.previous_month
import org.berlinvegan.app.resources.weekdays
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

private const val DAYS_PER_WEEK = 7

/** The least number of events for each level. A higher level means one more dot and a stronger color. */
private val LevelStarts = listOf(1, 3, 5, 7)

private val DayShape = RoundedCornerShape(12.dp)
private val DotSize = 5.dp
private val DotGap = 2.dp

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
    modifier: Modifier = Modifier,
) {
    val thisMonth = today.firstOfMonth
    val pager = rememberPagerState(thisMonth.monthsUntil(selectedDay.firstOfMonth)) {
        thisMonth.monthsUntil(lastDay.firstOfMonth) + 1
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
    RaisedCard(modifier) {
        Column(Modifier.padding(8.dp).animateContentSize()) {
            MonthHeader(texts.month(month(pager.currentPage)), pager)
            WeekdayRow()
            HorizontalPager(
                state = pager,
                // The months next to this one are ready before the user swipes, otherwise the swipe stutters.
                beyondViewportPageCount = 1,
                pageSpacing = 16.dp,
                verticalAlignment = Alignment.Top,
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
 * Whether a month is exactly in its place. The scroll of the pager also counts as finished for a moment when the finger
 * lets go and the month still moves on. Work at that moment would make the swipe stutter.
 */
private val PagerState.isAtRest: Boolean get() = !isScrollInProgress && currentPageOffsetFraction == 0f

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
        IconButton(onClick = { showPage(pager.targetPage - 1) }, enabled = pager.targetPage > 0) {
            Icon(painterResource(Res.drawable.chevron_left), stringResource(Res.string.previous_month))
        }
        Text(
            text = month,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        IconButton(
            onClick = { showPage(pager.targetPage + 1) },
            enabled = pager.targetPage < pager.pageCount - 1,
        ) {
            Icon(painterResource(Res.drawable.chevron_right), stringResource(Res.string.next_month))
        }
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
                                modifier = Modifier.fillMaxWidth().height(48.dp).padding(1.dp),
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

@Composable
internal fun DayCell(
    day: LocalDate,
    today: LocalDate,
    isSelected: Boolean,
    enabled: Boolean,
    eventCount: Int,
    texts: DateTexts,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    emptyColor: Color = Color.Transparent,
) {
    val colors = MaterialTheme.colorScheme
    val level = if (enabled) LevelStarts.count { eventCount >= it } else 0
    val background = when {
        isSelected -> colors.primary
        level == 0 -> emptyColor
        else -> colors.eventLevels[level - 1]
    }
    val textColor = when {
        isSelected -> colors.onPrimary
        !enabled -> colors.onSurface.copy(alpha = 0.38f)
        // The strongest color of the dark theme is too light for light text.
        background.luminance() > 0.2f && colors.isDark -> colors.surface
        else -> colors.onSurface
    }
    Column(
        modifier
            .clip(DayShape)
            .background(background)
            .then(if (day == today && !isSelected) Modifier.border(2.dp, textColor, DayShape) else Modifier)
            .selectable(selected = isSelected, enabled = enabled, onClick = onSelect)
            .clearAndSetSemantics { contentDescription = texts.withEvents(day, today, eventCount) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        if (label != null) Text(label, color = textColor, style = MaterialTheme.typography.labelSmall)
        Text(day.day.toString(), color = textColor, fontWeight = if (day == today) FontWeight.Bold else null)
        // Drawn, because a component for each dot makes the month too slow to build during a swipe.
        Spacer(Modifier.size(DotSize).drawBehind {
            val step = (DotSize + DotGap).toPx()
            repeat(level) { drawCircle(textColor, center = center.copy(x = center.x + (it - (level - 1) / 2f) * step)) }
        })
    }
}
