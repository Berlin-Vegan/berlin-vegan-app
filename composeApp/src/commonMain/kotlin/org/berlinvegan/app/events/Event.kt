package org.berlinvegan.app.events

import kotlin.time.Duration.Companion.days
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.serialization.Serializable

/**
 * One date of an event. A recurring event is a list of these. [start] and [end] are local times in Berlin.
 * An event for whole days ends at midnight after its last day.
 */
@Serializable
data class Event(
    val id: String,
    val title: String,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val isAllDay: Boolean = false,
    val location: String? = null,
    val description: String? = null,
    val website: String? = null,
) {
    /** The last day in the calendar. A party until the next morning only counts for the day it starts. */
    val lastDay: LocalDate
        get() = when {
            !isLong -> start.date
            end.time == LocalTime(0, 0) -> end.date.minus(DatePeriod(days = 1))
            else -> end.date
        }

    val isLong: Boolean get() = end.toInstant(TimeZone.UTC) - start.toInstant(TimeZone.UTC) > 1.days

    fun isOn(day: LocalDate): Boolean = day in start.date..lastDay
}

/** Events that have not ended yet by day. An event that has already started is listed under today. */
fun List<Event>.upcomingByDay(now: LocalDateTime): Map<LocalDate, List<Event>> =
    filter { it.end > now }.groupBy { maxOf(it.start.date, now.date) }
