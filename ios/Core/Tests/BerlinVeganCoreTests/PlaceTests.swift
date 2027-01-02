import Foundation
import SQLite3
import Testing
@testable import BerlinVeganCore

private let allWeek = OpeningHours(days: Array(repeating: OpeningTime("10:00 - 20:00"), count: 7))

private func place(
    _ id: String,
    name: String? = nil,
    kind: PlaceKind = .restaurant,
    latitude: Double = 52.5,
    categories: Set<PlaceCategory> = [],
    descriptionGerman: String? = nil,
    openingHours: OpeningHours = OpeningHours(),
    features: Set<PlaceFeature> = [],
    added: LocalDate? = nil
) -> Place {
    Place(
        id: id, kind: kind, name: name ?? id, street: "Weserstraße 1", postalCode: "12045", city: "Berlin",
        coordinates: Coordinates(latitude: latitude, longitude: 13.4), veganStatus: .fullyVegan,
        categories: categories, descriptionGerman: descriptionGerman, openingHours: openingHours,
        features: features, added: added
    )
}

struct PlaceSearchTests {
    private let now = LocalDateTime(2026, 12, 21, 12, 0)
    private let center = Coordinates(latitude: 52.5, longitude: 13.4)

    @Test func findsPlacesByNameAddressDescriptionAndCategory() {
        let place = place("1", name: "Café Öz", categories: [.iceCream], descriptionGerman: "Türkische Küche")
        for query in ["cafe oz", "weserstrasse", "turkisch", "12045", "ice cream"] {
            #expect(place.matches(query), "\(query)")
        }
        #expect(!place.matches("cafe sushi"))
    }

    @Test func combinesFilters() {
        let both = place(
            "both", categories: [.bar], openingHours: allWeek, features: [.wifi, .organic],
            added: LocalDate(2026, 12, 4)
        )
        let one = place("one", categories: [.cafe], features: [.wifi])
        func matching(_ change: (inout PlaceFilter) -> Void) -> [String] {
            var filter = PlaceFilter()
            change(&filter)
            return [both, one].filter { filter.matches($0, favorites: ["one"], now: now) }.map(\.id)
        }
        #expect(matching { _ in } == ["both", "one"])
        #expect(matching { $0.favoritesOnly = true } == ["one"])
        #expect(matching { $0.openNow = true } == ["both"])
        #expect(matching { $0.newOnly = true } == ["both"])
        #expect(matching { $0.categories = [.bar, .cafe] } == ["both", "one"])
        #expect(matching { $0.features = [.wifi, .organic] } == ["both"])
        #expect(matching { $0.veganStatuses = [.omnivore] } == [])
    }

    @Test func sortsByDistanceOrName() {
        let places = [
            place("far", name: "Äpfel", latitude: 52.6), place("near", name: "Zebra", latitude: 52.51),
            place("middle", name: "beta", latitude: 52.55),
        ]
        #expect(places.sorted(from: nil).map(\.id) == ["far", "middle", "near"])
        #expect(places.sorted(from: center).map(\.id) == ["near", "middle", "far"])
    }

    @Test func findsOpenRestaurantsNearby() {
        let places = [
            place("far", latitude: 52.55, openingHours: allWeek),
            place("second", latitude: 52.52, openingHours: allWeek),
            place("first", latitude: 52.51, openingHours: allWeek),
            place("shop", kind: .shop, openingHours: allWeek),
            place("unknown hours"),
        ]
        #expect(places.openNearby(center, now: now).map(\.id) == ["first", "second"])
        #expect(places.openNearby(center, now: LocalDateTime(2026, 12, 21, 21, 0)).isEmpty)
    }

    @Test func measuresDistanceInMeters() {
        // Brandenburg Gate to the TV tower
        let gate = Coordinates(latitude: 52.51628, longitude: 13.37771)
        let meters = gate.distance(to: Coordinates(latitude: 52.52082, longitude: 13.40942))
        #expect(abs(meters - 2204) < 10)
    }

    @Test func offersOnlyChoicesThatExist() {
        var state = PlacesState()
        state.places = [
            place("1", categories: [.cafe], features: [.wifi]), place("2", categories: [.cafe, .bar]),
            place("3", kind: .shop, categories: [.groceries], features: [.organic]),
        ]
        state.filter.openNow = true
        state.filter.categories = [.cafe]
        #expect(state.categories == [.cafe, .bar])
        #expect(state.features == [.wifi])
        #expect(state.veganStatuses == [.fullyVegan])

        state.kind = .shop
        #expect(state.categories == [.groceries])
        #expect(state.filter.categories.isEmpty)
        #expect(state.filter.openNow)
    }
}

/// The cases are in `testdata/opening-hours.json`. The Android app has to pass them too.
struct OpeningStatusTests {
    private struct Cases: Decodable {
        let status: [StatusCases]
        let groups: [GroupCase]
    }

    private struct StatusCases: Decodable {
        let name: String
        let days: [String?]
        let cases: [StatusCase]
    }

    private struct StatusCase: Decodable {
        let now: LocalDateTime
        let status: String?
        let until: String?
        let opensAt: String?

        func expected() throws -> OpeningStatus? {
            switch status {
            case "open": return .open(until: try until.map(time))
            case "closed": return .closed(opensAt: try opensAt.map(time))
            case nil: return nil
            case let status?: throw AppError("Unknown status \(status)")
            }
        }

        private func time(_ text: String) throws -> LocalTime { try #require(LocalTime(iso: text)) }
    }

    private struct GroupCase: Decodable {
        let name: String
        let days: [String?]
        let expected: [Group]
    }

    private struct Group: Decodable {
        let firstDay: Int
        let lastDay: Int
        let time: String?
    }

    private let cases: Cases

    init() throws { cases = try testData("opening-hours.json") }

    private func openingTime(_ text: String) throws -> OpeningTime { try #require(OpeningTime(text)) }

    private func openingHours(_ days: [String?]) throws -> OpeningHours {
        OpeningHours(days: try days.map { try $0.map(openingTime) })
    }

    @Test func knowsWhetherAPlaceIsOpen() throws {
        for group in cases.status {
            let hours = try openingHours(group.days)
            for item in group.cases {
                let expected = try item.expected()
                #expect(hours.status(at: item.now) == expected, "\(group.name), \(item.now)")
            }
        }
    }

    @Test func groupsNeighboringDaysWithTheSameTime() throws {
        for item in cases.groups {
            let expected = try item.expected.map { group in
                OpeningDays(firstDay: group.firstDay, lastDay: group.lastDay, time: try group.time.map(openingTime))
            }
            let groups = try openingHours(item.days).grouped()
            #expect(groups == expected, "\(item.name)")
        }
    }
}

/// The cases are in `testdata/public-holidays.json`. The Android app has to pass them too.
struct PublicHolidayTests {
    /// The holidays have the month and the day, for example "12-25".
    private struct Cases: Decodable {
        let years: [String: [String]]
        let easterSundays: [LocalDate]
    }

    private let cases: Cases

    init() throws { cases = try testData("public-holidays.json") }

    private func holidays(in year: Int) -> [String] {
        (0..<366).map { LocalDate(year, 1, 1).adding(.day, $0) }
            .filter { $0.year == year && $0.isPublicHolidayInBerlin }
            .map { String($0.description.dropFirst(5)) }
    }

    @Test func knowsAllHolidaysOfAYear() throws {
        for (year, expected) in cases.years {
            #expect(holidays(in: try #require(Int(year))) == expected, "\(year)")
        }
    }

    @Test func findsEarlyAndLateEaster() {
        #expect(cases.easterSundays.map { easterSunday($0.year) } == cases.easterSundays)
    }
}

struct PlaceDetailsTests {
    private func parse(_ extraFields: String) throws -> Place {
        let json = """
            [{"id":"1","name":"Test & Co","street":"Teststr. 1","cityCode":"10999","city":"Berlin",
              "latCoord":52.5,"longCoord":13.4,"vegan":5\(extraFields)}]
            """
        return try #require(try parsePlaces(Data(json.utf8), kind: .restaurant).first)
    }

    @Test func readsDetails() throws {
        let place = try parse(
            """
            ,"comment":"Suppen","commentEnglish":"Soups","otMon":"12:00 - 22:00","openComment":"Im Hof",
            "pictures":[{"url":"https://example.org/1.jpg","width":500,"height":361}],
            "wlan":1,"dog":0,"organic":-1,"seatsOutdoor":4,"reviewURL":"test-co","telephone":"(030) 123"
            """)
        #expect(place.descriptionGerman == "Suppen")
        #expect(place.descriptionEnglish == "Soups")
        #expect(place.openingHours.days[0] == OpeningTime(start: LocalTime(12, 0), end: LocalTime(22, 0)))
        #expect(place.openingHours.note == "Im Hof")
        #expect(place.photos == [Photo(url: "https://example.org/1.jpg", width: 500, height: 361)])
        #expect(place.features == [.outdoorSeats, .wifi])
        #expect(place.reviewURL == "https://www.berlin-vegan.de/rezension/test-co/")
    }

    @Test func treatsEmptyValuesAsMissing() throws {
        let place = try parse(#","comment":"","otMon":"","openComment":" ","website":"","pictures":null"#)
        #expect(place.descriptionGerman == nil)
        #expect(place.website == nil)
        #expect(place.openingHours == OpeningHours())
        #expect(!place.openingHours.hasTimes)
    }

    @Test func marksPlacesAsNewForSixMonths() throws {
        let places = try ["2026-12-04", "2026-06-28", "2026-06-27", ""].map { try parse(#","created":"\#($0)""#) }
        #expect(places[0].added == LocalDate(2026, 12, 4))
        #expect(places.map { $0.isNew(on: LocalDate(2026, 12, 27)) } == [true, true, false, false])
        #expect(try !parse("").isNew(on: LocalDate(2026, 12, 27)))
    }

    @Test func namesSeatsAndObstaclesOnlyIfTheyAreKnown() throws {
        let known = try parse(
            #","seatsIndoor":40,"seatsOutdoor":0,"handicappedAccessible":0,"handicappedAccessibleWc":0"#
        )
        #expect(known.seatsIndoor == 40)
        #expect(known.seatsOutdoor == nil)
        #expect(known.missingFeatures == [.wheelchairAccessible, .accessibleToilet])

        let unknown = try parse(#","handicappedAccessible":-1,"handicappedAccessibleWc":-1"#)
        #expect(unknown.seatsIndoor == nil)
        #expect(unknown.missingFeatures.isEmpty)
        #expect(try parse("").missingFeatures.isEmpty)
    }

    @Test func skipsOnlyPlacesWithMistakes() throws {
        func place(_ id: String, _ vegan: Int, _ monday: String) -> String {
            """
            {"id":"\(id)","name":"","street":"","cityCode":"","city":"",
             "latCoord":52.5,"longCoord":13.4,"vegan":\(vegan),"otMon":"\(monday)"}
            """
        }
        func parse(_ places: [String]) throws -> [String] {
            try parsePlaces(Data("[\(places.joined(separator: ","))]".utf8), kind: .shop).map(\.id)
        }
        let broken = [place("time", 5, "10:00 - 24:00"), place("vegan", 3, ""), #"{"id":"fields"}"#]
        #expect(try parse(broken + [place("good", 5, "")]) == ["good"])
        #expect(throws: AppError.self) { try parse(broken) }
        #expect(try parse([]) == [])
    }
}

struct PlacesRepositoryTests {
    private static let lastModified = "Sun, 20 Dec 2026 16:16:06 GMT"
    private let files = temporaryFileStore()

    /// Like the website: answers with 304 if the app already has the current file.
    private let server = FakeServer { request, flags in
        let isGastro = request.url!.lastPathComponent == "GastroLocations.json"
        if !isGastro, flags.contains("no shops") { return Answer(status: 500) }
        if request.value(forHTTPHeaderField: "If-Modified-Since") == lastModified { return Answer(status: 304) }
        let (id, vegan, tag) = isGastro ? ("r1", 5, "Cafe") : ("s1", 2, "foods")
        return Answer(
            headers: ["Last-Modified": lastModified],
            text: """
                [{"id":"\(id)","name":"Place","street":"Teststr. 1","cityCode":"10999","city":"Berlin",
                  "latCoord":52.5,"longCoord":13.4,"vegan":\(vegan),"tags":["\(tag)","new-tag"],"otMon":null,"unknown":{}}]
                """)
    }

    private func repository() -> PlacesRepository { PlacesRepository(files: files, client: server.client) }

    @Test func mergesRestaurantsAndShops() async throws {
        let places = try await repository().loadPlaces()
        #expect(places.map(\.id) == ["r1", "s1"])
        #expect(places.map(\.kind) == [.restaurant, .shop])
        #expect(places.map(\.veganStatus) == [.fullyVegan, .omnivore])
        #expect(places.map(\.categories) == [[.cafe], [.groceries]])
        #expect(places[0].postalCode == "10999")
    }

    @Test func failsWhenOneFileFails() async {
        await server.set("no shops")
        await #expect(throws: AppError.self) { try await repository().loadPlaces() }
        #expect(await repository().storedPlaces() == nil)
    }

    @Test func keepsACopyAndDownloadsOnlyChanges() async throws {
        #expect(await repository().storedPlaces() == nil)
        let loaded = try await repository().loadPlaces()
        #expect(await repository().storedPlaces() == loaded)
        #expect(try await repository().loadPlaces() == loaded)
        let dates = await server.requests.map { $0.value(forHTTPHeaderField: "If-Modified-Since") }
        #expect(dates == [nil, nil, Self.lastModified, Self.lastModified])
    }

    @Test func replacesAnUnreadableCopy() async throws {
        try files.write("GastroLocations.json", Data("\(Self.lastModified)\n[{\"id\":".utf8))
        #expect(await repository().storedPlaces() == nil)
        #expect(try await repository().loadPlaces().count == 2)
        #expect(await repository().storedPlaces()?.count == 2)
    }
}

struct FavoritesRepositoryTests {
    private let files = temporaryFileStore()

    @Test func usesFavoritesOfTheOldAppUntilTheFirstChange() async throws {
        let repository = FavoritesRepository(files: files, previousFavorites: { ["old"] })
        #expect(await repository.load() == ["old"])
        try await repository.save("old", isFavorite: false)
        #expect(await FavoritesRepository(files: files, previousFavorites: { ["old"] }).load() == [])
    }

    @Test func startsEmptyIfTheFileIsBroken() async throws {
        try files.write("favorites.json", Data(#"["a""#.utf8))
        #expect(await FavoritesRepository(files: files).load() == [])
    }
}

struct FavoritesOfOldAppTests {
    private let directory = FileManager.default.temporaryDirectory.appending(path: UUID().uuidString)

    /// Creates a database as Qt does, in the folders for this name of the app.
    private func createDatabase(app: String, _ sql: String, changed: Date = .now) throws {
        let folder = directory.appending(path: "\(app)/QML/OfflineStorage/Databases")
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        let path = folder.appending(path: "a8549d5a3c6d3773f50b581a528f7587.sqlite").path(percentEncoded: false)
        var database: OpaquePointer?
        defer { sqlite3_close(database) }
        try #require(sqlite3_open(path, &database) == SQLITE_OK)
        try #require(sqlite3_exec(database, sql, nil, nil, nil) == SQLITE_OK)
        try FileManager.default.setAttributes([.modificationDate: changed], ofItemAtPath: path)
    }

    private let table = "CREATE TABLE BerlinVegan(favorite_id TEXT);"

    @Test func readsTheDatabaseOfQt() throws {
        // The old app could store a place twice.
        try createDatabase(app: "Some Team/bvapp", table + "INSERT INTO BerlinVegan VALUES('a'), ('b'), ('b'), (NULL)")
        #expect(favoritesOfOldApp(in: directory) == ["a", "b"])
    }

    @Test func usesTheDatabaseOfTheLastVersion() throws {
        try createDatabase(app: "new", table + "INSERT INTO BerlinVegan VALUES('new')")
        try createDatabase(app: "old", table + "INSERT INTO BerlinVegan VALUES('old')", changed: .distantPast)
        #expect(favoritesOfOldApp(in: directory) == ["new"])
    }

    @Test func startsEmptyWithoutAUsableDatabase() throws {
        #expect(favoritesOfOldApp(in: directory) == [])
        try createDatabase(app: "bvapp", "CREATE TABLE Other(id TEXT)")
        #expect(favoritesOfOldApp(in: directory) == [])
    }
}
