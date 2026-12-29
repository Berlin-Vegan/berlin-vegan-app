package org.berlinvegan.app.events

import androidx.compose.runtime.Composable
import kotlinx.browser.document
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.url.URL
import org.w3c.files.Blob
import org.w3c.files.BlobPropertyBag

private const val FILE_TYPE = "text/calendar"

/** Downloads the event as a file. The calendar app of the computer opens it. */
@Composable
internal actual fun rememberAddToCalendar(): (Event) -> Boolean = { event ->
    val file = URL.createObjectURL(Blob(arrayOf(event.toCalendarFile()), BlobPropertyBag(FILE_TYPE)))
    with(document.createElement("a") as HTMLAnchorElement) {
        href = file
        download = "berlin-vegan.ics"
        click()
    }
    // Safari starts the download later, so the small file stays in memory until the page is closed.
    true
}
