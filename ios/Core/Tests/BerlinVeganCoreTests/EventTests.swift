import Foundation
import Testing
@testable import BerlinVeganCore

private func calendar(_ events: [String]) -> String {
    let parts = events.map { "BEGIN:VEVENT\n\($0)\nEND:VEVENT\n" }
    return "BEGIN:VCALENDAR\n\(parts.joined())END:VCALENDAR\n"
}

private func event(
    _ id: String, _ title: String = "", _ start: LocalDateTime, _ end: LocalDateTime,
    location: String? = nil, description: String? = nil, website: String? = nil
) -> Event {
    Event(
        id: id, title: title, start: start, end: end, location: location, description: description, website: website
    )
}

/// The cases are in `testdata/calendar.json`. The Android app has to pass them too.
struct CalendarReaderTests {
    private struct Cases: Decodable {
        let from: LocalDateTime
        let until: LocalDateTime
        let cases: [Case]
    }

    /// Each event is a list of lines.
    private struct Case: Decodable {
        let name: String
        let events: [[String]]
        let expected: [Expected]
    }

    private struct Expected: Decodable, Equatable {
        let title: String
        let start: LocalDateTime
        let end: LocalDateTime
        let isAllDay: Bool?
        let location: String?
        let description: String?
        let website: String?
    }

    private let cases: Cases

    init() throws { cases = try testData("calendar.json") }

    private func read(_ text: String) throws -> [Event] {
        try CalendarReader.events(in: Data(text.utf8), from: cases.from, until: cases.until)
    }

    /// Google ends lines with both characters.
    @Test(arguments: ["\n", "\r\n"])
    func readsTheEventsOfACalendar(lineBreak: String) throws {
        for test in cases.cases {
            let events = try read(
                calendar(test.events.map { $0.joined(separator: "\n") })
                    .replacing("\n", with: lineBreak))
            let read = events.map {
                Expected(
                    title: $0.title, start: $0.start, end: $0.end, isAllDay: $0.isAllDay ? true : nil,
                    location: $0.location, description: $0.description, website: $0.website
                )
            }
            #expect(read == test.expected, "\(test.name)")
        }
    }

    @Test func rejectsAnIncompleteFile() {
        let text = calendar(["UID:1\nSUMMARY:A\nDTSTART:20270101T180000Z"]).replacing("END:VCALENDAR\n", with: "")
        #expect(throws: AppError.self) { try read(text) }
    }
}

struct EventTests {
    private let noon = LocalDateTime(2027, 1, 2, 12, 0)

    private func evening(_ title: String, _ website: String? = nil) -> Event {
        event("1", title, LocalDateTime(2027, 1, 1, 19, 0), LocalDateTime(2027, 1, 1, 22, 0), website: website)
    }

    @Test func aPartyUntilTheMorningCountsForOneDay() {
        let party = event("1", "Party", LocalDateTime(2027, 1, 1, 22, 0), LocalDateTime(2027, 1, 2, 6, 0))
        var festival = party
        festival.end = LocalDateTime(2027, 1, 4, 0, 0)
        #expect(party.lastDay == LocalDate(2027, 1, 1))
        #expect(festival.lastDay == LocalDate(2027, 1, 3))
    }

    @Test func listsRunningEventsUnderToday() {
        let over = event("over", "", LocalDateTime(2027, 1, 2, 9, 0), LocalDateTime(2027, 1, 2, 11, 0))
        let running = event("running", "", LocalDateTime(2026, 12, 1, 0, 0), LocalDateTime(2027, 2, 1, 0, 0))
        let next = event("next", "", LocalDateTime(2027, 1, 3, 9, 0), LocalDateTime(2027, 1, 3, 11, 0))
        #expect(
            [over, running, next].upcomingByDay(noon) == [
                EventDay(day: noon.date, events: [running]), EventDay(day: LocalDate(2027, 1, 3), events: [next]),
            ])
    }

    @Test func putsLongEventsOnEachOfTheirDays() {
        let over = event("over", "", LocalDateTime(2027, 1, 2, 9, 0), LocalDateTime(2027, 1, 2, 11, 0))
        let festival = event("festival", "", LocalDateTime(2026, 12, 30, 0, 0), LocalDateTime(2027, 1, 4, 0, 0))
        // It started yesterday and is still running.
        let party = event("party", "", LocalDateTime(2027, 1, 1, 22, 0), LocalDateTime(2027, 1, 2, 18, 0))
        #expect(
            [over, festival, party].onEachDay(noon) == [
                noon.date: [festival, party], LocalDate(2027, 1, 3): [festival],
            ])
    }

    @Test func findsEventsByTitleLocationAndDescription() {
        let brunch = event("1", "Mitbringbrunch", noon, noon, location: "Café Mitte", description: "Bitte Kuchen")
        #expect(brunch.matches("kuchen cafe brunch"))
        #expect(!brunch.matches("brunch neukolln"))
    }

    @Test func knowsTheStammtischOfBerlinVegan() {
        #expect(evening("Berlin-Vegan Stammtisch").isOwnStammtisch)
        for title in [
            "ABGESAGT: Berlin-Vegan Stammtisch", "Berlin-Vegan Stammtisch (leider abgesagt)",
            "Veganer Singles-Stammtisch", "Berlin Vegan Social Dinner",
        ] {
            #expect(!evening(title).isOwnStammtisch, "\(title)")
        }
    }

    @Test func leadsToThePagesAboutTheStammtisch() {
        let page = "https://www.facebook.com/events/1/"
        #expect(evening("Berlin-Vegan Stammtisch", page).websitePage == stammtischPage)
        #expect(evening("Berlin-Vegan Stammtisch", page).facebookPage == page)
        #expect(evening("Berlin-Vegan Stammtisch", "https://example.org/").facebookPage == nil)
        #expect(evening("Berlin-Vegan Stammtisch").facebookPage == nil)
        #expect(evening("Picnic", page).websitePage == page)
        #expect(evening("Picnic", page).facebookPage == nil)
        #expect(evening("Picnic").websitePage == nil)
    }

    @Test func showsAnEventTwiceOnlyIfThePostalCodesDiffer() {
        func locations(_ main: String?, _ facebook: String?) -> [String?] {
            let first = event("main", "Brunch", noon, noon, location: main)
            let other = event("facebook", "Brunch | Berlin", noon, noon, location: facebook)
            return [first].addingEvents(from: [other]).map(\.location)
        }
        let main = "Hall, Main Street 138, 13089 Berlin"
        let elsewhere = "Side Street 1A, 10555 Berlin"
        #expect(locations(main, elsewhere) == [main, elsewhere])
        #expect(locations(main, "Main St. 138, 13089 Berlin, Germany") == [main])
        #expect(locations(main, "Hall") == [main])
        #expect(locations(main, nil) == [main])
        #expect(locations(nil, main) == [nil])
    }

    @Test func loadsBothCalendarsAndKeepsTheEvents() async throws {
        let server = FakeServer { request, flags in
            let isMain = request.url!.absoluteString.contains("berlin.vegan%40googlemail.com")
            if !isMain, flags.contains("no facebook") { return Answer(status: 500) }
            return Answer(text: calendar(["UID:1\nSUMMARY:\(isMain ? "Main" : "Other")\nDTSTART:20270115T180000Z"]))
        }
        let repository = EventsRepository(files: temporaryFileStore(), client: server.client)
        let loaded = try await repository.loadEvents(noon)
        #expect(loaded.items.map(\.title) == ["Main", "Other"])
        #expect(await repository.storedEvents() == loaded)

        await server.set("no facebook")
        await #expect(throws: AppError.self) { try await repository.loadEvents(noon) }
    }
}

/// The cases are in `testdata/event-text.json`. The Android app has to pass them too.
struct EventTextTests {
    private struct Cases: Decodable { let cases: [Case] }

    private struct Case: Decodable {
        let name: String
        let html: String
        let text: String
    }

    @Test func turnsHTMLIntoText() throws {
        let cases: Cases = try testData("event-text.json")
        for test in cases.cases { #expect(htmlToText(test.html) == test.text, "\(test.name)") }
    }

    @Test func webAddressEndsBeforePunctuation() {
        #expect(webAddress.firstMatch(in: "Siehe https://example.org/a.") == ["https://example.org/a"])
    }
}

/// The cases are in `testdata/recurrences.json`. The Android app has to pass them too.
struct RecurrenceRuleTests {
    private struct Cases: Decodable {
        let start: LocalDateTime
        let until: LocalDateTime
        let valid: [Case]
        let invalid: [String]
    }

    private struct Case: Decodable {
        let name: String
        let rule: String
        let until: LocalDateTime?
        let dates: [LocalDate]
    }

    private let cases: Cases

    init() throws { cases = try testData("recurrences.json") }

    @Test func calculatesAllDatesOfARule() throws {
        for test in cases.valid {
            let dates = try RecurrenceRule(test.rule).dates(from: cases.start, until: test.until ?? cases.until)
            #expect(dates == test.dates.map { $0.at(cases.start.time) }, "\(test.name)")
        }
    }

    @Test func rejectsInvalidRulesAndThoseForHoursAndSeconds() {
        for rule in cases.invalid {
            #expect(throws: AppError.self, "\(rule)") { try RecurrenceRule(rule) }
        }
    }

    /// The dates never come, so the calculation has to stop at the limit.
    @Test func endsWithoutAnyDate() throws {
        let rule = try RecurrenceRule("FREQ=YEARLY;BYMONTH=2;BYMONTHDAY=30")
        #expect(rule.dates(from: cases.start, until: cases.until).isEmpty)
    }

    /// The library of the Android app accepts these.
    @Test(arguments: [
        "FREQ=DAILY;INTERVAL=0", "FREQ=WEEKLY;BYDAY=XX", "FREQ=WEEKLY;BYDAY=2MO", "FREQ=YEARLY;BYWEEKNO=2",
    ])
    func rejectsRulesThatItCannotCalculate(rule: String) {
        #expect(throws: AppError.self) { try RecurrenceRule(rule) }
    }
}
