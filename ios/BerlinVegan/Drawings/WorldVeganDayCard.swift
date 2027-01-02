import SwiftUI

/// A greeting on World Vegan Day. By day, animals walk on a blooming earth. After sunset, vegetables light up as
/// fireworks above the skyline of Berlin. A tap starts it again.
struct WorldVeganDayCard: View {
    let isNight: Bool

    @Environment(\.accessibilityReduceMotion) private var reducesMotion
    @State private var start = Date.now

    var body: some View {
        // Without motion, there is nothing to play again.
        if reducesMotion {
            card.accessibilityElement(children: .combine)
        } else {
            Button {
                start = .now
            } label: {
                card
            }.buttonStyle(.plain).accessibilityHint(.playAgain)
        }
    }

    private var card: some View {
        VStack(alignment: .leading, spacing: 0) {
            TimelineView(.animation(minimumInterval: 1 / 30, paused: reducesMotion)) { timeline in
                let seconds = reducesMotion ? stillPicture : timeline.date.timeIntervalSince(start)
                Canvas { context, size in
                    context.scaleBy(x: size.width / width, y: size.width / width)
                    let drawing = Drawing(context: context)
                    if isNight { drawing.fireworks(seconds) } else { drawing.earth(seconds) }
                }
            }
            .aspectRatio(width / height, contentMode: .fit)
            VStack(alignment: .leading, spacing: 2) {
                Text(isNight ? .worldVeganDayTitleNight : .worldVeganDayTitleDay).font(.title2.bold())
                Text(isNight ? .worldVeganDayTextNight : .worldVeganDayTextDay).font(.subheadline)
            }
            .foregroundStyle(SkylineDrawing.light)
            .padding()
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(SkylineDrawing.background)
    }
}

// The size of the drawing in its own units.
private let width = 340.0
private let height = 210.0
private let earthRadius = 150.0

/// Where the city stands.
private let ground = 171.0
private let rocketCount = 7
private let rising = 0.8

/// A moment at which everything is visible.
private let stillPicture = 6.0

private let water = Color(rgb: 0x4BA7CC)
private let land = Color(rgb: 0x7CBB3F)
private let darkLand = Color(rgb: 0x6AA832)
private let purple = Color(rgb: 0xB58CF0)

/// What grows on the edge of the earth. The `height` keeps vegetables above the ground.
private let plants: [(angle: Double, height: Double, draw: (Drawing) -> Void)] = [
    (0, 0, { $0.appleTree() }),
    (0.5, 0, { $0.flower(pink) }),
    (0.95, 11, { $0.carrot() }),
    (1.35, 0, { $0.flower(.white) }),
    (1.8, 0, { $0.appleTree() }),
    (2.3, 11, { $0.avocado() }),
    (2.7, 0, { $0.flower(pink) }),
    (3.1, 0, { $0.appleTree() }),
    (3.6, 11, { $0.tomato() }),
    (4, 0, { $0.flower(purple) }),
    (4.5, 0, { $0.appleTree() }),
    (4.95, 11, { $0.eggplant() }),
    (5.4, 0, { $0.flower(.white) }),
    (5.85, 11, { $0.carrot() }),
]

private let continents: [(angle: Double, height: Double, width: Double, depth: Double)] = [
    (0, 118, 58, 34),
    (1.1, 125, 44, 30),
    (2.1, 115, 60, 32),
    (3.2, 122, 48, 36),
    (4.2, 118, 56, 30),
    (5.2, 124, 46, 34),
]

private let animals: [(Drawing, Double) -> Void] = [
    { $0.cow($1) }, { $0.dog($1) }, { $0.pig($1) }, { $0.hen($1) },
]

/// What the fireworks are made of, with the color of the light.
private let sparks: [(color: Color, draw: (Drawing) -> Void)] = [
    (Color(rgb: 0xFFB24A), { $0.carrot() }),
    (Color(rgb: 0xFF7A70), { $0.tomato() }),
    (Color(rgb: 0xC9A2F5), { $0.eggplant() }),
    (Color(rgb: 0xCFE68A), { $0.avocado() }),
    (Color(rgb: 0xF79AC0), { $0.heart() }),
    (Color(rgb: 0xA7D564), { $0.leaf() }),
]

extension Drawing {
    fileprivate func earth(_ seconds: Double) {
        fill(Path(CGRect(x: 0, y: 0, width: width, height: height)), Color(rgb: 0xBFE6F2))
        at(292, 40, angle: seconds * 0.15, size: part(seconds, 0.4, 0.8, .outBack)) { sun in
            for i in 0..<10 {
                sun.at(0, 0, angle: Double(i) * fullTurn / 10) { $0.line(0, -22, 0, -28, 3, Color(rgb: 0xFFC93C)) }
            }
            sun.dot(0, 0, 16, yellow)
        }
        at((seconds * 7).truncatingRemainder(dividingBy: 420) - 60, 34) { $0.cloud() }
        at((seconds * 5 + 210).truncatingRemainder(dividingBy: 420) - 60, 62, size: 0.7) { $0.cloud() }
        at(width / 2, 268, size: part(seconds, 0, 0.8, .outBack)) { earth in
            let turn = -seconds * 0.16
            for (i, plant) in plants.enumerated() {
                let growth = part(seconds, 0.7 + Double(i) * 0.09, 0.6, .outBack)
                guard growth > 0 else { continue }
                earth.at(0, 0, angle: turn + plant.angle) {
                    let y = 2 - earthRadius - plant.height * growth
                    $0.at(0, y, angle: sin(seconds * 2 + Double(i)) * 0.06, size: growth * 1.15, plant.draw)
                }
            }
            earth.dot(0, 0, earthRadius, water)
            let circle = Path(
                ellipseIn: CGRect(x: -earthRadius, y: -earthRadius, width: 2 * earthRadius, height: 2 * earthRadius)
            )
            var inside = earth
            inside.context.clip(to: circle)
            for continent in continents {
                inside.at(0, 0, angle: turn + continent.angle) {
                    $0.dot(0, -continent.height, continent.width, land, continent.depth)
                    $0.dot(20, 22 - continent.height, continent.width * 0.5, darkLand, continent.depth * 0.6)
                }
            }
            let edge = Path(ellipseIn: circle.boundingRect.insetBy(dx: 2, dy: 2))
            earth.context.stroke(edge, with: .color(land), lineWidth: 5)
            for i in animals.indices { earth.walk(i, seconds) }
        }
    }

    /// The animal comes from the left, then walks on the spot while the earth turns below it.
    private func walk(_ index: Int, _ seconds: Double) {
        let i = Double(index)
        let arrival = part(seconds, 1.6 + i * 0.35, 1.6)
        guard arrival > 0 else { return }
        let start = -1.1
        let place = -0.6 + i * 0.4
        at(0, 0, angle: start + (place - start) * arrival + sin(seconds * 0.5 + i) * 0.03) { drawing in
            let hop = abs(sin(seconds * 6 + i)) * 1.6
            drawing.at(0, -earthRadius - 1 - hop, size: 1.2) { animals[index]($0, seconds * 7 + i) }
            guard seconds >= 3.4 else { return }
            let rise = (seconds * 0.45 + i * 0.27).truncatingRemainder(dividingBy: 1)
            // The heart grows at first and gets smaller on its way up.
            drawing.at(
                8 + sin(rise * 7 + i) * 5, -earthRadius - 46 - rise * 42, size: 1.4 * sin(rise * .pi)
            ) { $0.heart(Color(rgb: 0xE8447A)) }
        }
    }

    fileprivate func fireworks(_ seconds: Double) {
        fill(Path(CGRect(x: 0, y: 0, width: width, height: height)), Color(rgb: 0x14250A))
        for i in 0..<34 {
            let light = 0.35 + 0.5 * abs(sin(seconds * 1.3 + Double(i)))
            dot(Double(i * 97 % 340), Double(i * 41 % 130), 0.9, SkylineDrawing.light.opacity(light))
        }
        for i in 0..<rocketCount { rocket(i, seconds - 1.5 - Double(i) * 0.7) }
        SkylineDrawing.drawCity(
            in: context, on: ground, totalWidth: width, seconds: seconds, color: Color(rgb: 0x29450A)
        )
        for index in 0..<2 * animals.count {
            let i = Double(index)
            let hop = abs(sin(seconds * 4 + i * 1.7)) * 5 * part(seconds, 0.5, 0.5)
            at(20 + i * 43, 206 - hop, angle: sin(seconds * 3 + i) * 0.12, size: 0.8) {
                animals[index % animals.count]($0, seconds * 5)
            }
        }
    }

    /// Rises, bursts into ten vegetables and comes again at another place.
    private func rocket(_ i: Int, _ seconds: Double) {
        guard seconds >= 0 else { return }
        let period = Double(rocketCount) * 0.7
        let round = Int(seconds / period)
        let time = seconds.truncatingRemainder(dividingBy: period)
        let x = 45 + Double((i * 83 + round * 47) % 250)
        let y = 34 + Double((i * 37 + round * 29) % 44)
        let spark = sparks[(i + round) % sparks.count]
        if time < rising {
            let height = ground + (y - ground) * part(time, 0, rising)
            line(x, height + 14, x, height, 2.4, spark.color)
            dot(x, height, 2.2, .white)
            return
        }
        let burst = (time - rising) / 2.2
        guard burst < 1 else { return }
        if burst < 0.12 { dot(x, y, 20 * (1 - burst / 0.12), Color(rgb: 0xFFF6D0)) }
        let distance = UnitCurve.easeOut.value(at: burst) * 54
        let fall = burst * burst * 26
        let size = min((1 - burst) / 0.4, 1)
        for part in 0..<10 {
            let angle = Double(part) * fullTurn / 10 + Double(i)
            at(
                x + cos(angle) * distance, y + sin(angle) * distance + fall,
                angle: angle + burst * 3, size: 0.85 * size, spark.draw
            )
            let inner = distance * 0.62
            dot(x + cos(angle + 0.3) * inner, y + sin(angle + 0.3) * inner + fall, 1.7 * size, spark.color)
        }
    }
}
