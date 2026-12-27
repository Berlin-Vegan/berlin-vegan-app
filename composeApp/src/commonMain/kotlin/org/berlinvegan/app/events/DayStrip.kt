package org.berlinvegan.app.events

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import org.berlinvegan.app.SidePadding
import org.berlinvegan.app.raised
import org.berlinvegan.app.rememberDateTexts
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.today_short
import org.berlinvegan.app.resources.weekdays
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** The row glides only over a few days. A longer way would stutter. */
private const val DAYS_WITH_ANIMATION = 14

/** Ends as soon as less than a pixel is left, because a tap on a row that still moves would only stop it. */
private val Glide = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = 1f)

/** The days from [today] to [lastDay] in a row. It follows the [currentDay], the one at the top of the list. */
@Composable
internal fun DayStrip(
    currentDay: LocalDate,
    today: LocalDate,
    lastDay: LocalDate,
    eventCount: (LocalDate) -> Int,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val texts = rememberDateTexts()
    val weekdays = stringArrayResource(Res.array.weekdays)
    // One day before the current one stays visible, so the user can also go back.
    val position = maxOf(today.daysUntil(currentDay) - 1, 0)
    val state = rememberLazyListState(position)
    val follower = remember(state) { Follower(state) }
    LaunchedEffect(position) { follower.moveTo(position) }
    LazyRow(
        modifier = modifier,
        state = state,
        contentPadding = PaddingValues(start = SidePadding, top = 12.dp, end = SidePadding, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(today.daysUntil(lastDay) + 1) { index ->
            val day = today.plus(DatePeriod(days = index))
            val count = eventCount(day)
            DayCell(
                day = day,
                today = today,
                isSelected = day == currentDay,
                enabled = count > 0,
                eventCount = count,
                texts = texts,
                onSelect = { onSelectDay(day) },
                // Larger with a large font.
                modifier = Modifier.widthIn(min = 52.dp).heightIn(min = 68.dp),
                label = if (day == today) stringResource(Res.string.today_short)
                else weekdays.getOrElse(day.dayOfWeek.isoDayNumber - 1) { "" },
                emptyColor = MaterialTheme.colorScheme.raised,
                isAnimated = true,
            )
        }
    }
}

/** Moves a row to a position. A new position on the way changes only the target, so the row keeps its speed. */
private class Follower(private val row: LazyListState) {
    private var speed = 0f

    suspend fun moveTo(position: Int) {
        val distance = distanceTo(position)
        if (distance == null || abs(position - row.firstVisibleItemIndex) > DAYS_WITH_ANIMATION) {
            speed = 0f
            row.scrollToItem(position)
            return
        }
        row.scroll {
            var done = 0f
            AnimationState(initialValue = 0f, initialVelocity = speed).animateTo(distance, Glide) {
                speed = velocity
                scrollBy(value - done)
                done = value
            }
        }
        speed = 0f
    }

    /** In pixels. For a day outside the visible part, it is an estimate, which hardly matters on the way there. */
    private fun distanceTo(position: Int): Float? {
        val days = row.layoutInfo.visibleItemsInfo
        val first = days.firstOrNull() ?: return null
        days.find { it.index == position }?.let { return it.offset.toFloat() }
        val last = days.last()
        if (last.index == first.index) return null
        val step = (last.offset - first.offset).toFloat() / (last.index - first.index)
        return first.offset + (position - first.index) * step
    }
}
