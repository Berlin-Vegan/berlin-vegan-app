import Foundation

let stammtischPage = "\(website)/aktivitaeten/berlin-vegan-stammtisch/"

/// One date of an event. A recurring event is a list of these. `start` and `end` are local times in Berlin.
/// An event for whole days ends at midnight after its last day.
public struct Event: Identifiable, Hashable, Codable, Sendable {
    public var id: String
    public var title: String
    public var start: LocalDateTime
    public var end: LocalDateTime
    public var isAllDay = false
    public var location: String?
    public var description: String?
    public var website: String?

    var duration: TimeInterval { end.inUTC.timeIntervalSince(start.inUTC) }

    public var isLong: Bool { duration > 24 * 60 * 60 }

    /// The last day in the calendar. A party until the next morning only counts for the day it starts.
    public var lastDay: LocalDate {
        guard isLong else { return start.date }
        return end.time == .midnight ? end.date.adding(.day, -1) : end.date
    }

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
    public func matches(_ query: String) -> Bool {
        [title, location, description].compactMap(\.self).joined(separator: "\n").simplified().containsWords(query)
    }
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
            let first = Swift.max(event.start.date, now.date)
            for day in (first...Swift.max(first, event.lastDay)).days { days[day, default: []].append(event) }
        }
        return days
    }

    /// Each upcoming event only once. If it has already started, it is listed under today.
    public func upcomingByDay(_ now: LocalDateTime) -> [EventDay] {
        Dictionary(grouping: upcoming(now)) { Swift.max($0.start.date, now.date) }
            .map { EventDay(day: $0.key, events: $0.value) }
            .sorted { $0.day }
    }
}
