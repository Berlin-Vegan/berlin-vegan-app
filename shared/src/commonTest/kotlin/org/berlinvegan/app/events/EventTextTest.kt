package org.berlinvegan.app.events

import kotlin.test.Test
import kotlin.test.assertEquals

class EventTextTest {

    @Test
    fun turnsHtmlIntoText() = assertEquals(
        "Hallo & willkommen\n\n„Küfa“ um 19 Uhr\nMehr hier (https://example.org/a?b=1&c=2)",
        htmlToText(
            "<p><b>Hallo</b> &amp;&nbsp;willkommen</p><br><br><span>„Küfa“ um 19 Uhr</span><br/>" +
                """Mehr <a href="https://example.org/a?b=1&amp;c=2" target="_blank"><u>hier</u></a>""",
        ),
    )

    @Test
    fun readsSpecialCharactersButNotInsideAnAddress() = assertEquals(
        "Süß – https://example.org/?a=1&copy=2",
        htmlToText("S&uuml;&szlig; &#8211; https://example.org/?a=1&copy=2"),
    )

    @Test
    fun keepsPlainText() = assertEquals("5 < 6, I <3 Tofu", htmlToText("5 < 6, I <3 Tofu"))

    @Test
    fun webAddressEndsBeforePunctuation() =
        assertEquals("https://example.org/a", WebAddress.find("Siehe https://example.org/a.")?.value)
}
