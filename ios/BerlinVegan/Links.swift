import BerlinVeganCore
import SwiftUI

/// The version of the app with the number of the build.
let appVersion: String = {
    let info = Bundle.main.infoDictionary ?? [:]
    return "\(info["CFBundleShortVersionString"] ?? "") (\(info["CFBundleVersion"] ?? ""))"
}()

/// For example "iOS 26.3", or "iPadOS 26.3" on an iPad.
private var systemVersion: String { "\(UIDevice.current.systemName) \(UIDevice.current.systemVersion)" }

/// Pages of the website and email addresses that it names for this purpose.
enum WebLink {
    case cityMap, googleMaps, reportPlace, reportEvent, joinTeam, donate, contact, feedback

    var url: URL {
        let address =
            switch self {
            case .cityMap: "\(website)/essen-und-trinken/berlin-vegan-stadtplan/"
            case .googleMaps: "\(website)/berlin-vegan-liste-fuer-google-maps/"
            case .reportPlace: "https://data.berlin-vegan.de/gastro-submit/"
            case .reportEvent: "mailto:termine@berlin-vegan.de"
            case .joinTeam: "\(website)/team/mitmachen/"
            case .donate: "\(website)/team/spenden-an-berlin-vegan/"
            case .contact: "\(website)/team/kontakt/"
            case .feedback: feedbackLink(version: appVersion, system: systemVersion)
            }
        return URL(string: address)!
    }

    var label: LocalizedStringResource {
        switch self {
        case .cityMap: .linkCityMap
        case .googleMaps: .linkGoogleMaps
        case .reportPlace: .linkReportPlace
        case .reportEvent: .linkReportEvent
        case .joinTeam: .linkJoinTeam
        case .donate: .donate
        case .contact: .linkContact
        case .feedback: .linkFeedback
        }
    }

    var icon: String {
        switch self {
        case .cityMap: "map"
        case .googleMaps: "mappin.and.ellipse"
        case .reportPlace: "mappin.circle"
        case .reportEvent: "calendar.badge.plus"
        case .joinTeam: "person.2"
        case .donate: "gift"
        case .contact: "person.crop.rectangle"
        case .feedback: "bubble.left.and.text.bubble.right"
        }
    }
}

/// A row that leaves the app. The icon at the end says whether it opens a website or the email app.
struct LinkRow: View {
    let link: WebLink

    var body: some View {
        Link(destination: link.url) {
            HStack {
                Label {
                    Text(link.label).foregroundStyle(Color.primary)
                } icon: {
                    Image(systemName: link.icon)
                }
                Spacer()
                let isEmail = link.url.scheme == "mailto"
                Image(systemName: isEmail ? "envelope" : "arrow.up.right")
                    .font(.footnote.weight(.semibold))
                    .foregroundStyle(Color(.secondaryLabel))
                    .accessibilityLabel(.opensEmailApp)
                    .accessibilityHidden(!isEmail)
            }
        }
    }
}
