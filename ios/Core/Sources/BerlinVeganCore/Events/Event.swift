import Foundation

let stammtischPage = "\(website)/aktivitaeten/berlin-vegan-stammtisch/"

/// One date of an event. A recurring event is a list of these. `start` and `end` are local times in Berlin.
/// An event for whole days ends at midnight after its last day.
public struct Event: Identifiable, Hashable, Codable, Sendable {
    public internal(set) var id: String
    public let title: String
    public internal(set) var start: LocalDateTime
    public internal(set) var end: LocalDateTime
    public let isAllDay: Bool
    public let location: String?
    public let description: String?
    public let website: String?

    /// Everything that the search looks at. All dates of a recurring event share it.
    private let searchText: String

    init(
        id: String, title: String, start: LocalDateTime, end: LocalDateTime, isAllDay: Bool = false,
        location: String? = nil, description: String? = nil, website: String? = nil
    ) {
        self.id = id
        self.title = title
        self.start = start
        self.end = end
        self.isAllDay = isAllDay
        self.location = location
        self.description = description
        self.website = website
        searchText = [title, location, description].compactMap(\.self).joined(separator: "\n").simplified()
    }

    var duration: TimeInterval { end.inUTC.timeIntervalSince(start.inUTC) }

    public var isLong: Bool { duration > 24 * 60 * 60 }

    /// The last day in the calendar. A party until the next morning only counts for the day it starts.
    public var lastDay: LocalDate {
        guard isLong else { return start.date }
        return end.time == .midnight ? end.date.adding(.day, -1) : end.date
    }

    /// The heading above the event in a list. One that has already started is listed under today.
    public func listedDay(today: LocalDate) -> LocalDate { max(start.date, today) }

    /// True for the regular meeting of Berlin-Vegan itself. Others also have a "Stammtisch". With anything else in the
    /// title it can be canceled, so the app must not invite people to it.
    public var isOwnStammtisch: Bool { title.trimmed().lowercased() == "berlin-vegan stammtisch" }

    public var websitePage: String? { isOwnStammtisch ? stammtischPage : website }

    /// The Stammtisch has a page of its own on the website, so the calendar names the one on Facebook.
    public var facebookPage: String? {
        guard isOwnStammtisch, let website, website.contains("facebook.com/") else { return nil }
        return website
    }

    /// The text for an entry in the user's own calendar.
    public var calendarText: String { [website, description].compactMap(\.self).joined(separator: "\n\n") }

    /// True if every word of `query` is in the title, location or description.
    public func matches(_ query: String) -> Bool { searchText.containsWords(query) }
}

/// The events of one day in a list.
public struct EventDay: Identifiable, Hashable, Sendable {
    public let day: LocalDate
    public let events: [Event]

    public var id: LocalDate { day }
}

extension [Event] {
    /// Events that have not ended yet.
    public func upcoming(_ now: LocalDateTime) -> [Event] { filter { $0.end > now } }

    /// The upcoming events on each day from today on. A long one is on all of its days.
    public func onEachDay(_ now: LocalDateTime) -> [LocalDate: [Event]] {
        var days: [LocalDate: [Event]] = [:]
        for event in upcoming(now) {
            let first = event.listedDay(today: now.date)
            for day in (first...Swift.max(first, event.lastDay)).days { days[day, default: []].append(event) }
        }
        return days
    }

    /// Each upcoming event only once.
    public func upcomingByDay(_ now: LocalDateTime) -> [EventDay] {
        Dictionary(grouping: upcoming(now)) { $0.listedDay(today: now.date) }
            .map { EventDay(day: $0.key, events: $0.value) }
            .sorted { $0.day }
    }
}
