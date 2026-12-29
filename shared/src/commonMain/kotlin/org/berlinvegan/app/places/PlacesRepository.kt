package org.berlinvegan.app.places

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.berlinvegan.app.FileStore
import org.berlinvegan.app.WEBSITE
import org.berlinvegan.app.ignoringErrors

private const val DATA_URL = "$WEBSITE/app/data"

/** Loads the places and keeps a copy in [files], so the app also works without a connection. */
class PlacesRepository(private val files: FileStore, private val client: HttpClient) {

    private class Copy(val lastModified: String, val places: List<Place>)

    /** What the files contain, so each one is read and parsed only once. */
    private val copies = mutableMapOf<PlaceKind, Copy>()

    /** The places from the last successful download. Null if a file is missing. */
    suspend fun storedPlaces(): List<Place>? = coroutineScope {
        val places = PlaceKind.entries.map { kind -> async { copyOf(kind)?.places } }.awaitAll()
        if (null in places) null else places.filterNotNull().flatten()
    }

    /** Downloads what has changed. Fails as a whole if one of the two requests fails. */
    suspend fun loadPlaces(): List<Place> = coroutineScope {
        PlaceKind.entries.map { kind -> async { load(kind) } }.flatMap { it.await() }
    }

    private suspend fun load(kind: PlaceKind): List<Place> {
        val copy = copyOf(kind)
        val response = client.get("$DATA_URL/${kind.fileName}") {
            // The server ignores its own ETag for compressed files, but it respects the date.
            if (copy != null) header(HttpHeaders.IfModifiedSince, copy.lastModified)
        }
        if (copy != null && response.status == HttpStatusCode.NotModified) return copy.places
        check(response.status.isSuccess()) { "${kind.fileName}: ${response.status}" }

        val text = response.bodyAsText()
        val places = withContext(Dispatchers.Default) { parsePlaces(text, kind) }
        response.headers[HttpHeaders.LastModified]?.let {
            copies[kind] = Copy(it, places)
            writeCopy(kind, it, text)
        }
        return places
    }

    private suspend fun copyOf(kind: PlaceKind): Copy? = copies[kind] ?: readCopy(kind)?.also { copies[kind] = it }

    /**
     * The first line of a stored file is the date from the server, the rest is the original JSON. If the
     * file is unusable, the app can still download the places.
     */
    private suspend fun readCopy(kind: PlaceKind): Copy? = ignoringErrors("Reading ${kind.fileName}") {
        files.read(kind.fileName)?.let { text ->
            withContext(Dispatchers.Default) {
                Copy(text.substringBefore('\n'), parsePlaces(text.substringAfter('\n'), kind))
            }
        }
    }

    private suspend fun writeCopy(kind: PlaceKind, lastModified: String, text: String) {
        ignoringErrors("Storing ${kind.fileName}") { files.write(kind.fileName, "$lastModified\n$text") }
    }

    private val PlaceKind.fileName
        get() = when (this) {
            PlaceKind.Restaurant -> "GastroLocations.json"
            PlaceKind.Shop -> "ShoppingLocations.json"
        }
}
