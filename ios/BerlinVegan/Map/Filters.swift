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
        let button = Button {
            isOn.toggle()
        } label: {
            HStack(spacing: 6) {
                if let icon { Image(systemName: isOn ? "\(icon).fill" : icon) }
                Text(label)
            }
            .font(.subheadline.weight(.medium))
        }
        .accessibilityAddTraits(isOn ? .isSelected : [])
        if isOn {
            button.buttonStyle(.glassProminent).foregroundStyle(Color(.onAccent))
        } else {
            button.buttonStyle(.glass)
        }
    }
}

/// The filters that are used less often than the ones in the bar.
struct FilterSheet: View {
    let resultCount: Int

    @Environment(AppModel.self) private var model
    @Environment(\.dismiss) private var dismiss

    /// In alphabetical order, which depends on the language.
    private var features: [PlaceFeature] {
        model.places.state.features.sorted {
            String(inAppLanguage: $0.label).localizedStandardCompare(String(inAppLanguage: $1.label))
                == .orderedAscending
        }
    }

    var body: some View {
        @Bindable var places = model.places
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    // All restaurants are fully vegan, so only shops have a choice here.
                    if places.state.veganStatuses.count > 1 {
                        VStack(alignment: .leading, spacing: 10) {
                            Text(.filterOffer).font(.headline).accessibilityAddTraits(.isHeader)
                            FlowLayout {
                                ForEach(places.state.veganStatuses, id: \.self) { status in
                                    SheetChip(label: status.label, isOn: $places.filter.veganStatuses[contains: status])
                                }
                            }
                        }
                    }
                    FlowLayout {
                        ForEach(features, id: \.self) { feature in
                            SheetChip(label: feature.label, isOn: $places.filter.features[contains: feature])
                        }
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding()
            }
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
                    Button {
                        dismiss()
                    } label: {
                        Text(.showPlaces(resultCount)).rolls(with: resultCount)
                    }
                    .buttonStyle(.glassProminent)
                    .foregroundStyle(Color(.onAccent))
                }
            }
        }
    }
}

/// Without glass, because the sheet is already made of it.
private struct SheetChip: View {
    let label: LocalizedStringResource
    @Binding var isOn: Bool

    var body: some View {
        let button = Button {
            isOn.toggle()
        } label: {
            Text(label).font(.subheadline.weight(.medium))
        }
        .buttonBorderShape(.capsule)
        .accessibilityAddTraits(isOn ? .isSelected : [])
        .accessibilityIdentifier("filter-option")
        if isOn {
            button.buttonStyle(.borderedProminent).foregroundStyle(Color(.onAccent))
        } else {
            button.buttonStyle(.bordered)
        }
    }
}
