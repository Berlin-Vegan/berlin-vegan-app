package org.berlinvegan.app.places

import kotlin.time.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

sealed interface OpeningStatus {
    /** [until] is null if the place never closes. */
    data class Open(val until: LocalTime?) : OpeningStatus

    /** [opensAt] is null if the place does not open again today. */
    data class Closed(val opensAt: LocalTime?) : OpeningStatus
}

/** The opening times are local times in Berlin, also if the phone uses another time zone. */
internal fun berlinTime(): LocalDateTime =
    Clock.System.now().toLocalDateTime(TimeZoneContext.System.get("Europe/Berlin"))

/**
 * Null if the source gives no times. It has no times for public holidays, so the times of Sunday count
 * on these days, as in the old app.
 */
fun OpeningHours.statusAt(now: LocalDateTime): OpeningStatus? {
    if (!hasTimes) return null
    val today = now.date.openingDay()
    val yesterday = now.date.minus(DatePeriod(days = 1)).openingDay()

    // A bar that closes at 02:00 is still open from the day before.
    val lastNight = days[yesterday]
    if (lastNight != null && lastNight.end < lastNight.start && now.time < lastNight.end) {
        return OpeningStatus.Open(until = lastNight.end)
    }
    val times = days[today] ?: return OpeningStatus.Closed(opensAt = null)
    return when {
        times.isAllDay -> OpeningStatus.Open(until = null)
        now.time < times.start -> OpeningStatus.Closed(opensAt = times.start)
        now.time < times.end || times.end < times.start -> OpeningStatus.Open(until = times.end)
        else -> OpeningStatus.Closed(opensAt = null)
    }
}

/** The index in [OpeningHours.days]. */
private fun LocalDate.openingDay(): Int =
    if (isPublicHolidayInBerlin()) OpeningHours.SUNDAY else dayOfWeek.isoDayNumber - 1
