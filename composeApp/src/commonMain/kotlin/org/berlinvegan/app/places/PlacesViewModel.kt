package org.berlinvegan.app.places

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.LoadState
import org.berlinvegan.app.ignoringErrors

data class PlacesUiState(
    val places: List<Place> = emptyList(),
    val favorites: Set<String> = emptySet(),
    val kind: PlaceKind = PlaceKind.Restaurant,
    val filter: PlaceFilter = PlaceFilter(),
    val selectedPlaceId: String? = null,
    val loadState: LoadState = LoadState.Loading,
    /** False until the stored data from the last download was read, if there is any. */
    val isRestored: Boolean = false,
) {
    private val placesOfKind: List<Place> = places.filter { it.kind == kind }

    /** The choices that make sense for the current [kind], the most common category first. */
    val categories: List<PlaceCategory> =
        placesOfKind.flatMap { it.categories }.groupingBy { it }.eachCount().entries
            .sortedByDescending { it.value }.map { it.key }
    val veganStatuses: List<VeganStatus> = VeganStatus.entries.filter { status ->
        placesOfKind.any { it.veganStatus == status }
    }
    val features: List<PlaceFeature> = PlaceFeature.entries.filter { feature ->
        placesOfKind.any { feature in it.features }
    }

    /** False for shops, because the source does not say when they were added. */
    fun hasNewPlaces(today: LocalDate): Boolean = placesOfKind.any { it.isNew(today) }

    /** The places of the current [kind] that match the filter and the search. */
    fun visiblePlaces(query: String, now: LocalDateTime): List<Place> =
        placesOfKind.filter { filter.matches(it, favorites, now) && it.matchesQuery(query) }
}

class PlacesViewModel(
    private val repository: PlacesRepository,
    private val favoritesRepository: FavoritesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlacesUiState())
    val uiState: StateFlow<PlacesUiState> = _uiState.asStateFlow()

    /** Not part of [uiState], because a text field loses letters if its text arrives through a flow. */
    var query by mutableStateOf("")
        private set

    private val favoritesLock = Mutex()

    init {
        viewModelScope.launch {
            // Both at once: when places are visible, the user can change the favorites.
            val favorites = async { favoritesRepository.load() }
            val stored = repository.storedPlaces().orEmpty()
            val restored = favorites.await()
            _uiState.update { it.copy(favorites = restored, places = stored, isRestored = true) }
            refresh()
        }
    }

    /** Looks for changes on the server, or tries again after a failure. */
    fun load() {
        if (_uiState.value.loadState == LoadState.Loading) return
        _uiState.update { it.copy(loadState = LoadState.Loading) }
        viewModelScope.launch { refresh() }
    }

    private suspend fun refresh() {
        val places = ignoringErrors("Loading places") { repository.loadPlaces() }
        _uiState.update {
            if (places == null) it.copy(loadState = LoadState.Failed)
            else it.copy(places = places, loadState = LoadState.Ready)
        }
    }

    fun onKindSelected(kind: PlaceKind) {
        _uiState.update {
            if (it.kind == kind) it
            else it.copy(kind = kind, filter = it.filter.forOtherKind(), selectedPlaceId = null)
        }
    }

    fun onPlaceSelected(placeId: String?) {
        _uiState.update { it.copy(selectedPlaceId = placeId) }
    }

    fun onQueryChanged(text: String) {
        query = text
    }

    fun onFilterChanged(filter: PlaceFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun resetSearch() {
        query = ""
        onFilterChanged(PlaceFilter())
    }

    fun onFavoriteToggled(placeId: String) {
        val state = _uiState.updateAndGet { it.copy(favorites = it.favorites.toggle(placeId)) }
        val isFavorite = placeId in state.favorites
        viewModelScope.launch {
            // One at a time, so the last change wins.
            favoritesLock.withLock {
                ignoringErrors("Saving favorites") { favoritesRepository.save(placeId, isFavorite) }
            }
        }
    }
}
