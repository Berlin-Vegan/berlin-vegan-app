package org.berlinvegan.app.events

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDateTime

class EventTest {

    private fun event(title: String, website: String? = null) =
        Event("1", title, LocalDateTime(2027, 1, 1, 19, 0), LocalDateTime(2027, 1, 1, 22, 0), website = website)

    @Test
    fun knowsTheStammtischOfBerlinVegan() {
        assertTrue(event("Berlin-Vegan Stammtisch").isOwnStammtisch)
        assertFalse(event("ABGESAGT: Berlin-Vegan Stammtisch").isOwnStammtisch)
        assertFalse(event("Berlin-Vegan Stammtisch (leider abgesagt)").isOwnStammtisch)
        assertFalse(event("Veganer Singles-Stammtisch").isOwnStammtisch)
        assertFalse(event("Berlin Vegan Social Dinner").isOwnStammtisch)
    }

    @Test
    fun leadsToThePageAboutTheStammtischOnTheWebsite() {
        val stammtisch = event("Berlin-Vegan Stammtisch", "https://www.facebook.com/events/1/")
        assertEquals(STAMMTISCH_PAGE, stammtisch.websitePage)
        assertEquals("https://example.org/", event("Picnic", "https://example.org/").websitePage)
        assertNull(event("Picnic").websitePage)
    }

    @Test
    fun namesTheFacebookPageOfTheStammtischOnly() {
        val page = "https://www.facebook.com/events/1/"
        assertEquals(page, event("Berlin-Vegan Stammtisch", page).facebookPage)
        assertNull(event("Berlin-Vegan Stammtisch", "https://example.org/").facebookPage)
        assertNull(event("Berlin-Vegan Stammtisch").facebookPage)
        assertNull(event("Picnic", page).facebookPage)
    }
}
