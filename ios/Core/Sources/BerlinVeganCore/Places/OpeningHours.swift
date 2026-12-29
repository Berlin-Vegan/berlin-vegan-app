/// An `end` before the `start` is on the next day.
public struct OpeningTime: Hashable, Sendable {
    public let start: LocalTime
    public let end: LocalTime

    init(start: LocalTime, end: LocalTime) {
        self.start = start
        self.end = end
    }

    /// Reads a time of the source such as "12:00 - 22:00".
    init?(_ text: String) {
        let parts = text.split(separator: " - ", omittingEmptySubsequences: false)
        guard parts.count == 2, let start = LocalTime(iso: String(parts[0])), let end = LocalTime(iso: String(parts[1]))
        else { return nil }
        self.init(start: start, end: end)
    }

    /// The source uses 00:00 - 00:00 for places that never close.
    public var isAllDay: Bool { start == end }
}

/// Day 0 is Monday.
public struct OpeningDays: Hashable, Sendable {
    public let firstDay: Int
    public var lastDay: Int
    public let time: OpeningTime?
}

public enum OpeningStatus: Hashable, Sendable {
    /// `until` is nil if the place never closes.
    case open(until: LocalTime?)
    /// `opensAt` is nil if the place does not open again today.
    case closed(opensAt: LocalTime?)

    public var isOpen: Bool { if case .open = self { true } else { false } }
}

/// The opening times for Monday to Sunday. Nil means that no time is given.
public struct OpeningHours: Hashable, Sendable {
    public let days: [OpeningTime?]
    public let note: String?

    private static let sunday = 6

    init(days: [OpeningTime?] = Array(repeating: nil, count: 7), note: String? = nil) {
        precondition(days.count == 7, "Expected 7 days, got \(days.count)")
        self.days = days
        self.note = note
    }

    /// False if the source gives no times. That does not mean that the place is closed.
    public var hasTimes: Bool { days.contains { $0 != nil } }

    /// Neighboring days with the same time as one entry.
    public func grouped() -> [OpeningDays] {
        var groups: [OpeningDays] = []
        for (day, time) in days.enumerated() {
            if let previous = groups.last, previous.time == time {
                groups[groups.count - 1].lastDay = day
            } else {
                groups.append(OpeningDays(firstDay: day, lastDay: day, time: time))
            }
        }
        return groups
    }

    /// Nil if the source gives no times. It has no times for public holidays, so the times of Sunday count
    /// on these days, as in the old app.
    public func status(at now: LocalDateTime) -> OpeningStatus? {
        guard hasTimes else { return nil }

        // A bar that closes at 02:00 is still open from the day before.
        if let lastNight = days[Self.openingDay(now.date.adding(.day, -1))],
           lastNight.end < lastNight.start, now.time < lastNight.end {
            return .open(until: lastNight.end)
        }
        guard let today = days[Self.openingDay(now.date)] else { return .closed(opensAt: nil) }
        if today.isAllDay { return .open(until: nil) }
        if now.time < today.start { return .closed(opensAt: today.start) }
        if now.time < today.end || today.end < today.start { return .open(until: today.end) }
        return .closed(opensAt: nil)
    }

    func isOpen(at now: LocalDateTime) -> Bool { status(at: now)?.isOpen == true }

    /// The index in `days`.
    private static func openingDay(_ date: LocalDate) -> Int {
        date.isPublicHolidayInBerlin ? sunday : date.weekday
    }
}
