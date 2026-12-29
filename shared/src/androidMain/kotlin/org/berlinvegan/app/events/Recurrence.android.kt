package org.berlinvegan.app.events

import java.util.TimeZone
import kotlinx.datetime.LocalDateTime
import org.dmfs.rfc5545.DateTime
import org.dmfs.rfc5545.recur.RecurrenceRule
import org.dmfs.rfc5545.recurrenceset.OfRule

internal actual fun recurrences(
    rule: String,
    start: LocalDateTime,
    isAllDay: Boolean,
    until: LocalDateTime,
): List<LocalDateTime> {
    val berlin = TimeZone.getTimeZone("Europe/Berlin")
    val parsedRule = RecurrenceRule(rule)
    val lastDay = parsedRule.until
    if (lastDay != null && lastDay.isAllDay && !isAllDay) {
        // The library wants a time if the event has one.
        parsedRule.until = DateTime(berlin, lastDay.year, lastDay.month, lastDay.dayOfMonth, 23, 59, 59)
    }
    // The months of the library start at 0.
    val first = with(start) {
        if (isAllDay) DateTime(year, month.ordinal, day)
        else DateTime(berlin, year, month.ordinal, day, hour, minute, second)
    }
    return OfRule(parsedRule, first).asSequence()
        .map { LocalDateTime(it.year, it.month + 1, it.dayOfMonth, it.hours, it.minutes, it.seconds) }
        .takeWhile { it < until }
        .toList()
}
