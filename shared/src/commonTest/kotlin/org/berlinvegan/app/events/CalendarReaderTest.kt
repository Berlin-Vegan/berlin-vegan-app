package org.berlinvegan.app.events

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

private val from = LocalDateTime(2026, 12, 26, 0, 0)
private val until = LocalDateTime(2027, 12, 26, 0, 0)

private fun calendar(vararg events: String) =
    events.joinToString("", "BEGIN:VCALENDAR\n", "END:VCALENDAR\n") { "BEGIN:VEVENT\n${it.trimIndent()}\nEND:VEVENT\n" }

class CalendarReaderTest {

    private fun read(vararg events: String): List<Event> = readText(calendar(*events))

    private fun readText(text: String) =
        CalendarReader(from, until).apply { text.lines().forEach(::readLine) }.events()

    private fun List<Event>.starts() = map { it.start.toString() }

    @Test
    fun convertsTimesToBerlin() {
        val events = read(
            """
            UID:winter
            SUMMARY:Winter
            DTSTART:20270115T180000Z
            DTEND:20270115T200000Z
            """,
            """
            UID:summer
            SUMMARY:Summer
            DTSTART:20270715T180000Z
            DTEND:20270715T200000Z
            """,
            """
            UID:london
            SUMMARY:London
            DTSTART;TZID=Europe/London:20270801T180000
            DTEND;TZID=Europe/London:20270801T200000
            """,
        )

        assertEquals(listOf("2027-01-15T19:00", "2027-07-15T20:00", "2027-08-01T19:00"), events.starts())
        assertEquals(LocalDateTime(2027, 1, 15, 21, 0), events.first().end)
    }

    @Test
    fun readsFoldedLinesAndEscapedText() {
        val event = read(
            """
            UID:1
            SUMMARY:Küfa\, Musik
              und mehr
            LOCATION:Teststr. 1\, 10117 Berlin
            DTSTART:20270115T180000Z
            DESCRIPTION:<a href="https://www.google.com/url?q=https://example.org/%23a&amp\;sa=D">https://example.org</a>
            BEGIN:VALARM
            DESCRIPTION:Reminder
            END:VALARM
            """,
        ).single()

        assertEquals("Küfa, Musik und mehr", event.title)
        assertEquals("Teststr. 1, 10117 Berlin", event.location)
        assertEquals("https://example.org/#a", event.website)
        assertEquals(null, event.description)
    }

    /** Some descriptions in the real calendars contain this character. */
    @Test
    fun readsParametersInQuotes() {
        val event = read(
            """
            UID:london
            SUMMARY;ALTREP="https://example.org/a;b":Tea: at five
            DTSTART;TZID="Europe/London":20270801T180000
            """,
        ).single()

        assertEquals("Tea: at five", event.title)
        assertEquals(LocalDateTime(2027, 8, 1, 19, 0), event.start)
    }

    @Test
    fun readsTextWithTheLineSeparatorOfUnicode() {
        val event = read(
            """
            UID:1
            SUMMARY:Brunch
            DTSTART:20270115T180000Z
            DESCRIPTION:Bring a cake\u2028and friends
            """.replace("\\u2028", "\u2028"),
        ).single()

        assertEquals("Bring a cake\u2028and friends", event.description)
    }

    @Test
    fun repeatsAtTheSameLocalTimeWithoutExceptions() {
        val events = read(
            """
            UID:1
            SUMMARY:Brunch
            DTSTART;TZID=Europe/Berlin:20250316T110000
            DTEND;TZID=Europe/Berlin:20250316T140000
            RRULE:FREQ=MONTHLY;UNTIL=20270531T215959Z;BYDAY=3SU
            EXDATE;TZID=Europe/Berlin:20270221T110000
            """,
        )

        assertEquals(
            listOf("2027-01-17T11:00", "2027-03-21T11:00", "2027-04-18T11:00", "2027-05-16T11:00"),
            events.starts(),
        )
        assertEquals(LocalDateTime(2027, 4, 18, 14, 0), events[2].end)
    }

    @Test
    fun replacesMovedAndCancelledDates() {
        val events = read(
            """
            UID:1
            SUMMARY:Moved
            RECURRENCE-ID;TZID=Europe/Berlin:20270108T190000
            DTSTART;TZID=Europe/Berlin:20270109T200000
            """,
            """
            UID:1
            SUMMARY:Weekly
            DTSTART;TZID=Europe/Berlin:20270101T190000
            RRULE:FREQ=WEEKLY;COUNT=4
            """,
            """
            UID:1
            SUMMARY:Weekly
            STATUS:CANCELLED
            RECURRENCE-ID;TZID=Europe/Berlin:20270115T190000
            DTSTART;TZID=Europe/Berlin:20270115T190000
            """,
        )

        assertEquals(listOf("2027-01-01T19:00", "2027-01-09T20:00", "2027-01-22T19:00"), events.starts())
        assertEquals("Moved", events[1].title)
    }

    @Test
    fun acceptsDaysAsEndOfARule() {
        val daily = "SUMMARY:Daily\nRRULE:FREQ=DAILY;UNTIL=20270102"

        assertEquals(2, read("UID:1\nDTSTART:20270101T190000Z\n$daily").size)
        assertEquals(2, read("UID:1\nDTSTART;VALUE=DATE:20270101\n$daily").size)
    }

    @Test
    fun keepsOnlyCurrentEventsOfTheNextYear() {
        val events = read(
            "UID:old\nSUMMARY:Old\nDTSTART:20261225T180000Z\nDTEND:20261225T200000Z",
            "UID:running\nSUMMARY:Exhibition\nDTSTART;VALUE=DATE:20261201\nDTEND;VALUE=DATE:20270110",
            "UID:typo\nSUMMARY:Typo\nDTSTART:20421221T093000Z\nDTEND:24021221T153000Z",
        )

        assertEquals(listOf("Exhibition"), events.map { it.title })
        assertEquals(LocalDate(2027, 1, 9), events.single().lastDay)
    }

    @Test
    fun skipsOnlyEventsWithMistakes() {
        val events = read(
            "UID:no-start\nSUMMARY:No start",
            "UID:bad-date\nSUMMARY:Bad date\nDTSTART:20271350T180000Z",
            "UID:short-date\nSUMMARY:Short date\nDTSTART:2027",
            "UID:bad-rule\nSUMMARY:Bad rule\nDTSTART:20270101T180000Z\nRRULE:FREQ=SOMETIMES",
            "UID:good\nSUMMARY:Good\nDTSTART:20270101T180000Z",
        )

        assertEquals(listOf("Good"), events.map { it.title })
    }

    @Test
    fun rejectsAnIncompleteFile() {
        val text = calendar("UID:1\nSUMMARY:A\nDTSTART:20270101T180000Z").substringBefore("END:VCALENDAR")

        assertFailsWith<IllegalStateException> { readText(text) }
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

    @Test
    fun keepsAnEventWithABrokenLink() {
        val events = read(
            """
            UID:broken
            SUMMARY:Broken
            DTSTART:20270115T180000Z
            DESCRIPTION:<a href="https://www.google.com/url?q=https://example.org/100%zz">Link</a>
            """,
            """
            UID:good
            SUMMARY:Good
            DTSTART:20270116T180000Z
            """,
        )

        assertEquals(listOf("Broken", "Good"), events.map { it.title })
    }
}
