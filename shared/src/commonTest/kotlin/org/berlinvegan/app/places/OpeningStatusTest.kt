package org.berlinvegan.app.places

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import org.berlinvegan.app.testData

/** The cases are in `testdata/opening-hours.json`. The iOS app has to pass them too. */
class OpeningStatusTest {

    @Serializable
    private class Cases(val status: List<StatusCases>, val groups: List<GroupCase>)

    @Serializable
    private class StatusCases(val name: String, val days: List<String?>, val cases: List<StatusCase>)

    @Serializable
    private class StatusCase(
        val now: LocalDateTime,
        val status: String?,
        val until: LocalTime? = null,
        val opensAt: LocalTime? = null,
    ) {
        val expected: OpeningStatus?
            get() = when (status) {
                "open" -> OpeningStatus.Open(until)
                "closed" -> OpeningStatus.Closed(opensAt)
                null -> null
                else -> error("Unknown status $status")
            }
    }

    @Serializable
    private class GroupCase(val name: String, val days: List<String?>, val expected: List<Group>)

    @Serializable
    private class Group(val firstDay: Int, val lastDay: Int, val time: String?)

    private val cases = testData<Cases>("opening-hours.json")

    private fun openingHours(days: List<String?>) = OpeningHours(days.map { it?.toOpeningTime() })

    @Test
    fun knowsWhetherAPlaceIsOpen() {
        for (group in cases.status) {
            val hours = openingHours(group.days)
            for (case in group.cases) {
                assertEquals(case.expected, hours.statusAt(case.now), "${group.name}, ${case.now}")
            }
        }
    }

    @Test
    fun groupsNeighboringDaysWithTheSameTime() {
        for (case in cases.groups) {
            val expected = case.expected.map { OpeningDays(it.firstDay, it.lastDay, it.time?.toOpeningTime()) }
            assertEquals(expected, openingHours(case.days).grouped(), case.name)
        }
    }
}
