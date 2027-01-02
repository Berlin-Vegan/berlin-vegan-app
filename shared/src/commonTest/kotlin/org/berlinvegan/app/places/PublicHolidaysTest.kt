package org.berlinvegan.app.places

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable
import org.berlinvegan.app.testData

/** The cases are in `testdata/public-holidays.json`. The iOS app has to pass them too. */
class PublicHolidaysTest {

    /** The holidays have the month and the day, for example "12-25". */
    @Serializable
    private class Cases(val years: Map<Int, List<String>>, val easterSundays: List<LocalDate>)

    private val cases = testData<Cases>("public-holidays.json")

    private fun holidaysIn(year: Int): List<String> =
        generateSequence(LocalDate(year, 1, 1)) { it.plus(DatePeriod(days = 1)) }
            .takeWhile { it.year == year }
            .filter { it.isPublicHolidayInBerlin() }
            .map { it.toString().substringAfter('-') }
            .toList()

    @Test
    fun knowsAllHolidaysOfAYear() = assertEquals(cases.years, cases.years.mapValues { holidaysIn(it.key) })

    @Test
    fun findsEarlyAndLateEaster() =
        assertEquals(cases.easterSundays, cases.easterSundays.map { easterSunday(it.year) })
}
