package org.berlinvegan.app.events

import io.github.yallain.rrule.RecurrenceDateTime
import io.github.yallain.rrule.RecurrenceRuleParser
import io.github.yallain.rrule.RuleRecurrence
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.berlinvegan.app.BerlinTimeZone

private val Midnight = LocalTime(0, 0)
private val EndOfDay = LocalTime(23, 59, 59)

internal actual fun recurrences(
    rule: String,
    start: LocalDateTime,
    isAllDay: Boolean,
    until: LocalDateTime,
): List<LocalDateTime> {
    val parsedRule = RecurrenceRuleParser.parse(rule)
    // The library wants the end in the same form as the start: a day, or a time in UTC.
    val end = parsedRule.until?.inBerlin()?.let {
        if (isAllDay) RecurrenceDateTime.DateOnly(it.date)
        else RecurrenceDateTime.Utc(it.toInstant(BerlinTimeZone, TransitionHandler.USE_OFFSET_BEFORE))
    }
    val first =
        if (isAllDay) RecurrenceDateTime.DateOnly(start.date) else RecurrenceDateTime.Zoned(start, BerlinTimeZone.id)
    return RuleRecurrence(first, parsedRule.copy(until = end)).occurrences()
        .map { it.inBerlin(timeOfDay = Midnight) }
        .takeWhile { it < until }
        .toList()
}

/** A day without a time gets the [timeOfDay]. If a rule ends with a day, the event still takes place on it. */
private fun RecurrenceDateTime.inBerlin(timeOfDay: LocalTime = EndOfDay): LocalDateTime = when (this) {
    is RecurrenceDateTime.DateOnly -> date.atTime(timeOfDay)
    is RecurrenceDateTime.Floating -> dateTime
    is RecurrenceDateTime.Utc -> instant.toLocalDateTime(BerlinTimeZone)
    is RecurrenceDateTime.Zoned -> dateTime
}
