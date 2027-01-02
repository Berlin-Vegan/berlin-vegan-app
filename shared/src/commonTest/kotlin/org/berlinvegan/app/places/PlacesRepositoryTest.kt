package org.berlinvegan.app.places

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import org.berlinvegan.app.temporaryFileStore

private const val LAST_MODIFIED = "Sun, 20 Dec 2026 16:16:06 GMT"

class PlacesRepositoryTest {

    private val files = temporaryFileStore()

    private fun placeJson(id: String, vegan: Int, tag: String) = """
        [{"id":"$id","name":"Place $id","street":"Teststr. 1","cityCode":"10999","city":"Berlin",
          "latCoord":52.5,"longCoord":13.4,"vegan":$vegan,"tags":["$tag","new-tag"],"otMon":null,"unknown":{}}]
    """

    private var failingFile: String? = null
    private val mutex = Mutex()
    private var downloads = 0

    /** Like the website: answers with 304 if the app already has the current file. */
    private val client = HttpClient(
        MockEngine { request ->
            val file = request.url.encodedPath.substringAfterLast('/')
            when {
                file == failingFile -> respondError(HttpStatusCode.InternalServerError)
                request.headers[HttpHeaders.IfModifiedSince] == LAST_MODIFIED -> respond("", HttpStatusCode.NotModified)
                else -> {
                    // The two files are loaded at the same time.
                    mutex.withLock { downloads++ }
                    val isGastro = file == "GastroLocations.json"
                    val json = if (isGastro) placeJson("r1", 5, "Cafe") else placeJson("s1", 2, "foods")
                    respond(json, headers = headersOf(HttpHeaders.LastModified, LAST_MODIFIED))
                }
            }
        },
    )

    @Test
    fun mergesRestaurantsAndShops() = runTest {
        val places = PlacesRepository(files, client).loadPlaces()

        assertEquals(listOf("r1", "s1"), places.map { it.id })
        assertEquals(listOf(PlaceKind.Restaurant, PlaceKind.Shop), places.map { it.kind })
        assertEquals(listOf(VeganStatus.FullyVegan, VeganStatus.Omnivore), places.map { it.veganStatus })
        assertEquals(listOf(setOf(PlaceCategory.Cafe), setOf(PlaceCategory.Groceries)), places.map { it.categories })
        assertEquals("10999", places.first().postalCode)
    }

    @Test
    fun failsWhenOneFileFails() = runTest {
        failingFile = "ShoppingLocations.json"

        assertFailsWith<IllegalStateException> { PlacesRepository(files, client).loadPlaces() }
        assertNull(PlacesRepository(files, client).storedPlaces())
    }

    @Test
    fun keepsACopyAndDownloadsOnlyChanges() = runTest {
        assertNull(PlacesRepository(files, client).storedPlaces())
        val loaded = PlacesRepository(files, client).loadPlaces()

        assertEquals(loaded, PlacesRepository(files, client).storedPlaces())
        assertEquals(loaded, PlacesRepository(files, client).loadPlaces())
        assertEquals(2, downloads)
    }

    @Test
    fun replacesAnUnreadableCopy() = runTest {
        files.write("GastroLocations.json", "$LAST_MODIFIED\n[{\"id\":")

        assertNull(PlacesRepository(files, client).storedPlaces())
        assertEquals(2, PlacesRepository(files, client).loadPlaces().size)
        assertEquals(2, PlacesRepository(files, client).storedPlaces()?.size)
    }
}
