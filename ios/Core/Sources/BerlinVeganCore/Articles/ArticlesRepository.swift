import Foundation
import SwiftSoup

private let apiURL = "\(website)/wp-json/wp/v2"

/// The most that the server allows.
private let pageSize = 100
private let fileName = "posts.json"

/// Loads the list of all articles and the text of single ones. Both stay in `files`, so the app shows the
/// list and every article that was open before without a connection.
public struct ArticlesRepository: Sendable {
    private let files: FileStore
    private let client: HTTPClient

    public init(files: FileStore, client: HTTPClient) {
        self.files = files
        self.client = client
    }

    /// The articles from the last successful download.
    @concurrent
    public func storedArticles() async -> Daily<Article>? { files.readJSON(fileName) }

    /// If only the images or the authors fail, the articles keep those that are already known.
    @concurrent
    public func loadArticles(_ now: LocalDateTime) async throws -> Daily<Article> {
        async let loadedAuthors = loadAuthors()
        let posts = try await loadPosts()
        let stored = await storedArticles()?.items ?? []
        var images = Dictionary(stored.compactMap(\.image).map { ($0.id, $0) }) { first, _ in first }
        var isComplete = true

        // The answer of the server is large, so the app asks only for images that it does not know yet.
        let newImages = posts.compactMap(\.imageID).distinct(by: \.self).filter { images[$0]?.smallURL == nil }
        await withTaskGroup { group in
            for start in stride(from: 0, to: newImages.count, by: pageSize) {
                group.addTask { await loadImages(newImages[start...].prefix(pageSize)) }
            }
            for await loaded in group {
                if loaded == nil { isComplete = false }
                for image in loaded ?? [] { images[image.id] = image }
            }
        }
        let authors = await loadedAuthors
        if authors == nil { isComplete = false }
        let storedAuthors = Dictionary(uniqueKeysWithValues: stored.map { ($0.id, $0.author) })

        let articles = try posts.map { post in
            try post.article(
                author: authors.map { $0[post.author] } ?? storedAuthors[post.id] ?? nil,
                image: post.imageID.flatMap { images[$0] }
            )
        }
        let loaded = Daily(loadedOn: isComplete ? now.date : nil, items: articles)
        ignoringErrors("Storing articles") { try files.writeJSON(fileName, loaded) }
        return loaded
    }

    /// The text as HTML. It is downloaded again only after somebody has edited the article.
    @concurrent
    public func loadContent(_ article: Article) async throws -> String {
        let name = "article-\(article.id).html"
        let stored = ignoringErrors("Reading \(name)") { try files.readVersioned(name) }
        let storedText = stored.map { String(decoding: $0.content, as: UTF8.self) }
        if let storedText, stored?.version == article.modified { return storedText }

        guard let content = await awaitIgnoringErrors("Loading \(name)", { try await loadText("posts/\(article.id)") })
        else {
            guard let storedText else { throw AppError("\(name) is not available") }
            return storedText
        }
        ignoringErrors("Storing \(name)") {
            try files.writeVersioned(name, version: article.modified, Data(content.utf8))
        }
        return content
    }

    /// The text of a page of the website as HTML. It is never stored, so the user always reads the current one.
    @concurrent
    public func loadPage(_ id: Int) async throws -> String { try await loadText("pages/\(id)") }

    private func loadText(_ path: String) async throws -> String {
        let response = try await client.get("\(apiURL)/\(path)?_fields=content.rendered")
        return try JSONDecoder().decode(PostContent.self, from: response.data).content.rendered
    }

    /// A post can come twice if somebody publishes another one between two pages.
    private func loadPosts() async throws -> [Post] {
        var posts: [Post] = []
        var page = 1
        var pageCount = 1
        repeat {
            let fields = "id,date,modified,link,title.rendered,author,featured_media"
            let response = try await client.get(
                "\(apiURL)/posts?_fields=\(fields)&per_page=\(pageSize)&page=\(page)"
            )
            posts += try JSONDecoder().decode([Post].self, from: response.data)
            pageCount = response.http.value(forHTTPHeaderField: "X-WP-TotalPages").flatMap { Int($0) } ?? 1
            page += 1
        } while page <= pageCount
        return posts.distinct(by: \.id)
    }

    /// The public names by ID, or nil if they are not available.
    private func loadAuthors() async -> [Int: String]? {
        await awaitIgnoringErrors("Loading authors") {
            let response = try await client.get("\(apiURL)/users?_fields=id,name&per_page=\(pageSize)")
            let authors = try JSONDecoder().decode([Author].self, from: response.data)
            return Dictionary(authors.map { ($0.id, $0.name) }) { _, last in last }
        }
    }

    /// At most `pageSize` images, or nil if they are not available.
    private func loadImages(_ ids: ArraySlice<Int>) async -> [ArticleImage]? {
        await awaitIgnoringErrors("Loading images") {
            let include = ids.map(String.init).joined(separator: ",")
            let response = try await client.get(
                "\(apiURL)/media?_fields=id,source_url,media_details&per_page=\(pageSize)&include=\(include)"
            )
            return try JSONDecoder().decode([Image].self, from: response.data).map(\.articleImage)
        }
    }
}

private struct HTML: Decodable {
    let rendered: String
}

private struct PostContent: Decodable {
    let content: HTML
}

private struct Author: Decodable {
    let id: Int
    let name: String
}

private struct Post: Decodable {
    let id: Int
    let date: LocalDateTime
    let modified: String
    let link: String
    let title: HTML
    let author: Int
    let featured_media: Int

    var imageID: Int? { featured_media == 0 ? nil : featured_media }

    func article(author: String?, image: ArticleImage?) throws -> Article {
        Article(
            id: id,
            title: try SwiftSoup.parse(title.rendered).text(),
            date: date.date,
            modified: modified,
            link: link,
            author: author,
            image: image
        )
    }
}

private struct Image: Decodable {
    struct Details: Decodable {
        /// Without any sizes the server sends an empty list instead of an object.
        let sizes: [String: Size]?

        enum CodingKeys: CodingKey { case sizes }

        init(from decoder: any Decoder) throws {
            sizes = try? decoder.container(keyedBy: CodingKeys.self).decode([String: Size].self, forKey: .sizes)
        }
    }

    struct Size: Decodable {
        let source_url: String
    }

    let id: Int
    let source_url: String
    let media_details: Details

    /// The size "medium" of the website is 900 pixels wide, the size "thumbnail" 500 pixels at most. Originals can have
    /// more than 1 MB.
    var articleImage: ArticleImage {
        let sizes = media_details.sizes
        let url = sizes?["medium"]?.source_url ?? source_url
        return ArticleImage(id: id, url: url, largeURL: source_url, smallURL: sizes?["thumbnail"]?.source_url ?? url)
    }
}
