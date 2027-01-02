package org.berlinvegan.app

import kotlin.test.Test
import kotlin.test.assertEquals
import org.berlinvegan.app.places.Coordinates

class MapLinksTest {

    @Test
    fun opensAPlaceWithItsName() {
        assertEquals("geo:52.5,13.4?q=52.5,13.4(Test%20%26%20Co)", mapsUri(Coordinates(52.5, 13.4), "Test & Co"))
    }

    @Test
    fun searchesTheAddressOfAnEvent() {
        assertEquals("geo:0,0?q=Teststr.%201", mapsSearchUri("Teststr. 1"))
    }
}
