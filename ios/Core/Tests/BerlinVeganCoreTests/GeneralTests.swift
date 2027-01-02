import Foundation
import Testing
@testable import BerlinVeganCore

struct LinkTests {
    @Test func opensOnlySafeLinks() {
        for link in ["https://example.org", "HTTP://example.org", "mailto:a@example.org", "tel:+4930"] {
            #expect(isSafeLink(link), "\(link)")
        }
        for link in ["file:///data/x", "sms:1", "javascript:1", "www.example.org", ""] {
            #expect(!isSafeLink(link), "\(link)")
        }
    }

    @Test func feedbackNamesTheVersions() {
        #expect(
            feedbackLink(version: "4.0.0 (38)", system: "Test 16")
                == "mailto:bvapp@berlin-vegan.de?body=%0D%0A%0D%0ABerlin-Vegan%204.0.0%20(38),%20Test%2016")
    }

    @Test func showsTheWayToPlacesAndAddresses() {
        #expect(
            routeLink(to: Coordinates(latitude: 52.5, longitude: 13.4)).app.absoluteString
                == "geo-navigation:///directions?destination=52.5,13.4")
        let link = routeLink(to: "Teststr. 1 & 2+")
        #expect(link.app.absoluteString == "geo-navigation:///directions?destination=Teststr.%201%20%26%202%2B")
        #expect(
            link.website.absoluteString
                == "https://maps.apple.com/directions?destination=Teststr.%201%20%26%202%2B")
    }

    @Test func buildsPhoneLinks() {
        #expect(phoneLink("(030) 34540564\u{202C}") == "tel:03034540564")
        #expect(phoneLink("(0)152 09260619") == "tel:015209260619")
        #expect(phoneLink("+49 (0)30 123-45") == "tel:+493012345")
    }
}

struct BerlinNightTests {
    /// Times from sunrise-sunset.org.
    @Test(arguments: [
        ("2026-03-20T05:08:32Z", "2026-03-20T17:19:08Z"),
        ("2026-06-21T02:43:04Z", "2026-06-21T19:33:19Z"),
        ("2026-09-23T04:54:06Z", "2026-09-23T17:03:24Z"),
        ("2026-12-27T07:16:52Z", "2026-12-27T14:57:56Z"),
    ])
    func theNightEndsAtSunriseAndStartsAtSunset(sunriseText: String, sunsetText: String) throws {
        let sunrise = try Date(sunriseText, strategy: .iso8601)
        let sunset = try Date(sunsetText, strategy: .iso8601)
        #expect(isNightInBerlin(sunrise - 180))
        #expect(!isNightInBerlin(sunrise + 180))
        #expect(!isNightInBerlin(sunset - 180))
        #expect(isNightInBerlin(sunset + 180))
    }
}

struct LocalDateTimeTests {
    @Test func rejectsDaysAndTimesThatDoNotExist() {
        #expect(LocalDate(iso: "2028-02-29") == LocalDate(2028, 2, 29))
        for text in ["2027-02-29", "2027-13-01", "2027-1-1", "+027-01-01", "2027-01", ""] {
            #expect(LocalDate(iso: text) == nil, "\(text)")
        }
        #expect(LocalTime(iso: "24:00") == nil)
        #expect(LocalTime(iso: "9:00") == nil)
    }

    @Test func calculatesWithDays() {
        #expect(LocalDate(2026, 12, 31).adding(.day, 1) == LocalDate(2027, 1, 1))
        #expect(LocalDate(2026, 8, 31).adding(.month, -6) == LocalDate(2026, 2, 28))
        #expect(LocalDate(2026, 12, 27).weekday == 6)
    }

    @Test func weeksOfAMonth() {
        func numbers(_ month: LocalDate, firstWeekday: Int) -> [[Int?]] {
            month.weeksOfMonth(firstWeekday: firstWeekday).map { $0.map { $0?.day } }
        }
        // 2027-01-01 is a Friday, and February 2027 has exactly four weeks from Monday.
        let january = numbers(LocalDate(2027, 1, 1), firstWeekday: 2)
        #expect(january.count == 5)
        #expect(january.first == [nil, nil, nil, nil, 1, 2, 3])
        #expect(january.last == [25, 26, 27, 28, 29, 30, 31])
        #expect(numbers(LocalDate(2027, 2, 1), firstWeekday: 2).count == 4)
        #expect(numbers(LocalDate(2027, 2, 1), firstWeekday: 1).first == [nil, 1, 2, 3, 4, 5, 6])
        #expect(numbers(LocalDate(2027, 1, 1), firstWeekday: 1).last == [31, nil, nil, nil, nil, nil, nil])
    }

    @Test func daysAndMonthsOfARange() {
        #expect(
            (LocalDate(2026, 12, 31)...LocalDate(2027, 1, 1)).days
                == [LocalDate(2026, 12, 31), LocalDate(2027, 1, 1)])
        #expect(
            (LocalDate(2026, 12, 29)...LocalDate(2027, 2, 1)).months
                == [LocalDate(2026, 12, 1), LocalDate(2027, 1, 1), LocalDate(2027, 2, 1)])
    }

    @Test func survivesAFile() throws {
        let times = [LocalDateTime(2026, 12, 26, 18, 30)]
        #expect(try JSONDecoder().decode([LocalDateTime].self, from: JSONEncoder().encode(times)) == times)
    }
}

@MainActor
struct DailyLoaderTests {
    private final class Clock { var time = LocalDateTime(2026, 12, 26, 12, 0) }

    private actor Source {
        var isOnline = true
        var downloads = 0

        func setOnline(_ isOnline: Bool) { self.isOnline = isOnline }

        func download(_ now: LocalDateTime) throws -> Daily<Int> {
            downloads += 1
            guard isOnline else { throw AppError("offline") }
            return Daily(loadedOn: now.date, items: [downloads])
        }
    }

    private let clock = Clock()
    private let source = Source()

    private func loader(stored: Daily<Int>? = nil) -> DailyLoader<Int> {
        DailyLoader(now: { clock.time }, stored: { stored }, download: { [source] in try await source.download($0) })
    }

    @Test func downloadsOnceADay() async {
        let loader = loader()
        await loader.load()
        await loader.load()
        #expect(loader.items == [1])
        #expect(loader.state == .ready)

        clock.time = LocalDateTime(2026, 12, 27, 0, 1)
        await loader.load()
        #expect(loader.items == [2])
        await loader.load(force: true)
        #expect(loader.items == [3])
    }

    @Test func usesTheStoredListOfToday() async {
        let loader = loader(stored: Daily(loadedOn: LocalDate(2026, 12, 26), items: [7]))
        await loader.load()
        #expect(loader.items == [7])
        #expect(await source.downloads == 0)
    }

    @Test func keepsTheOldListAndTriesAgainAfterAFailure() async {
        let loader = loader(stored: Daily(loadedOn: LocalDate(2026, 12, 25), items: [7]))
        await source.setOnline(false)
        await loader.load()
        #expect(loader.items == [7])
        #expect(loader.state == .failed)

        await source.setOnline(true)
        await loader.load()
        #expect(loader.items == [2])
        #expect(loader.state == .ready)
    }
}

/// The cases are in `testdata/search.json`. The Android app has to pass them too.
struct SearchTextTests {
    private struct Cases: Decodable { let cases: [Case] }

    private struct Case: Decodable {
        let text: String
        let finds: [String]
        let misses: [String]
    }

    @Test func findsWordsInAnyOrderAndWithoutAccents() throws {
        let cases: Cases = try testData("search.json")
        for test in cases.cases {
            let text = test.text.simplified()
            for query in test.finds { #expect(text.containsWords(query), "\(query) in \(test.text)") }
            for query in test.misses { #expect(!text.containsWords(query), "\(query) in \(test.text)") }
        }
    }
}
