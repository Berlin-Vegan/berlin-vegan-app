import Foundation
import Testing
@testable import BerlinVeganCore

/// The cases are in `testdata/article-content.json`. The Android app has to pass them too.
struct ArticleContentTests {
    private struct Cases: Decodable { let cases: [Case] }

    /// The `html` is a list of lines.
    private struct Case: Decodable {
        let name: String
        let html: [String]
        let mainPhoto: String?
        let mainCaption: String?
        let blocks: [String]
    }

    @Test func readsTheBlocksOfAnArticle() throws {
        let cases: Cases = try testData("article-content.json")
        for test in cases.cases {
            var mainPhoto = test.mainPhoto.map { Photo(url: $0, width: 16, height: 9) }
            let content = try ArticleContent(html: test.html.joined(separator: "\n"), mainPhoto: mainPhoto)
            mainPhoto?.caption = test.mainCaption
            #expect(content.blocks.map(outline) == test.blocks, "\(test.name)")
            #expect(content.mainPhoto == mainPhoto, "\(test.name)")
        }
    }

    @Test func countsTheMainPhotoAsTheFirstOne() throws {
        let mainPhoto = Photo(url: "https://example.org/a.jpg", width: 16, height: 9)
        let content = try ArticleContent(html: #"<img src="https://example.org/b.jpg">"#, mainPhoto: mainPhoto)
        #expect(content.photos.map(\.url) == ["https://example.org/a.jpg", "https://example.org/b.jpg"])
    }

    /// One line for each block.
    private func outline(_ block: ArticleBlock) -> String {
        switch block {
        case .heading(let text): "# \(outline(text))"
        case .paragraph(let text): outline(text)
        case .quote(let text): "> \(outline(text))"
        case .listItem(let marker, let text): "\(marker) \(outline(text))"
        case .images(let photos): "images \(photos.map(outline).joined(separator: "; "))"
        case .video(let title, let url): "video \(title) \(url)"
        }
    }

    /// With the styles of the text as in Markdown.
    private func outline(_ text: FormattedText) -> String {
        text.parts.map { part in
            var result = part.text
            if part.format.isBold { result = "**\(result)**" }
            if part.format.isItalic { result = "_\(result)_" }
            if part.format.isStruckThrough { result = "~~\(result)~~" }
            if let link = part.format.link { result = "[\(result)](\(link))" }
            return result
        }.joined()
    }

    private func outline(_ photo: Photo) -> String {
        let large = photo.largeURL == photo.url ? "" : " large \(photo.largeURL)"
        let caption = photo.caption.map { " (\($0))" } ?? ""
        return "\(photo.url) \(photo.width)x\(photo.height)\(large)\(caption)"
    }
}

struct ArticlesRepositoryTests {
    private let now = LocalDateTime(2026, 12, 26, 12, 0)
    private let text = "<p>First</p>\n<p>Second</p>"

    private static func post(_ id: Int, _ title: String, _ image: Int) -> String {
        """
        {"id":\(id),"date":"2026-12-21T10:00:00","modified":"2026-12-22T10:00:00",
         "link":"https://www.berlin-vegan.de/rezension/post-\(id)/","title":{"rendered":"\(title)"},
         "author":\(id),"featured_media":\(image)}
        """
    }

    private let server = FakeServer { request, flags in
        let path = request.url!.path().split(separator: "/wp/v2/").last!
        if flags.contains("offline") || flags.contains("no \(path)") { return Answer(status: 503) }
        switch path {
        case "media":
            return Answer(
                text: """
                    [{"id":7,"source_url":"original-7","media_details":{"sizes":{
                        "medium":{"source_url":"medium-7"},"thumbnail":{"source_url":"small-7"}}}},
                     {"id":8,"source_url":"original-8","media_details":{"sizes":[]}}]
                    """)
        case "users":
            return Answer(text: #"[{"id":2,"name":"Kim"},{"id":3,"name":"Alex"}]"#)
        case "posts":
            // Post 3 comes twice, as if somebody had published another one between the two requests.
            let posts =
                request.parameter("page") == "1"
                ? [post(3, "Eat &#038; drink", 7)]
                : [post(3, "Eat", 7), post(2, "Walk", flags.contains("new image") ? 9 : 8), post(1, "Old", 0)]
            return Answer(headers: ["X-WP-TotalPages": "2"], text: "[\(posts.joined(separator: ","))]")
        default:
            return Answer(text: #"{"content":{"rendered":"<p>First</p>\n<p>Second</p>"}}"#)
        }
    }

    private let repository: ArticlesRepository

    private let files = temporaryFileStore()

    init() { repository = ArticlesRepository(files: files, client: server.client) }

    /// The part of each request that matters here, sorted because the app loads articles and authors at the same time.
    private func requests() async -> [String] {
        await server.requests.map { request in
            let path = String(request.url!.path().split(separator: "/wp/v2/").last!)
            guard let detail = request.parameter("page") ?? request.parameter("include") else { return path }
            return "\(path) \(detail)"
        }.sorted()
    }

    @Test func loadsAllPagesWithTheirImages() async throws {
        let loaded = try await repository.loadArticles(now)
        #expect(loaded.loadedOn == now.date)
        #expect(loaded.items.map(\.title) == ["Eat & drink", "Walk", "Old"])
        #expect(loaded.items.map(\.image?.url) == ["medium-7", "original-8", nil])
        #expect(loaded.items.map(\.author) == ["Alex", "Kim", nil])
        #expect(loaded.items[0].image?.largeURL == "original-7")
        #expect(loaded.items.map(\.image?.smallURL) == ["small-7", "original-8", nil])
        #expect(await repository.storedArticles() == loaded)
        #expect(await requests() == ["media 7,8", "posts 1", "posts 2", "users"])
    }

    @Test func asksOnlyForNewImages() async throws {
        _ = try await repository.loadArticles(now)
        await server.forgetRequests()
        _ = try await repository.loadArticles(now)
        #expect(await requests() == ["posts 1", "posts 2", "users"])

        await server.set("new image")
        _ = try await repository.loadArticles(now)
        #expect(await requests().contains("media 9"))
    }

    @Test func asksAgainForImagesWithoutASmallSize() async throws {
        let loaded = try await repository.loadArticles(now)
        // An older version of the app has stored the list.
        var old = loaded.items
        for index in old.indices { old[index].image?.smallURL = nil }
        try files.writeJSON("posts.json", Daily(loadedOn: loaded.loadedOn, items: old))
        await server.set("no media")
        #expect(try await repository.loadArticles(now).items == old)

        await server.set()
        #expect(try await repository.loadArticles(now) == loaded)
    }

    @Test func showsArticlesWithoutImagesIfOnlyTheseFail() async throws {
        await server.set("no media")
        let incomplete = try await repository.loadArticles(now)
        #expect(incomplete.items.map(\.image) == [nil, nil, nil])
        // Otherwise the images would be missing until the next day.
        #expect(incomplete.loadedOn == nil)
        #expect(await repository.storedArticles() == incomplete)

        await server.set()
        let complete = try await repository.loadArticles(now)
        #expect(complete.items[0].image?.url == "medium-7")
        #expect(complete.loadedOn == now.date)
    }

    @Test func keepsTheKnownAuthorsIfOnlyTheseFail() async throws {
        _ = try await repository.loadArticles(now)
        await server.set("no users")
        let incomplete = try await repository.loadArticles(now)
        #expect(incomplete.items.map(\.author) == ["Alex", "Kim", nil])
        #expect(incomplete.loadedOn == nil)
    }

    @Test func alwaysLoadsTheCurrentTextOfAPage() async throws {
        for _ in 1...2 { #expect(try await repository.loadPage(5) == text) }
        #expect(await requests() == ["pages/5", "pages/5"])
        await server.set("offline")
        await #expect(throws: AppError.self) { _ = try await repository.loadPage(5) }
    }

    @Test func keepsTheTextUntilTheArticleChanges() async throws {
        var article = try await repository.loadArticles(now).items[0]
        await server.forgetRequests()
        for _ in 1...2 { #expect(try await repository.loadContent(article) == text) }
        #expect(await requests() == ["posts/3"])

        article.modified = "2026-12-23T10:00:00"
        #expect(try await repository.loadContent(article) == text)
        #expect(await server.requests.count == 2)

        // An old version is better than none.
        await server.set("offline")
        article.modified = "2026-12-24T10:00:00"
        #expect(try await repository.loadContent(article) == text)
        article.id = 4
        let unknown = article
        await #expect(throws: AppError.self) { _ = try await repository.loadContent(unknown) }
    }

    @Test func leavesOutTheReviews() async throws {
        let review = try await repository.loadArticles(now).items[0]
        var article = review
        article.link = "https://www.berlin-vegan.de/blog/walk/"
        #expect([review, article].withoutReviews == [article])
    }

    @Test func findsArticles() async throws {
        let articles = try await repository.loadArticles(now).items
        var article = articles[0]
        article.title = "Veganes Café"
        article.author = "Kim"
        #expect(article.matches("kim cafe"))
        #expect(!article.matches("kim sushi"))

        #expect(articles.find(byLink: "https://www.berlin-vegan.de/rezension/post-3/")?.id == 3)
        #expect(articles.find(byLink: "http://berlin-vegan.de/rezension/post-3?ref=1#top")?.id == 3)
        #expect(articles.find(byLink: "https://www.berlin-vegan.de/rezension/") == nil)
    }
}
