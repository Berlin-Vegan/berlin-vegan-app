/// A rule for a recurring event from iCalendar, for example "FREQ=MONTHLY;BYDAY=3WE".
///
/// `Calendar.RecurrenceRule` from Apple is no alternative. With the calendars of Berlin-Vegan, iOS 26 calculated wrong
/// days for "every third Sunday" and crashed at other rules.
struct RecurrenceRule {
    private enum Frequency: String { case daily = "DAILY", weekly = "WEEKLY", monthly = "MONTHLY", yearly = "YEARLY" }

    private struct Weekday {
        /// 0 is Monday.
        let day: Int
        /// 1 is the first one in the month and -1 is the last one. Nil means every one.
        let position: Int?
    }

    private static let dayNames = ["MO", "TU", "WE", "TH", "FR", "SA", "SU"]

    private let frequency: Frequency
    private let interval: Int
    private let count: Int?
    /// The last possible start.
    private let last: LocalDateTime?
    private let firstDayOfWeek: Int
    private let weekdays: [Weekday]
    private let daysOfMonth: [Int]
    private let months: [Int]
    private let positions: [Int]

    /// Fails if the rule is invalid or has a part that the app does not know.
    init(_ text: String) throws {
        var parts: [String: String] = [:]
        for part in text.split(separator: ";") {
            let pair = part.split(separator: "=", maxSplits: 1)
            guard pair.count == 2 else { throw AppError("Not a part of a rule: \(part)") }
            parts[String(pair[0])] = String(pair[1])
        }
        func list(_ name: String) -> [String] {
            (parts.removeValue(forKey: name) ?? "").split(separator: ",").map(String.init)
        }
        func numbers(_ name: String, _ limits: ClosedRange<Int>) throws -> [Int] {
            try list(name).map { text in
                guard let number = Int(text), number != 0, limits.contains(number) else {
                    throw AppError("\(name) cannot be \(text)")
                }
                return number
            }
        }
        guard let frequency = Frequency(rawValue: parts.removeValue(forKey: "FREQ") ?? "") else {
            throw AppError("Unknown frequency")
        }
        self.frequency = frequency
        interval = try numbers("INTERVAL", 1...1000).first ?? 1
        count = try numbers("COUNT", 1...100_000).first
        last = try list("UNTIL").first.map { text in
            guard let time = CalendarTime(text) else { throw AppError("Not the end of a rule: \(text)") }
            // If a rule ends with a day, the event still takes place on it.
            return time.isDay ? time.value.date.at(LocalTime(23, 59, 59)) : time.inBerlin(zone: nil)
        }
        firstDayOfWeek = try list("WKST").first.map { try Self.weekday($0).day } ?? 0
        weekdays = try list("BYDAY").map(Self.weekday)
        daysOfMonth = try numbers("BYMONTHDAY", -31...31)
        months = try numbers("BYMONTH", 1...12)
        positions = try numbers("BYSETPOS", -366...366)
        guard parts.isEmpty else { throw AppError("Unknown parts of a rule: \(parts.keys.sorted())") }

        let hasPositions = weekdays.contains { $0.position != nil }
        let isInMonth = frequency == .monthly || (frequency == .yearly && !months.isEmpty)
        guard !hasPositions || isInMonth else { throw AppError("Only a month can have a third Sunday: \(text)") }
        guard frequency != .yearly || weekdays.isEmpty || !months.isEmpty else {
            throw AppError("A yearly rule for days of the week needs a month: \(text)")
        }
    }

    /// Reads a day such as "SU", or "-1SU" for the last Sunday.
    private static func weekday(_ text: String) throws -> Weekday {
        let position = text.dropLast(2)
        guard let day = dayNames.firstIndex(of: String(text.suffix(2))), position.isEmpty || Int(position) ?? 0 != 0
        else {
            throw AppError("Not a day of the week: \(text)")
        }
        return Weekday(day: day, position: Int(position))
    }

    /// All starts of an event before `until`. They have the same time of day as the first one.
    func dates(from start: LocalDateTime, until: LocalDateTime) -> [LocalDateTime] {
        var dates: [LocalDateTime] = []
        var step = 0
        while true {
            let (begin, days) = period(step, from: start.date)
            if begin.at(.midnight) >= until { return dates }
            for day in days {
                let date = day.at(start.time)
                if date < start { continue }
                if date >= until || last.map({ date > $0 }) == true || dates.count == count { return dates }
                dates.append(date)
            }
            step += interval
        }
    }

    /// The first day of a day, week, month or year, and all days in it that belong to the rule, in their order.
    private func period(_ number: Int, from start: LocalDate) -> (LocalDate, [LocalDate]) {
        switch frequency {
        case .daily:
            let day = start.adding(.day, number)
            let isIncluded =
                (weekdays.isEmpty || weekdays.contains { $0.day == day.weekday })
                && (daysOfMonth.isEmpty || self.days(inMonthOf: day, start).contains(day))
            return (day, selected(isIncluded ? [day] : []))
        case .weekly:
            let offset = (start.weekday - firstDayOfWeek + 7) % 7
            let monday = start.adding(.day, 7 * number - offset)
            let included = weekdays.isEmpty ? [start.weekday] : Set(weekdays.map(\.day))
            return (monday, selected((0..<7).map { monday.adding(.day, $0) }.filter { included.contains($0.weekday) }))
        case .monthly:
            let month = start.firstOfMonth.adding(.month, number)
            return (month, selected(days(inMonthOf: month, start)))
        case .yearly:
            let year = start.year + number
            // Without a month, "on the 5th" means the 5th of every month.
            let included = !months.isEmpty ? months.sorted() : daysOfMonth.isEmpty ? [start.month] : Array(1...12)
            return (
                LocalDate(year, 1, 1), selected(included.flatMap { days(inMonthOf: LocalDate(year, $0, 1), start) })
            )
        }
    }

    /// Without any days in the rule, it is the same day of the month as at the start. Some months do not have it.
    private func days(inMonthOf date: LocalDate, _ start: LocalDate) -> [LocalDate] {
        let first = date.firstOfMonth
        let length = date.lastOfMonth.day
        let onlyDay = weekdays.isEmpty && daysOfMonth.isEmpty ? [start.day] : daysOfMonth
        return (1...length).filter { day in
            let weekday = (first.weekday + day - 1) % 7
            let position = (day - 1) / 7 + 1
            let positionFromEnd = -((length - day) / 7 + 1)
            return (onlyDay.isEmpty || onlyDay.contains(day) || onlyDay.contains(day - length - 1))
                && (weekdays.isEmpty
                    || weekdays.contains {
                        $0.day == weekday && [nil, position, positionFromEnd].contains($0.position)
                    })
        }.map { LocalDate(date.year, date.month, $0) }
    }

    private func selected(_ days: [LocalDate]) -> [LocalDate] {
        let days = months.isEmpty ? days : days.filter { months.contains($0.month) }
        guard !positions.isEmpty else { return days }
        return days.enumerated().filter { index, _ in
            positions.contains(index + 1) || positions.contains(index - days.count)
        }.map(\.element)
    }
}
