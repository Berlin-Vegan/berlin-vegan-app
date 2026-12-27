package org.berlinvegan.app.articles

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.nodes.Node
import com.fleeksoft.ksoup.nodes.TextNode
import org.berlinvegan.app.Photo

private const val WEBSITE = "https://www.berlin-vegan.de/"

/** Wide enough for a phone. The originals can be several times as large. */
private const val IMAGE_WIDTH = 700

private val YouTubeVideo = Regex("""youtube(?:-nocookie)?\.com/embed/([\w-]+)""")
private val YouTubePlaylist = Regex("""youtube\.com/embed/videoseries\?list=([\w-]+)""")
private val SourceSeparator = Regex(""",\s+""")
private val Whitespace = Regex("""[\s\u00A0]+""")
private val Containers =
    setOf("div", "section", "article", "header", "figure", "ul", "ol", "dl", "table", "tbody", "thead", "tr")
private val Ignored = setOf("style", "script", "noscript", "button", "svg", "form")

/** One part of an article. The app draws each kind itself, so it needs no browser. */
sealed interface ArticleBlock {
    data class Heading(val text: AnnotatedString) : ArticleBlock
    data class Paragraph(val text: AnnotatedString) : ArticleBlock
    data class Quote(val text: AnnotatedString) : ArticleBlock
    data class ListItem(val marker: String, val text: AnnotatedString) : ArticleBlock
    data class Images(val photos: List<Photo>) : ArticleBlock

    /** Only a link, so the app loads nothing from YouTube. */
    data class Video(val title: String, val url: String) : ArticleBlock
}

/** The [mainPhoto] is at the top of the page and not in the [blocks]. */
class ArticleContent(val mainPhoto: Photo?, val blocks: List<ArticleBlock>) {
    val photos = listOfNotNull(mainPhoto) + blocks.photos()
}

private fun List<ArticleBlock>.photos() = filterIsInstance<ArticleBlock.Images>().flatMap { it.photos }

/** WordPress adds the size to the file name of a smaller version. */
private val SizeSuffix = Regex("""(-\d+x\d+|-scaled)?\.\w+$""")

/** Many texts repeat the [mainPhoto]. The page shows it only once, with the caption from the text. */
internal fun articleContent(html: String, mainPhoto: Photo?, linkStyles: TextLinkStyles): ArticleContent {
    val blocks = parseArticle(html, linkStyles)
    val name = mainPhoto?.url?.replace(SizeSuffix, "")
    val repeated = blocks.photos().find { it.url.replace(SizeSuffix, "") == name }
        ?: return ArticleContent(mainPhoto, blocks)
    val others = blocks.mapNotNull { block ->
        if (block !is ArticleBlock.Images) block
        else (block.photos - repeated).ifEmpty { null }?.let(ArticleBlock::Images)
    }
    return ArticleContent(mainPhoto?.copy(caption = repeated.caption), others)
}

/** Reads the HTML that WordPress writes. Elements that the app does not know keep their text. */
internal fun parseArticle(html: String, linkStyles: TextLinkStyles): List<ArticleBlock> =
    ArticleParser(linkStyles).apply { visit(Ksoup.parseBodyFragment(html, WEBSITE).body()) }.blocks

private class ArticleParser(private val linkStyles: TextLinkStyles) {

    val blocks = mutableListOf<ArticleBlock>()

    /** Whether the current text ends with a space or a new line, so that another space would be too much. */
    private var endsWithSpace = true

    /** Goes through the content of a container. Text directly inside becomes a paragraph. */
    fun visit(container: Element) {
        val loose = mutableListOf<Node>()
        fun addLoose() {
            addText(loose, ArticleBlock::Paragraph)
            loose.clear()
        }
        container.childNodes().forEach { node ->
            if (node is Element && isBlock(node)) {
                addLoose()
                visitBlock(node)
            } else {
                loose += node
            }
        }
        addLoose()
    }

    private fun isBlock(element: Element) =
        element.tagName().let { it in Containers || it in Ignored || it in setOf("p", "blockquote", "iframe", "li") } ||
            element.isHeading()

    private fun Element.isHeading() = tagName().length == 2 && tagName()[0] == 'h' && tagName()[1].isDigit()

    private fun visitBlock(element: Element) {
        when {
            element.tagName() in Ignored -> Unit
            element.isHeading() -> addText(listOf(element), ArticleBlock::Heading)
            element.tagName() == "p" -> addText(listOf(element), ArticleBlock::Paragraph)
            element.tagName() == "blockquote" ->
                element.select("p").ifEmpty { listOf(element) }.forEach { addText(listOf(it), ArticleBlock::Quote) }
            element.tagName() == "iframe" -> addVideo(element)
            element.tagName() == "tr" -> addRow(element)
            element.tagName() == "li" -> visitListItem(element)
            // A gallery is a list or a table of images, depending on its age.
            element.tagName() in setOf("figure", "dl", "ul") && element.hasOnlyImages() -> addImages(element)
            else -> visit(element)
        }
    }

    private fun Element.hasOnlyImages() =
        selectFirst("img") != null && selectFirst("p, table, iframe") == null &&
            select("li").all { it.selectFirst("img") != null }

    private fun visitListItem(item: Element) {
        val list = item.parent()
        val firstNumber = list?.attr("start")?.toIntOrNull() ?: 1
        val marker = if (list?.tagName() == "ol") "${firstNumber + item.elementSiblingIndex()}." else "•"
        val (lists, content) = item.childNodes().partition { it is Element && it.tagName() in setOf("ul", "ol") }
        addText(content) { ArticleBlock.ListItem(marker, it) }
        lists.forEach { visitBlock(it as Element) }
    }

    private fun addRow(row: Element) {
        addImages(row)
        val cells = row.children().map { textOf(listOf(it)) }.filter { it.isNotEmpty() }
        if (cells.isEmpty()) return
        val text = AnnotatedString.Builder()
        cells.forEachIndexed { index, cell ->
            if (index > 0) text.append(" · ")
            text.append(cell)
        }
        blocks += ArticleBlock.Paragraph(text.toAnnotatedString())
    }

    private fun addVideo(frame: Element) {
        val source = frame.attr("src")
        val playlist = YouTubePlaylist.find(source)?.let { "playlist?list=${it.groupValues[1]}" }
        val page = playlist ?: YouTubeVideo.find(source)?.let { "watch?v=${it.groupValues[1]}" } ?: return
        blocks += ArticleBlock.Video(frame.attr("title"), "https://www.youtube.com/$page")
    }

    /** Old articles have images and videos in the middle of a paragraph. They move in front of its text. */
    private fun addText(nodes: List<Node>, block: (AnnotatedString) -> ArticleBlock) {
        nodes.filterIsInstance<Element>().forEach { element ->
            addImages(element)
            element.select("iframe").forEach { addVideo(it) }
        }
        val text = textOf(nodes)
        if (text.isNotEmpty()) blocks += block(text)
    }

    /** Images that follow each other become one gallery. */
    private fun addImages(element: Element) {
        val photos = element.select("img").mapNotNull { it.toPhoto() }
        if (photos.isEmpty()) return
        val previous = blocks.lastOrNull()
        if (previous is ArticleBlock.Images) {
            blocks[blocks.lastIndex] = ArticleBlock.Images(previous.photos + photos)
        } else {
            blocks += ArticleBlock.Images(photos)
        }
    }

    private fun Element.toPhoto(): Photo? {
        val sources = attr("srcset").split(SourceSeparator)
            .map { it.trim().substringBefore(' ') to (it.substringAfterLast(' ').removeSuffix("w").toIntOrNull() ?: 0) }
        val smallestFitting = sources.filter { (_, width) -> width >= IMAGE_WIDTH }.minByOrNull { (_, width) -> width }
        val url = smallestFitting?.first ?: absUrl("src")
        if (url.isEmpty()) return null
        val caption = closest("figure, dl")?.selectFirst("figcaption, dd")?.text()?.ifBlank { null }
        // A few images have no size. Most photos have this format.
        val (width, height) = listOf("width", "height")
            .mapNotNull { name -> attr(name).toIntOrNull()?.takeIf { it > 0 } }
            .takeIf { it.size == 2 } ?: listOf(4, 3)
        val largeUrl = sources.maxBy { it.second }.first.ifEmpty { url }
        return Photo(url, width, height, caption, largeUrl)
    }

    private fun textOf(nodes: List<Node>): AnnotatedString {
        val text = AnnotatedString.Builder()
        endsWithSpace = true
        nodes.forEach { text.appendNode(it) }
        val untrimmed = text.toAnnotatedString()
        val start = untrimmed.indexOfFirst { !it.isWhitespace() }
        return if (start < 0) AnnotatedString("")
        else untrimmed.subSequence(start, untrimmed.indexOfLast { !it.isWhitespace() } + 1)
    }

    private fun AnnotatedString.Builder.appendNode(node: Node) {
        if (node is TextNode) {
            val text = node.getWholeText().replace(Whitespace, " ").let { if (endsWithSpace) it.trimStart() else it }
            append(text)
            if (text.isNotEmpty()) endsWithSpace = text.last() == ' '
        }
        if (node !is Element || node.tagName() in Ignored) return
        val appendChildren = { node.childNodes().forEach { appendNode(it) } }
        when (node.tagName()) {
            "br" -> {
                append("\n")
                endsWithSpace = true
            }
            "b", "strong" -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { appendChildren() }
            "i", "em" -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { appendChildren() }
            "s", "del" -> withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { appendChildren() }
            "a" -> {
                val url = node.absUrl("href")
                if (url.isEmpty()) appendChildren()
                else withLink(LinkAnnotation.Url(url, linkStyles)) { appendChildren() }
            }
            else -> appendChildren()
        }
    }
}
