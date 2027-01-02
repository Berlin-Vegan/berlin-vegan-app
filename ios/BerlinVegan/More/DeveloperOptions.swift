import BerlinVeganCore
import SwiftUI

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

    var icon: String {
        switch self {
        case .automatic: "clock"
        case .day: "sun.max"
        case .night: "moon"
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

    var icon: String {
        switch self {
        case .system: "iphone"
        case .light: "sun.max"
        case .dark: "moon"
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

/// What the start page shows as its large title.
enum HomeTitleStyle: CaseIterable {
    case name, nameAndLogo, nameAndPlainLogo, logo, plainLogo, logoBetween

    /// Where the name of the app is, seen from the logo.
    enum NamePosition { case before, around, missing }

    var label: LocalizedStringResource {
        switch self {
        case .name: .developerTitleName
        case .nameAndLogo: .developerTitleNameLogo
        case .nameAndPlainLogo: .developerTitleNamePlainLogo
        case .logo: .developerTitleLogo
        case .plainLogo: .developerTitlePlainLogo
        case .logoBetween: .developerTitleLogoBetween
        }
    }

    var namePosition: NamePosition {
        switch self {
        case .name, .nameAndLogo, .nameAndPlainLogo: .before
        case .logo, .plainLogo: .missing
        case .logoBetween: .around
        }
    }

    var image: ImageResource? {
        switch self {
        case .name: nil
        case .nameAndLogo, .logo: .logo
        case .nameAndPlainLogo, .plainLogo, .logoBetween: .logoPlain
        }
    }
}

/// Shows parts of the app that otherwise appear only at certain times or with other settings of the system. Only the app
/// for testers has them. Nothing is stored, so a restart of the app resets everything.
@Observable
final class DeveloperOptions {
    /// The app for testers in TestFlight has an ID of its own.
    static var isAvailable: Bool {
        #if DEBUG
        true
        #else
        Bundle.main.bundleIdentifier != "org.berlin-vegan.bvapp"
        #endif
    }

    var timeOfDay = TimeOfDay.automatic
    var isWorldVeganDay = false
    var design = Design.system
    var homeTitle = HomeTitleStyle.nameAndLogo
    var language: Language {
        get { AppLanguage.shared.language }
        set { AppLanguage.shared.language = newValue }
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
        PageList {
            Section {
                Setting(
                    title: .developerLanguage, icon: "translate",
                    choices: Language.allCases.map {
                        Choice(
                            value: $0, label: $0.label,
                            symbol: $0.code.map { .text($0.uppercased()) } ?? .icon("iphone"))
                    }, selection: $options.language)
                Setting(
                    title: .developerDate, icon: "calendar",
                    choices: [
                        Choice(value: false, label: .developerDateToday, symbol: .icon("calendar.badge.clock")),
                        Choice(value: true, label: .developerDateWorldVeganDay, symbol: .icon("leaf")),
                    ], selection: $options.isWorldVeganDay)
                Setting(
                    title: .developerTimeOfDay, icon: "sparkles",
                    choices: TimeOfDay.allCases.map {
                        Choice(value: $0, label: $0.label, symbol: .icon($0.icon))
                    }, selection: $options.timeOfDay)
                Setting(
                    title: .developerDesign, icon: "paintpalette",
                    choices: Design.allCases.map {
                        Choice(value: $0, label: $0.label, symbol: .icon($0.icon))
                    }, selection: $options.design)
                Setting(
                    title: .developerTitle, icon: "house",
                    choices: HomeTitleStyle.allCases.enumerated().map {
                        Choice(value: $1, label: $1.label, symbol: .text("\($0 + 1)"))
                    }, selection: $options.homeTitle)
                // A preview of the choice.
                HomeTitle(style: options.homeTitle)
            } footer: {
                Text(.developerText).foregroundStyle(Color(.muted))
            }
        }
        .navigationTitle(.developer)
        .navigationBarTitleDisplayMode(.inline)
    }
}

/// The switch shows only the symbol, which gets the text of the label for VoiceOver.
private struct Choice<Value: Hashable> {
    enum Symbol { case icon(String), text(String) }

    let value: Value
    let label: LocalizedStringResource
    let symbol: Symbol
}

/// One row with a small switch. The name of the selected choice is below the title, so the switch needs no text.
private struct Setting<Value: Hashable>: View {
    let title: LocalizedStringResource
    let icon: String
    let choices: [Choice<Value>]
    @Binding var selection: Value

    var body: some View {
        // With large text or many choices, the switch is below the title.
        ViewThatFits(in: .horizontal) {
            if choices.count <= 3 {
                HStack {
                    name
                    Spacer()
                    picker
                }
            }
            VStack(alignment: .leading) {
                name
                picker
            }
        }
    }

    private var name: some View {
        Label {
            VStack(alignment: .leading) {
                Text(title)
                if let selected = choices.first(where: { $0.value == selection }) {
                    Text(selected.label).font(.subheadline).foregroundStyle(Color(.muted))
                }
            }
        } icon: {
            Image(systemName: icon).foregroundStyle(.tint)
        }
        .accessibilityHidden(true)
    }

    private var picker: some View {
        Picker(selection: $selection) {
            ForEach(choices, id: \.value) { choice in
                switch choice.symbol {
                case .icon(let name): Image(systemName: name).accessibilityLabel(Text(choice.label))
                case .text(let text): Text(text).accessibilityLabel(Text(choice.label))
                }
            }
        } label: {
            Text(title)
        }
        .pickerStyle(.segmented)
        .labelsHidden()
        .frame(width: 48 * CGFloat(choices.count))
    }
}
