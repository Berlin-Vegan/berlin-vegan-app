package org.berlinvegan.app.events

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDate
import org.berlinvegan.app.dateText
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.date
import org.berlinvegan.app.resources.event_all_day
import org.berlinvegan.app.resources.event_all_day_until
import org.berlinvegan.app.resources.event_from_until
import org.berlinvegan.app.resources.event_start
import org.berlinvegan.app.resources.open_time
import org.jetbrains.compose.resources.stringResource

/** The time of an event below the heading of its day. */
@Composable
internal fun Event.timeText(today: LocalDate): String = when {
    isAllDay && isLong -> stringResource(Res.string.event_all_day_until, dateText(lastDay, today))
    isAllDay -> stringResource(Res.string.event_all_day)
    isLong -> stringResource(
        Res.string.event_from_until,
        dateText(start.date, today),
        start.time.toString(),
        dateText(end.date, today),
        end.time.toString(),
    )
    start == end -> stringResource(Res.string.event_start, start.time.toString())
    else -> stringResource(Res.string.open_time, start.time.toString(), end.time.toString())
}
