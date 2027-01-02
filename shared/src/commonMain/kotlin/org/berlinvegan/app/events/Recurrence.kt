package org.berlinvegan.app.events

import kotlinx.datetime.LocalDateTime

/**
 * All start times of a recurring event before [until]. [rule] is an RRULE from iCalendar, for example
 * "FREQ=MONTHLY;BYDAY=3WE". Fails if the rule is invalid or repeats an event within a day.
 */
internal expect fun recurrences(
    rule: String,
    start: LocalDateTime,
    isAllDay: Boolean,
    until: LocalDateTime,
): List<LocalDateTime>
