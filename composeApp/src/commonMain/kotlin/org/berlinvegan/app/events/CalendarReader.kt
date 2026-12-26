package org.berlinvegan.app.events

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.berlinvegan.app.BerlinTimeZone

private val PropertyLine = Regex("""([A-Z-]+)((?:;[^=]+=(?:"[^"]*"|[^;:"]*))*):(.*)""")
private val ZoneParameter = Regex(""";TZID="?([^;:"]+)""")
private val Midnight = LocalTime(0, 0)

/**
 * Reads the events of an iCalendar file line by line, so the many old events never fill the memory. It keeps
 * events that end after [from] and start before [until]. It supports what Google Calendar writes: recurring
 * events with exceptions and with single dates that were moved or changed.
 */
internal class CalendarReader(private val from: LocalDateTime, private val until: LocalDateTime) {

    private class Property(val parameters: String, val value: String)

    private class Entry {
        val properties = mutableMapOf<String, Property>()
        val exceptions = mutableListOf<Property>()
    }

    private class Series(val uid: String, val first: Event, val rule: String, val exceptions: Set<LocalDateTime>)

    private val events = mutableListOf<Event>()
    private val series = mutableListOf<Series>()

    /** The original start times of single dates that have their own entry, by the ID of the series. */
    private val replacedDates = mutableMapOf<String, MutableSet<LocalDateTime>>()

    private var entry: Entry? = null
    private var nestedParts = 0
    private var isComplete = false

    /** A long line continues in the next one, which then starts with a space. */
    private val line = StringBuilder()

    fun readLine(text: String) {
        if (text.startsWith(' ') || text.startsWith('\t')) {
            line.append(text, 1, text.length)
        } else {
            if (line.isNotEmpty()) readProperty(line.toString())
            line.clear().append(text)
        }
    }

    /** All events in the order of their start. Fails if the file is incomplete. */
    fun events(): List<Event> {
        readLine("")
        check(isComplete) { "The calendar has no end" }
        return (events + series.flatMap { it.dates() }).distinctBy { it.id }.sortedBy { it.start }
    }

    private fun readProperty(text: String) {
        val current = entry
        when {
            text == "END:VCALENDAR" -> isComplete = true
            text == "BEGIN:VEVENT" -> entry = Entry()
            current == null -> {}
            text == "END:VEVENT" -> {
                entry = null
                add(current)
            }
            // An event can contain other parts, for example a reminder with its own description.
            text.startsWith("BEGIN:") -> nestedParts++
            text.startsWith("END:") -> nestedParts--
            nestedParts == 0 -> {
                val (name, parameters, value) = PropertyLine.matchEntire(text)?.destructured ?: return
                val property = Property(parameters, value)
                if (name == "EXDATE") current.exceptions += property else current.properties[name] = property
            }
        }
    }

    private fun add(entry: Entry) {
        try {
            val uid = entry.text("UID") ?: return
            val originalStart = entry.properties["RECURRENCE-ID"]
            if (originalStart != null) replacedDates.getOrPut(uid, ::mutableSetOf) += originalStart.times()
            if (entry.text("STATUS") == "CANCELLED") return

            val rule = entry.properties["RRULE"]?.value
            val event = entry.toEvent(uid) ?: return
            if (rule != null) {
                series += Series(uid, event, rule, entry.exceptions.flatMap { it.times() }.toSet())
            } else if (event.end > from && event.start < until) {
                events += event
            }
        } catch (e: IllegalArgumentException) {
            println("Skipping an event: $e")
        }
    }

    private fun Entry.toEvent(uid: String): Event? {
        val title = text("SUMMARY") ?: return null
        val startProperty = requireNotNull(properties["DTSTART"]) { "$title has no start" }
        val start = startProperty.times().single()
        val isAllDay = startProperty.value.length == DATE_LENGTH
        val end = properties["DTEND"]?.times()?.single()
            ?: if (isAllDay) start.date.plus(DatePeriod(days = 1)).atTime(Midnight) else start
        val description = text("DESCRIPTION")?.let(::htmlToText)?.ifEmpty { null }
        val link = description?.let { WebAddress.find(it)?.value }
        return Event(
            id = eventId(uid, start),
            title = title,
            start = start,
            end = maxOf(start, end),
            isAllDay = isAllDay,
            location = text("LOCATION"),
            // Most descriptions are only a link.
            description = description.takeIf { it != link },
            website = text("URL") ?: link,
        )
    }

    private fun Series.dates(): List<Event> {
        val duration = first.end.toInstant(TimeZone.UTC) - first.start.toInstant(TimeZone.UTC)
        val starts = try {
            recurrences(rule, first.start, first.isAllDay, until)
        } catch (e: Exception) {
            println("Skipping \"${first.title}\" with the rule $rule: $e")
            return emptyList()
        }
        return (starts - exceptions - replacedDates[uid].orEmpty()).map { start ->
            val end = (start.toInstant(TimeZone.UTC) + duration).toLocalDateTime(TimeZone.UTC)
            first.copy(id = eventId(uid, start), start = start, end = end)
        }.filter { it.end > from }
    }

    private fun eventId(uid: String, start: LocalDateTime) = "$uid/$start"

    private fun Entry.text(name: String): String? =
        properties[name]?.value?.replace(EscapedCharacter) { match ->
            match.groupValues[1].let { if (it == "n" || it == "N") "\n" else it }
        }?.trim()?.ifEmpty { null }

    /** One or more times, in Berlin time. A date without a time becomes midnight. */
    private fun Property.times(): List<LocalDateTime> = value.split(',').map { text ->
        val date = LocalDate(text.substring(0, 4).toInt(), text.substring(4, 6).toInt(), text.substring(6, 8).toInt())
        if (text.length == DATE_LENGTH) return@map date.atTime(Midnight)
        val time = date.atTime(
            hour = text.substring(9, 11).toInt(),
            minute = text.substring(11, 13).toInt(),
            second = text.substring(13, 15).toInt(),
        )
        val zone = when {
            text.endsWith('Z') -> TimeZone.UTC
            else -> ZoneParameter.find(parameters)?.let { TimeZoneContext.System.get(it.groupValues[1]) }
        }
        if (zone == null || zone == BerlinTimeZone) return@map time
        time.toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE).toLocalDateTime(BerlinTimeZone)
    }

    private companion object {
        /** For example 20261226. */
        const val DATE_LENGTH = 8
        val EscapedCharacter = Regex("""\\(.)""")
    }
}
