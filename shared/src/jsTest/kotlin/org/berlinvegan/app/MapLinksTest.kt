package org.berlinvegan.app

import kotlin.test.Test
import kotlin.test.assertEquals
import org.berlinvegan.app.places.Coordinates

class MapLinksTest {

    @Test
    fun showsTheWayToAPlace() {
        assertEquals(
            "https://www.openstreetmap.org/directions?to=52.5%2C13.4",
            mapsUri(Coordinates(52.5, 13.4), "Test & Co"),
        )
    }

    @Test
    fun searchesTheAddressOfAnEvent() {
        assertEquals("https://www.openstreetmap.org/search?query=Teststr.%201", mapsSearchUri("Teststr. 1"))
    }
}
