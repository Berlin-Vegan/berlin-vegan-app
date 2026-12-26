package org.berlinvegan.app.events

import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.isSuccess
import io.ktor.utils.io.readLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.berlinvegan.app.FileStore
import org.berlinvegan.app.ignoringErrors

private const val MAIN_CALENDAR_ID = "berlin.vegan@googlemail.com"

private const val FACEBOOK_CALENDAR_ID = "ep1jalcise1hi3bqses9hk23npgfcuce@import.calendar.google.com"
private const val FILE_NAME = "events.json"

private val PostalCode = Regex("""\b\d{5}\b""")

/** Many recurring events have no end, so there has to be a limit. */
private val ShownPeriod = DatePeriod(years = 1)

private fun calendarUrl(calendarId: String) =
    "https://calendar.google.com/calendar/ical/${calendarId.replace("@", "%40")}/public/basic.ics"

@Serializable
data class StoredEvents(val loadedOn: LocalDate, val events: List<Event>)

/** Loads the current and future events and keeps them in [files], so the app also works without a connection. */
class EventsRepository(private val files: FileStore, private val client: HttpClient) {

    /** The events from the last successful download. */
    suspend fun storedEvents(): StoredEvents? = ignoringErrors("Reading events") {
        files.read(FILE_NAME)?.let { withContext(Dispatchers.Default) { Json.decodeFromString<StoredEvents>(it) } }
    }

    /** Fails as a whole if one of the two calendars fails. */
    suspend fun loadEvents(now: LocalDateTime): StoredEvents = coroutineScope {
        val main = async { load(MAIN_CALENDAR_ID, now) }
        val facebook = async { load(FACEBOOK_CALENDAR_ID, now) }
        val loaded = StoredEvents(now.date, main.await().withEventsFrom(facebook.await()))
        ignoringErrors("Storing events") {
            files.write(FILE_NAME, withContext(Dispatchers.Default) { Json.encodeToString(loaded) })
        }
        loaded
    }

    private suspend fun load(calendarId: String, now: LocalDateTime): List<Event> = withContext(Dispatchers.Default) {
        client.prepareGet(calendarUrl(calendarId)).execute { response ->
            check(response.status.isSuccess()) { "$calendarId: ${response.status}" }
            val midnight = now.date.atTime(LocalTime(0, 0))
            val reader = CalendarReader(from = midnight, until = now.date.plus(ShownPeriod).atTime(LocalTime(0, 0)))
            val body = response.bodyAsChannel()
            while (true) reader.readLine(body.readLine() ?: break)
            reader.events()
        }
    }
}

/** Adds the events of the [other] calendar that are not in this one. */
internal fun List<Event>.withEventsFrom(other: List<Event>): List<Event> =
    (this + other.filterNot { event -> any { it.isSameAs(event) } }).sortedBy { it.start }

/** Titles differ a bit, for example "Veganer Mitbringbrunch" and "Veganer Mitbringbrunch Dezember 2026 | Berlin". */
private fun Event.isSameAs(other: Event): Boolean =
    start == other.start &&
        (title.contains(other.title, ignoreCase = true) || other.title.contains(title, ignoreCase = true)) &&
        !isElsewhereThan(other)

/**
 * The calendars write the same place in different ways, often only with its name. So only two different
 * postal codes are a sign for different places.
 */
private fun Event.isElsewhereThan(other: Event): Boolean {
    val postalCode = postalCode() ?: return false
    val otherPostalCode = other.postalCode() ?: return false
    return postalCode != otherPostalCode
}

private fun Event.postalCode(): String? = location?.let { PostalCode.find(it) }?.value
