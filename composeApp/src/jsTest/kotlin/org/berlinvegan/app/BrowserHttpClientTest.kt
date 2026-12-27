package org.berlinvegan.app

import kotlin.test.Test
import kotlin.test.assertEquals

private const val PAGE = "https://www.example.org/preview/index.html"

class BrowserHttpClientTest {

    @Test
    fun asksItsOwnServerForTheWebsite() {
        assertEquals(
            "https://www.example.org/wp-content/uploads/a.jpg",
            urlOnOwnServer("https://www.berlin-vegan.de/wp-content/uploads/a.jpg", PAGE),
        )
    }

    @Test
    fun findsTheCalendarsNextToThePage() {
        val url = "https://calendar.google.com/calendar/ical/berlin.vegan%40googlemail.com/public/basic.ics"

        assertEquals(
            "https://www.example.org/preview/calendars/berlin.vegan@googlemail.com.ics",
            urlOnOwnServer(url, PAGE),
        )
    }

    @Test
    fun leavesOtherServersAlone() {
        val url = "https://data.berlin-vegan.de/media/a.jpg"

        assertEquals(url, urlOnOwnServer(url, PAGE))
    }
}
