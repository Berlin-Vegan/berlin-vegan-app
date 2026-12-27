package org.berlinvegan.app.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import org.berlinvegan.app.FileStore
import org.berlinvegan.app.ignoringErrors
import org.berlinvegan.app.readJson
import org.berlinvegan.app.simplified
import org.berlinvegan.app.writeJson

private const val FILE_NAME = "searches.json"

/** A short list that fits above the keyboard. */
private const val MAX_SEARCHES = 4

/** Each search has its own list, because a word for an event finds nothing on the map. */
@Serializable
enum class SearchKind { Everything, Events, Map }

/** Remembers the last searches on the device, the newest first. */
class RecentSearchesViewModel(private val files: FileStore) : ViewModel() {

    private val _searches = MutableStateFlow(emptyMap<SearchKind, List<String>>())
    val searches: StateFlow<Map<SearchKind, List<String>>> = _searches.asStateFlow()

    private val lock = Mutex()
    private val loading = viewModelScope.launch {
        _searches.value = files.readJson<Map<SearchKind, List<String>>>(FILE_NAME).orEmpty()
    }

    /** For a search that the user has finished, not for every letter. */
    fun add(kind: SearchKind, query: String) {
        val text = query.trim()
        if (text.isEmpty()) return
        change(kind) { known ->
            (listOf(text) + known.filter { it.simplified() != text.simplified() }).take(MAX_SEARCHES)
        }
    }

    fun clear(kind: SearchKind) = change(kind) { emptyList() }

    private fun change(kind: SearchKind, transform: (List<String>) -> List<String>) {
        viewModelScope.launch {
            loading.join()
            _searches.update { it + (kind to transform(it[kind].orEmpty())) }
            // One at a time and always the current state, so the last change wins.
            lock.withLock { ignoringErrors("Saving searches") { files.writeJson(FILE_NAME, _searches.value) } }
        }
    }
}
