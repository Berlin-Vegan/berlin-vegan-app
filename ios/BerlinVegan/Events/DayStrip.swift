import BerlinVeganCore
import SwiftUI

/// The days in a row above the list. It follows the list, and a tap leads to the events of a day.
struct DayStrip: View {
    let days: [EventDay]
    /// Also those without events. Calculating them takes too long to repeat it while the list scrolls.
    let allDays: [LocalDate]
    let today: LocalDate
    let position: ListPosition
    let onSelect: (LocalDate) -> Void

    @State private var firstVisibleDay: LocalDate?
    @ScaledMetric private var width = 52
    @ScaledMetric private var height = 68
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    /// The row glides only over a few days. A longer way would load all the days in between.
    private static let daysWithAnimation = 14

    var body: some View {
        let currentDay = currentDay
        let eventCounts = Dictionary(uniqueKeysWithValues: days.map { ($0.day, $0.events.count) })
        ScrollView(.horizontal) {
            LazyHStack(spacing: 4) {
                ForEach(allDays, id: \.self) { day in
                    let count = eventCounts[day] ?? 0
                    Button {
                        onSelect(day)
                    } label: {
                        DayCell(
                            day: day, today: today, isSelected: day == currentDay, eventCount: count,
                            label: day == today ? String(inAppLanguage: .todayShort) : day.shortWeekday,
                            emptyColor: Color(.card)
                        )
                        .frame(width: width, height: height)
                    }
                    .buttonStyle(.plain)
                    .disabled(count == 0)
                    .accessibilityIdentifier("\(day)")
                }
            }
            .scrollTargetLayout()
        }
        .scrollPosition(id: $firstVisibleDay, anchor: .leading)
        .contentMargins(.horizontal, 16, for: .scrollContent)
        .scrollIndicators(.hidden)
        .frame(height: height)
        .padding(.vertical, 8)
        .dynamicTypeSize(...DynamicTypeSize.accessibility1)
        .onChange(of: currentDay, initial: true) { show(currentDay) }
    }

    private var currentDay: LocalDate {
        days.last { $0.day <= position.day ?? today }?.day ?? days.first?.day ?? today
    }

    /// One day before the current one stays visible, so the user can also go back.
    private func show(_ day: LocalDate) {
        let target = max(day.adding(.day, -1), today)
        let from = firstVisibleDay ?? today
        let isNear = max(from, target) < min(from, target).adding(.day, Self.daysWithAnimation)
        withAnimation(isNear && !reduceMotion ? .default : nil) { firstVisibleDay = target }
    }
}

/// Which day is at the top of the list. Kept out of the page, so that scrolling only updates the row with the days.
@Observable
final class ListPosition {
    var day: LocalDate?
    /// Where the list begins on the screen.
    var top: CGFloat = 0
}

extension View {
    /// For each part of the list, so that the position is also right after a quick scroll.
    func reports(_ day: LocalDate, isHeading: Bool = false, to position: ListPosition) -> some View {
        modifier(ReportsDay(day: day, isHeading: isHeading, position: position))
    }
}

private struct ReportsDay: ViewModifier {
    let day: LocalDate
    let isHeading: Bool
    let position: ListPosition

    func body(content: Content) -> some View {
        // A heading that is almost at the top already counts.
        let limit = position.top + 60
        content.onGeometryChange(for: Bool.self) {
            $0.frame(in: .global).minY <= limit
        } action: { isAtTop in
            let current = position.day ?? day
            // Below the top, a heading belongs to the next day, but an event can still belong to the current one.
            let new = isAtTop ? max(current, day) : min(current, isHeading ? day.adding(.day, -1) : day)
            if new != position.day { position.day = new }
        }
    }
}
