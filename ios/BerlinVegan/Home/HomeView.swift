import BerlinVeganCore
import SwiftUI

/// How many places, events and articles the start page shows.
private let placeCount = 4
private let eventCount = 3
private let articleCount = 2

/// A short selection from all sections, and the search in everything.
struct HomeView: View {
    @Environment(AppModel.self) private var model
    @State private var query = ""
    @State private var isSearching = false
    /// Only after a tap on the card, the page says that nothing is open.
    @State private var hasAskedForLocation = false
    /// The card with the button stays after the permission, and shows that the app searches for places.
    @State private var isSearchOver = false
    @State private var hasJustFound = false
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        Group {
            if isSearching { SearchResults(kind: .everything, query: $query) } else { overview }
        }
        .navigationTitle(.appTitle)
        .toolbarTitleDisplayMode(.large)
        .toolbar { ToolbarItem(placement: .largeTitle) { HomeTitle(style: model.developer.homeTitle) } }
        // iOS 26.3 does not offer an own large title to VoiceOver, so the page has an invisible heading.
        .overlay(alignment: .top) {
            Color.clear
                .frame(height: 1)
                .allowsHitTesting(false)
                .accessibilityElement()
                .accessibilityLabel(.appTitle)
                .accessibilityAddTraits(.isHeader)
        }
        .searchable(
            text: $query,
            isPresented: $isSearching,
            placement: .navigationBarDrawer(displayMode: .automatic),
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
                InfoCard(title: .donationTitle, text: .donationText, icon: WebLink.donate.icon) {
                    Link(destination: WebLink.donate.url) { Text(.donate).frame(maxWidth: .infinity) }
                        .buttonStyle(.borderedProminent)
                        .foregroundStyle(Color(.onAccent))
                }
            }
        }
        .contentMargins(.top, 12, for: .scrollContent)
        .refreshable { await model.load(force: true) }
        .task(id: isPermitted) { await searchNearby() }
    }

    private func hasFailed(whenEmpty: Bool) -> Bool {
        model.parts.contains { $0.state == .failed && $0.isEmpty == whenEmpty }
    }

    private var isPermitted: Bool { hasAskedForLocation && model.location.isAuthorized }

    private var isSearchingNearby: Bool { isPermitted && !isSearchOver }

    private func searchNearby() async {
        if !isSearchingNearby { return }
        let end = ContinuousClock.now + longestSearch
        if !reduceMotion { try? await Task.sleep(for: shortestSearch) }
        while !hasResult && ContinuousClock.now < end && !Task.isCancelled {
            try? await Task.sleep(for: .milliseconds(100))
        }
        if Task.isCancelled { return }
        hasJustFound = true
        withAnimation(reduceMotion ? nil : .default) { isSearchOver = true }
        // Later, the places are there at once when they come back to the screen.
        try? await Task.sleep(for: .seconds(1))
        hasJustFound = false
    }

    private var hasResult: Bool {
        let places = model.places
        return model.location.position != nil && !(places.state.places.isEmpty && places.loadState == .loading)
    }

    @ViewBuilder
    private var nearby: some View {
        if isSearchingNearby || model.location.authorization == .notDetermined {
            Section {
                NearbyCard(isSearching: isSearchingNearby) {
                    hasAskedForLocation = true
                    model.location.requestPermission()
                }
                .listRowInsets(EdgeInsets())
            }
        } else if let position = model.location.position {
            let all = model.places.state.places
            let places = all.openNearby(position, now: model.now).prefix(placeCount)
            let isLoading = all.isEmpty && model.places.loadState == .loading
            if !places.isEmpty || isLoading || hasAskedForLocation && !all.isEmpty {
                Section {
                    if isLoading {
                        ForEach(0..<placeCount, id: \.self) { _ in PlaceholderRow(kind: .place) }
                    } else {
                        if places.isEmpty { Text(.nothingOpenNearby) }
                        if model.today.isPublicHolidayInBerlin { Hint.holiday }
                        ForEach(Array(places.enumerated()), id: \.element.id) { index, place in
                            PlaceLink(place: place).modifier(SlidingIn(index: index, isActive: hasJustFound))
                        }
                    }
                } header: {
                    SectionHeader(title: .openNearby)
                }
                .headerProminence(.increased)
            }
        } else if isPermitted {
            Section {
                Text(.locationNotFound)
            } header: {
                SectionHeader(title: .openNearby)
            }
            .headerProminence(.increased)
        }
    }

    @ViewBuilder
    private var events: some View {
        let next = model.events.items.upcoming(model.now).prefix(eventCount)
        if !next.isEmpty || model.events.state == .loading {
            Section {
                if next.isEmpty { ForEach(0..<eventCount, id: \.self) { _ in PlaceholderRow(kind: .event) } }
                ForEach(next) { event in
                    PageLink(route: .event(event.id)) { EventRow(event: event, showsDay: true) }
                }
            } header: {
                SectionLink(title: .nextEvents, action: .allEvents, section: .events)
            }
            .headerProminence(.increased)
        }
    }

    @ViewBuilder
    private var articles: some View {
        let newest = model.articles.items.withoutReviews.prefix(articleCount)
        if !newest.isEmpty || model.articles.state == .loading {
            Section {
                if newest.isEmpty {
                    ForEach(0..<articleCount, id: \.self) { PlaceholderRow(kind: $0 == 0 ? .largeArticle : .article) }
                }
                ForEach(newest) { ArticleLink(article: $0, isLarge: $0.id == newest.first?.id) }
            } header: {
                SectionLink(title: .newArticles, action: .allArticles, section: .magazine)
            }
            .headerProminence(.increased)
        }
    }
}

/// The name of the app, the logo or both. While the user scrolls, the small title without the logo replaces it.
struct HomeTitle: View {
    let style: HomeTitleStyle

    @ScaledMetric(relativeTo: .largeTitle) private var logoWidth = 37.0

    var body: some View {
        let name = String(inAppLanguage: .appTitle)
        let parts = name.split(separator: "-")
        HStack(spacing: 12) {
            if style.namePosition == .before { text(name) }
            if style.namePosition == .around { text(parts.first ?? "") }
            if let image = style.image { Image(image).resizable().scaledToFit().frame(width: logoWidth) }
            if style.namePosition == .around { text(parts.last ?? "") }
        }
        // The bar offers less height than the title needs, which would shrink the name and hide the logo.
        .fixedSize(horizontal: false, vertical: true)
        .frame(maxWidth: .infinity, alignment: style.namePosition == .before ? .leading : .center)
        // The start page has a heading for VoiceOver, and the label of the developer option says the same.
        .accessibilityHidden(true)
    }

    private func text(_ part: some StringProtocol) -> some View {
        Text(part).font(.largeTitle.bold()).lineLimit(1).minimumScaleFactor(0.5)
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
        Button {
            router.section = .map
        } label: {
            HStack(spacing: 16) {
                VStack(alignment: .leading, spacing: 6) {
                    let layout =
                        textSize.isAccessibilitySize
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
