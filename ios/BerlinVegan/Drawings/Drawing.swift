import SwiftUI

let fullTurn = 2 * Double.pi

/// A context with a few short names, because the drawings consist of many small shapes.
struct Drawing {
    var context: GraphicsContext

    /// Moves the point 0, 0 to `x`, `y` and draws from there, turned by `angle`.
    func at(_ x: Double, _ y: Double, angle: Double = 0, size: Double = 1, _ draw: (Drawing) -> Void) {
        var copy = context
        copy.translateBy(x: x, y: y)
        copy.rotate(by: .radians(angle))
        copy.scaleBy(x: size, y: size)
        draw(Drawing(context: copy))
    }

    func dot(_ x: Double, _ y: Double, _ radius: Double, _ color: Color, _ radiusY: Double? = nil) {
        let radiusY = radiusY ?? radius
        let area = CGRect(x: x - radius, y: y - radiusY, width: 2 * radius, height: 2 * radiusY)
        context.fill(Path(ellipseIn: area), with: .color(color))
    }

    func line(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double, _ width: Double, _ color: Color) {
        let path = Path {
            $0.move(to: CGPoint(x: x1, y: y1))
            $0.addLine(to: CGPoint(x: x2, y: y2))
        }
        context.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: .round))
    }

    func fill(_ path: Path, _ color: Color) { context.fill(path, with: .color(color)) }
}

extension Color {
    /// For example 0xFF8000 for orange.
    init(rgb: Int) {
        self.init(
            red: Double(rgb >> 16 & 0xFF) / 255, green: Double(rgb >> 8 & 0xFF) / 255, blue: Double(rgb & 0xFF) / 255
        )
    }
}

extension UnitCurve {
    static let outBack =
        bezier(startControlPoint: UnitPoint(x: 0.34, y: 1.56), endControlPoint: UnitPoint(x: 0.64, y: 1))
    static let overshoot =
        bezier(startControlPoint: UnitPoint(x: 0.3, y: 1.45), endControlPoint: UnitPoint(x: 0.5, y: 1))
}

/// How far a part of an animation is, from 0 to 1. It runs for the `duration` from the `start` on.
func part(_ seconds: Double, _ start: Double, _ duration: Double, _ curve: UnitCurve = .easeOut) -> Double {
    curve.value(at: min(max((seconds - start) / duration, 0), 1))
}

extension Path {
    /// Reads the path of an SVG. It knows the commands M, L, H, V, Q, C, A and Z, all with absolute positions.
    init(svg: String) {
        self.init()
        let tokens = svg.matches(of: /[A-Z]|-?[0-9.]+/).map { String($0.output) }
        var index = 0
        var command = ""
        var current = CGPoint.zero
        func number() -> Double {
            defer { index += 1 }
            return Double(tokens[index])!
        }
        func point() -> CGPoint {
            let x = number()
            return CGPoint(x: x, y: number())
        }
        while index < tokens.count {
            if tokens[index].first!.isLetter {
                command = tokens[index]
                index += 1
            }
            switch command {
            case "M":
                current = point()
                move(to: current)
                // More positions after the first one are lines.
                command = "L"
                continue
            case "L": current = point()
            case "H": current.x = number()
            case "V": current.y = number()
            case "Q":
                let control = point()
                current = point()
                addQuadCurve(to: current, control: control)
                continue
            case "C":
                let first = point()
                let second = point()
                current = point()
                addCurve(to: current, control1: first, control2: second)
                continue
            case "A":
                let radii = CGSize(width: number(), height: number())
                // The drawings contain no turned ellipses.
                _ = number()
                let isLarge = number() == 1
                let isClockwise = number() == 1
                let end = point()
                addArc(from: current, to: end, radii: radii, isLarge: isLarge, isClockwise: isClockwise)
                current = end
                continue
            case "Z":
                closeSubpath()
                continue
            default: preconditionFailure("Unknown command \(command)")
            }
            addLine(to: current)
        }
    }

    /// The formula from the appendix of the SVG standard, for an ellipse that is not turned.
    private mutating func addArc(
        from start: CGPoint, to end: CGPoint, radii: CGSize, isLarge: Bool, isClockwise: Bool
    ) {
        // In units of the radii, the ellipse is a circle with the radius 1.
        let half = CGPoint(x: (start.x - end.x) / 2 / radii.width, y: (start.y - end.y) / 2 / radii.height)
        let length = hypot(half.x, half.y)
        // If the ellipse is too small to reach both points, it grows.
        let scale = max(length, 1)
        let height = sqrt(max(scale * scale - length * length, 0)) / length * (isLarge == isClockwise ? -1 : 1)
        let center = CGPoint(x: height * half.y, y: -height * half.x)
        let middle = CGPoint(x: (start.x + end.x) / 2 / radii.width, y: (start.y + end.y) / 2 / radii.height)
        addArc(
            center: CGPoint(x: middle.x + center.x, y: middle.y + center.y),
            radius: scale,
            startAngle: .radians(atan2(half.y - center.y, half.x - center.x)),
            endAngle: .radians(atan2(-half.y - center.y, -half.x - center.x)),
            // The names in SwiftUI are for an axis that points up.
            clockwise: !isClockwise,
            transform: CGAffineTransform(scaleX: radii.width, y: radii.height)
        )
    }
}
