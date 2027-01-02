import BerlinVeganCore
import SwiftUI

/// The events of the selected day below the month. A swipe shows the next day or the one before.
struct DayPages: View {
    @Binding var selectedDay: LocalDate
    let days: [LocalDate]
    let events: [LocalDate: [Event]]

    @State private var shownDay: LocalDate?
    @State private var isMoving = false
    @State private var heights: [LocalDate: CGFloat] = [:]

    /// Leaves space for a swipe below a day with few events.
    private static let minHeight: CGFloat = 320

    init(selectedDay: Binding<LocalDate>, days: [LocalDate], events: [LocalDate: [Event]]) {
        _selectedDay = selectedDay
        self.days = days
        self.events = events
        _shownDay = State(initialValue: selectedDay.wrappedValue)
    }

    var body: some View {
        ScrollView(.horizontal) {
            LazyHStack(alignment: .top, spacing: 0) {
                ForEach(days, id: \.self) { day in
                    DayPage(day: day, events: events[day] ?? [])
                        .fixedSize(horizontal: false, vertical: true)
                        .onGeometryChange(for: CGFloat.self) {
                            $0.size.height
                        } action: {
                            heights[day] = $0
                        }
                        .containerRelativeFrame(.horizontal)
                        // VoiceOver would go on to the days that are out of sight.
                        .accessibilityHidden(day != currentDay)
                }
            }
            .scrollTargetLayout()
        }
        .scrollTargetBehavior(.paging)
        .scrollPosition(id: $shownDay)
        .scrollIndicators(.hidden)
        .frame(height: height, alignment: .top)
        .onScrollPhaseChange { _, phase in
            isMoving = phase != .idle
            if phase == .idle, let shownDay { selectedDay = shownDay }
        }
        // A tap in the month shows its day at once. Only a swipe moves the days.
        .onChange(of: selectedDay) { shownDay = selectedDay }
    }

    private var currentDay: LocalDate { shownDay ?? selectedDay }

    /// During a swipe, the days next to this one are also visible.
    private var height: CGFloat {
        let day = currentDay
        let visible = isMoving ? [day.adding(.day, -1), day, day.adding(.day, 1)] : [day]
        return max(visible.compactMap { heights[$0] }.max() ?? 0, Self.minHeight)
    }
}

/// Looks like a section of the list, which cannot move to the side.
private struct DayPage: View {
    @Environment(AppModel.self) private var model
    @Environment(Router.self) private var router
    let day: LocalDate
    let events: [Event]

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            DayHeader(day: day).padding(.horizontal, 32)
            if !model.events.items.isEmpty {
                VStack(alignment: .leading, spacing: 0) {
                    ForEach(events) { event in
                        if event.id != events.first?.id { Divider().padding(.horizontal, 16) }
                        Button {
                            router.open(.event(event.id))
                        } label: {
                            HStack {
                                EventRow(event: event).frame(maxWidth: .infinity, alignment: .leading)
                                Chevron()
                            }
                        }
                        .buttonStyle(RowButtonStyle())
                        .accessibilityIdentifier("event-\(event.id)")
                    }
                    if events.isEmpty { Text(.noEventsOnDay).foregroundStyle(Color(.muted)).padding(16) }
                }
                .pageCard()
            }
        }
    }
}

private struct RowButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .contentShape(.rect)
            .background(configuration.isPressed ? Color(.systemFill) : .clear)
    }
}
