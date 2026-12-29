package org.berlinvegan.app.places

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.berlinvegan.app.places.OpeningStatus.Closed
import org.berlinvegan.app.places.OpeningStatus.Open

class OpeningStatusTest {

    /** 2026-12-07 is a Monday, and the week has no public holiday. */
    private fun at(day: Int, hour: Int, minute: Int = 0) = LocalDateTime(2026, 12, 6 + day, hour, minute)

    private val hours = OpeningHours(
        listOf("12:00 - 22:00", null, "00:00 - 00:00", "18:00 - 00:00", "18:00 - 02:00", null, "10:00 - 16:00")
            .map { it?.toOpeningTime() },
    )

    @Test
    fun opensAndClosesOnTheSameDay() {
        assertEquals(Closed(opensAt = LocalTime(12, 0)), hours.statusAt(at(1, 11, 59)))
        assertEquals(Open(until = LocalTime(22, 0)), hours.statusAt(at(1, 12)))
        assertEquals(Closed(opensAt = null), hours.statusAt(at(1, 22)))
        assertEquals(Closed(opensAt = null), hours.statusAt(at(2, 13)))
    }

    @Test
    fun handlesMidnight() {
        assertEquals(Open(until = null), hours.statusAt(at(3, 4)))
        assertEquals(Open(until = LocalTime(0, 0)), hours.statusAt(at(4, 23, 59)))
        assertEquals(Closed(opensAt = LocalTime(18, 0)), hours.statusAt(at(5, 0)))
        assertEquals(Open(until = LocalTime(2, 0)), hours.statusAt(at(5, 23)))
        assertEquals(Open(until = LocalTime(2, 0)), hours.statusAt(at(6, 1, 59)))
        assertEquals(Closed(opensAt = null), hours.statusAt(at(6, 2)))
    }

    @Test
    fun usesSundayOnPublicHolidays() {
        // Christmas Day 2026 is a Friday. The bar would be open from 18:00 to 02:00.
        assertEquals(Open(until = LocalTime(16, 0)), hours.statusAt(LocalDateTime(2026, 12, 25, 12, 0)))
        assertEquals(Closed(opensAt = null), hours.statusAt(LocalDateTime(2026, 12, 25, 19, 0)))
        // The night after a holiday also follows Sunday.
        assertEquals(Closed(opensAt = LocalTime(10, 0)), hours.statusAt(LocalDateTime(2026, 12, 26, 1, 0)))
    }

    @Test
    fun saysNothingWithoutTimes() = assertNull(OpeningHours(note = "By appointment").statusAt(at(1, 12)))
}
