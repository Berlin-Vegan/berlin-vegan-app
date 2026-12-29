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

/// Apple's map with the places. The map of SwiftUI cannot group places that are close to each other.
struct PlacesMap: UIViewRepresentable {
    let places: [Place]
    @Binding var selection: [Place.ID]
    let showsUser: Bool
    /// Each new number moves the map to the user.
    let locateCount: Int
    /// The bars at the edges. The name of the map and its sources have to stay visible between them.
    let covered: EdgeInsets

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> MKMapView {
        let map = MKMapView()
        map.delegate = context.coordinator
        map.region = berlin
        map.pointOfInterestFilter = MKPointOfInterestFilter(including: [.publicTransport])
        map.showsCompass = false
        map.insetsLayoutMarginsFromSafeArea = false
        map.register(
            MKMarkerAnnotationView.self,
            forAnnotationViewWithReuseIdentifier: MKMapViewDefaultAnnotationViewReuseIdentifier
        )
        map.register(
            MKMarkerAnnotationView.self,
            forAnnotationViewWithReuseIdentifier: MKMapViewDefaultClusterAnnotationViewReuseIdentifier
        )
        return map
    }

    func updateUIView(_ map: MKMapView, context: Context) {
        let coordinator = context.coordinator
        coordinator.onSelect = { selection = $0 }
        map.showsUserLocation = showsUser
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
            map.setUserTrackingMode(.follow, animated: true)
        }
    }

    final class Coordinator: NSObject, MKMapViewDelegate {
        var annotations: [Place.ID: PlaceAnnotation] = [:]
        var locateCount = 0
        var onSelect: ([Place.ID]) -> Void = { _ in }

        func mapView(_ map: MKMapView, viewFor annotation: any MKAnnotation) -> MKAnnotationView? {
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
                marker.glyphText = "V"
                marker.clusteringIdentifier = "place"
                marker.titleVisibility = .adaptive
            }
            return marker
        }

        func mapView(_ map: MKMapView, didSelect annotation: any MKAnnotation) {
            if let place = annotation as? PlaceAnnotation { return onSelect([place.id]) }
            guard let cluster = annotation as? MKClusterAnnotation else { return }
            let places = cluster.memberAnnotations.compactMap { $0 as? PlaceAnnotation }
            if places.isAtOneAddress {
                onSelect(places.map(\.id))
            } else {
                map.deselectAnnotation(cluster, animated: false)
                map.showAnnotations(places, animated: true)
            }
        }

        func mapView(_ map: MKMapView, didDeselect annotation: any MKAnnotation) {
            // After a tap on another place, that one is already selected.
            if map.selectedAnnotations.isEmpty { onSelect([]) }
        }
    }
}

final class PlaceAnnotation: NSObject, MKAnnotation {
    let coordinate: CLLocationCoordinate2D
    let title: String?
    let color: UIColor
    private let place: Place

    var id: Place.ID { place.id }

    init(_ place: Place) {
        self.place = place
        coordinate = CLLocationCoordinate2D(
            latitude: place.coordinates.latitude, longitude: place.coordinates.longitude
        )
        title = place.name
        // As on the map of the website. The orange is a bit darker, so the white letter is easier to read.
        color = switch place.veganStatus {
        case .fullyVegan: UIColor(red: 0.35, green: 0.50, blue: 0.10, alpha: 1)
        case .vegetarian: UIColor(red: 0.85, green: 0.40, blue: 0.00, alpha: 1)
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
        return allSatisfy { MKMapPoint($0.coordinate).distance(to: MKMapPoint(first.coordinate)) < sameAddressMeters }
    }
}
