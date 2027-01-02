import BerlinVeganCore
import MapKit
import SwiftUI

private let berlin = MKCoordinateRegion(
    center: CLLocationCoordinate2D(latitude: 52.515, longitude: 13.405),
    latitudinalMeters: 14_000,
    longitudinalMeters: 14_000
)

/// Places that are closer than this cannot be separated by zooming in.
private let sameAddressMeters = 25.0

/// How long the map itself waits for a second tap, with some reserve.
private let doubleTapSeconds = 0.6

/// The letter V of the pins on berlin-vegan.de, as in `PinIcon.kt`.
private let letterVPath = Path(svg: "M24,31H41L52.5,66L64,31H81L60,83H45Z")

/// The system wants a larger one for the selected pin.
private let glyph = drawLetterV(height: 18, in: 20)
private let largeGlyph = drawLetterV(height: 30, in: 40)

private func drawLetterV(height: CGFloat, in size: CGFloat) -> UIImage {
    UIGraphicsImageRenderer(size: CGSize(width: size, height: size)).image { context in
        context.cgContext.addPath(letterV(height: height, center: CGPoint(x: size / 2, y: size / 2)).cgPath)
        context.cgContext.fillPath()
    }
}

/// The letter V with its middle at the `center`.
func letterV(height: CGFloat, center: CGPoint) -> Path {
    let bounds = letterVPath.boundingRect
    let scale = height / bounds.height
    return letterVPath.applying(
        CGAffineTransform(translationX: center.x, y: center.y)
            .scaledBy(x: scale, y: scale)
            .translatedBy(x: -bounds.midX, y: -bounds.midY)
    )
}

/// Apple's map with the places. The map of SwiftUI cannot group places that are close to each other.
struct PlacesMap: UIViewRepresentable {
    let places: [Place]
    @Binding var selection: [Place.ID]
    let showsUser: Bool
    /// Each new number moves the map to the user.
    let locateCount: Int
    /// The bars at the edges. The name of the map and its sources have to stay visible between them.
    let covered: EdgeInsets
    /// Whether the list hides the whole map.
    let isCovered: Bool

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> MKMapView {
        let map = MKMapView()
        map.delegate = context.coordinator
        map.region = berlin
        map.pointOfInterestFilter = MKPointOfInterestFilter(including: [.publicTransport])
        map.showsCompass = false
        // The circle for the accuracy has this color too.
        map.tintColor = userLocationBlue
        map.insetsLayoutMarginsFromSafeArea = false
        map.register(
            MKMarkerAnnotationView.self,
            forAnnotationViewWithReuseIdentifier: MKMapViewDefaultAnnotationViewReuseIdentifier
        )
        map.register(
            MKMarkerAnnotationView.self,
            forAnnotationViewWithReuseIdentifier: MKMapViewDefaultClusterAnnotationViewReuseIdentifier
        )
        let tap = UITapGestureRecognizer(target: context.coordinator, action: #selector(Coordinator.selectTappedPin))
        tap.cancelsTouchesInView = false
        tap.delegate = context.coordinator
        map.addGestureRecognizer(tap)
        return map
    }

    func updateUIView(_ map: MKMapView, context: Context) {
        let coordinator = context.coordinator
        coordinator.onSelect = { selection = $0 }
        map.showsUserLocation = showsUser
        coordinator.isCovered = isCovered
        map.userLocationView?.isCovered = isCovered
        map.layoutMargins = UIEdgeInsets(
            top: covered.top, left: covered.leading + 8, bottom: covered.bottom, right: covered.trailing + 8
        )

        let visible = Dictionary(uniqueKeysWithValues: places.map { ($0.id, $0) })
        // A place that has changed gets a new pin.
        let removed = coordinator.annotations.filter { id, pin in visible[id].map(pin.shows) != true }
        if !removed.isEmpty {
            map.removeAnnotations(Array(removed.values))
            removed.keys.forEach { coordinator.annotations[$0] = nil }
        }
        let added = places.filter { coordinator.annotations[$0.id] == nil }.map(PlaceAnnotation.init)
        if !added.isEmpty {
            added.forEach { coordinator.annotations[$0.id] = $0 }
            map.addAnnotations(added)
        }
        if selection.isEmpty {
            map.selectedAnnotations.forEach { map.deselectAnnotation($0, animated: true) }
        }
        if locateCount != coordinator.locateCount {
            coordinator.locateCount = locateCount
            map.setUserTrackingMode(.follow, animated: !UIAccessibility.isReduceMotionEnabled)
        }
    }

    final class Coordinator: NSObject, MKMapViewDelegate, UIGestureRecognizerDelegate {
        var annotations: [Place.ID: PlaceAnnotation] = [:]
        var locateCount = 0
        var isCovered = false
        var onSelect: ([Place.ID]) -> Void = { _ in }
        /// The last pin or group that `selectTappedPin` has selected, and when.
        private var lastTap: (annotation: any MKAnnotation, date: Date)?

        /// Selects a pin as soon as the finger lifts. The map itself does it later, because it first waits for a second
        /// tap that would zoom in.
        @objc func selectTappedPin(_ tap: UITapGestureRecognizer) {
            guard let map = tap.view as? MKMapView else { return }
            var view = map.hitTest(tap.location(in: map), with: nil)
            while let current = view, !(current is MKAnnotationView) { view = current.superview }
            guard let annotation = (view as? MKAnnotationView)?.annotation,
                annotation is PlaceAnnotation || annotation is MKClusterAnnotation
            else { return }
            lastTap = nil
            map.selectAnnotation(annotation, animated: true)
            lastTap = (annotation, .now)
        }

        /// The gestures of the map have to work as before.
        func gestureRecognizer(
            _ recognizer: UIGestureRecognizer, shouldRecognizeSimultaneouslyWith other: UIGestureRecognizer
        ) -> Bool { true }

        func mapView(_ map: MKMapView, viewFor annotation: any MKAnnotation) -> MKAnnotationView? {
            if annotation is MKUserLocation {
                let view = UserLocationView(annotation: annotation, reuseIdentifier: nil)
                view.mapHeading = map.camera.heading
                view.isCovered = isCovered
                return view
            }
            let isCluster = annotation is MKClusterAnnotation
            guard isCluster || annotation is PlaceAnnotation else { return nil }
            let view = map.dequeueReusableAnnotationView(
                withIdentifier: isCluster
                    ? MKMapViewDefaultClusterAnnotationViewReuseIdentifier
                    : MKMapViewDefaultAnnotationViewReuseIdentifier,
                for: annotation
            )
            guard let marker = view as? MKMarkerAnnotationView else { return view }
            marker.markerTintColor = (annotation as? PlaceAnnotation)?.color ?? UIColor(resource: .marker)
            marker.glyphTintColor = .white
            marker.displayPriority = .required
            if let cluster = annotation as? MKClusterAnnotation {
                marker.glyphText = "\(cluster.memberAnnotations.count)"
                marker.titleVisibility = .hidden
                marker.subtitleVisibility = .hidden
            } else {
                // Only fully vegan places have the letter, so they can be told apart without seeing the color. Without
                // any image, the system would show a pin of its own.
                let isFullyVegan = (annotation as? PlaceAnnotation)?.place.veganStatus == .fullyVegan
                marker.glyphImage = isFullyVegan ? glyph : UIImage()
                marker.selectedGlyphImage = isFullyVegan ? largeGlyph : UIImage()
                marker.clusteringIdentifier = "place"
                marker.titleVisibility = .adaptive
            }
            return marker
        }

        /// Runs all the time while the user turns the map.
        func mapViewDidChangeVisibleRegion(_ map: MKMapView) {
            map.userLocationView?.mapHeading = map.camera.heading
        }

        func mapView(_ map: MKMapView, didSelect annotation: any MKAnnotation) {
            // The same tap again, from the map itself. After a tap on a group, another pin can already be there.
            if let lastTap, lastTap.annotation !== annotation, lastTap.date.timeIntervalSinceNow > -doubleTapSeconds {
                return map.deselectAnnotation(annotation, animated: false)
            }
            if let place = annotation as? PlaceAnnotation { return onSelect([place.id]) }
            guard let cluster = annotation as? MKClusterAnnotation else { return }
            let places = cluster.memberAnnotations.compactMap { $0 as? PlaceAnnotation }
            if places.isAtOneAddress {
                onSelect(places.map(\.id))
            } else {
                map.deselectAnnotation(cluster, animated: false)
                map.showAnnotations(places, animated: !UIAccessibility.isReduceMotionEnabled)
            }
        }

        func mapView(_ map: MKMapView, didDeselect annotation: any MKAnnotation) {
            // After a tap on another place, that one is already selected.
            if map.selectedAnnotations.isEmpty { onSelect([]) }
        }
    }
}

extension MKMapView {
    fileprivate var userLocationView: UserLocationView? { view(for: userLocation) as? UserLocationView }
}

final class PlaceAnnotation: NSObject, MKAnnotation {
    let coordinate: CLLocationCoordinate2D
    let title: String?
    let color: UIColor
    fileprivate let place: Place

    var id: Place.ID { place.id }

    init(_ place: Place) {
        self.place = place
        coordinate = CLLocationCoordinate2D(
            latitude: place.coordinates.latitude, longitude: place.coordinates.longitude
        )
        title = place.name
        // As on the map of the website.
        color =
            switch place.veganStatus {
            case .fullyVegan: UIColor(red: 0.35, green: 0.50, blue: 0.10, alpha: 1)
            case .vegetarian: UIColor(red: 0.97, green: 0.47, blue: 0.00, alpha: 1)
            case .omnivore: UIColor(red: 0.87, green: 0.07, blue: 0.10, alpha: 1)
            }
    }

    /// Whether the pin still looks right for this version of the place.
    func shows(_ new: Place) -> Bool {
        new.name == place.name && new.coordinates == place.coordinates && new.veganStatus == place.veganStatus
    }
}

extension [PlaceAnnotation] {
    fileprivate var isAtOneAddress: Bool {
        guard let first else { return false }
        return allSatisfy { $0.place.coordinates.distance(to: first.place.coordinates) < sameAddressMeters }
    }
}
