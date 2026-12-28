package org.berlinvegan.app.events

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.LoadState
import org.berlinvegan.app.temporaryFileStore

@OptIn(ExperimentalCoroutinesApi::class)
class EventsViewModelTest {

    private val files = temporaryFileStore()
    private var isOnline = true
    private var downloads = 0
    private var now = LocalDateTime(2026, 12, 26, 12, 0)

    private val client = HttpClient(MockEngine { request ->
        val isMain = "berlin.vegan" in request.url.toString()
        if (isMain) downloads++
        val events = if (isMain) {
            calendar("UID:brunch\nSUMMARY:Veganer Mitbringbrunch\nLOCATION:Main\nDTSTART:20261227T100000Z")
        } else {
            calendar(
                "UID:f1\nSUMMARY:Veganer Mitbringbrunch Dezember 2026 | Berlin\nDTSTART:20261227T100000Z",
                "UID:f2\nSUMMARY:Stammtisch\nDTSTART:20270101T180000Z",
            )
        }
        if (isOnline) respond(events) else respondError(HttpStatusCode.ServiceUnavailable)
    })

    private fun newViewModel() = EventsViewModel(EventsRepository(files, client)) { now }

    private suspend fun EventsViewModel.loadAndWait(force: Boolean = false): EventsUiState {
        load(force)
        // The state says a moment earlier that the loading is over. Another call would do nothing until then.
        viewModelScope.coroutineContext.job.children.forEach { it.join() }
        return uiState.value
    }

    private fun EventsUiState.titles() = events.map { it.title }

    @BeforeTest
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun resetMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun showsAnEventOfBothCalendarsOnce() = runTest {
        val state = newViewModel().loadAndWait()

        assertEquals(listOf("Veganer Mitbringbrunch", "Stammtisch"), state.titles())
        assertEquals("Main", state.events.first().location)
    }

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

    @Test
    fun downloadsOnceADay() = runTest {
        newViewModel().loadAndWait()
        val viewModel = newViewModel()
        assertEquals(2, viewModel.loadAndWait().events.size)
        assertEquals(1, downloads)

        now = LocalDateTime(2026, 12, 27, 0, 1)
        viewModel.loadAndWait()
        assertEquals(2, downloads)

        viewModel.loadAndWait(force = true)
        assertEquals(3, downloads)
    }

    @Test
    fun keepsStoredEventsWithoutAConnection() = runTest {
        newViewModel().loadAndWait()
        isOnline = false
        now = LocalDateTime(2026, 12, 27, 0, 1)

        val viewModel = newViewModel()
        assertFalse(viewModel.uiState.value.isRestored)
        // The start screen appears with this state, so it must already contain the stored events.
        viewModel.load()
        assertEquals(2, viewModel.uiState.first { it.isRestored }.events.size)

        val state = viewModel.loadAndWait()
        assertEquals(2, state.events.size)
        assertEquals(LoadState.Failed, state.loadState)

        isOnline = true
        assertEquals(LoadState.Ready, viewModel.loadAndWait().loadState)
    }

    @Test
    fun triesAgainAfterAFailedRefresh() = runTest {
        val viewModel = newViewModel()
        viewModel.loadAndWait()
        isOnline = false
        assertEquals(LoadState.Failed, viewModel.loadAndWait(force = true).loadState)

        // The failed attempt does not always count: if the other calendar fails first, this download never starts.
        downloads = 0
        isOnline = true
        assertEquals(LoadState.Ready, viewModel.loadAndWait().loadState)
        assertEquals(1, downloads)
    }
}
