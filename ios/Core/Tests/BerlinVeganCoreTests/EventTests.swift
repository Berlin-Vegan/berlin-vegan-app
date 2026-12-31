import Foundation
import Testing
@testable import BerlinVeganCore

private let from = LocalDateTime(2026, 12, 26, 0, 0)
private let until = LocalDateTime(2027, 12, 26, 0, 0)

private func calendar(_ events: [String]) -> String {
    let parts = events.map { "BEGIN:VEVENT\n\($0)\nEND:VEVENT\n" }
    return "BEGIN:VCALENDAR\n\(parts.joined())END:VCALENDAR\n"
}

private func readText(_ text: String) throws -> [Event] {
    try CalendarReader.events(in: Data(text.utf8), from: from, until: until)
}

private func read(_ events: String...) throws -> [Event] { try readText(calendar(events)) }

private func event(
    _ id: String, _ title: String = "", _ start: LocalDateTime, _ end: LocalDateTime,
    location: String? = nil, description: String? = nil, website: String? = nil
) -> Event {
    Event(
        id: id, title: title, start: start, end: end, location: location, description: description, website: website
    )
}

extension [Event] {
    fileprivate var starts: [String] { map(\.start.description) }
}

struct CalendarReaderTests {
    @Test func convertsTimesToBerlin() throws {
        let events = try read(
            """
            UID:winter
            SUMMARY:Winter
            DTSTART:20270115T180000Z
            DTEND:20270115T200000Z
            """,
            """
            UID:summer
            SUMMARY:Summer
            DTSTART:20270715T180000Z
            DTEND:20270715T200000Z
            """,
            """
            UID:london
            SUMMARY:London
            DTSTART;TZID="Europe/London":20270801T180000
            DTEND;TZID=Europe/London:20270801T200000
            """
        )
        #expect(events.starts == ["2027-01-15T19:00", "2027-07-15T20:00", "2027-08-01T19:00"])
        #expect(events[0].end == LocalDateTime(2027, 1, 15, 21, 0))
    }

    /// Google ends lines with both characters.
    @Test(arguments: ["\n", "\r\n"])
    func readsFoldedLinesAndEscapedText(lineBreak: String) throws {
        let text = calendar([
            #"""
            UID:1
            SUMMARY:Küfa\, Musik
              und mehr
            LOCATION:Teststr. 1\, 10117 Berlin
            DTSTART:20270115T180000Z
            DESCRIPTION:<a href="https://www.google.com/url?q=https://example.org/%23a&amp\;sa=D">https://example.org</a>
            BEGIN:VALARM
            DESCRIPTION:Reminder
            END:VALARM
            """#,
        ])
        let event = try #require(try readText(text.replacing("\n", with: lineBreak)).first)
        #expect(event.title == "Küfa, Musik und mehr")
        #expect(event.location == "Teststr. 1, 10117 Berlin")
        #expect(event.website == "https://example.org/#a")
        #expect(event.description == nil)
    }

    @Test func readsParametersInQuotes() throws {
        let events = try read("""
            UID:london
            SUMMARY;ALTREP="https://example.org/a;b":Tea: at five
            DTSTART;TZID="Europe/London":20270801T180000
            """)
        #expect(events.map(\.title) == ["Tea: at five"])
        #expect(events.starts == ["2027-08-01T19:00"])
    }

    /// Some descriptions in the real calendars contain this character.
    @Test func readsTextWithTheLineSeparatorOfUnicode() throws {
        let events = try read("""
            UID:1
            SUMMARY:Brunch
            DTSTART:20270115T180000Z
            DESCRIPTION:Bring a cake\u{2028}and friends
            """)
        #expect(events.map(\.description) == ["Bring a cake\u{2028}and friends"])
    }

    @Test func repeatsAtTheSameLocalTimeWithoutExceptions() throws {
        let events = try read("""
            UID:1
            SUMMARY:Brunch
            DTSTART;TZID=Europe/Berlin:20250316T110000
            DTEND;TZID=Europe/Berlin:20250316T140000
            RRULE:FREQ=MONTHLY;UNTIL=20270531T215959Z;BYDAY=3SU
            EXDATE;TZID=Europe/Berlin:20270221T110000
            """)
        #expect(events.starts == ["2027-01-17T11:00", "2027-03-21T11:00", "2027-04-18T11:00", "2027-05-16T11:00"])
        #expect(events[2].end == LocalDateTime(2027, 4, 18, 14, 0))
    }

    @Test func replacesMovedAndCancelledDates() throws {
        let events = try read(
            """
            UID:1
            SUMMARY:Moved
            RECURRENCE-ID;TZID=Europe/Berlin:20270108T190000
            DTSTART;TZID=Europe/Berlin:20270109T200000
            """,
            """
            UID:1
            SUMMARY:Weekly
            DTSTART;TZID=Europe/Berlin:20270101T190000
            RRULE:FREQ=WEEKLY;COUNT=4
            """,
            """
            UID:1
            SUMMARY:Weekly
            STATUS:CANCELLED
            RECURRENCE-ID;TZID=Europe/Berlin:20270115T190000
            DTSTART;TZID=Europe/Berlin:20270115T190000
            """
        )
        #expect(events.starts == ["2027-01-01T19:00", "2027-01-09T20:00", "2027-01-22T19:00"])
        #expect(events[1].title == "Moved")
    }

    @Test func acceptsDaysAsEndOfARule() throws {
        let daily = "SUMMARY:Daily\nRRULE:FREQ=DAILY;UNTIL=20270102"
        #expect(try read("UID:1\nDTSTART:20270101T190000Z\n\(daily)").count == 2)
        #expect(try read("UID:1\nDTSTART;VALUE=DATE:20270101\n\(daily)").count == 2)
    }

    @Test func keepsOnlyCurrentEventsOfTheNextYear() throws {
        let events = try read(
            "UID:old\nSUMMARY:Old\nDTSTART:20261225T180000Z\nDTEND:20261225T200000Z",
            "UID:running\nSUMMARY:Exhibition\nDTSTART;VALUE=DATE:20261201\nDTEND;VALUE=DATE:20270110",
            "UID:typo\nSUMMARY:Typo\nDTSTART:20421221T093000Z\nDTEND:24021221T153000Z"
        )
        #expect(events.map(\.title) == ["Exhibition"])
        #expect(events.first?.lastDay == LocalDate(2027, 1, 9))
    }

    @Test func skipsOnlyEventsWithMistakes() throws {
        let events = try read(
            "UID:no-start\nSUMMARY:No start",
            "UID:bad-date\nSUMMARY:Bad date\nDTSTART:20271350T180000Z",
            "UID:short-date\nSUMMARY:Short date\nDTSTART:2027",
            "UID:bad-rule\nSUMMARY:Bad rule\nDTSTART:20270101T180000Z\nRRULE:FREQ=SOMETIMES",
            "UID:unknown-rule\nSUMMARY:Unknown\nDTSTART:20270101T180000Z\nRRULE:FREQ=YEARLY;BYWEEKNO=2",
            "UID:good\nSUMMARY:Good\nDTSTART:20270101T180000Z"
        )
        #expect(events.map(\.title) == ["Good"])
    }

    @Test func rejectsAnIncompleteFile() {
        let text = calendar(["UID:1\nSUMMARY:A\nDTSTART:20270101T180000Z"]).replacing("END:VCALENDAR\n", with: "")
        #expect(throws: AppError.self) { try readText(text) }
    }

    @Test func keepsAnEventWithABrokenLink() throws {
        let events = try read(
            """
            UID:broken
            SUMMARY:Broken
            DTSTART:20270115T180000Z
            DESCRIPTION:<a href="https://www.google.com/url?q=https://example.org/100%zz">Link</a>
            """,
            "UID:good\nSUMMARY:Good\nDTSTART:20270116T180000Z"
        )
        #expect(events.map(\.title) == ["Broken", "Good"])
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
        #expect([over, running, next].upcomingByDay(noon) == [
            EventDay(day: noon.date, events: [running]), EventDay(day: LocalDate(2027, 1, 3), events: [next]),
        ])
    }

    @Test func putsLongEventsOnEachOfTheirDays() {
        let over = event("over", "", LocalDateTime(2027, 1, 2, 9, 0), LocalDateTime(2027, 1, 2, 11, 0))
        let festival = event("festival", "", LocalDateTime(2026, 12, 30, 0, 0), LocalDateTime(2027, 1, 4, 0, 0))
        // It started yesterday and is still running.
        let party = event("party", "", LocalDateTime(2027, 1, 1, 22, 0), LocalDateTime(2027, 1, 2, 18, 0))
        #expect([over, festival, party].onEachDay(noon) == [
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

struct EventTextTests {
    @Test func turnsHTMLIntoText() {
        let html = """
            <p><b>Hallo</b> &amp;&nbsp;willkommen</p><br><br><span>„Küfa“ um 19 Uhr</span><br/>\
            Mehr <a href="https://example.org/a?b=1&amp;c=2" target="_blank"><u>hier</u></a>
            """
        #expect(htmlToText(html)
            == "Hallo & willkommen\n\n„Küfa“ um 19 Uhr\nMehr hier (https://example.org/a?b=1&c=2)")
    }

    @Test func readsSpecialCharactersButNotInsideAnAddress() {
        #expect(htmlToText("S&uuml;&szlig; &#8211; https://example.org/?a=1&copy=2")
            == "Süß – https://example.org/?a=1&copy=2")
    }

    @Test func keepsPlainText() { #expect(htmlToText("5 < 6, I <3 Tofu") == "5 < 6, I <3 Tofu") }

    @Test func webAddressEndsBeforePunctuation() {
        #expect(webAddress.firstMatch(in: "Siehe https://example.org/a.") == ["https://example.org/a"])
    }
}

struct RecurrenceRuleTests {
    private func dates(_ rule: String, until: LocalDate = LocalDate(2028, 1, 1)) throws -> [String] {
        // A Friday
        try RecurrenceRule(rule).dates(from: LocalDateTime(2027, 1, 1, 19, 0), until: until.at(.midnight))
            .map { String($0.date.description.dropFirst(5)) }
    }

    @Test func repeatsDaysAndWeeks() throws {
        #expect(try dates("FREQ=DAILY;INTERVAL=10;COUNT=3") == ["01-01", "01-11", "01-21"])
        #expect(try dates("FREQ=WEEKLY;UNTIL=20270115") == ["01-01", "01-08", "01-15"])
        #expect(try dates("FREQ=WEEKLY;BYDAY=SU,FR;COUNT=4") == ["01-01", "01-03", "01-08", "01-10"])
        // Whether Sunday belongs to the week before matters here.
        #expect(try dates("FREQ=WEEKLY;INTERVAL=2;BYDAY=SU,FR;COUNT=3") == ["01-01", "01-03", "01-15"])
        #expect(try dates("FREQ=WEEKLY;INTERVAL=2;WKST=SU;BYDAY=SU,FR;COUNT=3") == ["01-01", "01-10", "01-15"])
    }

    @Test func repeatsMonthsAndYears() throws {
        #expect(try dates("FREQ=MONTHLY;BYDAY=3SU;COUNT=3") == ["01-17", "02-21", "03-21"])
        #expect(try dates("FREQ=MONTHLY;BYDAY=-1SU;COUNT=2") == ["01-31", "02-28"])
        #expect(try dates("FREQ=MONTHLY;BYMONTHDAY=31;COUNT=3") == ["01-31", "03-31", "05-31"])
        #expect(try dates("FREQ=MONTHLY;BYMONTHDAY=-1;COUNT=2") == ["01-31", "02-28"])
        #expect(try dates("FREQ=MONTHLY;BYDAY=MO,TU,WE,TH,FR;BYSETPOS=-1;COUNT=2") == ["01-29", "02-26"])
        #expect(try dates("FREQ=YEARLY;BYMONTH=3;BYDAY=-1SU") == ["03-28"])
        #expect(try dates("FREQ=YEARLY", until: LocalDate(2030, 1, 1)) == ["01-01", "01-01", "01-01"])
    }

    /// The dates never come, so the calculation has to stop at the limit.
    @Test func endsWithoutAnyDate() throws {
        #expect(try dates("FREQ=YEARLY;BYMONTH=2;BYMONTHDAY=30") == [])
    }

    @Test(arguments: ["", "FREQ=HOURLY", "FREQ=DAILY;INTERVAL=0", "FREQ=WEEKLY;BYDAY=XX", "FREQ=WEEKLY;BYDAY=2MO"])
    func rejectsRulesThatItCannotCalculate(rule: String) {
        #expect(throws: AppError.self) { try RecurrenceRule(rule) }
    }
}
