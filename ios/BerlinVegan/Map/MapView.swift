import BerlinVeganCore
import SwiftUI

/// The map with the search and the filters. The same places are also available as a list.
struct MapView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.horizontalSizeClass) private var width
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var showsList = false
    @State private var showsFilters = false
    @State private var showsLocationProblem = false
    @State private var locateCount = 0
    @AccessibilityFocusState private var focusedPlace: Place.ID?

    var body: some View {
        @Bindable var places = model.places
        let visible = places.state.visiblePlaces(query: places.query, now: model.now)
        GeometryReader { geometry in
            let bars = geometry.safeAreaInsets
            ZStack {
                // It stays below the list, so it keeps its position and the selected pin.
                PlacesMap(
                    places: visible,
                    selection: $places.selection,
                    showsUser: model.location.isAuthorized,
                    locateCount: locateCount,
                    covered: bars,
                    isCovered: showsList
                )
                .ignoresSafeArea()
                .accessibilityHidden(showsList)
                if showsList {
                    PlacesList(places: visible, onSortByDistance: locate)
                        // The list is also behind the bars, so its own height is not enough to be below the screen.
                        .transition(.offset(y: geometry.size.height + bars.top + bars.bottom))
                        // Otherwise it would be behind the map while it slides away.
                        .zIndex(1)
                }
            }
        }
        // It starts slowly. A spring is fastest at the start, when the change of the views can still skip pictures.
        .animation(reduceMotion ? nil : .easeInOut(duration: 0.3), value: showsList)
        .safeAreaBar(edge: .top) { FilterBar(resultCount: visible.count) }
        .safeAreaInset(edge: .bottom) {
            VStack(alignment: .trailing, spacing: 12) {
                controls(count: visible.count)
                if !showsList {
                    SelectedPlaces(
                        places: visible.filter { places.selection.contains($0.id) }, focusedPlace: $focusedPlace
                    )
                }
            }
            .padding(.horizontal)
            .padding(.bottom, 8)
        }
        .navigationBarTitleDisplayMode(.inline)
        .keepsColorsCurrent(of: .navigationBar)
        .searchable(
            text: $places.query, placement: .navigationBarDrawer(displayMode: .always), prompt: .searchHint
        )
        .toolbar {
            ToolbarItem(placement: .principal) {
                Picker(selection: $places.kind) {
                    ForEach(PlaceKind.allCases, id: \.self) { Text($0.switchLabel) }
                } label: {
                    Text(.places)
                }
                .pickerStyle(.segmented)
                .fixedSize()
            }
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    showsFilters = true
                } label: {
                    Label(.filter, systemImage: "line.3.horizontal.decrease")
                }
                .badge(places.filter.sheetCount)
                .accessibilityIdentifier("filters")
            }
        }
        .sheet(isPresented: $showsFilters) {
            // On an iPad, there is space for the whole sheet, and its buttons do not react to touches at half the height.
            FilterSheet(resultCount: visible.count)
                .presentationDetents(width == .regular ? [.large] : [.medium, .large])
        }
        .alert(.locationDenied, isPresented: $showsLocationProblem) {
            Button(.openSettings) { UIApplication.shared.open(URL(string: UIApplication.openSettingsURLString)!) }
            Button(role: .cancel) {}
        }
        .onChange(of: model.location.isAuthorized) { if model.location.isAuthorized { locateCount += 1 } }
        .animation(reduceMotion ? nil : .snappy, value: places.selection)
        // VoiceOver would stay on the pin and not mention the card at the other end of the screen.
        .onChange(of: places.selection) { _, selection in
            // The card has to be there first.
            Task { focusedPlace = visible.first { selection.contains($0.id) }?.id }
        }
    }

    private func controls(count: Int) -> some View {
        HStack {
            Button {
                showsList.toggle()
            } label: {
                Label {
                    Text(.placeCount(count)).rolls(with: count)
                } icon: {
                    // The view that a tap opens.
                    Image(systemName: showsList ? "map" : "list.bullet")
                }
            }
            // The number of places alone does not say what the button does.
            .accessibilityHint(showsList ? Text(.tabMap) : Text(.viewList))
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
    let focusedPlace: AccessibilityFocusState<Place.ID?>.Binding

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
                    PlaceRow(place: place).padding(12).contentShape(.rect).zooms(to: .place(place.id))
                }
                .buttonStyle(.plain)
                .accessibilityFocused(focusedPlace, equals: place.id)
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
                // Otherwise the distances in the rows show the order.
                if position == nil {
                    SectionHeader(title: .allPlaces, action: .sortByDistance, onAction: onSortByDistance)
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
