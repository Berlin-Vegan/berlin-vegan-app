package org.berlinvegan.app.places

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.yield
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.LoadState
import org.berlinvegan.app.temporaryFileStore

@OptIn(ExperimentalCoroutinesApi::class)
class PlacesViewModelTest {

    private val files = temporaryFileStore()
    private var isOnline = true

    private val client = HttpClient(MockEngine { request ->
        val isGastro = request.url.encodedPath.endsWith("/GastroLocations.json")
        val json = if (isGastro) placeJson("restaurant", "Cafe") else placeJson("shop", "foods")
        if (isOnline) respond(json, headers = headersOf(HttpHeaders.LastModified, "yesterday"))
        else respondError(HttpStatusCode.ServiceUnavailable)
    })

    private fun placeJson(id: String, tag: String) = """
        [{"id":"$id","name":"$id","street":"Teststr. 1","cityCode":"10999","city":"Berlin",
          "latCoord":52.5,"longCoord":13.4,"vegan":5,"tags":["$tag"]}]
    """

    private fun newViewModel() = PlacesViewModel(PlacesRepository(files, client), FavoritesRepository(files))

    private suspend fun PlacesViewModel.awaitLoaded() = uiState.first { it.loadState != LoadState.Loading }

    private fun PlacesViewModel.visibleIds() =
        uiState.value.visiblePlaces(query, LocalDateTime(2026, 12, 21, 12, 0)).map { it.id }

    @BeforeTest
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun resetMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun showsRestaurantsFirst() = runTest {
        val viewModel = newViewModel()
        viewModel.awaitLoaded()

        assertEquals(listOf("restaurant"), viewModel.visibleIds())
    }

    @Test
    fun switchingKindDropsSelectionAndFiltersThatDoNotFit() = runTest {
        val viewModel = newViewModel()
        viewModel.awaitLoaded()
        viewModel.onPlaceSelected("restaurant")
        viewModel.onFilterChanged(PlaceFilter(openNow = true, categories = setOf(PlaceCategory.Cafe)))

        viewModel.onKindSelected(PlaceKind.Shop)

        val state = viewModel.uiState.value
        assertNull(state.selectedPlaceId)
        assertEquals(PlaceFilter(openNow = true), state.filter)
        assertEquals(listOf(PlaceCategory.Groceries), state.categories)
    }

    @Test
    fun loadsPlacesOnRetry() = runTest {
        isOnline = false
        val viewModel = newViewModel()
        assertEquals(LoadState.Failed, viewModel.awaitLoaded().loadState)

        isOnline = true
        viewModel.load()

        val state = viewModel.awaitLoaded()
        assertEquals(LoadState.Ready, state.loadState)
        assertEquals(2, state.places.size)
    }

    @Test
    fun showsStoredPlacesWithoutConnection() = runTest {
        newViewModel().awaitLoaded()

        isOnline = false
        val state = newViewModel().awaitLoaded()

        assertEquals(LoadState.Failed, state.loadState)
        assertEquals(2, state.places.size)
    }

    /** The web version can be open in two tabs, which share the stored files. */
    @Test
    fun keepsFavoritesFromTwoOpenApps() = runTest {
        val first = newViewModel().apply { awaitLoaded() }
        val second = newViewModel().apply { awaitLoaded() }

        first.onFavoriteToggled("shop")
        while (FavoritesRepository(files).load() != setOf("shop")) yield()
        second.onFavoriteToggled("restaurant")

        while (FavoritesRepository(files).load() != setOf("shop", "restaurant")) yield()
    }

    @Test
    fun keepsFavorites() = runTest {
        val viewModel = newViewModel()
        viewModel.awaitLoaded()
        viewModel.onFavoriteToggled("shop")
        viewModel.onFavoriteToggled("shop")
        viewModel.onFavoriteToggled("restaurant")

        // Saving runs on another thread. Only the last change leads to this file.
        while (FavoritesRepository(files).load() != setOf("restaurant")) yield()
        assertEquals(setOf("restaurant"), newViewModel().awaitLoaded().favorites)
    }

    @Test
    fun resetShowsAllPlacesAgain() = runTest {
        val viewModel = newViewModel()
        viewModel.awaitLoaded()
        viewModel.onQueryChanged("sushi")
        viewModel.onFilterChanged(PlaceFilter(favoritesOnly = true))
        assertEquals(emptyList(), viewModel.visibleIds())

        viewModel.resetSearch()

        assertEquals(listOf("restaurant"), viewModel.visibleIds())
    }
}
