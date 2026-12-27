package org.berlinvegan.app.search

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.job
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.berlinvegan.app.temporaryFileStore

@OptIn(ExperimentalCoroutinesApi::class)
class RecentSearchesViewModelTest {

    private val files = temporaryFileStore()

    private suspend fun RecentSearchesViewModel.saved(kind: SearchKind): List<String> {
        viewModelScope.coroutineContext.job.children.forEach { it.join() }
        return searches.value[kind].orEmpty()
    }

    @BeforeTest
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun resetMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun keepsTheLastFourWithoutRepetition() = runTest {
        val viewModel = RecentSearchesViewModel(files)
        listOf("cafe", "pizza", " ", "brunch", "Café ", "sushi", "döner").forEach {
            viewModel.add(SearchKind.Everything, it)
            viewModel.saved(SearchKind.Everything)
        }

        val expected = listOf("döner", "sushi", "Café", "brunch")
        assertEquals(expected, viewModel.saved(SearchKind.Everything))
        assertEquals(expected, RecentSearchesViewModel(files).saved(SearchKind.Everything))
    }

    @Test
    fun clearsOnlyOneKind() = runTest {
        val viewModel = RecentSearchesViewModel(files)
        viewModel.add(SearchKind.Events, "brunch")
        viewModel.add(SearchKind.Everything, "pizza")
        // The test dispatcher does not keep the order of changes that wait for the file. The main thread does.
        assertEquals(listOf("brunch"), viewModel.saved(SearchKind.Events))
        viewModel.clear(SearchKind.Events)

        assertEquals(emptyList(), viewModel.saved(SearchKind.Events))
        assertEquals(listOf("pizza"), viewModel.saved(SearchKind.Everything))
    }
}
