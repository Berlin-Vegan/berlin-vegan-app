import BerlinVeganCore
import SwiftUI

/// The map with the search and the filters. The same places are also available as a list.
struct MapView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.horizontalSizeClass) private var width
    @State private var showsList = false
    @State private var showsFilters = false
    @State private var showsLocationProblem = false
    @State private var locateCount = 0

    var body: some View {
        @Bindable var places = model.places
        let visible = places.state.visiblePlaces(query: places.query, now: model.now)
        ZStack {
            // It stays below the list, so it keeps its position and the selected pin.
            GeometryReader { geometry in
                PlacesMap(
                    places: visible,
                    selection: $places.selection,
                    showsUser: model.location.isAuthorized,
                    locateCount: locateCount,
                    covered: geometry.safeAreaInsets
                )
                .ignoresSafeArea()
            }
            .accessibilityHidden(showsList)
            if showsList { PlacesList(places: visible, onSortByDistance: locate) }
        }
        .safeAreaBar(edge: .top) { FilterBar(resultCount: visible.count) }
        .safeAreaInset(edge: .bottom) {
            VStack(alignment: .trailing, spacing: 12) {
                controls(count: visible.count)
                if !showsList { SelectedPlaces(places: visible.filter { places.selection.contains($0.id) }) }
            }
            .padding(.horizontal)
            .padding(.bottom, 8)
        }
        .navigationBarTitleDisplayMode(.inline)
        .searchable(
            text: $places.query, placement: .navigationBarDrawer(displayMode: .always), prompt: .searchHint
        )
        .toolbar {
            ToolbarItem(placement: .principal) {
                Picker(selection: $places.kind) {
                    ForEach(PlaceKind.allCases, id: \.self) { Text($0.switchLabel) }
                } label: { Text(.places) }
                .pickerStyle(.segmented)
                .fixedSize()
            }
            ToolbarItem(placement: .topBarTrailing) {
                Button { showsFilters = true } label: {
                    Label(.filter, systemImage: "line.3.horizontal.decrease")
                }
                .badge(places.filter.sheetCount)
                .accessibilityIdentifier("filters")
            }
        }
        .sheet(isPresented: $showsFilters) {
            // On an iPad, there is space for the whole sheet, and its switches do not react to touches at half the height.
            FilterSheet(resultCount: visible.count)
                .presentationDetents(width == .regular ? [.large] : [.medium, .large])
        }
        .alert(.locationDenied, isPresented: $showsLocationProblem) {
            Button(.openSettings) { UIApplication.shared.open(URL(string: UIApplication.openSettingsURLString)!) }
            Button(role: .cancel) {}
        }
        .onChange(of: model.location.isAuthorized) { if model.location.isAuthorized { locateCount += 1 } }
        .animation(.snappy, value: places.selection)
    }

    private func controls(count: Int) -> some View {
        HStack {
            Button { showsList.toggle() } label: {
                Label {
                    if showsList { Text(.tabMap) } else { Text(.placeCount(count)).rolls(with: count) }
                } icon: {
                    Image(systemName: showsList ? "map" : "list.bullet")
                }
            }
            .accessibilityIdentifier("map-or-list")
            Spacer()
            if !showsList {
                Button(action: locate) {
                    Label(.centerOnLocation, systemImage: "location")
                }
                .labelStyle(.iconOnly)
                .buttonBorderShape(.circle)
            }
        }
        .buttonStyle(.glass)
        .controlSize(.large)
    }

    private func locate() {
        if model.location.isDenied {
            showsLocationProblem = true
        } else if model.location.isAuthorized {
            locateCount += 1
        } else {
            model.location.requestPermission()
        }
    }
}

/// The place that the user has tapped on the map, or all places at this address.
private struct SelectedPlaces: View {
    let places: [Place]

    var body: some View {
        if !places.isEmpty {
            ViewThatFits(in: .vertical) {
                rows
                ScrollView { rows }
            }
            .frame(maxHeight: 280)
            .fixedSize(horizontal: false, vertical: true)
            .glassEffect(in: .rect(cornerRadius: 24))
            .transition(.move(edge: .bottom).combined(with: .opacity))
        }
    }

    private var rows: some View {
        VStack(spacing: 0) {
            ForEach(places) { place in
                if place.id != places.first?.id { Divider().padding(.leading) }
                NavigationLink(value: Route.place(place.id)) {
                    PlaceRow(place: place).padding(12).contentShape(.rect)
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier("selected-place")
            }
        }
    }
}

/// The same places as on the map, the nearest first if the position of the user is known.
private struct PlacesList: View {
    let places: [Place]
    let onSortByDistance: () -> Void

    @Environment(AppModel.self) private var model

    var body: some View {
        let position = model.location.position
        PageList {
            if model.today.isPublicHolidayInBerlin { Hint.holiday }
            if model.places.loadState == .failed && !model.places.state.places.isEmpty { Hint.storedData }
            Section {
                ForEach(places.sorted(from: position)) { place in
                    PlaceLink(place: place)
                }
            } header: {
                if position == nil {
                    SectionHeader(title: .allPlaces, action: .sortByDistance, onAction: onSortByDistance)
                } else {
                    SectionHeader(title: .nearby)
                }
            }
            .headerProminence(.increased)
            // The form of the website does not take shops.
            if model.places.kind == .restaurant && !model.places.state.places.isEmpty {
                let link = WebLink.reportPlace
                Section {
                    InfoCard(title: .suggestPlaceTitle, text: .suggestPlaceText, icon: link.icon) {
                        Link(destination: link.url) { Text(.suggestPlaceAction).frame(maxWidth: .infinity) }
                            .buttonStyle(.bordered)
                    }
                }
            }
        }
    }
}
