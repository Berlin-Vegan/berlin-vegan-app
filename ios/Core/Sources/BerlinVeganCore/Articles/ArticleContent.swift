import Foundation
import SwiftSoup

/// Wide enough for a phone. The originals can be several times as large.
private let imageWidth = 700

private let youTubeVideo = Pattern(#"youtube(?:-nocookie)?\.com/embed/([\w-]+)"#)
private let youTubePlaylist = Pattern(#"youtube\.com/embed/videoseries\?list=([\w-]+)"#)
private let sourceSeparator = Pattern(#",\s+"#)
private let containers: Set = [
    "div", "section", "article", "header", "figure", "ul", "ol", "dl", "table", "tbody", "thead", "tr",
]
private let ignored: Set = ["style", "script", "noscript", "button", "svg", "form"]

/// One part of an article. The app draws each kind itself, so it needs no browser.
public enum ArticleBlock: Hashable, Sendable {
    case heading(FormattedText)
    case paragraph(FormattedText)
    case quote(FormattedText)
    case listItem(marker: String, FormattedText)
    case images([Photo])
    /// Only a link, so the app loads nothing from YouTube.
    case video(title: String, url: String)
}

/// The `mainPhoto` is at the top of the page and not in the `blocks`.
public struct ArticleContent: Hashable, Sendable {
    public let mainPhoto: Photo?
    public let blocks: [ArticleBlock]

    public var photos: [Photo] { (mainPhoto.map { [$0] } ?? []) + blocks.photos }

    /// Many texts repeat the `mainPhoto`. The page shows it only once, with the caption from the text.
    public init(html: String, mainPhoto: Photo?) throws {
        let blocks = try parseArticle(html)
        guard var photo = mainPhoto,
              let repeated = blocks.photos.first(where: { $0.nameWithoutSize == photo.nameWithoutSize })
        else {
            self.mainPhoto = mainPhoto
            self.blocks = blocks
            return
        }
        photo.caption = repeated.caption
        self.mainPhoto = photo
        self.blocks = blocks.compactMap { block in
            guard case .images(var photos) = block else { return block }
            if let index = photos.firstIndex(of: repeated) { photos.remove(at: index) }
            return photos.isEmpty ? nil : .images(photos)
        }
    }
}

/// WordPress adds the size to the file name of a smaller version.
private let sizeSuffix = Pattern(#"(-\d+x\d+|-scaled)?\.\w+$"#)

extension Photo {
    /// Addresses can contain "ß" or "%C3%9F", depending on where they come from.
    fileprivate var nameWithoutSize: String {
        sizeSuffix.replaceMatches(in: url.removingPercentEncoding ?? url) { _ in "" }
    }
}

extension Sequence<ArticleBlock> {
    public var photoCount: Int { photos.count }

    fileprivate var photos: [Photo] {
        flatMap { block in if case .images(let photos) = block { photos } else { [Photo]() } }
    }
}

/// Reads the HTML that WordPress writes. Elements that the app does not know keep their text.
func parseArticle(_ html: String) throws -> [ArticleBlock] {
    var parser = ArticleParser()
    if let body = try SwiftSoup.parseBodyFragment(html, "\(website)/").body() { try parser.visit(body) }
    return parser.blocks
}

private struct ArticleParser {
    var blocks: [ArticleBlock] = []

    /// Goes through the content of a container. Text directly inside becomes a paragraph.
    mutating func visit(_ container: Element) throws {
        var loose: [Node] = []
        for node in container.getChildNodes() {
            if let element = node as? Element, isBlock(element) {
                try addText(loose, ArticleBlock.paragraph)
                loose = []
                try visitBlock(element)
            } else {
                loose.append(node)
            }
        }
        try addText(loose, ArticleBlock.paragraph)
    }

    private func isBlock(_ element: Element) -> Bool {
        let name = element.tagName()
        return containers.contains(name) || ignored.contains(name) || isHeading(element) ||
            ["p", "blockquote", "iframe", "li"].contains(name)
    }

    private func isHeading(_ element: Element) -> Bool {
        let name = Array(element.tagName())
        return name.count == 2 && name[0] == "h" && name[1].isNumber
    }

    private mutating func visitBlock(_ element: Element) throws {
        let name = element.tagName()
        if ignored.contains(name) { return }
        if isHeading(element) { return try addText([element], ArticleBlock.heading) }
        switch name {
        case "p":
            try addText([element], ArticleBlock.paragraph)
        case "blockquote":
            let paragraphs = try element.select("p").array()
            for part in paragraphs.isEmpty ? [element] : paragraphs { try addText([part], ArticleBlock.quote) }
        case "iframe":
            try addVideo(element)
        case "tr":
            try addRow(element)
        case "li":
            try visitListItem(element)
        // A gallery is a list or a table of images, depending on its age.
        case "figure", "dl", "ul":
            if try hasOnlyImages(element) { try addImages(element) } else { try visit(element) }
        default:
            try visit(element)
        }
    }

    private func hasOnlyImages(_ element: Element) throws -> Bool {
        try !element.select("img").isEmpty() && element.select("p, table, iframe").isEmpty() &&
            element.select("li").array().allSatisfy { try !$0.select("img").isEmpty() }
    }

    private mutating func visitListItem(_ item: Element) throws {
        let list = item.parent()
        let firstNumber = try list.flatMap { Int(try $0.attr("start")) } ?? 1
        let marker = list?.tagName() == "ol" ? "\(firstNumber + (try item.elementSiblingIndex()))." : "•"
        var lists: [Element] = []
        var content: [Node] = []
        for node in item.getChildNodes() {
            if let element = node as? Element, ["ul", "ol"].contains(element.tagName()) {
                lists.append(element)
            } else {
                content.append(node)
            }
        }
        try addText(content) { .listItem(marker: marker, $0) }
        for list in lists { try visitBlock(list) }
    }

    private mutating func addRow(_ row: Element) throws {
        try addImages(row)
        let cells = try row.children().array().map { try text(of: [$0]).parts }.filter { !$0.isEmpty }
        guard !cells.isEmpty else { return }
        let parts = Array(cells.joined(separator: [TextPart(text: " · ")]))
        blocks.append(.paragraph(FormattedText(parts: parts)))
    }

    private mutating func addVideo(_ frame: Element) throws {
        let source = try frame.attr("src")
        let page: String
        if let playlist = youTubePlaylist.firstMatch(in: source) {
            page = "playlist?list=\(playlist[1])"
        } else if let video = youTubeVideo.firstMatch(in: source) {
            page = "watch?v=\(video[1])"
        } else {
            return
        }
        blocks.append(.video(title: try frame.attr("title"), url: "https://www.youtube.com/\(page)"))
    }

    /// Old articles have images and videos in the middle of a paragraph. They move in front of its text.
    private mutating func addText(_ nodes: [Node], _ block: (FormattedText) -> ArticleBlock) throws {
        for case let element as Element in nodes {
            try addImages(element)
            for frame in try element.select("iframe").array() { try addVideo(frame) }
        }
        let text = try text(of: nodes)
        if !text.parts.isEmpty { blocks.append(block(text)) }
    }

    /// Images that follow each other become one gallery.
    private mutating func addImages(_ element: Element) throws {
        let photos = try element.select("img").array().compactMap(photo)
        guard !photos.isEmpty else { return }
        if case .images(let previous) = blocks.last {
            blocks[blocks.count - 1] = .images(previous + photos)
        } else {
            blocks.append(.images(photos))
        }
    }

    private func photo(_ image: Element) throws -> Photo? {
        let sources = sourceSeparator.replaceMatches(in: try image.attr("srcset")) { _ in "\n" }
            .split(separator: "\n")
            .compactMap { source -> (url: String, width: Int)? in
                let words = source.split(separator: " ")
                guard let url = words.first, let size = words.last else { return nil }
                return (String(url), Int(size.hasSuffix("w") ? size.dropLast() : size) ?? 0)
            }
        let smallestFitting = sources.filter { $0.width >= imageWidth }.min { $0.width < $1.width }
        let url = try smallestFitting?.url ?? image.absUrl("src")
        guard !url.isEmpty else { return nil }

        // A few images have no size. Most photos have this format.
        var size = (width: 4, height: 3)
        if let width = Int(try image.attr("width")), let height = Int(try image.attr("height")), width > 0, height > 0 {
            size = (width, height)
        }
        // `max` returns the last one of several equal sizes.
        let largest = sources.reduce(nil as (url: String, width: Int)?) { best, source in
            if let best, best.width >= source.width { best } else { source }
        }
        return Photo(
            url: url, width: size.width, height: size.height, caption: try caption(image), largeURL: largest?.url
        )
    }

    private func caption(_ image: Element) throws -> String? {
        let frame = image.parents().array().first { ["figure", "dl"].contains($0.tagName()) }
        let text = try frame?.select("figcaption, dd").first()?.text()
        return text.flatMap { $0.isBlank ? nil : $0 }
    }

    private func text(of nodes: [Node]) throws -> FormattedText {
        var builder = TextBuilder()
        for node in nodes { try builder.add(node, TextFormat()) }
        return FormattedText(parts: builder.parts).trimmed()
    }
}

/// Joins the texts of elements, with only one space between them.
private struct TextBuilder {
    var parts: [TextPart] = []

    /// Whether the current text ends with a space or a new line, so that another space would be too much.
    private var endsWithSpace = true

    mutating func add(_ node: Node, _ format: TextFormat) throws {
        if let textNode = node as? TextNode {
            add(collapsingSpaces(textNode.getWholeText()), format)
            return
        }
        guard let element = node as? Element, !ignored.contains(element.tagName()) else { return }
        var format = format
        switch element.tagName() {
        case "br":
            add("\n", format)
            endsWithSpace = true
            return
        case "b", "strong": format.isBold = true
        case "i", "em": format.isItalic = true
        case "s", "del": format.isStruckThrough = true
        case "a": format.link = try element.absUrl("href").nilIfEmpty ?? format.link
        default: break
        }
        for child in element.getChildNodes() { try add(child, format) }
    }

    private mutating func collapsingSpaces(_ text: String) -> String {
        var result = String.UnicodeScalarView()
        for scalar in text.unicodeScalars {
            switch scalar {
            case " ", "\u{A0}", "\t"..."\r":
                if !endsWithSpace { result.append(" ") }
                endsWithSpace = true
            default:
                result.append(scalar)
                endsWithSpace = false
            }
        }
        return String(result)
    }

    private mutating func add(_ text: String, _ format: TextFormat) {
        if text.isEmpty { return }
        if parts.last?.format == format {
            parts[parts.count - 1].text += text
        } else {
            parts.append(TextPart(text: text, format: format))
        }
    }
}
