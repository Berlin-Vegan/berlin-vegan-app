package org.berlinvegan.app.places

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.berlinvegan.app.Photo

class PlaceDetailsTest {

    private fun parse(extraFields: String) = parsePlaces(
        """[{"id":"1","name":"Test & Co","street":"Teststr. 1","cityCode":"10999","city":"Berlin",
            "latCoord":52.5,"longCoord":13.4,"vegan":5$extraFields}]""",
        PlaceKind.Restaurant,
    ).single()

    @Test
    fun readsDetails() {
        val place = parse(
            ""","comment":"Suppen","commentEnglish":"Soups","otMon":"12:00 - 22:00","openComment":"Im Hof",
                "pictures":[{"url":"https://example.org/1.jpg","width":500,"height":361}],
                "wlan":1,"dog":0,"organic":-1,"seatsOutdoor":4,"reviewURL":"test-co","telephone":"(030) 123" """,
        )

        assertEquals("Suppen", place.descriptionGerman)
        assertEquals("Soups", place.descriptionEnglish)
        assertEquals(OpeningTime(LocalTime(12, 0), LocalTime(22, 0)), place.openingHours.days.first())
        assertEquals("Im Hof", place.openingHours.note)
        assertEquals(listOf(Photo("https://example.org/1.jpg", 500, 361)), place.photos)
        assertEquals(setOf(PlaceFeature.OutdoorSeats, PlaceFeature.Wifi), place.features)
        assertEquals("https://www.berlin-vegan.de/rezension/test-co/", place.reviewUrl)
    }

    @Test
    fun treatsEmptyValuesAsMissing() {
        val place = parse(""","comment":"","otMon":"","openComment":" ","website":"","pictures":null""")

        assertNull(place.descriptionGerman)
        assertNull(place.website)
        assertEquals(OpeningHours(), place.openingHours)
        assertFalse(place.openingHours.hasTimes)
    }

    @Test
    fun marksPlacesAsNewForSixMonths() {
        fun added(day: String) = parse(""","created":"$day"""")
        val places = listOf(added("2026-12-04"), added("2026-06-28"), added("2026-06-27"), added(""), parse(""))

        assertEquals(LocalDate(2026, 12, 4), places.first().added)
        assertEquals(listOf(true, true, false, false, false), places.map { it.isNew(LocalDate(2026, 12, 27)) })
    }

    @Test
    fun namesSeatsAndObstaclesOnlyIfTheyAreKnown() {
        val known = parse(
            ""","seatsIndoor":40,"seatsOutdoor":0,"handicappedAccessible":0,"handicappedAccessibleWc":0""",
        )
        assertEquals(40, known.seatsIndoor)
        assertNull(known.seatsOutdoor)
        assertEquals(setOf(PlaceFeature.WheelchairAccessible, PlaceFeature.AccessibleToilet), known.missingFeatures)

        val unknown = parse(""","handicappedAccessible":-1,"handicappedAccessibleWc":-1""")
        assertNull(unknown.seatsIndoor)
        assertEquals(emptySet(), unknown.missingFeatures)
        assertEquals(emptySet(), parse("").missingFeatures)
    }

    @Test
    fun skipsOnlyPlacesWithMistakes() {
        fun place(id: String, vegan: Int, monday: String) =
            """{"id":"$id","name":"","street":"","cityCode":"","city":"",
                "latCoord":52.5,"longCoord":13.4,"vegan":$vegan,"otMon":"$monday"}"""
        val broken = listOf(place("time", 5, "10:00 - 24:00"), place("vegan", 3, ""), """{"id":"fields"}""")

        val places = parsePlaces("[${(broken + place("good", 5, "")).joinToString()}]", PlaceKind.Shop)

        assertEquals(listOf("good"), places.map { it.id })
        assertFailsWith<IllegalArgumentException> { parsePlaces("[${broken.joinToString()}]", PlaceKind.Shop) }
        assertEquals(emptyList(), parsePlaces("[]", PlaceKind.Shop))
    }

    @Test
    fun groupsNeighboringDaysWithTheSameTime() {
        val a = "10:00 - 20:00".toOpeningTime()
        val b = "12:00 - 22:00".toOpeningTime()
        val hours = OpeningHours(listOf(null, a, a, b, a, a, a))

        assertEquals(
            listOf(OpeningDays(0, 0, null), OpeningDays(1, 2, a), OpeningDays(3, 3, b), OpeningDays(4, 6, a)),
            hours.grouped(),
        )
    }

    @Test
    fun buildsPhoneLinks() {
        assertEquals("tel:03034540564", phoneUri("(030) 34540564\u202C"))
        assertEquals("tel:015209260619", phoneUri("(0)152 09260619"))
        assertEquals("tel:+493012345", phoneUri("+49 (0)30 123-45"))
    }
}
