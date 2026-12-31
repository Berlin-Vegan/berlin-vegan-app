import Foundation
import Testing
@testable import BerlinVeganCore

struct ArticleContentTests {
    private func image(_ name: String) -> String { #"<img src="https://example.org/\#(name).jpg">"# }

    private func outline(_ html: String) throws -> [String] { try parseArticle(html).map(outline) }

    /// One line for each block, without the styles of the text.
    private func outline(_ block: ArticleBlock) -> String {
        switch block {
        case .heading(let text): "# \(text.plainText)"
        case .paragraph(let text): text.plainText
        case .quote(let text): "> \(text.plainText)"
        case .listItem(let marker, let text): "\(marker) \(text.plainText)"
        case .images(let photos): "images \(photos.map(\.url).joined(separator: " "))"
        case .video(let title, let url): "video \(title) \(url)"
        }
    }

    @Test func readsTheTextInOrder() throws {
        let html = """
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
        #expect(try outline(html) == [
            "# Title", "One & two\nthree", "loose text", "in a box", "after it", "> A", "> B",
            "• a", "• b", "1. x", "2. y", "3. z", "Mon · closed", "images https://example.org/a.jpg", "Book",
        ])
    }

    @Test func writesOnlyOneSpaceBetweenElements() throws {
        let html = "<p>a <b> b</b> <i>c</i></p><p><strong>One<br></strong>\n two<br><em>\nthree</em></p>"
        #expect(try outline(html) == ["a b c", "One\ntwo\nthree"])
    }

    @Test func keepsLinksAndBoldText() throws {
        let html = #"<p><strong>Bold</strong> <a href="/team/">team</a> <a href="https://example.org">other</a></p>"#
        let expected = FormattedText(parts: [
            TextPart(text: "Bold", format: TextFormat(isBold: true)),
            TextPart(text: " "),
            TextPart(text: "team", format: TextFormat(link: "https://www.berlin-vegan.de/team/")),
            TextPart(text: " "),
            TextPart(text: "other", format: TextFormat(link: "https://example.org")),
        ])
        #expect(try parseArticle(html) == [.paragraph(expected)])
    }

    @Test func choosesTheSmallestImageThatIsWideEnough() throws {
        let html = """
            <figure><a href="https://example.org/big.jpg"><img src="https://example.org/500.jpg"
            width="500" height="250" srcset="https://example.org/500.jpg 500w, https://example.org/1500.jpg 1500w,
            https://example.org/900.jpg 900w"></a><figcaption>In the kitchen</figcaption></figure>
            """
        let expected = Photo(
            url: "https://example.org/900.jpg", width: 500, height: 250, caption: "In the kitchen",
            largeURL: "https://example.org/1500.jpg"
        )
        #expect(try parseArticle(html) == [.images([expected])])
    }

    @Test func joinsTheImagesOfAGallery() throws {
        let old = "<div><dl><dt>\(image("a"))</dt><dd>One</dd></dl><br><dl><dt>\(image("b"))</dt></dl></div>"
        #expect(try ArticleContent(html: old, mainPhoto: nil).photos.map(\.caption) == ["One", nil])
        #expect(try outline(old).count == 1)

        let new = "<figure><figure>\(image("c"))</figure><ul><li>\(image("d"))</li></ul></figure>"
        #expect(try outline(new) == ["images https://example.org/c.jpg https://example.org/d.jpg"])
        #expect(try outline("<p>\(image("e"))Text</p>") == ["images https://example.org/e.jpg", "Text"])
    }

    @Test func showsTheMainPhotoOnlyOnce() throws {
        let html = """
            <p>Text</p><figure>\(image("a-300x200"))<figcaption>Soup</figcaption></figure>\(image("b"))
            <p>More</p>\(image("c"))
            """
        let content = try content(html, "a-900x600")
        #expect(content.mainPhoto?.url == "https://example.org/a-900x600.jpg")
        #expect(content.mainPhoto?.caption == "Soup")
        #expect(content.blocks.map(outline) == [
            "Text", "images https://example.org/b.jpg", "More", "images https://example.org/c.jpg",
        ])
        #expect(content.photos.count == 3)
        #expect(content.photos.count - content.blocks.photos.count == 1)

        // Nothing is left of the last block, and other photos stay in the text.
        #expect(try self.content(html, "c").blocks.map(outline).last == "More")
        #expect(try self.content(html, "d").blocks.map(outline) == outline(html))
    }

    private func content(_ html: String, _ name: String) throws -> ArticleContent {
        try ArticleContent(html: html, mainPhoto: Photo(url: "https://example.org/\(name).jpg", width: 16, height: 9))
    }

    @Test func linksToVideos() throws {
        let html = """
            <figure><iframe title="Trailer" src="https://www.youtube.com/embed/a-B_1?feature=oembed"></iframe>
            </figure><iframe src="https://example.org/form"></iframe>
            <p><iframe title="All" src="https://www.youtube.com/embed/videoseries?list=PL-1"></iframe>Text</p>
            """
        #expect(try outline(html) == [
            "video Trailer https://www.youtube.com/watch?v=a-B_1",
            "video All https://www.youtube.com/playlist?list=PL-1",
            "Text",
        ])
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
            return Answer(text: """
                [{"id":7,"source_url":"original-7","media_details":{"sizes":{
                    "medium":{"source_url":"medium-7"},"thumbnail":{"source_url":"small-7"}}}},
                 {"id":8,"source_url":"original-8","media_details":{"sizes":[]}}]
                """)
        case "users":
            return Answer(text: #"[{"id":2,"name":"Kim"},{"id":3,"name":"Alex"}]"#)
        case "posts":
            // Post 3 comes twice, as if somebody had published another one between the two requests.
            let posts = request.parameter("page") == "1"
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
