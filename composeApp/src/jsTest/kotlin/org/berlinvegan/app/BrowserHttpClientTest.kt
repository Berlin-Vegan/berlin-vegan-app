package org.berlinvegan.app

import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlin.js.Promise
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.browser.window
import kotlinx.coroutines.test.runTest
import org.w3c.fetch.Response

private const val PAGE = "https://www.example.org/preview/index.html"

class BrowserHttpClientTest {

    @Test
    fun sendsEveryParameterOnce() = runTest {
        val browser = window.asDynamic()
        val fetch = browser.fetch
        var requested = ""
        browser.fetch = { url: String -> Promise.resolve(Response("")).also { requested = url } }
        try {
            browserHttpClient().get("$WEBSITE/wp-json/posts") { parameter("page", 2) }
        } finally {
            browser.fetch = fetch
        }

        assertEquals("${window.location.origin}/wp-json/posts?page=2", requested)
    }

    @Test
    fun asksItsOwnServerForTheWebsite() {
        assertEquals(
            "https://www.example.org/wp-content/uploads/a.jpg",
            urlOnOwnServer("https://www.berlin-vegan.de/wp-content/uploads/a.jpg", PAGE),
        )
    }

    @Test
    fun findsTheCalendarsNextToThePage() {
        assertEquals(
            "https://www.example.org/preview/calendars/berlin.vegan@googlemail.com.ics",
            calendarUrl("berlin.vegan@googlemail.com", PAGE),
        )
    }

    @Test
    fun leavesOtherServersAlone() {
        val url = "https://data.berlin-vegan.de/media/a.jpg"

        assertEquals(url, urlOnOwnServer(url, PAGE))
    }
}
