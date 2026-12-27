package org.berlinvegan.app.places

import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.containsWords

/** What the user has chosen above the map and the list. An empty set means no restriction. */
data class PlaceFilter(
    val favoritesOnly: Boolean = false,
    val openNow: Boolean = false,
    val newOnly: Boolean = false,
    /** A place needs one of these. */
    val categories: Set<PlaceCategory> = emptySet(),
    /** A place needs one of these. */
    val veganStatuses: Set<VeganStatus> = emptySet(),
    /** A place needs all of these. */
    val features: Set<PlaceFeature> = emptySet(),
) {
    /** Restaurants and shops have different options. Only two exist for both. */
    fun forOtherKind() = PlaceFilter(favoritesOnly = favoritesOnly, openNow = openNow)

    /** The number of options that are set in the filter sheet. The others are above the map. */
    val sheetCount: Int get() = veganStatuses.size + features.size

    fun withoutSheet() = copy(veganStatuses = emptySet(), features = emptySet())

    fun matches(place: Place, favorites: Set<String>, now: LocalDateTime): Boolean =
        (!favoritesOnly || place.id in favorites) &&
            (!openNow || place.openingHours.statusAt(now) is OpeningStatus.Open) &&
            (!newOnly || place.isNew(now.date)) &&
            (categories.isEmpty() || place.categories.any { it in categories }) &&
            (veganStatuses.isEmpty() || place.veganStatus in veganStatuses) &&
            place.features.containsAll(features)
}

/** True if every word of [query] is in the name, address, category, description or directions. */
fun Place.matchesQuery(query: String): Boolean = searchText.containsWords(query)

internal fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item
