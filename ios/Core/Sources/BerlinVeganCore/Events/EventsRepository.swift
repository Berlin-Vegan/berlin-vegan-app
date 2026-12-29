import Foundation

let mainCalendarID = "berlin.vegan@googlemail.com"
let facebookCalendarID = "ep1jalcise1hi3bqses9hk23npgfcuce@import.calendar.google.com"

private let fileName = "events.json"
private let postalCode = Pattern(#"\b\d{5}\b"#)

/// Loads the current and future events and keeps them in `files`, so the app also works without a connection.
public struct EventsRepository: Sendable {
    private let files: FileStore
    private let client: HTTPClient

    public init(files: FileStore, client: HTTPClient) {
        self.files = files
        self.client = client
    }

    /// The events from the last successful download.
    @concurrent
    public func storedEvents() async -> Daily<Event>? { files.readJSON(fileName) }

    /// Fails as a whole if one of the two calendars fails.
    @concurrent
    public func loadEvents(_ now: LocalDateTime) async throws -> Daily<Event> {
        async let main = load(mainCalendarID, now)
        async let facebook = load(facebookCalendarID, now)
        let loaded = Daily(loadedOn: now.date, items: try await main.addingEvents(from: facebook))
        ignoringErrors("Storing events") { try files.writeJSON(fileName, loaded) }
        return loaded
    }

    @concurrent
    private func load(_ calendarID: String, _ now: LocalDateTime) async throws -> [Event] {
        let id = calendarID.replacing("@", with: "%40")
        let response = try await client.get("https://calendar.google.com/calendar/ical/\(id)/public/basic.ics")
        // Many recurring events have no end, so there has to be a limit.
        let until = now.date.adding(.year, 1).at(.midnight)
        return try CalendarReader.events(in: response.data, from: now.date.at(.midnight), until: until)
    }
}

extension [Event] {
    /// Adds the events of the `other` calendar that are not in this one.
    func addingEvents(from other: [Event]) -> [Event] {
        (self + other.filter { event in !contains { $0.isSame(as: event) } }).sorted { $0.start }
    }
}

extension Event {
    /// Titles differ a bit, for example "Veganer Mitbringbrunch" and "Veganer Mitbringbrunch Dezember 2026 | Berlin".
    fileprivate func isSame(as other: Event) -> Bool {
        guard start == other.start else { return false }
        let title = title.lowercased()
        let otherTitle = other.title.lowercased()
        return (title.contains(otherTitle) || otherTitle.contains(title)) && !isElsewhere(than: other)
    }

    /// The calendars write the same place in different ways, often only with its name. So only two different
    /// postal codes are a sign for different places.
    private func isElsewhere(than other: Event) -> Bool {
        guard let code = foundPostalCode, let otherCode = other.foundPostalCode else { return false }
        return code != otherCode
    }

    private var foundPostalCode: String? { location.flatMap { postalCode.firstMatch(in: $0)?.first } }
}
