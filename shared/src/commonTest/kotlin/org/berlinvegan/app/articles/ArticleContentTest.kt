package org.berlinvegan.app.articles

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.Serializable
import org.berlinvegan.app.Photo
import org.berlinvegan.app.testData

/** The cases are in `testdata/article-content.json`. The iOS app has to pass them too. */
class ArticleContentTest {

    @Serializable
    private class Cases(val cases: List<Case>)

    /** The [html] is a list of lines. */
    @Serializable
    private class Case(
        val name: String,
        val html: List<String>,
        val mainPhoto: String? = null,
        val mainCaption: String? = null,
        val blocks: List<String>,
    )

    @Test
    fun readsTheBlocksOfAnArticle() {
        for (case in testData<Cases>("article-content.json").cases) {
            val mainPhoto = case.mainPhoto?.let { Photo(it, 16, 9) }
            val content = articleContent(case.html.joinToString("\n"), mainPhoto)
            assertEquals(case.blocks, content.blocks.map(::outline), case.name)
            assertEquals(mainPhoto?.copy(caption = case.mainCaption), content.mainPhoto, case.name)
        }
    }

    @Test
    fun countsTheMainPhotoAsTheFirstOne() {
        val image = """<img src="https://example.org/b.jpg">"""
        val photos = articleContent(image, Photo("https://example.org/a.jpg", 16, 9)).photos

        assertEquals(listOf("https://example.org/a.jpg", "https://example.org/b.jpg"), photos.map { it.url })
    }

    /** One line for each block. */
    private fun outline(block: ArticleBlock): String = when (block) {
        is ArticleBlock.Heading -> "# ${outline(block.text)}"
        is ArticleBlock.Paragraph -> outline(block.text)
        is ArticleBlock.Quote -> "> ${outline(block.text)}"
        is ArticleBlock.ListItem -> "${block.marker} ${outline(block.text)}"
        is ArticleBlock.Images -> "images ${block.photos.joinToString("; ", transform = ::outline)}"
        is ArticleBlock.Video -> "video ${block.title} ${block.url}"
    }

    /** With the styles of the text as in Markdown. */
    private fun outline(text: FormattedText) = text.parts.joinToString("") { part ->
        var result = part.text
        with(part.format) {
            if (isBold) result = "**$result**"
            if (isItalic) result = "_${result}_"
            if (isStruckThrough) result = "~~$result~~"
            link?.let { result = "[$result]($it)" }
        }
        result
    }

    private fun outline(photo: Photo): String = with(photo) {
        val large = if (largeUrl == url) "" else " large $largeUrl"
        "$url ${width}x$height$large${caption?.let { " ($it)" }.orEmpty()}"
    }
}
