package org.berlinvegan.app

import kotlin.test.Test
import kotlin.test.assertEquals

class MapLinksTest {

    @Test
    fun showsTheWayToAPlace() {
        assertEquals(
            "https://www.openstreetmap.org/directions?to=52.5%2C13.4",
            webAddress("geo:52.5,13.4?q=52.5,13.4(Caf%C3%A9)"),
        )
    }

    @Test
    fun searchesTheAddressOfAnEvent() {
        assertEquals(
            "https://www.openstreetmap.org/search?query=Teststr.%201",
            webAddress("geo:0,0?q=Teststr.%201"),
        )
    }

    @Test
    fun leavesOtherAddressesAlone() {
        assertEquals("https://example.org/", webAddress("https://example.org/"))
    }
}
