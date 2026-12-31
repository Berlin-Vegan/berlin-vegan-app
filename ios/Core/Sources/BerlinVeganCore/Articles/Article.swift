/// A post on the website without its text, which the app loads when the user opens it.
public struct Article: Identifiable, Hashable, Codable, Sendable {
    public var id: Int
    public var title: String
    public var date: LocalDate
    /// Changes whenever somebody edits the article.
    public var modified: String
    public var link: String
    public var author: String?
    public var image: ArticleImage?

    /// True if every word of `query` is in the title or the name of the author.
    public func matches(_ query: String) -> Bool {
        [title, author].compactMap(\.self).joined(separator: "\n").simplified().containsWords(query)
    }
}

/// The `url` is wide enough for a phone, the `largeURL` is the full size. The `smallURL` is for rows. It is nil in lists
/// that an older version of the app has stored.
public struct ArticleImage: Hashable, Codable, Sendable {
    public let id: Int
    public let url: String
    public let largeURL: String
    public var smallURL: String?
}

extension [Article] {
    /// Without the reviews of restaurants. The website has them in a part of its own, which is in their links.
    public var withoutReviews: [Article] { filter { !$0.link.contains("/rezension/") } }

    /// The article behind a `link` on the website, no matter how the link is written.
    public func find(byLink link: String) -> Article? {
        let path = path(of: link)
        return first { self.path(of: $0.link) == path }
    }

    private func path(of link: String) -> String {
        var path = link.prefix { $0 != "#" && $0 != "?" }
        if let scheme = path.range(of: "://") { path = path[scheme.upperBound...] }
        if path.hasPrefix("www.") { path = path.dropFirst(4) }
        while path.last == "/" { path = path.dropLast() }
        return String(path)
    }
}
