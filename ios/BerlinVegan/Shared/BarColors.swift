import SwiftUI

extension View {
    /// Without glass, iOS 26.3 keeps a bar in the old colors after a change between light and dark, often until the user
    /// scrolls. With glass, the bar stays as the system draws it, because the selected tab would lose its green.
    func keepsColorsCurrent(of bar: ToolbarPlacement) -> some View { modifier(BarColors(bar: bar)) }
}

private struct BarColors: ViewModifier {
    let bar: ToolbarPlacement

    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency
    @State private var isLowPower = ProcessInfo.processInfo.isLowPowerModeEnabled

    func body(content: Content) -> some View {
        content
            .toolbarColorScheme(reduceTransparency || isLowPower ? colorScheme : nil, for: bar)
            .onReceive(
                NotificationCenter.default.publisher(for: .NSProcessInfoPowerStateDidChange).receive(on: RunLoop.main)
            ) { _ in isLowPower = ProcessInfo.processInfo.isLowPowerModeEnabled }
    }
}
