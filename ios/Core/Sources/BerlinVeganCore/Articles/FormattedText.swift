/// The look of a text. The `link` is the address behind it.
public struct TextFormat: Hashable, Sendable {
    public var isBold = false
    public var isItalic = false
    public var isStruckThrough = false
    public var link: String?
}

/// A piece of a `FormattedText` that looks the same from start to end.
public struct TextPart: Hashable, Sendable {
    public var text: String
    public var format = TextFormat()
}

/// A text with formats that does not depend on the UI.
public struct FormattedText: Hashable, Sendable {
    public let parts: [TextPart]

    public var plainText: String { parts.map(\.text).joined() }

    /// Without white space at the start and the end.
    func trimmed() -> FormattedText {
        var trimmed = Array(parts.drop { $0.text.isBlank })
        while trimmed.last?.text.isBlank == true { trimmed.removeLast() }
        guard !trimmed.isEmpty else { return FormattedText(parts: []) }
        trimmed[0].text = trimmed[0].text.trimmedStart()
        trimmed[trimmed.count - 1].text = trimmed[trimmed.count - 1].text.trimmedEnd()
        return FormattedText(parts: trimmed)
    }
}

extension FormattedText {
    /// A plain text in which every web address becomes a link.
    public init(linking text: String) {
        var parts: [TextPart] = []
        var position = text.startIndex
        for range in webAddress.ranges(in: text) {
            if position < range.lowerBound { parts.append(TextPart(text: String(text[position..<range.lowerBound]))) }
            let address = String(text[range])
            parts.append(TextPart(text: address, format: TextFormat(link: address)))
            position = range.upperBound
        }
        if position < text.endIndex { parts.append(TextPart(text: String(text[position...]))) }
        self.init(parts: parts)
    }
}
