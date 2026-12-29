import Foundation

private let earthRadiusMeters = 6_371_000.0
private let nearbyMeters = 5_000.0

public struct Coordinates: Hashable, Sendable {
    public let latitude: Double
    public let longitude: Double

    public init(latitude: Double, longitude: Double) {
        self.latitude = latitude
        self.longitude = longitude
    }

    /// Straight line in meters (haversine formula).
    public func distance(to other: Coordinates) -> Double {
        let a = pow(sin(radians(other.latitude - latitude) / 2), 2) +
            cos(radians(latitude)) * cos(radians(other.latitude)) *
            pow(sin(radians(other.longitude - longitude) / 2), 2)
        return 2 * earthRadiusMeters * asin(sqrt(a))
    }
}

func radians(_ degrees: Double) -> Double { degrees * .pi / 180 }

extension [Place] {
    /// The nearest place first, or by name while the user's `position` is unknown.
    public func sorted(from position: Coordinates?) -> [Place] {
        if let position { sorted { $0.coordinates.distance(to: position) } } else { sorted { $0.name.simplified() } }
    }

    /// Restaurants that are open now and not too far away, the nearest first.
    public func openNearby(_ position: Coordinates, now: LocalDateTime) -> [Place] {
        filter { place in
            place.kind == .restaurant && place.coordinates.distance(to: position) <= nearbyMeters &&
                place.openingHours.isOpen(at: now)
        }.sorted(from: position)
    }
}
