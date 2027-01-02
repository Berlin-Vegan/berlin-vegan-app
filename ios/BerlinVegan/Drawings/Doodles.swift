import SwiftUI

// Small drawings for the card on World Vegan Day. Animals and plants stand on the point 0, 0. Vegetables, hearts and
// clouds have it in their center.
extension Drawing {
    func heart(_ color: Color = pink) { fill(heartPath, color) }

    func leaf(_ color: Color = lightGreen) {
        fill(leafPath, color)
        line(0, -2, 0, -14, 1, .white.opacity(0.45))
    }

    func carrot() {
        fill(carrotPath, orange)
        line(-3, 1, 1, 1, 1.2, Color(rgb: 0xC96A10))
        for angle in [-0.5, 0, 0.5] { at(0, -5, angle: angle, size: 0.55) { $0.leaf(middleGreen) } }
    }

    func tomato() {
        dot(0, 0, 8, red, 7.2)
        dot(-3, -2.5, 1.8, Color(rgb: 0xF58F86))
        for angle in [-1.1, 0, 1.1] { at(0, -5, angle: angle, size: 0.32) { $0.leaf(darkGreen) } }
    }

    func eggplant() {
        dot(0, 3, 6, Color(rgb: 0x6B3FA0), 10)
        dot(-2, 1, 1.5, Color(rgb: 0x9A74C8), 4)
        at(0, -5, size: 0.45) { $0.leaf(darkGreen) }
    }

    func avocado() {
        dot(0, 2, 8, Color(rgb: 0x3F6B1D), 10)
        dot(0, 2.5, 6.2, Color(rgb: 0xDDEB9A), 8)
        dot(0, 5, 3.4, brown)
    }

    func flower(_ color: Color) {
        line(0, 0, 0, -14, 2, Color(rgb: 0x3F7A1E))
        for i in 0..<5 {
            let angle = Double(i) * fullTurn / 5
            dot(cos(angle) * 4.4, -17 + sin(angle) * 4.4, 3.3, color)
        }
        dot(0, -17, 2.6, yellow)
    }

    func appleTree() {
        line(0, 0, 0, -14, 4, brown)
        dot(0, -24, 12, Color(rgb: 0x5C9A2A))
        dot(-7, -18, 8, middleGreen)
        dot(7, -19, 8, darkGreen)
        dot(-3, -25, 1.8, red)
        dot(5, -22, 1.8, red)
        dot(1, -31, 1.8, red)
    }

    func cloud() {
        dot(0, 0, 10, .white, 7)
        dot(10, -3, 9, .white)
        dot(20, 0, 10, .white, 7)
    }

    /// The `step` is the angle of the walk: the legs swing once per full turn.
    func cow(_ step: Double) {
        legs(step, height: 9, width: 3.2, brown, [-11, -4, 5, 12])
        line(-15, -20, -20, -13, 2, brown)
        fill(cowBodyPath, .white)
        dot(-7, -19, 5, brown, 4)
        dot(5, -13, 4, brown, 3)
        line(17, -33, 16, -37, 2, horn)
        line(23, -33, 25, -37, 2, horn)
        dot(12, -31, 3.6, brown, 2)
        dot(20, -28, 6.6, .white, 7)
        dot(23, -24, 5, Color(rgb: 0xF5B5B0), 3.6)
        dot(21, -30, 1.2, eye)
        dot(25, -24, 0.8, Color(rgb: 0xA05A55))
    }

    func pig(_ step: Double) {
        let dark = Color(rgb: 0xEE9AA6)
        let light = Color(rgb: 0xF7B0BA)
        legs(step, height: 7, width: 3.4, Color(rgb: 0xC4586B), [-8, -3, 5, 9])
        let tail = Path {
            $0.addArc(
                center: CGPoint(x: -16, y: -15), radius: 2.6, startAngle: .zero, endAngle: .degrees(286),
                clockwise: false
            )
        }
        context.stroke(tail, with: .color(dark), lineWidth: 1.6)
        dot(0, -14, 14, light, 9.5)
        dot(13, -19, 7, light)
        fill(pigEarPath, dark)
        dot(18.5, -17.5, 3, Color(rgb: 0xEE8493), 2.6)
        dot(14, -21, 1.1, eye)
    }

    func dog(_ step: Double) {
        let fur = Color(rgb: 0xDDA15E)
        legs(step, height: 8, width: 2.8, Color(rgb: 0x9C642C), [-9, -4, 5, 10])
        // It wags its tail.
        line(-11, -17, -17 + sin(step * 2) * 2.5, -25, 3, darkBrown)
        dot(0, -14, 13, fur, 6.5)
        dot(9, -12, 4, .white, 5)
        dot(14, -23, 6.8, fur)
        dot(19, -20.5, 4.5, .white, 3.2)
        dot(22.5, -22, 1.7, darkBrown, 1.4)
        dot(10.5, -21.5, 2.8, darkBrown, 5.5)
        dot(16, -25, 1.2, eye)
        line(8, -16.5, 14, -15.5, 2, red)
    }

    func hen(_ step: Double) {
        legs(step, height: 5, width: 1.8, Color(rgb: 0xC2600C), [-2, 3])
        fill(henBodyPath, .white)
        dot(-2, -10, 4, Color(rgb: 0xEFE8DA), 3)
        dot(6, -21, 4.4, .white)
        dot(4.5, -26, 1.9, red)
        dot(7.5, -26, 1.9, red)
        fill(beakPath, orange)
        dot(7, -22, 0.9, eye)
    }

    /// Their `color` must stand out from the sky and the ground of both scenes by brightness, not only by hue.
    private func legs(_ step: Double, height: Double, width: Double, _ color: Color, _ positions: [Double]) {
        for (i, x) in positions.enumerated() {
            let foot = x + sin(step + Double(i) * .pi) * 3.5
            line(x, -height, foot, 0, width, color)
        }
    }
}

let pink = Color(rgb: 0xF06FA0)
private let lightGreen = Color(rgb: 0x8CC63F)
let yellow = Color(rgb: 0xFFD54A)
private let middleGreen = Color(rgb: 0x6FAE2E)
private let darkGreen = Color(rgb: 0x4F8A1E)
private let orange = Color(rgb: 0xF08A24)
private let red = Color(rgb: 0xE5463C)
private let brown = Color(rgb: 0x8A5A2B)
private let darkBrown = Color(rgb: 0x3B2F2A)
private let horn = Color(rgb: 0xD9B77A)
private let eye = Color(rgb: 0x222222)

private let heartPath = Path(svg: "M0,6C-12,-3 -6,-11 0,-5C6,-11 12,-3 0,6Z")
private let leafPath = Path(svg: "M0,0Q-9,-9 0,-20Q9,-9 0,0Z")
private let carrotPath = Path(svg: "M-6,-4Q0,-8 6,-4L0,15Z")
private let cowBodyPath =
    Path(svg: "M-8,-25H8A8,8 0 0 1 16,-17V-15A8,8 0 0 1 8,-7H-8A8,8 0 0 1 -16,-15V-17A8,8 0 0 1 -8,-25Z")
private let pigEarPath = Path(svg: "M8,-24L11,-29L14,-24Z")
private let henBodyPath = Path(svg: "M-14,-19Q-10,-3 2,-4Q11,-5 9,-20H3Q0,-13 -14,-19Z")
private let beakPath = Path(svg: "M10,-22L14.5,-20.4L10,-19Z")
