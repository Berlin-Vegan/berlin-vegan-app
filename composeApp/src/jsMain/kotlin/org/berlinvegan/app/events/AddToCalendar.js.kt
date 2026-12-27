package org.berlinvegan.app.events

import androidx.compose.runtime.Composable
import kotlin.time.Clock
import kotlinx.browser.document
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import org.berlinvegan.app.BerlinTimeZone
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.url.URL
import org.w3c.files.Blob
import org.w3c.files.BlobPropertyBag

private const val FILE_TYPE = "text/calendar"

/** Downloads the event as a file. The calendar app of the computer opens it. */
@Composable
internal actual fun rememberAddToCalendar(): (Event) -> Boolean = { event ->
    val file = URL.createObjectURL(Blob(arrayOf(event.toCalendarFile()), BlobPropertyBag(FILE_TYPE)))
    with(document.createElement("a") as HTMLAnchorElement) {
        href = file
        download = "berlin-vegan.ics"
        click()
    }
    // Safari starts the download later, so the small file stays in memory until the page is closed.
    true
}

internal fun Event.toCalendarFile(): String {
    val entry = Ical.Component("vevent")
    entry.addPropertyWithValue("uid", id)
    entry.addPropertyWithValue("dtstamp", utc(Clock.System.now().toString()))
    entry.addPropertyWithValue("dtstart", if (isAllDay) Ical.Time.fromDateString("${start.date}") else utc(start))
    // The day after the last one.
    val dayAfter = lastDay.plus(DatePeriod(days = 1))
    entry.addPropertyWithValue("dtend", if (isAllDay) Ical.Time.fromDateString("$dayAfter") else utc(end))
    entry.addPropertyWithValue("summary", title)
    location?.let { entry.addPropertyWithValue("location", it) }
    val text = listOfNotNull(website, description).joinToString("\n\n")
    if (text.isNotEmpty()) entry.addPropertyWithValue("description", text)

    val calendar = Ical.Component("vcalendar")
    calendar.addPropertyWithValue("version", "2.0")
    calendar.addPropertyWithValue("prodid", "-//Berlin-Vegan//App//DE")
    calendar.addSubcomponent(entry)
    return calendar.toString()
}

private fun utc(time: LocalDateTime) = utc("${time.toInstant(BerlinTimeZone, TransitionHandler.USE_OFFSET_BEFORE)}")

/** Leaves out the parts of a second, which the format does not know. */
private fun utc(instant: String) = Ical.Time.fromDateTimeString(instant.take("2027-01-15T19:00:00".length) + "Z")
