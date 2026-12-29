package org.berlinvegan.app.articles

/** The look of a text. The [link] is the address behind it. */
data class TextFormat(
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isStruckThrough: Boolean = false,
    val link: String? = null,
)

/** A piece of a [FormattedText] that looks the same from start to end. */
data class TextPart(val text: String, val format: TextFormat = TextFormat())

/** A text with formats that does not depend on the UI, so that Compose and SwiftUI can both show it. */
data class FormattedText(val parts: List<TextPart>) {

    val plainText: String get() = parts.joinToString("") { it.text }

    /** Without white space at the start and the end. */
    internal fun trim(): FormattedText {
        val trimmed = parts.dropWhile { it.text.isBlank() }.dropLastWhile { it.text.isBlank() }.toMutableList()
        if (trimmed.isNotEmpty()) {
            trimmed[0] = trimmed.first().let { it.copy(text = it.text.trimStart()) }
            trimmed[trimmed.lastIndex] = trimmed.last().let { it.copy(text = it.text.trimEnd()) }
        }
        return FormattedText(trimmed)
    }
}
