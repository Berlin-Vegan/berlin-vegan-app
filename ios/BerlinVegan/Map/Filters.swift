import BerlinVeganCore
import SwiftUI

/// The filters that are used most, and messages about the result.
struct FilterBar: View {
    let resultCount: Int

    @Environment(AppModel.self) private var model

    var body: some View {
        @Bindable var places = model.places
        VStack(spacing: 8) {
            ScrollView(.horizontal) {
                GlassEffectContainer {
                    HStack(spacing: 8) {
                        Chip(.filterFavorites, icon: "heart", isOn: $places.filter.favoritesOnly)
                        Chip(.filterOpenNow, isOn: $places.filter.openNow)
                        // Stays visible while it is on, so the user can turn it off.
                        if places.state.hasNewPlaces(on: model.today) || places.filter.newOnly {
                            Chip(.placeNew, isOn: $places.filter.newOnly)
                        }
                        ForEach(places.state.categories, id: \.self) { category in
                            Chip(category.label, isOn: $places.filter.categories[contains: category])
                        }
                    }
                }
                .padding(.horizontal)
            }
            .scrollIndicators(.hidden)
            .scrollClipDisabled()
            message.padding(.horizontal)
        }
        .padding(.vertical, 4)
    }

    @ViewBuilder
    private var message: some View {
        let places = model.places
        if places.state.places.isEmpty {
            switch places.loadState {
            case .failed: LoadFailedRow(message: .placesLoadFailed, onRetry: places.load).messageCard()
            case .loading: ProgressView()
            case .ready: EmptyView()
            }
        } else if resultCount == 0 {
            let hasNoFavorites = places.filter.favoritesOnly && places.state.favorites.isEmpty
            HStack {
                Text(hasNoFavorites ? .noFavorites : .noResults).frame(maxWidth: .infinity, alignment: .leading)
                Button(.reset) { places.resetSearch() }.buttonStyle(.bordered)
            }
            .messageCard()
        }
    }
}

extension View {
    fileprivate func messageCard() -> some View { padding().glassEffect(in: .rect(cornerRadius: 20)) }
}

extension Set {
    /// Lets a switch add and remove one element.
    fileprivate subscript(contains element: Element) -> Bool {
        get { contains(element) }
        set { if newValue { insert(element) } else { remove(element) } }
    }
}

private struct Chip: View {
    let label: LocalizedStringResource
    let icon: String?
    @Binding var isOn: Bool

    init(_ label: LocalizedStringResource, icon: String? = nil, isOn: Binding<Bool>) {
        self.label = label
        self.icon = icon
        _isOn = isOn
    }

    var body: some View {
        let button = Button { isOn.toggle() } label: {
            HStack(spacing: 6) {
                if let icon { Image(systemName: isOn ? "\(icon).fill" : icon) }
                Text(label)
            }
            .font(.subheadline.weight(.medium))
        }
        .accessibilityAddTraits(isOn ? .isSelected : [])
        if isOn { button.buttonStyle(.glassProminent).foregroundStyle(Color(.onAccent)) } else { button.buttonStyle(.glass) }
    }
}

/// The filters that are used less often than the ones in the bar.
struct FilterSheet: View {
    let resultCount: Int

    @Environment(AppModel.self) private var model
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        @Bindable var places = model.places
        NavigationStack {
            Form {
                // All restaurants are fully vegan, so only shops have a choice here.
                if places.state.veganStatuses.count > 1 {
                    Section {
                        ForEach(places.state.veganStatuses, id: \.self) { status in
                            Toggle(status.label, isOn: $places.filter.veganStatuses[contains: status])
                        }
                    } header: { GroupHeader(title: .filterOffer) }
                }
                Section {
                    ForEach(places.state.features, id: \.self) { feature in
                        Toggle(feature.label, isOn: $places.filter.features[contains: feature])
                    }
                }
            }
            .tint(Color(.marker))
            .navigationTitle(.filter)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(.reset) { places.filter.clearSheet() }
                        .disabled(places.filter.sheetCount == 0)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(role: .confirm) { dismiss() }.foregroundStyle(Color(.onAccent))
                }
                ToolbarItem(placement: .bottomBar) {
                    Button { dismiss() } label: { Text(.showPlaces(resultCount)).monospacedDigit() }
                        .buttonStyle(.glassProminent)
                        .foregroundStyle(Color(.onAccent))
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
}
