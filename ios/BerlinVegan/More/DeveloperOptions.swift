import BerlinVeganCore
import SwiftUI

private let tapsToUnlock = 3
private let longestPause = Duration.seconds(1)

/// Apple does not allow hidden functions in the App Store. The app for testers in TestFlight has an ID of its own.
private var isAvailable: Bool {
    #if DEBUG
    true
    #else
    Bundle.main.bundleIdentifier != "org.berlin-vegan.bvapp"
    #endif
}

/// Which version of an animation to show.
enum TimeOfDay: CaseIterable {
    case automatic, day, night

    var label: LocalizedStringResource {
        switch self {
        case .automatic: .developerAutomatic
        case .day: .developerDay
        case .night: .developerNight
        }
    }
}

enum Design: CaseIterable {
    case system, light, dark

    var label: LocalizedStringResource {
        switch self {
        case .system: .developerDesignSystem
        case .light: .developerDesignLight
        case .dark: .developerDesignDark
        }
    }

    var colorScheme: ColorScheme? {
        switch self {
        case .system: nil
        case .light: .light
        case .dark: .dark
        }
    }
}

/// Shows parts of the app that otherwise appear only at certain times or with other settings of the system. Three quick
/// taps on "More" unlock them if they are available. Nothing is stored, so a restart of the app resets everything.
@Observable
final class DeveloperOptions {
    private(set) var isUnlocked = false
    var timeOfDay = TimeOfDay.automatic
    var isWorldVeganDay = false
    var design = Design.system

    @ObservationIgnored private var tapCount = 0
    @ObservationIgnored private var lastTap: ContinuousClock.Instant?

    func onMoreTapped() {
        let now = ContinuousClock.now
        let isQuick = lastTap.map { now - $0 <= longestPause } ?? false
        tapCount = isQuick ? tapCount + 1 : 1
        lastTap = now
        if isAvailable && tapCount >= tapsToUnlock { isUnlocked = true }
    }

    /// The date for all pages. The time of day stays the real one.
    func date(for now: LocalDateTime) -> LocalDateTime {
        isWorldVeganDay ? LocalDate(now.date.year, 11, 1).at(now.time) : now
    }

    /// Whether the animations show the night.
    func isNight(at now: LocalDateTime) -> Bool {
        switch timeOfDay {
        case .automatic: isNightInBerlin(now.instant(in: .berlin))
        case .day: false
        case .night: true
        }
    }
}

struct DeveloperView: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        @Bindable var options = model.developer
        Form {
            Section {
                Picker(selection: $options.isWorldVeganDay) {
                    Text(.developerDateToday).tag(false)
                    Text(.developerDateWorldVeganDay).tag(true)
                } label: { Text(.developerDate) }
                .accessibilityIdentifier("world-vegan-day")
                Picker(selection: $options.timeOfDay) {
                    ForEach(TimeOfDay.allCases, id: \.self) { Text($0.label) }
                } label: { Text(.developerTimeOfDay) }
                Picker(selection: $options.design) {
                    ForEach(Design.allCases, id: \.self) { Text($0.label) }
                } label: { Text(.developerDesign) }
            } footer: { Text(.developerText) }
        }
        .navigationTitle(.developer)
        .navigationBarTitleDisplayMode(.inline)
    }
}
