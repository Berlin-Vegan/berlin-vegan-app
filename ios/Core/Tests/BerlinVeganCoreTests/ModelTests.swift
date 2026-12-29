import Testing
@testable import BerlinVeganCore

@MainActor
struct PlacesModelTests {
    private let files = temporaryFileStore()
    private let server = FakeServer { _, flags in
        if flags.contains("offline") { return Answer(status: 500) }
        return Answer(headers: ["Last-Modified": "Sat, 26 Dec 2026 10:00:00 GMT"], text: "[]")
    }

    private func model() -> PlacesModel {
        PlacesModel(
            repository: PlacesRepository(files: files, client: server.client),
            favorites: FavoritesRepository(files: files)
        )
    }

    @Test func reportsAFailureAndRecovers() async {
        let model = model()
        await server.set("offline")
        await model.load()
        #expect(model.loadState == .failed)
        await server.set()
        await model.load()
        #expect(model.loadState == .ready)
    }

    @Test func theLastChangeOfAFavoriteWins() async {
        let model = model()
        for _ in 1...5 { model.toggleFavorite("a") }
        model.toggleFavorite("b")
        model.toggleFavorite("b")
        await model.waitUntilSaved()
        #expect(model.isFavorite("a"))
        #expect(await FavoritesRepository(files: files).load() == ["a"])
    }

    @Test func anotherKindClearsTheSelection() {
        let model = model()
        model.selection = ["a"]
        model.kind = .restaurant
        #expect(model.selection == ["a"])
        model.kind = .shop
        #expect(model.selection.isEmpty)
    }
}

@MainActor
struct RecentSearchesTests {
    @Test func keepsTheNewestFourOfEachKind() {
        let files = temporaryFileStore()
        let searches = RecentSearches(files: files)
        for word in ["Pizza", " ", "Café", "Eis", "Döner", " cafe ", "Sushi"] { searches.add(word, to: .everything) }
        searches.add("Brunch", to: .events)
        #expect(searches[.everything] == ["Sushi", "cafe", "Döner", "Eis"])

        let restored = RecentSearches(files: files)
        #expect(restored[.everything] == searches[.everything])
        restored.clear(.everything)
        #expect(RecentSearches(files: files)[.everything].isEmpty)
        #expect(RecentSearches(files: files)[.events] == ["Brunch"])
    }
}

struct LinkingTests {
    @Test func findsAddressesInAText() {
        let text = FormattedText(linking: "Tickets: https://example.org/a?b=1. Bis bald!")
        #expect(text.plainText == "Tickets: https://example.org/a?b=1. Bis bald!")
        #expect(text.parts.map(\.format.link) == [nil, "https://example.org/a?b=1", nil])
        #expect(FormattedText(linking: "").parts.isEmpty)
    }
}
