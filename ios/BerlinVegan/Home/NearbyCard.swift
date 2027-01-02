import SwiftUI

/// The search runs at least this long, so the user sees all of it even if the position is there at once.
let shortestSearch = Duration.seconds(2.3)

/// After this time without a position, the start page says so.
let longestSearch = Duration.seconds(10)

private nonisolated let cardSpace = "nearby-card"
private let circleRadius = 28.0
private let waveSeconds = 1.3
private let waveDistance = 110.0

/// Where the tips of the pins are, as parts of the size of the card, and when they appear.
private let pins = [(x: 0.2, y: 0.45, start: 0.7), (x: 0.79, y: 0.38, start: 1.0), (x: 0.7, y: 0.92, start: 1.3)]

/// Like a pin on the map of the system with the V of Berlin-Vegan. Its tip is at zero.
private let balloon = Path(ellipseIn: CGRect(center: balloonCenter, radius: 15)).union(Path(svg: "M-6,-8H6L0,0Z"))
private let balloonLetter = letterV(height: 15, center: balloonCenter)
private let balloonCenter = CGPoint(x: 0, y: -20)

/// Asks for the position. After the permission, `isSearching` turns the button into the position of the user, with waves
/// around it and the pins of the map. The card keeps its size, so nothing below it moves.
struct NearbyCard: View {
    let isSearching: Bool
    let onAction: () -> Void

    @State private var button = CGRect.zero

    var body: some View {
        InfoCard(title: .openNearby, text: .nearbyCardText, icon: "location") {
            Button(action: onAction) { Text(.nearbyCardAction).frame(maxWidth: .infinity) }
                .buttonStyle(.borderedProminent)
                .foregroundStyle(Color(.onAccent))
                .accessibilityIdentifier("nearby-card")
                .onGeometryChange(for: CGRect.self) {
                    $0.frame(in: .named(cardSpace))
                } action: {
                    button = $0
                }
        }
        .opacity(isSearching ? 0 : 1)
        .accessibilityHidden(isSearching)
        .padding(.horizontal, 20)
        .padding(.vertical, 12)
        .overlay { if isSearching { SearchPicture(button: button) } }
        .coordinateSpace(.named(cardSpace))
    }
}

private struct SearchPicture: View {
    let button: CGRect

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var start = Date.now

    var body: some View {
        TimelineView(.animation(minimumInterval: 1 / 60, paused: reduceMotion)) { timeline in
            Canvas { context, size in
                // Without a time, all pins are there and nothing moves.
                let time = reduceMotion ? nil : timeline.date.timeIntervalSince(start)
                if let time { drawWaves(context, size, time) }
                drawButton(context, size, time)
                drawPins(context, size, time)
            }
        }
        .accessibilityElement()
        .accessibilityLabel(Text(.nearbySearching))
        .onAppear { AccessibilityNotification.Announcement(String(inAppLanguage: .nearbySearching)).post() }
    }

    private func drawWaves(_ context: GraphicsContext, _ size: CGSize, _ time: Double) {
        for wave in 0..<2 {
            let waves = (time - 0.4) / waveSeconds - Double(wave) / 2
            if waves < 0 { continue }
            let progress = UnitCurve.easeOut.value(at: waves.truncatingRemainder(dividingBy: 1))
            let circle = CGRect(center: size.center, radius: circleRadius + waveDistance * progress)
            context.stroke(
                Path(ellipseIn: circle), with: .color(.accentColor.opacity(0.6 * (1 - progress))), lineWidth: 2
            )
        }
    }

    /// The button becomes a circle in the middle of the card.
    private func drawButton(_ context: GraphicsContext, _ size: CGSize, _ time: Double?) {
        let progress = time.map { part($0, 0, 0.45, .easeInOut) } ?? 1
        let circle = CGRect(center: size.center, radius: circleRadius)
        let shape = CGRect(
            x: button.minX + (circle.minX - button.minX) * progress,
            y: button.minY + (circle.minY - button.minY) * progress,
            width: button.width + (circle.width - button.width) * progress,
            height: button.height + (circle.height - button.height) * progress
        )
        context.fill(Path(roundedRect: shape, cornerRadius: shape.height / 2), with: .color(.accentColor))

        let growth = time.map { part($0, 0.3, 0.35, .outBack) } ?? 1
        if growth <= 0 { return }
        let icon = Text(Image(systemName: "location.fill")).font(.system(size: 24)).foregroundStyle(Color(.onAccent))
        Drawing(context: context).at(size.center.x, size.center.y, size: growth) { $0.context.draw(icon, at: .zero) }
    }

    /// They fall a bit and grow out of their tips, as if they landed on a map.
    private func drawPins(_ context: GraphicsContext, _ size: CGSize, _ time: Double?) {
        for pin in pins {
            let growth = time.map { part($0, pin.start, 0.45, .outBack) } ?? 1
            if growth <= 0 { continue }
            let height = 14 * max(1 - growth, 0)
            Drawing(context: context).at(size.width * pin.x, size.height * pin.y - height, size: growth) {
                $0.context.stroke(balloon, with: .color(.white), style: StrokeStyle(lineWidth: 3, lineJoin: .round))
                $0.fill(balloon, Color(.marker))
                $0.fill(balloonLetter, .white)
            }
        }
    }
}

extension CGRect {
    fileprivate init(center: CGPoint, radius: Double) {
        self.init(x: center.x - radius, y: center.y - radius, width: 2 * radius, height: 2 * radius)
    }
}

extension CGSize {
    fileprivate var center: CGPoint { CGPoint(x: width / 2, y: height / 2) }
}

/// The places that were found come in from below, one after the other.
struct SlidingIn: ViewModifier {
    let index: Int
    let isActive: Bool

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isThere = false

    func body(content: Content) -> some View {
        let isShown = isThere || !isActive || reduceMotion
        content
            .opacity(isShown ? 1 : 0)
            .offset(y: isShown ? 0 : 48)
            .onAppear {
                withAnimation(.spring(duration: 0.5, bounce: 0.3).delay(Double(index) * 0.1)) { isThere = true }
            }
    }
}
