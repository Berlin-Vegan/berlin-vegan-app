import SwiftUI

@main
struct BerlinVeganApp: App {
    @State private var model = newModel()
    @Environment(\.scenePhase) private var scenePhase

    private static func newModel() -> AppModel {
        #if DEBUG
        if FixedData.isWanted { return FixedData.model() }
        #endif
        return AppModel()
    }

    var body: some Scene {
        WindowGroup {
            RootView()
                .environment(model)
                .preferredColorScheme(model.developer.design.colorScheme)
                .environment(\.locale, AppLanguage.shared.locale)
                .task(id: scenePhase == .background) {
                    // Looks for changes whenever the user comes back, for example after a time without a connection.
                    // The Control Center or a question of the system only makes the app inactive for a moment.
                    guard scenePhase != .background else { return }
                    async let loading: Void = model.load()
                    await model.keepTime()
                    await loading
                }
        }
    }
}
