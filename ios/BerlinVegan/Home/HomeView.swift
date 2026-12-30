import BerlinVeganCore
import SwiftUI

/// How many places and articles the start page shows of each.
private let itemCount = 4
private let eventCount = 3

/// A short selection from all sections, and the search in everything.
struct HomeView: View {
    @Environment(AppModel.self) private var model
    @State private var query = ""
    @State private var isSearching = false
    /// Only after a tap on the card, the page says that nothing is open.
    @State private var hasAskedForLocation = false

    var body: some View {
        Group {
            if isSearching { SearchResults(kind: .everything, query: $query) } else { overview }
        }
        .navigationTitle(.appTitle)
        .toolbarTitleDisplayMode(.inlineLarge)
        .searchable(
            text: $query,
            isPresented: $isSearching,
            placement: .navigationBarDrawer(displayMode: .always),
            prompt: .searchAllHint
        )
        .onSubmit(of: .search) { model.searches.add(query, to: .everything) }
    }

    private var overview: some View {
        PageList {
            if hasFailed(whenEmpty: true) {
                Section { LoadFailedRow(message: .homeLoadFailed) { await model.load() } }
            } else if hasFailed(whenEmpty: false) {
                Section { Hint.storedData }
            }
            Section {
                Group {
                    // One large card is enough. The bar at the bottom also leads to the map.
                    if model.today.isWorldVeganDay { WorldVeganDayCard(isNight: model.isNight) } else { MapCard() }
                }
                .listRowInsets(EdgeInsets())
            }
            nearby
            events
            articles
            Section {
                InfoCard(title: .donationTitle, text: .donationText, icon: "heart") {
                    Link(destination: WebLink.donate.url) { Text(.donate).frame(maxWidth: .infinity) }
                }
            }
        }
        .contentMargins(.top, 12, for: .scrollContent)
        .refreshable { await model.load(force: true) }
    }

    private func hasFailed(whenEmpty: Bool) -> Bool {
        model.parts.contains { $0.state == .failed && $0.isEmpty == whenEmpty }
    }

    @ViewBuilder
    private var nearby: some View {
        if let position = model.location.position {
            let all = model.places.state.places
            let places = all.openNearby(position, now: model.now).prefix(itemCount)
            if !places.isEmpty || hasAskedForLocation && !all.isEmpty {
                Section {
                    if places.isEmpty { Text(.nothingOpenNearby) }
                    if model.today.isPublicHolidayInBerlin { Hint.holiday }
                    ForEach(places) { place in
                        NavigationLink(value: Route.place(place.id)) { PlaceRow(place: place) }
                    }
                } header: { SectionHeader(title: .openNearby) }
                .headerProminence(.increased)
            }
        } else if model.location.authorization == .notDetermined {
            Section {
                InfoCard(title: .openNearby, text: .nearbyCardText, icon: "location") {
                    Button {
                        hasAskedForLocation = true
                        model.location.requestPermission()
                    } label: {
                        Text(.nearbyCardAction).frame(maxWidth: .infinity)
                    }
                    .accessibilityIdentifier("nearby-card")
                }
            }
        }
    }

    @ViewBuilder
    private var events: some View {
        let next = model.events.items.upcoming(model.now).prefix(eventCount)
        if !next.isEmpty || model.events.state == .loading {
            Section {
                if next.isEmpty { LoadingRow() }
                ForEach(next) { event in
                    NavigationLink(value: Route.event(event.id)) { EventRow(event: event, showsDay: true) }
                }
            } header: { SectionLink(title: .nextEvents, action: .allEvents, section: .events) }
            .headerProminence(.increased)
        }
    }

    @ViewBuilder
    private var articles: some View {
        let newest = model.articles.items.prefix(itemCount)
        if !newest.isEmpty || model.articles.state == .loading {
            Section {
                if newest.isEmpty { LoadingRow() }
                ForEach(newest) { ArticleLink(article: $0, isLarge: $0.id == newest.first?.id) }
            } header: { SectionLink(title: .newArticles, action: .allArticles, section: .magazine) }
            .headerProminence(.increased)
        }
    }
}

/// A heading with a button that leads to another section.
private struct SectionLink: View {
    let title: LocalizedStringResource
    let action: LocalizedStringResource
    let section: AppSection

    @Environment(Router.self) private var router

    var body: some View { SectionHeader(title: title, action: action) { router.section = section } }
}

/// Leads to the map and says how much there is to discover, once that is known.
private struct MapCard: View {
    @Environment(AppModel.self) private var model
    @Environment(\.dynamicTypeSize) private var textSize
    @Environment(Router.self) private var router

    var body: some View {
        let places = model.places.state.places
        let newCount = places.count { $0.isNew(on: model.today) }
        Button { router.section = .map } label: {
            HStack(spacing: 16) {
                VStack(alignment: .leading, spacing: 6) {
                    let layout = textSize.isAccessibilitySize
                        ? AnyLayout(VStackLayout(alignment: .leading)) : AnyLayout(HStackLayout())
                    layout {
                        Text(.placeCount(places.count))
                            .padding(.horizontal, 8)
                            .padding(.vertical, 2)
                            .foregroundStyle(Color(.cardStart))
                            .background(.white, in: .capsule)
                        if newCount > 0 { Text(.mapCardNew(newCount)) }
                    }
                    .font(.caption.weight(.medium))
                    // Keeps its space while it is empty.
                    .opacity(places.isEmpty ? 0 : 1)
                    Text(.mapCardTitle).font(.title2.bold())
                    Text(.mapCardText).font(.subheadline)
                }
                // The row would keep its height when the number of new places appears.
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: .infinity, alignment: .leading)
                if !textSize.isAccessibilitySize {
                    Image(systemName: "map").font(.title2).padding(14).background(.white.opacity(0.15), in: .circle)
                }
            }
            .padding()
            .foregroundStyle(.white)
            .background(
                LinearGradient(
                    colors: [Color(.cardStart), Color(.cardEnd)], startPoint: .topLeading, endPoint: .bottomTrailing
                )
            )
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("map-card")
    }
}

/// Explains something and has one button.
private struct InfoCard<Action: View>: View {
    let title: LocalizedStringResource
    let text: LocalizedStringResource
    let icon: String
    @ViewBuilder let action: Action

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Label { Text(title).font(.headline) } icon: { Image(systemName: icon).foregroundStyle(.tint) }
            Text(text).font(.subheadline)
            action
                .buttonStyle(.borderedProminent)
                .foregroundStyle(Color(.onAccent))
        }
        .padding(.vertical, 4)
    }
}
