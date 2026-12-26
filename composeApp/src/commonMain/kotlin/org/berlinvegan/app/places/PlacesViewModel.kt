package org.berlinvegan.app.places

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
            // First the favorites: once places are visible, the user can change them.
            val favorites = favoritesRepository.load()
            val stored = repository.storedPlaces().orEmpty()
            _uiState.update { it.copy(favorites = favorites, places = stored) }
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
        _uiState.update { it.copy(favorites = it.favorites.toggle(placeId)) }
        viewModelScope.launch {
            // One at a time and always the current state, so the last change wins.
            favoritesLock.withLock {
                ignoringErrors("Saving favorites") { favoritesRepository.save(_uiState.value.favorites) }
            }
        }
    }
}
