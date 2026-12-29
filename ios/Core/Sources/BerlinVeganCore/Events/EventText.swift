import Foundation
import SwiftSoup

private let lineBreaks = Pattern(#"<br\s*/?>|</(?:p|div|li|h\d|tr)>"#, ignoresCase: true)
private let tags = Pattern("</?[a-zA-Z][^>]*>")
private let links = Pattern(#"<a\s[^>]*?href="([^"]*)"[^>]*>(.*?)</a>"#, ignoresCase: true)
private let blankLines = Pattern(#"\n\s*\n\s*"#)
let webAddress = Pattern(#"https?://[^\s<>"]*[^\s<>".,;:!?)]"#)

/// Turns the simple HTML of Google Calendar into plain text. The target of a link stays visible, because
/// the text of most links is their address anyway.
func htmlToText(_ html: String) -> String {
    var text = links.replaceMatches(in: html) { link in
        let target = link[1].decodedEntities().withoutGoogleRedirect()
        let text = tags.replaceMatches(in: link[2]) { _ in "" }.decodedEntities().trimmed()
        return text.isEmpty || webAddress.matchesAll(of: text) ? target : "\(text) (\(target))"
    }
    text = lineBreaks.replaceMatches(in: text) { _ in "\n" }
    text = tags.replaceMatches(in: text) { _ in "" }.decodedEntities()
    return blankLines.replaceMatches(in: text) { _ in "\n\n" }.trimmed()
}

extension String {
    /// Google sends clicks through its own server first. A broken address stays as it is.
    fileprivate func withoutGoogleRedirect() -> String {
        guard hasPrefix("https://www.google.com/url?"),
              let items = URLComponents(string: self, encodingInvalidCharacters: false)?.queryItems,
              let target = items.first(where: { $0.name == "q" })?.value
        else { return self }
        return target
    }

    /// Reads them as in an attribute, so an address with "&copy=2" stays as it is.
    fileprivate func decodedEntities() -> String {
        guard contains("&") else { return replacing("\u{A0}", with: " ") }
        let decoded = ignoringErrors("Reading entities") { try Parser.unescapeEntities(self, true) } ?? self
        return decoded.replacing("\u{A0}", with: " ")
    }
}
