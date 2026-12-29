package org.berlinvegan.app.places

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.LoadState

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
