import BerlinVeganCore
import SwiftUI

/// The events of the next year, as a list or as a month with the events of one day.
struct EventsView: View {
    @Environment(AppModel.self) private var model
    @State private var showsMonth = false
    @State private var query = ""
    @State private var isSearching = false

    var body: some View {
        Group {
            if isSearching {
                SearchResults(kind: .events, query: $query)
            } else if showsMonth {
                EventsMonth()
            } else {
                EventsList()
            }
        }
        .navigationTitle(.tabEvents)
        // In one line with the picker. The large title would take a line of its own below it.
        .toolbarTitleDisplayMode(.inlineLarge)
        // Always visible: while the search field slides in, the list below the row of days would tremble.
        .searchable(
            text: $query,
            isPresented: $isSearching,
            placement: .navigationBarDrawer(displayMode: .always),
            prompt: .searchEventsHint
        )
        .onSubmit(of: .search) { model.searches.add(query, to: .events) }
        .toolbar {
            ToolbarItem {
                Picker(selection: $showsMonth) {
                    Text(.viewList).tag(false)
                    Text(.viewMonth).tag(true)
                } label: {
                    Text(.tabEvents)
                }
                .pickerStyle(.segmented)
                .fixedSize()
            }
            // The picker has a glass background of its own. A second one would show behind its ends.
            .sharedBackgroundVisibility(.hidden)
        }
    }
}

struct DayHeader: View {
    let day: LocalDate

    @Environment(AppModel.self) private var model

    var body: some View {
        let date = day.textWithWeekday(today: model.today)
        Text(day == model.today ? String(inAppLanguage: .today(date)) : date).textCase(nil).font(.headline)
            .foregroundStyle(Color(.muted))
            .accessibilityAddTraits(.isHeader)
            .accessibilityIdentifier("heading-\(day)")
    }
}
