import BerlinVeganCore
import CoreLocation
import Observation

/// Lists are sorted again only after this distance, so they do not move while the user reads them.
private let sortAgainMeters = 50.0

/// The position of the user. It never asks for the permission on its own.
@Observable
final class LocationModel: NSObject, CLLocationManagerDelegate {
    private(set) var position: Coordinates?
    private(set) var authorization: CLAuthorizationStatus

    @ObservationIgnored private let manager = CLLocationManager()

    var isAuthorized: Bool { authorization == .authorizedWhenInUse || authorization == .authorizedAlways }
    var isDenied: Bool { authorization == .denied || authorization == .restricted }

    override init() {
        authorization = manager.authorizationStatus
        super.init()
        manager.delegate = self
        manager.desiredAccuracy = kCLLocationAccuracyHundredMeters
        manager.distanceFilter = sortAgainMeters
    }

    func requestPermission() {
        if authorization == .notDetermined { manager.requestWhenInUseAuthorization() }
    }

    func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        authorization = manager.authorizationStatus
        if isAuthorized { manager.startUpdatingLocation() } else { position = nil }
    }

    func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let current = locations.last?.coordinate else { return }
        let new = Coordinates(latitude: current.latitude, longitude: current.longitude)
        if let position, position.distance(to: new) <= sortAgainMeters { return }
        position = new
    }

    /// The system tries again on its own.
    func locationManager(_ manager: CLLocationManager, didFailWithError error: any Error) {}
}
