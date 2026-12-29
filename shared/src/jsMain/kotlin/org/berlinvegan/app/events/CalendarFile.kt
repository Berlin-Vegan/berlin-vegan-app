package org.berlinvegan.app.events

import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.time.toJSDate
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import org.berlinvegan.app.BerlinTimeZone

/** The event as an iCalendar file. */
fun Event.toCalendarFile(): String {
    val entry = Ical.Component("vevent")
    entry.addPropertyWithValue("uid", id)
    entry.addPropertyWithValue("dtstamp", utc(Clock.System.now()))
    entry.addPropertyWithValue("dtstart", if (isAllDay) Ical.Time.fromDateString("${start.date}") else utc(start))
    // The day after the last one.
    val dayAfter = lastDay.plus(DatePeriod(days = 1))
    entry.addPropertyWithValue("dtend", if (isAllDay) Ical.Time.fromDateString("$dayAfter") else utc(end))
    entry.addPropertyWithValue("summary", title)
    location?.let { entry.addPropertyWithValue("location", it) }
    if (calendarText.isNotEmpty()) entry.addPropertyWithValue("description", calendarText)

    val calendar = Ical.Component("vcalendar")
    calendar.addPropertyWithValue("version", "2.0")
    calendar.addPropertyWithValue("prodid", "-//Berlin-Vegan//App//DE")
    calendar.addSubcomponent(entry)
    return calendar.toString()
}

private fun utc(time: LocalDateTime) = utc(time.toInstant(BerlinTimeZone, TransitionHandler.USE_OFFSET_BEFORE))

private fun utc(time: Instant) = Ical.Time.fromJSDate(time.toJSDate(), useUTC = true)
