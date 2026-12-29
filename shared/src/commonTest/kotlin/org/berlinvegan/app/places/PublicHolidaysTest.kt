package org.berlinvegan.app.places

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

class PublicHolidaysTest {

    private fun holidaysIn(year: Int): List<String> =
        generateSequence(LocalDate(year, 1, 1)) { it.plus(DatePeriod(days = 1)) }
            .takeWhile { it.year == year }
            .filter { it.isPublicHolidayInBerlin() }
            .map { it.toString().substringAfter('-') }
            .toList()

    @Test
    fun knowsAllHolidaysOfAYear() {
        assertEquals(
            listOf("01-01", "03-08", "04-03", "04-06", "05-01", "05-14", "05-25", "10-03", "12-25", "12-26"),
            holidaysIn(2026),
        )
        assertEquals(
            listOf("01-01", "03-08", "03-26", "03-29", "05-01", "05-06", "05-17", "10-03", "12-25", "12-26"),
            holidaysIn(2027),
        )
    }

    @Test
    fun knowsTheSingleHolidayIn2028() = assertEquals(true, "06-17" in holidaysIn(2028))

    @Test
    fun findsEarlyAndLateEaster() {
        assertEquals(LocalDate(2008, 3, 23), easterSunday(2008))
        assertEquals(LocalDate(2038, 4, 25), easterSunday(2038))
        assertEquals(LocalDate(2049, 4, 18), easterSunday(2049))
    }
}
