import BerlinVeganCore
import SwiftUI

extension LocalDate {
    /// For example "3 January", with the year if it is not the current one.
    func text(today: LocalDate) -> String { formatted(.dateTime.day().month(.wide), today: today) }

    func textWithWeekday(today: LocalDate) -> String {
        formatted(.dateTime.weekday(.wide).day().month(.wide), today: today)
    }

    /// For example "January 2027".
    var monthText: String { formatted(.dateTime.month(.wide).year()) }

    var shortWeekday: String { formatted(.dateTime.weekday(.abbreviated)) }

    private func formatted(_ style: Date.FormatStyle, today: LocalDate) -> String {
        formatted(year == today.year ? style : style.year())
    }

    private func formatted(_ style: Date.FormatStyle) -> String {
        var style = style
        style.timeZone = .berlin
        return at(LocalTime(12, 0)).instant(in: .berlin).formatted(style)
    }
}

extension OpeningTime {
    var text: String {
        isAllDay ? String(localized: .openAllDay) : String(localized: .openTime("\(start)", "\(end)"))
    }
}

extension Event {
    /// The time below the heading of its day.
    func timeText(today: LocalDate) -> String {
        if isAllDay {
            return String(localized: isLong ? .eventAllDayUntil(lastDay.text(today: today)) : .eventAllDay)
        }
        if isLong {
            return String(localized: .eventFromUntil(
                start.date.text(today: today), "\(start.time)", end.date.text(today: today), "\(end.time)"
            ))
        }
        if start == end { return String(localized: .eventStart("\(start.time)")) }
        return String(localized: .openTime("\(start.time)", "\(end.time)"))
    }
}
