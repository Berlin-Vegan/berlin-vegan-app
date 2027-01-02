import SwiftUI

/// The skyline of Berlin with the logo, after the picture on the website. It draws itself when the page opens and after
/// a tap: first the city in one line, then the sun, the gate, the apple and the name. Then only the sun shimmers.
/// At night in Berlin, the moon and some stars take the place of the sun.
struct SkylineView: View {
    let isNight: Bool

    @Environment(\.accessibilityReduceMotion) private var reducesMotion
    @State private var start = Date.now
    @State private var isComplete = false

    var body: some View {
        // Without motion, there is nothing to play again.
        if reducesMotion {
            picture.accessibilityElement().accessibilityLabel(.skyline).accessibilityAddTraits(.isImage)
        } else {
            Button {
                start = .now
            } label: {
                picture
            }
            .buttonStyle(.plain)
            .accessibilityLabel(.skyline)
            .accessibilityHint(.playAgain)
        }
    }

    private var picture: some View {
        TimelineView(.animation(minimumInterval: isComplete ? 1.0 / 15 : 1.0 / 60, paused: reducesMotion)) { timeline in
            let seconds = reducesMotion ? duration : timeline.date.timeIntervalSince(start)
            Canvas { context, size in
                context.scaleBy(x: size.width / width, y: size.width / width)
                context.translateBy(x: -left, y: -top)
                SkylineDrawing.draw(in: context, seconds: seconds, isNight: isNight)
            }
        }
        .aspectRatio(width / height, contentMode: .fit)
        .background(SkylineDrawing.background)
        .clipShape(.rect(cornerRadius: 20))
        // The shimmer never ends, and with fewer pictures it needs much less energy.
        // This also runs when the user comes back to the page, and then the picture is complete already.
        .task(id: start) {
            let remaining = duration - Date.now.timeIntervalSince(start)
            isComplete = remaining <= 0
            try? await Task.sleep(for: .seconds(max(remaining, 0)))
            if !Task.isCancelled { isComplete = true }
        }
    }
}

/// The time until the last letter is there.
private let duration = 4.5

// The part of the drawing that is visible.
private let left = 210.0
private let top = 20.0
private let width = 1260.0
private let height = 430.0

/// The line on which the city stands.
private let ground = 411.0

enum SkylineDrawing {
    static let background = Color(rgb: 0x426600)
    static let light = Color(rgb: 0xFAFFE9)

    /// The city at night with the logo, filled with a `color`. It is as wide as `totalWidth` and stands on `y`.
    static func drawCity(in context: GraphicsContext, on y: Double, totalWidth: Double, seconds: Double, color: Color) {
        var context = context
        context.translateBy(x: 0, y: y)
        context.scaleBy(x: totalWidth / width, y: totalWidth / width)
        context.translateBy(x: -left, y: -ground)
        context.fill(Path(CGRect(x: left, y: ground, width: width, height: height)), with: .color(color))
        context.fill(city, with: .color(color))
        draw(in: context, seconds: seconds, isNight: true)
    }

    static func draw(in context: GraphicsContext, seconds: Double, isNight: Bool) {
        // Each ray and each star shimmers at another time than the one next to it.
        let wave = { (i: Int) in part(seconds, 3, 0.7) * sin(seconds * 2.6 + Double(i) * 2.1) }
        stroke(city, light, part(seconds, 0, 2, .easeInOut), in: context)
        if isNight {
            stroke(moon, sunColor, part(seconds, 1.8, 0.6), in: context)
            drawStars(in: context, size: { part(seconds, 2.2 + Double($0) * 0.08, 0.3) }, wave)
        } else {
            let circle = part(seconds, 1.8, 0.5)
            drawSun(in: context, circle: circle, rays: { part(seconds, 2.2 + Double($0) * 0.04, 0.3) }, wave)
        }
        for (i, opening) in gate.enumerated() {
            stroke(opening, light, part(seconds, 2.4 + Double(i) * 0.1, 0.3), in: context)
        }
        drawApple(
            in: context, fall: part(seconds, 2.95, 0.55, .overshoot), leafSize: part(seconds, 3.35, 0.4, .overshoot)
        )
        drawName(in: context) { part(seconds, 3.5 + Double($0) * 0.06, 0.3, .overshoot) }
    }

    /// The first `part` of the line, as if a pen had come that far.
    private static func stroke(_ path: Path, _ color: Color, _ part: Double, in context: GraphicsContext) {
        guard part > 0 else { return }
        context.stroke(part < 1 ? path.trimmedPath(from: 0, to: part) : path, with: .color(color), style: pen)
    }

    /// The `waves` make each ray a bit longer and shorter.
    private static func drawSun(
        in context: GraphicsContext, circle: Double, rays: (Int) -> Double, _ waves: (Int) -> Double
    ) {
        let sun = Path {
            $0.addArc(
                center: sunCenter, radius: 34, startAngle: .degrees(-90), endAngle: .degrees(270), clockwise: false
            )
        }
        stroke(sun, sunColor, circle, in: context)
        for i in 0..<12 {
            let part = rays(i)
            guard part > 0 else { continue }
            let angle = fullTurn * Double(i) / 12 - .pi / 2
            let end = 50 + (18 + 6 * waves(i)) * part
            Drawing(context: context).line(
                sunCenter.x + cos(angle) * 50, sunCenter.y + sin(angle) * 50,
                sunCenter.x + cos(angle) * end, sunCenter.y + sin(angle) * end,
                pen.lineWidth, sunColor.opacity(0.85 + 0.15 * waves(i))
            )
        }
    }

    private static func drawStars(in context: GraphicsContext, size: (Int) -> Double, _ waves: (Int) -> Double) {
        let drawing = Drawing(context: context)
        for (i, star) in stars.enumerated() where size(i) > 0 {
            let radius = (7 + 2 * waves(i)) * size(i)
            let color = light.opacity(0.75 + 0.25 * waves(i))
            drawing.line(star.x - radius, star.y, star.x + radius, star.y, 4, color)
            drawing.line(star.x, star.y - radius, star.x, star.y + radius, 4, color)
        }
    }

    private static func drawApple(in context: GraphicsContext, fall: Double, leafSize: Double) {
        guard fall > 0 else { return }
        var context = context
        context.translateBy(x: 676, y: 210 - 160 * (1 - fall))
        context.scaleBy(x: 0.25, y: 0.25)
        context.fill(apple, with: .color(.white), style: FillStyle(eoFill: true))
        // The leaf grows out of the place where it touches the apple.
        context.translateBy(x: leafStem.x, y: leafStem.y)
        context.rotate(by: .degrees(-50 * (1 - leafSize)))
        context.scaleBy(x: leafSize, y: leafSize)
        context.translateBy(x: -leafStem.x, y: -leafStem.y)
        context.fill(leaf, with: .color(Color(rgb: 0xC2F27D)))
    }

    /// The name in an arc around the apple, each letter as wide as it is, so the gaps look the same.
    private static func drawName(in context: GraphicsContext, size: (Int) -> Double) {
        let letters = "BERLIN-VEGAN".map { letter in
            context.resolve(Text(String(letter)).font(.system(size: 36, weight: .bold)).foregroundStyle(.white))
        }
        let widths = letters.map { $0.measure(in: CGSize(width: 100, height: 100)).width }
        var position = -(widths.reduce(0, +) + letterGap * Double(letters.count - 1)) / 2
        for (i, letter) in letters.enumerated() {
            let angle = (position + widths[i] / 2) / nameRadius
            position += widths[i] + letterGap
            guard size(i) > 0 else { continue }
            Drawing(context: context).at(nameCenter.x, nameCenter.y, angle: angle) {
                $0.at(0, -nameRadius, size: size(i)) { $0.context.draw(letter, at: .zero, anchor: .center) }
            }
        }
    }
}

private let sunColor = Color(rgb: 0xFABC4D)
private let pen = StrokeStyle(lineWidth: 5, lineCap: .round, lineJoin: .round)
private let sunCenter = CGPoint(x: 1320, y: 150)

/// A waxing moon, as it stands in the sky in the evening.
private let moon = Path(svg: "M1305.6,110.5A42,42 0 1 1 1293,182.2A38,38 0 0 0 1305.6,110.5Z")

private let stars = [
    CGPoint(x: 1235, y: 75), CGPoint(x: 1400, y: 95), CGPoint(x: 1150, y: 150), CGPoint(x: 1255, y: 205),
    CGPoint(x: 905, y: 85), CGPoint(x: 660, y: 110), CGPoint(x: 520, y: 190), CGPoint(x: 400, y: 90),
]

private let nameCenter = CGPoint(x: 801.5, y: 272)
private let nameRadius = 106.0
private let letterGap = 10.0

/// From left to right: Victory Column, Reichstag, Brandenburg Gate, TV Tower, Cathedral and Red City Hall.
private let city = Path(
    svg: """
        M230,411H288V390H309L312,353H327L330,270L325,262V256H332L330,241L327,226L335,235L345,227L340,243L337,256H342V262\
        L338,270L341,353H356L360,390H381V411H402V354H410V338H435V354H490A34,38 0 0 1 558,354H613V338H640V354H646\
        V411H678V375L672,364L678,358V342H765V335H838V342H925V358L931,364L925,375V411H1000Q1009,390 1010,340\
        L1012,257A20,20 0 0 1 1008,219V195L1012,188L1015.5,78L1019,188L1023,195V219A20,20 0 0 1 1019,257L1021,340\
        Q1022,390 1032,411H1051V358H1055V330A13,16 0 0 1 1081,330V358H1098V336H1103A28,33 0 0 1 1127,303V293\
        L1131,285L1135,293V303A28,33 0 0 1 1159,336H1163V358H1180V330A13,16 0 0 1 1206,330V358H1211V375H1315V391\
        H1338V336L1345,334L1348,327L1351,334L1358,336V391H1410V411H1450
        """)

/// The openings of the Brandenburg Gate.
private let gate = [(692, 722), (736, 765), (779, 823), (838, 867), (881, 910)].map { left, right in
    Path(svg: "M\(left),411V385H\(right)V411")
}

// The same shapes as in the icon of the app.
private let apple = Path(
    svg: """
        M479,96C547,93 606,114 646,160C675,193 689,226 689,265C689,318 660,370 630,415C606,450 556,470 502,470\
        C448,470 400,450 374,415C345,373 315,318 315,263C315,210 336,165 378,135C345,120 328,95 315,59\
        C345,47 372,41 400,41C440,41 462,68 479,96ZM489,115C530,113 576,130 576,153C576,166 535,171 502,171\
        C465,171 427,164 427,152C427,149 428,147 429,144C455,144 480,146 501,152C498,140 495,127 489,115Z
        """)
private let leaf = Path(
    svg: """
        M315,59C345,47 372,41 400,41C440,41 462,68 479,96C489,112 495,130 501,152C480,146 455,144 429,144\
        C410,143 393,141 378,135C345,120 328,95 315,59Z
        """)
private let leafStem = CGPoint(x: 501, y: 152)
