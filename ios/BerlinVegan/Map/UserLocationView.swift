import CoreLocation
import MapKit
import UIKit

/// The same blue as on Android. The green of the app would look like a pin.
let userLocationBlue = UIColor(red: 0x1A / 255, green: 0x73 / 255, blue: 0xE8 / 255, alpha: 1)

/// A compass is never quite still. Without this limit, the cone would move all the time.
private let visibleTurn: CLLocationDegrees = 3

/// In Berlin a compass points about 5 degrees east of true north.
private let berlinDeclination: CLLocationDegrees = 5

/// Half the angle of the cone. A smaller one would be hard to see, a larger one would no longer show a direction.
private let coneAngles: ClosedRange<CLLocationDegrees> = 20...60

private let coneRadius: CGFloat = 44

/// The dot of the system with a cone in the viewing direction. The system itself shows the direction only while it also
/// turns the map.
final class UserLocationView: MKUserLocationView, CLLocationManagerDelegate {
    /// How far the map is turned, clockwise from north.
    var mapHeading: CLLocationDirection = 0 {
        didSet { turnCone(animated: false) }
    }

    /// The compass only runs while somebody can see the dot.
    var isCovered = false {
        didSet { if isCovered != oldValue { runCompass() } }
    }

    private let manager = CLLocationManager()
    private let cone = CAGradientLayer()
    private let coneShape = CAShapeLayer()
    /// Where the top of the device points, clockwise from north.
    private var heading: CLLocationDirection = 0
    /// How far the cone is turned on the screen.
    private var turn: CLLocationDegrees = 0

    override init(annotation: (any MKAnnotation)?, reuseIdentifier: String?) {
        super.init(annotation: annotation, reuseIdentifier: reuseIdentifier)
        cone.type = .radial
        cone.colors = [
            userLocationBlue.withAlphaComponent(0.5).cgColor, userLocationBlue.withAlphaComponent(0).cgColor,
        ]
        cone.startPoint = CGPoint(x: 0.5, y: 0.5)
        cone.endPoint = CGPoint(x: 1, y: 1)
        cone.bounds = CGRect(x: 0, y: 0, width: 2 * coneRadius, height: 2 * coneRadius)
        cone.mask = coneShape
        cone.isHidden = true
        layer.insertSublayer(cone, at: 0)
        manager.delegate = self
        manager.headingFilter = visibleTurn
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) { fatalError("Not used") }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        runCompass()
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        change(animated: false) { cone.position = CGPoint(x: bounds.midX, y: bounds.midY) }
    }

    func locationManager(_ manager: CLLocationManager, didUpdateHeading new: CLHeading) {
        guard new.headingAccuracy >= 0 else {
            cone.isHidden = true
            return
        }
        let isFirst = cone.isHidden
        heading = new.trueHeading >= 0 ? new.trueHeading : new.magneticHeading + berlinDeclination
        coneShape.path = conePath(angle: min(max(new.headingAccuracy, coneAngles.lowerBound), coneAngles.upperBound))
        turnCone(animated: !isFirst && !UIAccessibility.isReduceMotionEnabled)
        cone.isHidden = false
    }

    private func runCompass() {
        if window == nil || isCovered { manager.stopUpdatingHeading() } else { manager.startUpdatingHeading() }
    }

    private func turnCone(animated: Bool) {
        // The compass measures the top of the device, which is a side of the screen in landscape.
        let screenRotation = window?.windowScene?.effectiveGeometry.interfaceOrientation.rotation ?? 0
        let new = heading + screenRotation - mapHeading
        // The map also reports every move without a turn.
        guard new != turn else { return }
        turn = new
        change(animated: animated) { cone.setAffineTransform(CGAffineTransform(rotationAngle: turn * .pi / 180)) }
    }

    /// Points to the top. The `angle` is the one between the middle and each side.
    private func conePath(angle: CLLocationDegrees) -> CGPath {
        let center = CGPoint(x: coneRadius, y: coneRadius)
        let half = angle * .pi / 180
        let path = UIBezierPath()
        path.move(to: center)
        path.addArc(
            withCenter: center, radius: coneRadius, startAngle: -.pi / 2 - half, endAngle: -.pi / 2 + half,
            clockwise: true
        )
        path.close()
        return path.cgPath
    }

    /// A layer animates each change on its own, unless this is switched off.
    private func change(animated: Bool, _ change: () -> Void) {
        CATransaction.begin()
        CATransaction.setDisableActions(!animated)
        change()
        CATransaction.commit()
    }
}

extension UIInterfaceOrientation {
    /// Clockwise angle from the top of the device to the top of the screen. In `landscapeRight`, the top of the device is
    /// on the left.
    fileprivate var rotation: CLLocationDegrees {
        switch self {
        case .landscapeRight: 90
        case .portraitUpsideDown: 180
        case .landscapeLeft: 270
        default: 0
        }
    }
}
