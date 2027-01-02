package org.berlinvegan.app.events

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable
import org.berlinvegan.app.testData

/** The cases are in `testdata/calendar.json`. The iOS app has to pass them too. */
class CalendarReaderTest {

    @Serializable
    private class Cases(val from: LocalDateTime, val until: LocalDateTime, val cases: List<Case>)

    /** Each event is a list of lines. */
    @Serializable
    private class Case(val name: String, val events: List<List<String>>, val expected: List<Expected>)

    @Serializable
    private data class Expected(
        val title: String,
        val start: LocalDateTime,
        val end: LocalDateTime,
        val isAllDay: Boolean = false,
        val location: String? = null,
        val description: String? = null,
        val website: String? = null,
    )

    private val cases = testData<Cases>("calendar.json")

    private fun calendar(events: List<List<String>>) =
        listOf("BEGIN:VCALENDAR") + events.flatMap { listOf("BEGIN:VEVENT") + it + "END:VEVENT" } + "END:VCALENDAR"

    private fun read(lines: List<String>) =
        CalendarReader(cases.from, cases.until).apply { lines.forEach(::readLine) }.events()

    @Test
    fun readsTheEventsOfACalendar() {
        for (case in cases.cases) {
            val events = read(calendar(case.events)).map {
                Expected(it.title, it.start, it.end, it.isAllDay, it.location, it.description, it.website)
            }
            assertEquals(case.expected, events, case.name)
        }
    }

    @Test
    fun rejectsAnIncompleteFile() {
        val lines = calendar(listOf(listOf("UID:1", "SUMMARY:A", "DTSTART:20270101T180000Z")))

        assertFailsWith<IllegalStateException> { read(lines.dropLast(1)) }
    }

    @Test
    fun aPartyUntilTheMorningCountsForOneDay() {
        val party = Event("1", "Party", LocalDateTime(2027, 1, 1, 22, 0), LocalDateTime(2027, 1, 2, 6, 0))
        val festival = party.copy(end = LocalDateTime(2027, 1, 4, 0, 0))

        assertFalse(party.isOn(LocalDate(2027, 1, 2)))
        assertTrue(festival.isOn(LocalDate(2027, 1, 3)))
        assertFalse(festival.isOn(LocalDate(2027, 1, 4)))
    }

    @Test
    fun listsRunningEventsUnderToday() {
        val now = LocalDateTime(2027, 1, 2, 12, 0)
        val over = Event("over", "", LocalDateTime(2027, 1, 2, 9, 0), LocalDateTime(2027, 1, 2, 11, 0))
        val running = Event("running", "", LocalDateTime(2026, 12, 1, 0, 0), LocalDateTime(2027, 2, 1, 0, 0), true)
        val next = Event("next", "", LocalDateTime(2027, 1, 3, 9, 0), LocalDateTime(2027, 1, 3, 11, 0))

        val byDay = listOf(over, running, next).upcomingByDay(now)

        assertEquals(mapOf(now.date to listOf(running), LocalDate(2027, 1, 3) to listOf(next)), byDay)
    }
}
