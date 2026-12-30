import SwiftUI

extension View {
    /// For a text that contains the count. When it changes, its digits roll to the new ones.
    func rolls(with count: Int) -> some View { modifier(RollingCount(count: count)) }
}

private struct RollingCount: ViewModifier {
    let count: Int

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    func body(content: Content) -> some View {
        content
            .monospacedDigit()
            .contentTransition(.numericText(value: Double(count)))
            .animation(reduceMotion ? nil : .snappy(duration: 0.5), value: count)
    }
}
