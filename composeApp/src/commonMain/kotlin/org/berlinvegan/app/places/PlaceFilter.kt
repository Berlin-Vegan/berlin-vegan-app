package org.berlinvegan.app.places

import kotlinx.datetime.LocalDateTime

/** What the user has chosen above the map and the list. An empty set means no restriction. */
data class PlaceFilter(
    val favoritesOnly: Boolean = false,
    val openNow: Boolean = false,
    /** A place needs one of these. */
    val categories: Set<PlaceCategory> = emptySet(),
    /** A place needs one of these. */
    val veganStatuses: Set<VeganStatus> = emptySet(),
    /** A place needs all of these. */
    val features: Set<PlaceFeature> = emptySet(),
) {
    /** Restaurants and shops have different options. Only these two exist for both. */
    fun forOtherKind() = PlaceFilter(favoritesOnly = favoritesOnly, openNow = openNow)

    fun matches(place: Place, favorites: Set<String>, now: LocalDateTime): Boolean =
        (!favoritesOnly || place.id in favorites) &&
            (!openNow || place.openingHours.statusAt(now) is OpeningStatus.Open) &&
            (categories.isEmpty() || place.categories.any { it in categories }) &&
            (veganStatuses.isEmpty() || place.veganStatus in veganStatuses) &&
            place.features.containsAll(features)
}

/** True if every word of [query] is in the name, address, category, description or directions. */
fun Place.matchesQuery(query: String): Boolean =
    query.isBlank() || query.simplified().split(' ').all { it in searchText }

internal fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

/** Lower case and without accents, so "cafe" also finds "Café". */
internal fun String.simplified(): String = buildString {
    for (char in this@simplified.lowercase()) {
        when (char) {
            'ä', 'á', 'à', 'â', 'ã', 'å' -> append('a')
            'é', 'è', 'ê', 'ë' -> append('e')
            'í', 'ì', 'î', 'ï', 'ı' -> append('i')
            'ö', 'ó', 'ò', 'ô', 'õ', 'ø' -> append('o')
            'ü', 'ú', 'ù', 'û' -> append('u')
            'ç' -> append('c')
            'ğ' -> append('g')
            'ñ' -> append('n')
            'ş' -> append('s')
            'ß' -> append("ss")
            '’' -> append('\'')
            else -> append(char)
        }
    }
}
