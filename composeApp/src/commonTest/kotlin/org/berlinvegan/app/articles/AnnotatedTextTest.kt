package org.berlinvegan.app.articles

import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import kotlin.test.Test
import kotlin.test.assertEquals

class AnnotatedTextTest {

    @Test
    fun keepsFormatsAndJoinsTheLink() {
        val text = FormattedText(
            listOf(
                TextPart("See "),
                TextPart("our ", TextFormat(link = "https://example.org")),
                TextPart("team", TextFormat(isBold = true, link = "https://example.org")),
                TextPart("."),
            ),
        ).toAnnotatedString(TextLinkStyles())

        assertEquals("See our team.", text.text)
        val bold = text.spanStyles.single()
        assertEquals(FontWeight.Bold, bold.item.fontWeight)
        assertEquals("team", text.text.substring(bold.start, bold.end))
        val link = text.getLinkAnnotations(0, text.length).single()
        assertEquals("https://example.org", (link.item as LinkAnnotation.Url).url)
        assertEquals("our team", text.text.substring(link.start, link.end))
    }
}
