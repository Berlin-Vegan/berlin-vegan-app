import BerlinVeganCore
import SwiftUI

/// The month of the selected day. The user swipes to the other months. The color and the dots show how many events
/// a day has. The calendar of the system can only show one dot and is much higher.
struct MonthCalendar: View {
    @Binding var selectedDay: LocalDate
    let days: ClosedRange<LocalDate>
    let eventCounts: [LocalDate: Int]

    @State private var shownMonth: LocalDate?
    @ScaledMetric private var dayHeight = 46
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    init(selectedDay: Binding<LocalDate>, days: ClosedRange<LocalDate>, eventCounts: [LocalDate: Int]) {
        _selectedDay = selectedDay
        self.days = days
        self.eventCounts = eventCounts
        _shownMonth = State(initialValue: selectedDay.wrappedValue.firstOfMonth)
    }

    var body: some View {
        let month = shownMonth ?? selectedDay.firstOfMonth
        VStack(spacing: 4) {
            header(month)
            weekdays
            months(shown: month)
                .frame(height: CGFloat(month.weeksOfMonth(firstWeekday: firstWeekday).count) * dayHeight)
        }
        // The numbers of larger text do not fit next to each other.
        .dynamicTypeSize(...DynamicTypeSize.accessibility1)
        .animation(reduceMotion ? nil : .default, value: month)
        .onChange(of: selectedDay.firstOfMonth) { _, month in
            if month != shownMonth { withAnimation(reduceMotion ? nil : .default) { shownMonth = month } }
        }
    }

    private var firstWeekday: Int { Calendar.current.firstWeekday }

    private func header(_ month: LocalDate) -> some View {
        HStack(spacing: 0) {
            arrow("chevron.left", .previousMonth, to: month.adding(.month, -1))
                .accessibilityIdentifier("previous-month")
            Text(month.monthText).font(.headline).frame(maxWidth: .infinity).accessibilityAddTraits(.isHeader)
            arrow("chevron.right", .nextMonth, to: month.adding(.month, 1)).accessibilityIdentifier("next-month")
        }
    }

    private func arrow(_ symbol: String, _ label: LocalizedStringResource, to month: LocalDate) -> some View {
        Button {
            show(month)
        } label: {
            Label(label, systemImage: symbol)
                .labelStyle(.iconOnly)
                .fontWeight(.semibold)
                .frame(minWidth: 44, minHeight: 44)
                .contentShape(.rect)
        }
        .buttonStyle(.borderless)
        .disabled(month < days.lowerBound.firstOfMonth || month > days.upperBound)
    }

    private var weekdays: some View {
        let symbols = weekdayNames
        return HStack(spacing: 0) {
            ForEach(0..<7, id: \.self) { index in
                Text(symbols[(index + firstWeekday - 1) % 7]).frame(maxWidth: .infinity)
            }
        }
        .font(.caption)
        .foregroundStyle(Color(.muted))
        .accessibilityHidden(true)
    }

    private func months(shown: LocalDate) -> some View {
        ScrollView(.horizontal) {
            LazyHStack(alignment: .top, spacing: 0) {
                ForEach(days.months, id: \.self) { month in
                    weeks(of: month)
                        .containerRelativeFrame(.horizontal)
                        // VoiceOver would read the weeks of the next month between the ones of this month.
                        .accessibilityHidden(month != shown)
                }
            }
            .scrollTargetLayout()
        }
        .scrollTargetBehavior(.paging)
        .scrollPosition(id: $shownMonth)
        .scrollIndicators(.hidden)
        // Only at the end of the swipe, because the events below change with the day.
        .onScrollPhaseChange { _, phase in
            if phase == .idle, let shownMonth { select(shownMonth) }
        }
    }

    private func weeks(of month: LocalDate) -> some View {
        VStack(spacing: 0) {
            ForEach(Array(month.weeksOfMonth(firstWeekday: firstWeekday).enumerated()), id: \.offset) { _, week in
                HStack(spacing: 0) {
                    ForEach(Array(week.enumerated()), id: \.offset) { _, day in
                        if let day { cell(day) } else { Color.clear }
                    }
                }
                .frame(height: dayHeight)
            }
        }
    }

    private func cell(_ day: LocalDate) -> some View {
        Button {
            selectedDay = day
        } label: {
            DayCell(
                day: day, today: days.lowerBound, isSelected: day == selectedDay, eventCount: eventCounts[day] ?? 0
            )
        }
        .buttonStyle(.plain)
        .disabled(!days.contains(day))
        .accessibilityIdentifier("\(day)")
    }

    private func show(_ month: LocalDate) {
        withAnimation(reduceMotion ? nil : .default) { shownMonth = month }
        select(month)
    }

    /// Another month selects its first day, so that the events below belong to the month.
    private func select(_ month: LocalDate) {
        if month != selectedDay.firstOfMonth { selectedDay = max(month, days.lowerBound) }
    }
}
