import Foundation
import OSLog
import Testing

@testable import BerlinVeganCore

/// Reads the current data of the website and the calendars. The app skips an entry that it cannot read, so otherwise
/// nobody would notice that the format has changed. Runs only with `make ios-data-test`. The Android app has the same
/// test.
@Suite(.serialized, .enabled(if: ProcessInfo.processInfo.environment["REAL_DATA"] != nil))
struct RealDataTests {
    private let now = berlinTime()

    @Test
    func readsAllPlaces() async throws {
        let places = try await withoutSkipping {
            try await PlacesRepository(files: temporaryFileStore(), client: .live()).loadPlaces()
        }
        expect(atLeast: 100, places.filter { $0.kind == .restaurant }, "restaurants")
        expect(atLeast: 50, places.filter { $0.kind == .shop }, "shops")
    }

    @Test
    func readsAllEvents() async throws {
        let events = try await withoutSkipping {
            try await EventsRepository(files: temporaryFileStore(), client: .live()).loadEvents(now).items
        }
        expect(atLeast: 50, events, "events")
    }

    @Test
    func readsAllArticles() async throws {
        let repository = ArticlesRepository(files: temporaryFileStore(), client: .live())
        let articles = try await withoutSkipping { try await repository.loadArticles(now).items }
        expect(atLeast: 150, articles, "articles")
        expect(atLeast: 100, articles.filter { $0.author != nil && $0.image != nil }, "articles with author and image")
        for article in articles.prefix(3) {
            let html = try await withoutSkipping { try await repository.loadContent(article) }
            #expect(try !ArticleContent(html: html, mainPhoto: nil).blocks.isEmpty, "\(article.link) is empty")
        }
    }

    /// The app writes a log line for everything that it skips or that fails.
    private func withoutSkipping<T>(_ load: () async throws -> T) async throws -> T {
        let start = Date.now
        let result = try await load()
        let store = try OSLogStore(scope: .currentProcessIdentifier)
        let messages = try store.getEntries(
            at: store.position(date: start), matching: NSPredicate(format: "subsystem == %@", logSubsystem)
        )
        .filter { $0.date >= start }.map(\.composedMessage)
        #expect(messages == [])
        return result
    }

    private func expect(atLeast count: Int, _ items: [some Any], _ name: String) {
        print("\(items.count) \(name)")
        #expect(items.count >= count, "Only \(items.count) \(name)")
    }
}
