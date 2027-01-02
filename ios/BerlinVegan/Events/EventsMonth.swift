import BerlinVeganCore
import SwiftUI

/// The calendar with the events of one day below it.
struct EventsMonth: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        let events = model.events.items.onEachDay(model.now)
        let today = model.today
        let days = today...(events.keys.max() ?? today).lastOfMonth
        ScrollView {
            VStack(alignment: .leading, spacing: 24) {
                LoaderMessages(loader: model.events, message: .eventsLoadFailed).padding(.horizontal)
                SelectedDay(days: days, allDays: days.days, events: events)
            }
            .padding(.vertical, 12)
        }
        .refreshable { await model.events.load(force: true) }
        .pageBackground()
    }
}

/// A view of its own, so that another day does not sort all events again.
private struct SelectedDay: View {
    let days: ClosedRange<LocalDate>
    let allDays: [LocalDate]
    let events: [LocalDate: [Event]]

    @Environment(Router.self) private var router

    var body: some View {
        let today = days.lowerBound
        let day = Binding {
            max(router.selectedEventDay ?? today, today)
        } set: {
            router.selectedEventDay = $0
        }
        MonthCalendar(selectedDay: day, days: days, eventCounts: events.mapValues(\.count)).padding(8).pageCard()
        DayPages(selectedDay: day, days: allDays, events: events)
    }
}
