package org.berlinvegan.app.events

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

/** If a rule ends with a day, the event still takes place on it. */
internal val EndOfDay = LocalTime(23, 59, 59)

/**
 * All start times of a recurring event before [until]. [rule] is an RRULE from iCalendar, for example
 * "FREQ=MONTHLY;BYDAY=3WE". Fails if the rule is invalid.
 */
internal expect fun recurrences(
    rule: String,
    start: LocalDateTime,
    isAllDay: Boolean,
    until: LocalDateTime,
): List<LocalDateTime>
