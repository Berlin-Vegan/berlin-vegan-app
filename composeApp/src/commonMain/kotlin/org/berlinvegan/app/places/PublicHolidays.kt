package org.berlinvegan.app.places

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.plus

/** Holidays with the same date every year. International Women's Day is only a holiday in some states. */
private val fixedHolidays = setOf(
    Month.JANUARY to 1,
    Month.MARCH to 8,
    Month.MAY to 1,
    Month.OCTOBER to 3,
    Month.DECEMBER to 25,
    Month.DECEMBER to 26,
)

/** Holidays that Berlin has only once: 75 years after the uprising of 1953. */
private val singleHolidays = setOf(LocalDate(2028, 6, 17))

/** Good Friday, Easter Monday, Ascension Day and Whit Monday, in days after Easter Sunday. */
private val holidaysAroundEaster = setOf(-2, 1, 39, 50)

/** Public holidays in Berlin. Easter Sunday and Whit Sunday are missing because they are Sundays anyway. */
internal fun LocalDate.isPublicHolidayInBerlin(): Boolean =
    (month to day) in fixedHolidays ||
        this in singleHolidays ||
        holidaysAroundEaster.any { easterSunday(year).plus(DatePeriod(days = it)) == this }

/** The anonymous Gregorian algorithm, also known as Meeus/Jones/Butcher. */
internal fun easterSunday(year: Int): LocalDate {
    val a = year % 19
    val b = year / 100
    val c = year % 100
    val d = (19 * a + b - b / 4 - (b - (b + 8) / 25 + 1) / 3 + 15) % 30
    val e = (32 + 2 * (b % 4) + 2 * (c / 4) - d - c % 4) % 7
    val f = d + e - 7 * ((a + 11 * d + 22 * e) / 451) + 114
    return LocalDate(year, f / 31, f % 31 + 1)
}
