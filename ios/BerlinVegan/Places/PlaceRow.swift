import BerlinVeganCore
import SwiftUI

/// The row of a place in a list. It has its own chevron below the heart.
struct PlaceLink: View {
    let place: Place

    var body: some View {
        PageLink(route: .place(place.id), showsChevron: false) {
            PlaceRow(place: place).zooms(to: .place(place.id))
        }
    }
}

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
                        favoriteAndChevron
                    }
                    summary
                }
            } else {
                HStack(alignment: .top, spacing: 12) {
                    image
                    summary.frame(maxWidth: .infinity, alignment: .leading)
                    favoriteAndChevron
                }
            }
        }
        .padding(.vertical, 4)
    }

    @ViewBuilder
    private var image: some View {
        if let photo = place.photos.first { SmallImage(url: photo.url) }
    }

    /// The chevron is below the heart and not next to it, so the text has more space.
    private var favoriteAndChevron: some View {
        VStack(alignment: .trailing, spacing: 12) {
            FavoriteButton(id: place.id).buttonStyle(LargeTouchArea()).font(.title3)
            Chevron()
        }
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

/// With a dot in front, green if the place is open.
struct OpeningStatusText: View {
    let status: OpeningStatus

    var body: some View {
        HStack(spacing: 6) {
            Circle().frame(width: 8, height: 8).accessibilityHidden(true)
            Text(status.text)
        }
        .font(.subheadline.weight(.medium))
        .foregroundStyle(status.isOpen ? Color(.open) : Color(.attention))
    }
}

/// The heart springs and the phone vibrates shortly, so the user sees and feels the tap.
struct FavoriteButton: View {
    let id: Place.ID

    @Environment(AppModel.self) private var model
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    /// The same spring as in the app for Android.
    private let bounce = Spring(mass: 1, stiffness: 400, damping: 14)
    /// Pushes the heart to about 1.3 times its size before it springs back.
    private let bounceSpeed = 10.0

    var body: some View {
        let isFavorite = model.places.isFavorite(id)
        Button {
            model.places.toggleFavorite(id)
        } label: {
            Image(systemName: isFavorite ? "heart.fill" : "heart")
                // The button would fade slowly to the other symbol, which hides the spring.
                .animation(nil, value: isFavorite)
                .keyframeAnimator(initialValue: 1.0, trigger: isFavorite && !reduceMotion) { heart, scale in
                    heart.scaleEffect(scale)
                } keyframes: { _ in
                    SpringKeyframe(1, duration: 1, spring: bounce, startVelocity: bounceSpeed)
                }
        }
        .accessibilityLabel(isFavorite ? Text(.removeFavorite) : Text(.addFavorite))
        .sensoryFeedback(.selection, trigger: isFavorite)
    }
}
