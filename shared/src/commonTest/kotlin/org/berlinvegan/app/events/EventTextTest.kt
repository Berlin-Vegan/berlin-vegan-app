package org.berlinvegan.app.events

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.Serializable
import org.berlinvegan.app.testData

/** The cases are in `testdata/event-text.json`. The iOS app has to pass them too. */
class EventTextTest {

    @Serializable
    private class Cases(val cases: List<Case>)

    @Serializable
    private class Case(val name: String, val html: String, val text: String)

    @Test
    fun turnsHtmlIntoText() {
        for (case in testData<Cases>("event-text.json").cases) assertEquals(case.text, htmlToText(case.html), case.name)
    }

    @Test
    fun webAddressEndsBeforePunctuation() =
        assertEquals("https://example.org/a", WebAddress.find("Siehe https://example.org/a.")?.value)
}
