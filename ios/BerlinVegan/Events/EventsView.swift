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
        .toolbarTitleDisplayMode(.inlineLarge)
        .searchable(text: $query, isPresented: $isSearching, prompt: .searchEventsHint)
        .onSubmit(of: .search) { model.searches.add(query, to: .events) }
        .toolbar {
            Picker(selection: $showsMonth) {
                Text(.viewList).tag(false)
                Text(.viewMonth).tag(true)
            } label: { Text(.tabEvents) }
            .pickerStyle(.segmented)
            .fixedSize()
        }
    }
}

struct DayHeader: View {
    let day: LocalDate

    @Environment(AppModel.self) private var model

    var body: some View {
        let date = day.textWithWeekday(today: model.today)
        Text(day == model.today ? String(localized: .today(date)) : date).textCase(nil).font(.headline)
            .foregroundStyle(Color(.muted))
            .accessibilityAddTraits(.isHeader)
            .accessibilityIdentifier("heading-\(day)")
    }
}
