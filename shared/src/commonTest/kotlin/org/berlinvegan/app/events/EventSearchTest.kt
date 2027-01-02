package org.berlinvegan.app.events

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDateTime

class EventSearchTest {

    private val now = LocalDateTime(2026, 12, 27, 12, 0)

    private val events = listOf(
        event("over", "Küfa", day = 26),
        event("brunch", "Mitbringbrunch", day = 28).copy(location = "Café Mitte", description = "Bitte Kuchen"),
        event("kufa", "Küfa in Neukölln", day = 29),
    )

    private fun event(id: String, title: String, day: Int) =
        Event(id, title, LocalDateTime(2026, 12, day, 18, 0), LocalDateTime(2026, 12, day, 20, 0))

    private fun found(query: String) =
        events.upcoming(now).filter { (_, event) -> event.matchesQuery(query) }
            .map { (day, event) -> day.day to event.id }

    @Test
    fun findsUpcomingEventsByTitleLocationAndDescription() {
        assertEquals(listOf(29 to "kufa"), found("kufa"))
        assertEquals(listOf(28 to "brunch"), found("kuchen cafe brunch"))
        assertEquals(emptyList(), found("brunch neukolln"))
    }
}
