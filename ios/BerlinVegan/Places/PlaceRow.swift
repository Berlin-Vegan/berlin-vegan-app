import BerlinVeganCore
import SwiftUI

struct PlaceRow: View {
    let place: Place

    @Environment(AppModel.self) private var model
    @Environment(\.dynamicTypeSize) private var textSize

    private var isFullyVegan: Bool { place.veganStatus == .fullyVegan }

    var body: some View {
        Group {
            if textSize.isAccessibilitySize {
                VStack(alignment: .leading, spacing: 12) {
                    HStack(alignment: .top) {
                        image
                        Spacer()
                        favorite
                    }
                    summary
                }
            } else {
                HStack(alignment: .top, spacing: 12) {
                    image
                    summary.frame(maxWidth: .infinity, alignment: .leading)
                    favorite
                }
            }
        }
        .padding(.vertical, 4)
    }

    @ViewBuilder
    private var image: some View {
        if let photo = place.photos.first { SmallImage(url: photo.url) }
    }

    private var favorite: some View {
        FavoriteButton(id: place.id).buttonStyle(LargeTouchArea()).font(.title3)
    }

    private var summary: some View {
        VStack(alignment: .leading, spacing: 3) {
            HStack(alignment: .firstTextBaseline) {
                Text(place.name).font(.headline)
                if place.isNew(on: model.today) { Badge(text: .placeNew) }
                // All restaurants are fully vegan, so it only says something about a shop.
                if isFullyVegan && place.kind == .shop { Badge(text: place.veganStatus.label) }
            }
            Text(isFullyVegan ? place.categoryText : place.summary).font(.subheadline).foregroundStyle(.tint)
            StreetAndDistance(place: place)
            if let status = place.openingHours.status(at: model.now) { OpeningStatusText(status: status) }
        }
    }
}

/// A small icon that reacts to touches in the size that Apple recommends. It needs no more space than the icon.
private struct LargeTouchArea: ButtonStyle {
    private let margin = 10.0

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .foregroundStyle(.tint)
            .opacity(configuration.isPressed ? 0.4 : 1)
            .frame(minWidth: 44 - 2 * margin, minHeight: 44 - 2 * margin)
            .padding(margin)
            .contentShape(.rect)
            .padding(-margin)
    }
}

/// A long street gets shorter, so the distance is always visible. With very large text, each has a line of its own.
private struct StreetAndDistance: View {
    let place: Place

    @Environment(AppModel.self) private var model
    @Environment(\.dynamicTypeSize) private var textSize

    var body: some View {
        let distance = model.location.position.map { distanceText($0.distance(to: place.coordinates)) }
        Group {
            if textSize.isAccessibilitySize {
                VStack(alignment: .leading, spacing: 3) {
                    Text(place.street)
                    if let distance { Text(distance) }
                }
            } else {
                HStack(spacing: 0) {
                    Text(place.street).lineLimit(1)
                    if let distance { Text(verbatim: " · \(distance)").layoutPriority(1) }
                }
            }
        }
        .font(.subheadline)
        .foregroundStyle(Color(.muted))
    }
}

struct OpeningStatusText: View {
    let status: OpeningStatus

    var body: some View {
        HStack(spacing: 6) {
            if status.isOpen { Circle().frame(width: 8, height: 8).accessibilityHidden(true) }
            Text(status.text)
        }
        .font(.subheadline.weight(.medium))
        .foregroundStyle(status.isOpen ? Color(.open) : Color(.attention))
    }
}

struct FavoriteButton: View {
    let id: Place.ID

    @Environment(AppModel.self) private var model

    var body: some View {
        let isFavorite = model.places.isFavorite(id)
        Button { model.places.toggleFavorite(id) } label: {
            Image(systemName: isFavorite ? "heart.fill" : "heart").contentTransition(.symbolEffect(.replace))
        }
        .accessibilityLabel(isFavorite ? Text(.removeFavorite) : Text(.addFavorite))
        .sensoryFeedback(.selection, trigger: isFavorite)
    }
}
