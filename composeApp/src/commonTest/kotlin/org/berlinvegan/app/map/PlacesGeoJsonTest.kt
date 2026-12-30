package org.berlinvegan.app.map

import kotlin.test.Test
import kotlin.test.assertEquals
import org.berlinvegan.app.places.Coordinates
import org.berlinvegan.app.places.Place
import org.berlinvegan.app.places.PlaceKind
import org.berlinvegan.app.places.VeganStatus
import org.maplibre.spatialk.geojson.toJson

class PlacesGeoJsonTest {

    @Test
    fun writesLongitudeBeforeLatitude() {
        val place = Place(
            id = "p\"1",
            kind = PlaceKind.Shop,
            name = "Shop",
            street = "Teststr. 1",
            postalCode = "10999",
            city = "Berlin",
            coordinates = Coordinates(52.5, 13.4),
            veganStatus = VeganStatus.Vegetarian,
        )

        assertEquals(
            """{"type":"FeatureCollection","features":[{"type":"Feature",""" +
                """"geometry":{"type":"Point","coordinates":[13.4,52.5]},""" +
                """"properties":{"id":"p\"1","name":"Shop","veganStatus":"Vegetarian"}}]}""",
            listOf(place).toGeoJson().toJson(),
        )
    }
}
