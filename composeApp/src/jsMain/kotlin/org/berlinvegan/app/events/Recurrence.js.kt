package org.berlinvegan.app.events

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.berlinvegan.app.BerlinTimeZone

private val EndOfDay = LocalTime(23, 59, 59)

/** The library gets all times without a time zone and calculates with them as they are on the clock in Berlin. */
internal actual fun recurrences(
    rule: String,
    start: LocalDateTime,
    isAllDay: Boolean,
    until: LocalDateTime,
): List<LocalDateTime> {
    val dates = try {
        val parsedRule = Ical.Recur.fromString(rule)
        parsedRule.until = parsedRule.until?.lastTimeInBerlin()?.toIcal()
        parsedRule.iterator(if (isAllDay) Ical.Time.fromDateString("${start.date}") else start.toIcal())
    } catch (e: Throwable) {
        // An error of a JavaScript library is no Exception in Kotlin.
        throw IllegalArgumentException("Invalid rule", e)
    }
    return generateSequence { dates.next()?.toLocalDateTime() }.takeWhile { it < until }.toList()
}

/** The end of a rule is usually in UTC. If it is only a day, the event still takes place on it. */
private fun Ical.Time.lastTimeInBerlin(): LocalDateTime = when {
    isDate -> LocalDate(year, month, day).atTime(EndOfDay)
    zone?.tzid == "UTC" -> toLocalDateTime().toInstant(TimeZone.UTC).toLocalDateTime(BerlinTimeZone)
    else -> toLocalDateTime()
}

private fun Ical.Time.toLocalDateTime() = LocalDateTime(year, month, day, hour, minute, second)

private fun LocalDateTime.toIcal(): Ical.Time = Ical.Time.fromDateTimeString(LocalDateTime.Formats.ISO.format(this))
