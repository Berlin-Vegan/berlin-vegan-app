import Foundation

/// Reads the events of an iCalendar file. It keeps events that end after `from` and start before `until`. It
/// supports what Google Calendar writes: recurring events with exceptions and with single dates that were moved
/// or changed.
struct CalendarReader {
    fileprivate struct Property {
        /// For example "TZID=Europe/Berlin".
        let parameters: String
        let value: String
    }

    fileprivate struct Entry {
        var properties: [String: Property] = [:]
        var exceptions: [Property] = []
    }

    private struct Series {
        let uid: String
        let first: Event
        let rule: String
        let exceptions: Set<LocalDateTime>
    }

    private let from: LocalDateTime
    private let until: LocalDateTime
    private var events: [Event] = []
    private var series: [Series] = []

    /// The original start times of single dates that have their own entry, by the ID of the series.
    private var replacedDates: [String: Set<LocalDateTime>] = [:]

    private var entry: Entry?
    private var nestedParts = 0
    private var isComplete = false

    /// All events in the order of their start. Fails if the file is incomplete.
    static func events(in data: Data, from: LocalDateTime, until: LocalDateTime) throws -> [Event] {
        var reader = CalendarReader(from: from, until: until)
        reader.read(data)
        guard reader.isComplete else { throw AppError("The calendar has no end") }
        return (reader.events + reader.series.flatMap(reader.dates)).distinct(by: \.id).sorted { $0.start }
    }

    private init(from: LocalDateTime, until: LocalDateTime) {
        self.from = from
        self.until = until
    }

    /// A long line continues in the next one, which then starts with a space.
    private mutating func read(_ data: Data) {
        var line: [UInt8] = []
        // Most of the time goes into this loop, and arrays are much faster than Data.
        for part in [UInt8](data).split(separator: UInt8(ascii: "\n"), omittingEmptySubsequences: false) {
            let text = part.last == UInt8(ascii: "\r") ? part.dropLast() : part
            if let first = text.first, first == UInt8(ascii: " ") || first == UInt8(ascii: "\t") {
                line += text.dropFirst()
            } else {
                readProperty(line)
                line = Array(text)
            }
        }
        readProperty(line)
    }

    private mutating func readProperty(_ line: [UInt8]) {
        if line.elementsEqual("END:VCALENDAR".utf8) {
            isComplete = true
        } else if line.elementsEqual("BEGIN:VEVENT".utf8) {
            entry = Entry()
        } else if let current = entry {
            if line.elementsEqual("END:VEVENT".utf8) {
                entry = nil
                add(current)
            } else if line.starts(with: "BEGIN:".utf8) {
                // An event can contain other parts, for example a reminder with its own description.
                nestedParts += 1
            } else if line.starts(with: "END:".utf8) {
                nestedParts -= 1
            } else if nestedParts == 0, let (name, property) = Self.property(line) {
                if name == "EXDATE" {
                    entry?.exceptions.append(property)
                } else {
                    entry?.properties[name] = property
                }
            }
        }
    }

    /// Splits a line such as `DTSTART;TZID="Europe/Berlin":20261226T183000`. A colon can also be inside quotes.
    private static func property(_ line: [UInt8]) -> (String, Property)? {
        var isQuoted = false
        let colon = line.firstIndex { byte in
            if byte == UInt8(ascii: "\"") { isQuoted.toggle() }
            return byte == UInt8(ascii: ":") && !isQuoted
        }
        guard let colon else { return nil }
        let head = line[..<colon].split(separator: UInt8(ascii: ";"), maxSplits: 1)
        guard let name = head.first else { return nil }
        let parameters = head.count == 2 ? String(decoding: head[1], as: UTF8.self) : ""
        let value = String(decoding: line[(colon + 1)...], as: UTF8.self)
        return (String(decoding: name, as: UTF8.self), Property(parameters: parameters, value: value))
    }

    private mutating func add(_ entry: Entry) {
        do {
            guard let uid = entry.text("UID") else { return }
            if let originalStart = entry.properties["RECURRENCE-ID"] {
                replacedDates[uid, default: []].formUnion(try originalStart.times())
            }
            if entry.text("STATUS") == "CANCELLED" { return }

            guard let event = try event(entry, uid: uid) else { return }
            if let rule = entry.properties["RRULE"]?.value {
                let exceptions = Set(try entry.exceptions.flatMap { try $0.times() })
                series.append(Series(uid: uid, first: event, rule: rule, exceptions: exceptions))
            } else {
                events.append(event)
            }
        } catch {
            logger.notice("Skipping an event: \(error, privacy: .public)")
        }
    }

    /// Nil for an event without a title and for a single one outside the period.
    private func event(_ entry: Entry, uid: String) throws -> Event? {
        guard let startProperty = entry.properties["DTSTART"] else { throw AppError("\(uid) has no start") }
        let start = try startProperty.time()
        let isAllDay = startProperty.value.utf8.count == CalendarTime.dayLength
        let givenEnd =
            try entry.properties["DTEND"]?.time()
            ?? (isAllDay ? start.date.adding(.day, 1).at(.midnight) : start)
        let end = max(start, givenEnd)
        // Most entries are over. Reading their long descriptions would take most of the time.
        if entry.properties["RRULE"] == nil, end <= from || start >= until { return nil }
        guard let title = entry.text("SUMMARY") else { return nil }

        let description = entry.text("DESCRIPTION").map(htmlToText)?.nilIfEmpty
        let link = description.flatMap { webAddress.firstMatch(in: $0)?.first }
        return Event(
            id: Self.eventID(uid, start),
            title: title,
            start: start,
            end: end,
            isAllDay: isAllDay,
            location: entry.text("LOCATION"),
            // Most descriptions are only a link.
            description: description == link ? nil : description,
            website: entry.text("URL") ?? link
        )
    }

    private func dates(of series: Series) -> [Event] {
        let first = series.first
        let starts =
            ignoringErrors("Reading the rule \(series.rule) of \(first.title)") {
                try RecurrenceRule(series.rule).dates(from: first.start, until: until)
            } ?? []
        let missing = series.exceptions.union(replacedDates[series.uid] ?? [])
        let duration = first.duration
        return starts.filter { !missing.contains($0) }.compactMap { start in
            let end = LocalDateTime(start.inUTC + duration, in: .gmt)
            guard end > from else { return nil }
            var event = first
            event.id = Self.eventID(series.uid, start)
            event.start = start
            event.end = end
            return event
        }
    }

    private static func eventID(_ uid: String, _ start: LocalDateTime) -> String { "\(uid)/\(start)" }
}

extension CalendarReader.Entry {
    fileprivate func text(_ name: String) -> String? {
        properties[name]?.value.withoutBackslashes().trimmed().nilIfEmpty
    }
}

extension CalendarReader.Property {
    /// One or more times, in Berlin time. A date without a time becomes midnight.
    fileprivate func times() throws -> [LocalDateTime] {
        try value.split(separator: ",", omittingEmptySubsequences: false).map { text in
            guard let time = CalendarTime(String(text)) else { throw AppError("Not a time: \(text)") }
            return time.isDay ? time.value : time.inBerlin(zone: try zone())
        }
    }

    fileprivate func time() throws -> LocalDateTime {
        let times = try times()
        guard times.count == 1 else { throw AppError("More than one time: \(value)") }
        return times[0]
    }

    private func zone() throws -> TimeZone? {
        guard let parameter = parameters.split(separator: ";").first(where: { $0.hasPrefix("TZID=") }) else {
            return nil
        }
        let name = parameter.dropFirst("TZID=".count).filter { $0 != "\"" }
        guard let zone = TimeZone(identifier: name) else { throw AppError("Unknown time zone \(name)") }
        return zone
    }
}

/// A time in a calendar file, such as "20261226", "20261226T183000" or "20261226T183000Z" for UTC.
struct CalendarTime {
    static let dayLength = 8

    let value: LocalDateTime
    let isDay: Bool
    private let isUTC: Bool

    init?(_ text: String) {
        let parts = text.split(separator: "T", omittingEmptySubsequences: false)
        guard let day = parts[0].pairs(), day.count == 4,
            let date = LocalDate(checking: day[0] * 100 + day[1], day[2], day[3])
        else { return nil }
        isUTC = text.hasSuffix("Z")
        isDay = parts.count == 1
        if isDay {
            value = date.at(.midnight)
        } else {
            guard parts.count == 2, let numbers = parts[1].dropLast(isUTC ? 1 : 0).pairs(), numbers.count == 3,
                let time = LocalTime(checking: numbers[0], numbers[1], numbers[2])
            else { return nil }
            value = date.at(time)
        }
    }

    /// The `zone` counts if the time is not in UTC. Without one it is already in Berlin time.
    func inBerlin(zone: TimeZone?) -> LocalDateTime {
        let zone = isUTC ? .gmt : zone ?? .berlin
        return zone == .berlin ? value : LocalDateTime(value.instant(in: zone), in: .berlin)
    }
}

extension Substring {
    /// The numbers of a text such as "183000". Nil if there is anything else than pairs of digits.
    fileprivate func pairs() -> [Int]? {
        let digits = utf8.map { Int($0) - 48 }
        guard digits.count.isMultiple(of: 2), digits.allSatisfy({ 0...9 ~= $0 }) else { return nil }
        return stride(from: 0, to: digits.count, by: 2).map { digits[$0] * 10 + digits[$0 + 1] }
    }
}

extension String {
    /// The format writes a backslash before special characters, and a line break as "\n".
    fileprivate func withoutBackslashes() -> String {
        guard utf8.contains(UInt8(ascii: "\\")) else { return self }
        var result = String.UnicodeScalarView()
        var isEscaped = false
        for scalar in unicodeScalars {
            if isEscaped {
                result.append(scalar == "n" || scalar == "N" ? "\n" : scalar)
                isEscaped = false
            } else if scalar == "\\" {
                isEscaped = true
            } else {
                result.append(scalar)
            }
        }
        return String(result)
    }
}
