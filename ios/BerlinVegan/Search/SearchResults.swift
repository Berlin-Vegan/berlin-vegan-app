import BerlinVeganCore
import SwiftUI

/// How many results of each kind are visible until the user asks for all of them.
private let firstResults = 5

/// Searches the places, events and articles, or only the events. Without a text, it offers the last searches.
struct SearchResults: View {
    let kind: SearchKind
    @Binding var query: String

    @Environment(AppModel.self) private var model
    @Environment(Router.self) private var router
    @State private var expanded: Set<AppSection> = []

    var body: some View {
        PageList {
            if query.allSatisfy(\.isWhitespace) { recent } else { results }
        }
        // A new search starts with the first results again.
        .onChange(of: query) { expanded = [] }
        // The user has found something, so the search was a good one.
        .onChange(of: router[path: router.section].count) { old, new in
            if new > old { model.searches.add(query, to: kind) }
        }
    }

    @ViewBuilder
    private var recent: some View {
        let searches = model.searches[kind]
        if !searches.isEmpty {
            Section {
                ForEach(searches, id: \.self) { search in
                    Button {
                        query = search
                    } label: {
                        Label {
                            Text(search).foregroundStyle(Color.primary)
                        } icon: {
                            Image(systemName: "clock")
                        }
                    }
                }
            } header: {
                SectionHeader(title: .recentSearches, action: .clearRecentSearches) { model.searches.clear(kind) }
            }
            .headerProminence(.increased)
        }
    }

    @ViewBuilder
    private var results: some View {
        let searchesAll = kind == .everything
        let places =
            searchesAll
            ? model.places.state.places.filter { $0.matches(query) }.sorted(from: model.location.position) : []
        let events = model.events.items.upcoming(model.now).filter { $0.matches(query) }
        let articles = searchesAll ? model.articles.items.filter { $0.matches(query) } : []

        let missing = missingParts
        if missing.contains(.failed) {
            LoadFailedRow(message: searchesAll ? .homeLoadFailed : .eventsLoadFailed) { await model.load() }
        } else if missing.contains(.loading) {
            LoadingRow()
        } else if places.isEmpty && events.isEmpty && articles.isEmpty {
            ContentUnavailableView.search(text: query).listRowBackground(Color.clear)
        }
        section(.map, .places, places) { place in
            PlaceLink(place: place)
        }
        section(.events, .tabEvents, events) { event in
            PageLink(route: .event(event.id)) { EventRow(event: event, showsDay: true) }
        }
        section(.magazine, .tabMagazine, articles) { ArticleLink(article: $0, isLarge: false) }
    }

    /// The states of all parts that have no data yet.
    private var missingParts: [LoadState] {
        let parts = kind == .everything ? model.parts : [(model.events.state, model.events.items.isEmpty)]
        return parts.filter(\.isEmpty).map(\.state)
    }

    @ViewBuilder
    private func section<Item: Identifiable>(
        _ section: AppSection, _ title: LocalizedStringResource, _ found: [Item],
        @ViewBuilder row: @escaping (Item) -> some View
    ) -> some View {
        if !found.isEmpty {
            let showsAll = kind == .events || expanded.contains(section) || found.count <= firstResults
            Section {
                ForEach(showsAll ? found[...] : found.prefix(firstResults)) { row($0) }
            } header: {
                SectionHeader(title: title, action: showsAll ? nil : .showAll) { expanded.insert(section) }
            }
            .headerProminence(.increased)
        }
    }
}
