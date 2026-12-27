package org.berlinvegan.app

import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.plugin
import io.ktor.http.Url
import io.ktor.http.takeFrom
import kotlinx.browser.document
import kotlinx.coroutines.CancellationException
import org.w3c.dom.url.URL

/**
 * A browser loads the photos of the website only for a page on the same server. So the app asks the server that it
 * comes from. This is the website itself, or the local server from local-server.js.
 */
internal fun browserHttpClient() = HttpClient(Js).apply {
    plugin(HttpSend).intercept { request ->
        // Only a parsed address replaces the parameters. A text would add them a second time.
        request.url.takeFrom(Url(urlOnOwnServer(request.url.buildString(), document.baseURI)))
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

internal fun urlOnOwnServer(url: String, page: String): String =
    if (url.startsWith("$WEBSITE/")) URL(url.removePrefix(WEBSITE), page).href else url

/**
 * Google does not allow browsers to load the calendars, so the server has a copy next to the [page], for example
 * calendars/berlin.vegan@googlemail.com.ics.
 */
internal fun calendarUrl(calendarId: String, page: String): String = URL("calendars/$calendarId.ics", page).href
