package org.berlinvegan.app.places

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

class PlaceSearchTest {

    private val now = LocalDateTime(2026, 12, 21, 12, 0)

    private fun place(id: String, name: String = id, latitude: Double = 52.5, change: Place.() -> Place = { this }) =
        Place(
            id = id,
            kind = PlaceKind.Restaurant,
            name = name,
            street = "Weserstraße 1",
            postalCode = "12045",
            city = "Berlin",
            coordinates = Coordinates(latitude, 13.4),
            veganStatus = VeganStatus.FullyVegan,
        ).change()

    @Test
    fun findsWordsInAnyOrderAndWithoutAccents() {
        val place = place("1", "Café Öz") {
            copy(descriptionGerman = "Türkische Küche", categories = setOf(PlaceCategory.IceCream))
        }

        listOf("", "cafe", "CAFÉ oz", "weserstrasse cafe ", "turkisch", "küche 12045", "ice cream").forEach {
            assertTrue(place.matchesQuery(it), it)
        }
        listOf("sushi", "cafe sushi").forEach { assertFalse(place.matchesQuery(it), it) }
    }

    @Test
    fun combinesFilters() {
        val both = place("both") {
            copy(
                categories = setOf(PlaceCategory.Bar),
                features = setOf(PlaceFeature.Wifi, PlaceFeature.Organic),
                openingHours = OpeningHours(List(7) { "10:00 - 20:00".toOpeningTime() }),
                added = LocalDate(2026, 12, 4),
            )
        }
        val one = place("one") { copy(categories = setOf(PlaceCategory.Cafe), features = setOf(PlaceFeature.Wifi)) }
        fun matching(filter: PlaceFilter) =
            listOf(both, one).filter { filter.matches(it, favorites = setOf("one"), now) }.map { it.id }

        assertEquals(listOf("both", "one"), matching(PlaceFilter()))
        assertEquals(listOf("one"), matching(PlaceFilter(favoritesOnly = true)))
        assertEquals(listOf("both"), matching(PlaceFilter(openNow = true)))
        assertEquals(listOf("both"), matching(PlaceFilter(newOnly = true)))
        assertEquals(
            listOf("both", "one"),
            matching(PlaceFilter(categories = setOf(PlaceCategory.Bar, PlaceCategory.Cafe))),
        )
        assertEquals(
            listOf("both"),
            matching(PlaceFilter(features = setOf(PlaceFeature.Wifi, PlaceFeature.Organic))),
        )
        assertEquals(emptyList(), matching(PlaceFilter(veganStatuses = setOf(VeganStatus.Omnivore))))
    }

    @Test
    fun sortsByDistanceOrName() {
        val places = listOf(place("far", "Äpfel", 52.6), place("near", "Zebra", 52.51), place("middle", "beta", 52.55))

        assertEquals(listOf("far", "middle", "near"), places.sortedFor(null).map { it.id })
        assertEquals(listOf("near", "middle", "far"), places.sortedFor(Coordinates(52.5, 13.4)).map { it.id })
    }

    @Test
    fun findsOpenRestaurantsNearby() {
        fun open(id: String, latitude: Double, kind: PlaceKind = PlaceKind.Restaurant) = place(id, latitude = latitude) {
            copy(kind = kind, openingHours = OpeningHours(List(7) { "10:00 - 20:00".toOpeningTime() }))
        }
        val places = listOf(
            open("far", 52.55), open("second", 52.52), open("first", 52.51),
            open("shop", 52.5, PlaceKind.Shop), place("unknown hours"),
        )

        assertEquals(listOf("first", "second"), places.openNearby(Coordinates(52.5, 13.4), now).map { it.id })
        assertEquals(emptyList(), places.openNearby(Coordinates(52.5, 13.4), LocalDateTime(2026, 12, 21, 21, 0)))
    }

    @Test
    fun measuresDistanceInMeters() {
        // Brandenburg Gate to the TV tower
        val meters = Coordinates(52.51628, 13.37771).distanceTo(Coordinates(52.52082, 13.40942))

        assertEquals(2204.0, meters, absoluteTolerance = 10.0)
    }
}
