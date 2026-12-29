package org.berlinvegan.app.articles

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle

/** The same text for Compose. */
internal fun FormattedText.toAnnotatedString(linkStyles: TextLinkStyles): AnnotatedString = buildAnnotatedString {
    var index = 0
    while (index < parts.size) {
        // A link with different formats inside is still one link.
        val link = parts[index].format.link
        val linked = parts.drop(index).takeWhile { it.format.link == link }
        if (link == null) linked.forEach { append(it) }
        else withLink(LinkAnnotation.Url(link, linkStyles)) { linked.forEach { append(it) } }
        index += linked.size
    }
}

private fun AnnotatedString.Builder.append(part: TextPart) {
    val style = SpanStyle(
        fontWeight = if (part.format.isBold) FontWeight.Bold else null,
        fontStyle = if (part.format.isItalic) FontStyle.Italic else null,
        textDecoration = if (part.format.isStruckThrough) TextDecoration.LineThrough else null,
    )
    if (style == SpanStyle()) append(part.text) else withStyle(style) { append(part.text) }
}
