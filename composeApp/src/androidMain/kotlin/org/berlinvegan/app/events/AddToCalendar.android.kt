package org.berlinvegan.app.events

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.berlinvegan.app.BerlinTimeZone

@Composable
internal actual fun rememberAddToCalendar(): (Event) -> Boolean {
    val context = LocalContext.current
    return { event ->
        try {
            context.startActivity(event.toIntent())
            true
        } catch (e: ActivityNotFoundException) {
            println("No calendar app: $e")
            false
        }
    }
}

/** The user saves the entry in the calendar app, so this app needs no permission. */
private fun Event.toIntent() = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, if (isAllDay) noon(start.date) else milliseconds(start))
    .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, if (isAllDay) noon(lastDay) else milliseconds(end))
    .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, isAllDay)
    .putExtra(CalendarContract.Events.TITLE, title)
    .putExtra(CalendarContract.Events.EVENT_LOCATION, location)
    .putExtra(CalendarContract.Events.DESCRIPTION, listOfNotNull(website, description).joinToString("\n\n"))

private fun milliseconds(time: LocalDateTime, zone: TimeZone = BerlinTimeZone): Long =
    time.toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE).toEpochMilliseconds()

/**
 * For all-day events. Android documents UTC for their days, but Google Calendar reads them in the time zone of the
 * phone. At noon in UTC both get the same day.
 */
private fun noon(day: LocalDate): Long = milliseconds(LocalDateTime(day, LocalTime(12, 0)), TimeZone.UTC)
