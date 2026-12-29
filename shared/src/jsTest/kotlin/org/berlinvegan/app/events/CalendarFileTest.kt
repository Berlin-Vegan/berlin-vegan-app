package org.berlinvegan.app.events

import kotlin.test.Test
import kotlin.test.assertContains
import kotlinx.datetime.LocalDateTime

class CalendarFileTest {

    private val event = Event(
        id = "1",
        title = "Küfa, Musik",
        start = LocalDateTime(2027, 7, 15, 19, 0),
        end = LocalDateTime(2027, 7, 15, 21, 30),
        isAllDay = false,
        location = "Teststr. 1, 10117 Berlin",
        description = null,
        website = "https://example.org",
    )

    @Test
    fun writesTheTimesInUtc() {
        val lines = event.toCalendarFile().lines()

        assertContains(lines, "DTSTART:20270715T170000Z")
        assertContains(lines, "DTEND:20270715T193000Z")
        assertContains(lines, "SUMMARY:Küfa\\, Musik")
        assertContains(lines, "LOCATION:Teststr. 1\\, 10117 Berlin")
        assertContains(lines, "DESCRIPTION:https://example.org")
    }

    @Test
    fun endsAllDayEventsOnTheNextDay() {
        val allDay = event.copy(
            start = LocalDateTime(2027, 7, 15, 0, 0),
            end = LocalDateTime(2027, 7, 17, 0, 0),
            isAllDay = true,
        )

        val lines = allDay.toCalendarFile().lines()

        assertContains(lines, "DTSTART;VALUE=DATE:20270715")
        assertContains(lines, "DTEND;VALUE=DATE:20270717")
    }
}
