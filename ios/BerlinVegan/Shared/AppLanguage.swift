import SwiftUI

enum Language: CaseIterable {
    case system, german, english

    var label: LocalizedStringResource {
        switch self {
        case .system: .developerLanguageSystem
        case .german: .developerLanguageGerman
        case .english: .developerLanguageEnglish
        }
    }

    /// Nil for the language of the system.
    var code: String? {
        switch self {
        case .system: nil
        case .german: "de"
        case .english: "en"
        }
    }
}

/// The language of the app, which only the developer options change. Views that read it are drawn again after a change.
@Observable
final class AppLanguage {
    static let shared = AppLanguage()

    var language = Language.system

    var locale: Locale { language.code.map(Locale.init(identifier:)) ?? .autoupdatingCurrent }

    /// The code of the language that the app shows, for example "de".
    var code: String? { language.code ?? Bundle.main.preferredLocalizations.first }
}

extension String {
    /// Use this instead of `String(localized:)`, which only knows the language of the system.
    init(inAppLanguage text: LocalizedStringResource) {
        var text = text
        if AppLanguage.shared.language != .system { text.locale = AppLanguage.shared.locale }
        self.init(localized: text)
    }
}
