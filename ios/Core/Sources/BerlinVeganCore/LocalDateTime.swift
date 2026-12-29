import Foundation

/// A day without a time zone.
public struct LocalDate: Hashable, Comparable, Sendable {
    public let year: Int
    public let month: Int
    public let day: Int

    public init(_ year: Int, _ month: Int, _ day: Int) {
        self.year = year
        self.month = month
        self.day = day
    }

    /// Reads a day such as "2026-12-26". Nil if it does not exist.
    init?(iso: String) {
        let parts = iso.split(separator: "-", omittingEmptySubsequences: false)
        guard parts.count == 3, parts.map(\.utf8.count) == [4, 2, 2],
              let year = Int(digits: parts[0]), let month = Int(digits: parts[1]), let day = Int(digits: parts[2])
        else { return nil }
        self.init(checking: year, month, day)
    }

    /// Nil if there is no such day.
    init?(checking year: Int, _ month: Int, _ day: Int) {
        let components = DateComponents(calendar: .utc, year: year, month: month, day: day)
        guard components.isValidDate else { return nil }
        self.init(year, month, day)
    }

    public static func < (a: LocalDate, b: LocalDate) -> Bool {
        (a.year, a.month, a.day) < (b.year, b.month, b.day)
    }

    /// If the new month is shorter, the result is its last day.
    public func adding(_ component: Calendar.Component, _ value: Int) -> LocalDate {
        let date = Calendar.utc.date(byAdding: component, value: value, to: at(.midnight).inUTC)!
        return LocalDateTime(date, in: .gmt).date
    }

    /// 0 is Monday.
    public var weekday: Int {
        (Calendar.utc.component(.weekday, from: at(.midnight).inUTC) + 5) % 7
    }

    public var firstOfMonth: LocalDate { LocalDate(year, month, 1) }
    public var lastOfMonth: LocalDate { firstOfMonth.adding(.month, 1).adding(.day, -1) }

    /// The weeks of the month that starts on this day. Nil stands for a day of another month. The first day of the week
    /// counts as in `Calendar`, so 1 is Sunday.
    public func weeksOfMonth(firstWeekday: Int) -> [[LocalDate?]] {
        var days: [LocalDate?] = Array(repeating: nil, count: (weekday + 9 - firstWeekday) % 7)
        days += (self...lastOfMonth).days
        days += Array(repeating: nil, count: (7 - days.count % 7) % 7)
        return stride(from: 0, to: days.count, by: 7).map { Array(days[$0..<$0 + 7]) }
    }

    public func at(_ time: LocalTime) -> LocalDateTime {
        LocalDateTime(date: self, time: time)
    }
}

extension ClosedRange<LocalDate> {
    public var days: [LocalDate] { dates(from: lowerBound, each: .day) }

    /// The first day of each month.
    public var months: [LocalDate] { dates(from: lowerBound.firstOfMonth, each: .month) }

    private func dates(from first: LocalDate, each component: Calendar.Component) -> [LocalDate] {
        Array(sequence(first: first) { $0.adding(component, 1) }.prefix { $0 <= upperBound })
    }
}

/// A time of day without a time zone.
public struct LocalTime: Hashable, Comparable, Sendable {
    public static let midnight = LocalTime(0, 0)

    public let hour: Int
    public let minute: Int
    public let second: Int

    public init(_ hour: Int, _ minute: Int, _ second: Int = 0) {
        self.hour = hour
        self.minute = minute
        self.second = second
    }

    /// Reads a time such as "18:30" or "18:30:00". Nil if it does not exist.
    init?(iso: String) {
        let parts = iso.split(separator: ":", omittingEmptySubsequences: false)
        let numbers = parts.compactMap { $0.utf8.count == 2 ? Int(digits: $0) : nil }
        guard numbers.count == parts.count, 2...3 ~= numbers.count else { return nil }
        self.init(checking: numbers[0], numbers[1], numbers.count == 3 ? numbers[2] : 0)
    }

    /// Nil if there is no such time.
    init?(checking hour: Int, _ minute: Int, _ second: Int) {
        guard 0..<24 ~= hour, 0..<60 ~= minute, 0..<60 ~= second else { return nil }
        self.init(hour, minute, second)
    }

    public static func < (a: LocalTime, b: LocalTime) -> Bool {
        (a.hour, a.minute, a.second) < (b.hour, b.minute, b.second)
    }
}

/// A day and time without a time zone. In this app it is a time in Berlin.
public struct LocalDateTime: Hashable, Comparable, Sendable {
    public let date: LocalDate
    public let time: LocalTime

    public init(date: LocalDate, time: LocalTime) {
        self.date = date
        self.time = time
    }

    init(_ year: Int, _ month: Int, _ day: Int, _ hour: Int, _ minute: Int) {
        self.init(date: LocalDate(year, month, day), time: LocalTime(hour, minute))
    }

    public init(_ instant: Date, in zone: TimeZone) {
        let parts = Calendar.gregorian(in: zone)
            .dateComponents([.year, .month, .day, .hour, .minute, .second], from: instant)
        date = LocalDate(parts.year!, parts.month!, parts.day!)
        time = LocalTime(parts.hour!, parts.minute!, parts.second!)
    }

    /// Reads a time such as "2026-12-26T18:30:00". Nil if it does not exist.
    init?(iso: String) {
        let parts = iso.split(separator: "T", omittingEmptySubsequences: false)
        guard parts.count == 2, let date = LocalDate(iso: String(parts[0])), let time = LocalTime(iso: String(parts[1]))
        else { return nil }
        self.init(date: date, time: time)
    }

    public static func < (a: LocalDateTime, b: LocalDateTime) -> Bool {
        (a.date, a.time) < (b.date, b.time)
    }

    public func instant(in zone: TimeZone) -> Date {
        let parts = DateComponents(
            year: date.year, month: date.month, day: date.day,
            hour: time.hour, minute: time.minute, second: time.second
        )
        return Calendar.gregorian(in: zone).date(from: parts)!
    }

    /// Only to calculate durations, so that the change to summer time does not matter.
    var inUTC: Date { instant(in: .gmt) }
}

extension LocalDate: CustomStringConvertible, Codable {
    public var description: String { String(format: "%04d-%02d-%02d", year, month, day) }

    public init(from decoder: any Decoder) throws {
        self = try decoder.decodeText(LocalDate.init(iso:))
    }

    public func encode(to encoder: any Encoder) throws { try encoder.encodeText(description) }
}

extension LocalTime: CustomStringConvertible {
    public var description: String {
        let short = String(format: "%02d:%02d", hour, minute)
        return second == 0 ? short : short + String(format: ":%02d", second)
    }
}

extension LocalDateTime: CustomStringConvertible, Codable {
    public var description: String { "\(date)T\(time)" }

    public init(from decoder: any Decoder) throws {
        self = try decoder.decodeText(LocalDateTime.init(iso:))
    }

    public func encode(to encoder: any Encoder) throws { try encoder.encodeText(description) }
}

extension TimeZone {
    public static let berlin = TimeZone(identifier: "Europe/Berlin")!
}

/// All times in the app are local times in Berlin, also if the phone uses another time zone.
public func berlinTime(_ instant: Date = .now) -> LocalDateTime {
    LocalDateTime(instant, in: .berlin)
}

extension Calendar {
    static let utc = newGregorian(in: .gmt)
    private static let berlin = newGregorian(in: .berlin)

    /// Creating a calendar is slow, so the usual ones exist only once.
    static func gregorian(in zone: TimeZone) -> Calendar {
        switch zone {
        case .gmt: utc
        case .berlin: berlin
        default: newGregorian(in: zone)
        }
    }

    private static func newGregorian(in zone: TimeZone) -> Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = zone
        return calendar
    }
}

extension Int {
    /// Int("+1") is a number too, but not in a date.
    init?(digits: some StringProtocol) {
        guard digits.utf8.allSatisfy({ 48...57 ~= $0 }) else { return nil }
        self.init(digits)
    }
}

extension Decoder {
    fileprivate func decodeText<T>(_ parse: (String) -> T?) throws -> T {
        let container = try singleValueContainer()
        let text = try container.decode(String.self)
        guard let value = parse(text) else {
            throw DecodingError.dataCorruptedError(in: container, debugDescription: "Not a \(T.self): \(text)")
        }
        return value
    }
}

extension Encoder {
    fileprivate func encodeText(_ text: String) throws {
        var container = singleValueContainer()
        try container.encode(text)
    }
}
