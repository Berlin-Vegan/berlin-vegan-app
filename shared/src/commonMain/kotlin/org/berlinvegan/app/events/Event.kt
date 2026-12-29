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
import org.berlinvegan.app.WEBSITE
import org.berlinvegan.app.containsWords
import org.berlinvegan.app.simplified

internal const val STAMMTISCH_PAGE = "$WEBSITE/aktivitaeten/berlin-vegan-stammtisch/"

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

    /**
     * True for the regular meeting of Berlin-Vegan itself. Others also have a "Stammtisch". With anything else in the
     * title it can be canceled, so the app must not invite people to it.
     */
    val isOwnStammtisch: Boolean get() = title.trim().equals("Berlin-Vegan Stammtisch", ignoreCase = true)

    val websitePage: String? get() = if (isOwnStammtisch) STAMMTISCH_PAGE else website

    /** The Stammtisch has a page of its own on the website, so the calendar names the one on Facebook. */
    val facebookPage: String? get() = website?.takeIf { isOwnStammtisch && "facebook.com/" in it }

    /** The text for an entry in the user's own calendar. */
    val calendarText: String get() = listOfNotNull(website, description).joinToString("\n\n")

    /** Everything that the search looks at, see [matchesQuery]. */
    internal val searchText: String by lazy {
        listOfNotNull(title, location, description).joinToString("\n").simplified()
    }
}

/** Events that have not ended yet by day. An event that has already started is listed under today. */
fun List<Event>.upcomingByDay(now: LocalDateTime): Map<LocalDate, List<Event>> =
    filter { it.end > now }.groupBy { maxOf(it.start.date, now.date) }

/** The same events one after the other, each with its day. */
fun List<Event>.upcoming(now: LocalDateTime): List<Pair<LocalDate, Event>> =
    upcomingByDay(now).flatMap { (day, events) -> events.map { day to it } }

/** True if every word of [query] is in the title, location or description. */
fun Event.matchesQuery(query: String): Boolean = searchText.containsWords(query)
