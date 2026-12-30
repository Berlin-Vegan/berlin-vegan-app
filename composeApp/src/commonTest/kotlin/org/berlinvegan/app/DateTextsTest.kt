package org.berlinvegan.app

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class DateTextsTest {
    private val texts = DateTexts(
        months = listOf("January"),
        weekdays = emptyList(),
        date = "%2\$s %1\$d",
        dateWithYear = "%1\$s, %2\$d",
        dateWithWeekday = "",
        monthAndYear = "",
        dayWithEvents = "",
    )
    private val date = LocalDate(2026, 1, 3)

    @Test
    fun showsTheCurrentYearOnlyIfAsked() {
        assertEquals("January 3", texts.date(date, today = LocalDate(2026, 12, 30)))
        assertEquals("January 3, 2026", texts.date(date, today = LocalDate(2027, 1, 1)))
        assertEquals("January 3, 2026", texts.withYear(date))
    }
}
