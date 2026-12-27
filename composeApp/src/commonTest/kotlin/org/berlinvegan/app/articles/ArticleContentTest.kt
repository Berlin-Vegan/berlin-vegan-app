package org.berlinvegan.app.articles

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import kotlin.test.Test
import kotlin.test.assertEquals
import org.berlinvegan.app.Photo

class ArticleContentTest {

    private fun parse(html: String) = parseArticle(html, TextLinkStyles())

    private fun image(name: String) = """<img src="https://example.org/$name.jpg">"""

    private fun outline(html: String) = outline(parse(html))

    /** One line for each block, without the styles of the text. */
    private fun outline(blocks: List<ArticleBlock>) = blocks.map { block ->
        when (block) {
            is ArticleBlock.Heading -> "# ${block.text}"
            is ArticleBlock.Paragraph -> "${block.text}"
            is ArticleBlock.Quote -> "> ${block.text}"
            is ArticleBlock.ListItem -> "${block.marker} ${block.text}"
            is ArticleBlock.Images -> "images ${block.photos.map { it.url }}"
            is ArticleBlock.Video -> "video ${block.title} ${block.url}"
        }
    }

    @Test
    fun readsTheTextInOrder() {
        val html = """
            <h2>Title</h2>
            <p>One &amp;
               two<br />
               three</p><p> &nbsp; </p>
            <div>loose <em>text</em><p>in a box</p>after it</div>
            <blockquote><p>A</p><p>B</p></blockquote>
            <ul><li>a<ul><li>b</li></ul></li></ul><ol><li>x</li><li>y</li></ol>
            <ol start="3"><li>z</li></ol>
            <table><tr><td>Mon</td><td>closed</td></tr></table>
            <table><tr><td>Book</td><td><img src="https://example.org/a.jpg"></td></tr></table>
            <style>.a { color: red }</style>
        """
        assertEquals(
            listOf(
                "# Title", "One & two\nthree", "loose text", "in a box", "after it", "> A", "> B",
                "• a", "• b", "1. x", "2. y", "3. z", "Mon · closed",
                "images [https://example.org/a.jpg]", "Book",
            ),
            outline(html),
        )
    }

    @Test
    fun writesOnlyOneSpaceBetweenElements() {
        val html = "<p>a <b> b</b> <i>c</i></p><p><strong>One<br></strong>\n two<br><em>\nthree</em></p>"
        assertEquals(listOf("a b c", "One\ntwo\nthree"), outline(html))
    }

    @Test
    fun keepsLinksAndBoldText() {
        val html = """<p><strong>Bold</strong> <a href="/team/">team</a> <a href="https://example.org">other</a></p>"""
        val text: AnnotatedString = (parse(html).single() as ArticleBlock.Paragraph).text

        assertEquals("Bold team other", text.text)
        assertEquals(FontWeight.Bold, text.spanStyles.single().item.fontWeight)
        assertEquals(
            listOf("https://www.berlin-vegan.de/team/", "https://example.org"),
            text.getLinkAnnotations(0, text.length).map { (it.item as LinkAnnotation.Url).url },
        )
    }

    @Test
    fun choosesTheSmallestImageThatIsWideEnough() {
        val html = """<figure><a href="https://example.org/big.jpg"><img src="https://example.org/500.jpg"
            width="500" height="250" srcset="https://example.org/500.jpg 500w, https://example.org/1500.jpg 1500w,
            https://example.org/900.jpg 900w"></a><figcaption>In the kitchen</figcaption></figure>"""

        val photo = Photo("https://example.org/900.jpg", 500, 250, "In the kitchen", "https://example.org/1500.jpg")
        assertEquals(listOf<ArticleBlock>(ArticleBlock.Images(listOf(photo))), parse(html))
    }

    @Test
    fun joinsTheImagesOfAGallery() {
        val oldGallery = "<div><dl><dt>${image("a")}</dt><dd>One</dd></dl><br><dl><dt>${image("b")}</dt></dl></div>"
        val newGallery = "<figure><figure>${image("c")}</figure><ul><li>${image("d")}</li></ul></figure>"

        val photos = (parse(oldGallery).single() as ArticleBlock.Images).photos
        assertEquals(listOf("One", null), photos.map { it.caption })
        assertEquals(listOf("images [https://example.org/c.jpg, https://example.org/d.jpg]"), outline(newGallery))
        assertEquals(
            listOf("images [https://example.org/e.jpg]", "Text"),
            outline("<p>${image("e")}Text</p>"),
        )
    }

    @Test
    fun showsTheMainPhotoOnlyOnce() {
        val html = """<p>Text</p><figure>${image("a-300x200")}<figcaption>Soup</figcaption></figure>${image("b")}
            <p>More</p>${image("c")}"""
        fun content(name: String) =
            articleContent(html, Photo("https://example.org/$name.jpg", 16, 9), TextLinkStyles())

        val content = content("a-900x600")
        assertEquals(Photo("https://example.org/a-900x600.jpg", 16, 9, "Soup"), content.mainPhoto)
        assertEquals(
            listOf("Text", "images [https://example.org/b.jpg]", "More", "images [https://example.org/c.jpg]"),
            outline(content.blocks),
        )
        assertEquals(3, content.photos.size)
        // Nothing is left of the last block, and other photos stay in the text.
        assertEquals("More", outline(content("c").blocks).last())
        assertEquals(outline(html), outline(content("d").blocks))
    }

    @Test
    fun linksToVideos() {
        val html = """<figure><iframe title="Trailer" src="https://www.youtube.com/embed/a-B_1?feature=oembed"></iframe>
            </figure><iframe src="https://example.org/form"></iframe>
            <p><iframe title="All" src="https://www.youtube.com/embed/videoseries?list=PL-1"></iframe>Text</p>"""
        assertEquals(
            listOf(
                "video Trailer https://www.youtube.com/watch?v=a-B_1",
                "video All https://www.youtube.com/playlist?list=PL-1",
                "Text",
            ),
            outline(html),
        )
    }
}
