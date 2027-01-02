import BerlinVeganCore
import SwiftUI

/// All events below the headings of their days, with a row of days above them.
struct EventsList: View {
    @Environment(AppModel.self) private var model
    @State private var position = ListPosition()

    var body: some View {
        let days = model.events.items.upcomingByDay(model.now)
        let allDays = (model.today...(days.last?.day ?? model.today)).days
        return ScrollViewReader { scroll in
            PageList {
                LoaderMessages(loader: model.events, message: .eventsLoadFailed)
                ForEach(days) { section(for: $0) }
                if days.isEmpty && model.events.state == .ready { Text(.noEvents) }
            }
            .contentMargins(.top, 12, for: .scrollContent)
            .refreshable { await model.events.load(force: true) }
            .safeAreaBar(edge: .top, spacing: 0) {
                if !days.isEmpty {
                    DayStrip(days: days, allDays: allDays, today: model.today, position: position) { day in
                        position.day = day
                        // Without an animation, which would load all the days in between.
                        scroll.scrollTo(day, anchor: .top)
                    }
                    .onGeometryChange(for: CGFloat.self) {
                        $0.frame(in: .global).maxY
                    } action: {
                        position.top = $0
                    }
                }
            }
        }
    }

    @ViewBuilder
    private func section(for day: EventDay) -> some View {
        // The list can scroll to a row, but not to the header of a section.
        Section {
            DayHeader(day: day.day)
                .reports(day.day, isHeading: true, to: position)
                .frame(maxHeight: .infinity, alignment: .bottom)
                .listRowInsets(EdgeInsets(top: 8, leading: 16, bottom: 8, trailing: 16))
                .listRowBackground(Color.clear)
                .id(day.day)
        }
        .listSectionSpacing(0)
        Section {
            ForEach(day.events) { event in
                PageLink(route: .event(event.id)) {
                    EventRow(event: event).reports(day.day, to: position)
                }
            }
        }
        .listSectionSpacing(0)
    }
}
