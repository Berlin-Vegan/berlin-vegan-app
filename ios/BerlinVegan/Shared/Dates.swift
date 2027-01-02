import BerlinVeganCore
import SwiftUI

/// The short names of the days, from Sunday on.
var weekdayNames: [String] {
    var calendar = Calendar.current
    calendar.locale = AppLanguage.shared.locale
    return calendar.shortStandaloneWeekdaySymbols
}

extension LocalDate {
    /// For example "3 January", with the year if it is not the current one.
    func text(today: LocalDate) -> String { formatted(.dateTime.day().month(.wide), today: today) }

    /// For example "3 January 2026".
    var textWithYear: String { formatted(.dateTime.day().month(.wide).year()) }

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
        style.locale = AppLanguage.shared.locale
        return at(LocalTime(12, 0)).instant(in: .berlin).formatted(style)
    }
}

extension OpeningTime {
    var text: String {
        isAllDay ? String(inAppLanguage: .openAllDay) : String(inAppLanguage: .openTime("\(start)", "\(end)"))
    }
}

extension Event {
    /// The time below the heading of its day.
    func timeText(today: LocalDate) -> String {
        if isAllDay {
            return String(inAppLanguage: isLong ? .eventAllDayUntil(lastDay.text(today: today)) : .eventAllDay)
        }
        if isLong {
            return String(
                inAppLanguage: .eventFromUntil(
                    start.date.text(today: today), "\(start.time)", end.date.text(today: today), "\(end.time)"
                ))
        }
        if start == end { return String(inAppLanguage: .eventStart("\(start.time)")) }
        return String(inAppLanguage: .openTime("\(start.time)", "\(end.time)"))
    }
}
