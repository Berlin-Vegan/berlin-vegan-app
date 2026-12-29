package org.berlinvegan.app.events

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDateTime

class EventsRepositoryTest {

    @Test
    fun showsAnEventTwiceOnlyIfThePostalCodesDiffer() {
        fun locations(main: String?, facebook: String?): List<String?> {
            val start = LocalDateTime(2026, 12, 27, 11, 0)
            val event = Event(id = "main", title = "Brunch", start = start, end = start, location = main)
            val other = event.copy(id = "facebook", title = "Brunch | Berlin", location = facebook)
            return listOf(event).withEventsFrom(listOf(other)).map { it.location }
        }

        val main = "Hall, Main Street 138, 13089 Berlin"
        val elsewhere = "Side Street 1A, 10555 Berlin"
        assertEquals(listOf<String?>(main, elsewhere), locations(main, elsewhere))
        assertEquals(listOf<String?>(main), locations(main, "Main St. 138, 13089 Berlin, Germany"))
        assertEquals(listOf<String?>(main), locations(main, "Hall"))
        assertEquals(listOf<String?>(main), locations(main, null))
        assertEquals(listOf<String?>(null), locations(null, main))
    }
}
