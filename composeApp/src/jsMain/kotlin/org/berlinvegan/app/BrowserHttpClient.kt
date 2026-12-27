package org.berlinvegan.app

import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.plugin
import io.ktor.http.takeFrom
import kotlinx.browser.document
import kotlinx.coroutines.CancellationException
import org.w3c.dom.url.URL

private const val GOOGLE_CALENDAR = "https://calendar.google.com/calendar/ical/"

/**
 * A browser loads the photos of the website and the calendars of Google only for a page on the same server. So the app
 * asks the server that it comes from. This is the website itself, or the local server from local-server.js.
 */
internal fun browserHttpClient() = HttpClient(Js).apply {
    plugin(HttpSend).intercept { request ->
        request.url.takeFrom(urlOnOwnServer(request.url.buildString(), document.baseURI))
        try {
            execute(request)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // An error of the browser is no Exception in Kotlin, and the app handles only those.
            throw IllegalStateException("${request.url} is not available", e)
        }
    }
}

/** The calendars are files next to the [page], for example calendars/berlin.vegan@googlemail.com.ics. */
internal fun urlOnOwnServer(url: String, page: String): String = when {
    url.startsWith("$WEBSITE/") -> URL(url.removePrefix(WEBSITE), page).href
    url.startsWith(GOOGLE_CALENDAR) -> {
        val calendarId = url.removePrefix(GOOGLE_CALENDAR).substringBefore('/').replace("%40", "@")
        URL("calendars/$calendarId.ics", page).href
    }
    else -> url
}
