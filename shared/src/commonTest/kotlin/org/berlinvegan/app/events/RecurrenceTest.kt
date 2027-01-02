package org.berlinvegan.app.events

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable
import org.berlinvegan.app.testData

/** The cases are in `testdata/recurrences.json`. The iOS app has to pass them too. */
class RecurrenceTest {

    @Serializable
    private class Cases(
        val start: LocalDateTime,
        val until: LocalDateTime,
        val valid: List<Case>,
        val invalid: List<String>,
    )

    @Serializable
    private class Case(
        val name: String,
        val rule: String,
        val until: LocalDateTime? = null,
        val dates: List<LocalDate>,
    )

    private val cases = testData<Cases>("recurrences.json")

    @Test
    fun calculatesAllDatesOfARule() {
        for (case in cases.valid) {
            val starts = recurrences(case.rule, cases.start, isAllDay = false, case.until ?: cases.until)
            assertEquals(case.dates.map { LocalDateTime(it, cases.start.time) }, starts, case.name)
        }
    }

    /** Some of them would have millions of dates, more than a phone can hold. */
    @Test
    fun rejectsInvalidRulesAndThoseForHoursAndSeconds() {
        for (rule in cases.invalid) {
            assertFailsWith<Exception>(rule) { recurrences(rule, cases.start, isAllDay = false, cases.until) }
        }
    }
}
