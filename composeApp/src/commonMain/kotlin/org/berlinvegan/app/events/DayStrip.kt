package org.berlinvegan.app.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
    LaunchedEffect(position) {
        val isNear = abs(position - state.firstVisibleItemIndex) <= DAYS_WITH_ANIMATION
        if (isNear) state.animateScrollToItem(position) else state.scrollToItem(position)
    }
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
            )
        }
    }
}
