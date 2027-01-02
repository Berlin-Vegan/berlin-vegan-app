import Foundation

public let website = "https://www.berlin-vegan.de"

private let safeSchemes: Set = ["https", "http", "mailto", "tel"]

/// Many people can write into the calendars. So a link must not reach into other apps, or open a file.
public func isSafeLink(_ link: String) -> Bool {
    guard let colon = link.firstIndex(of: ":") else { return false }
    return safeSchemes.contains(link[..<colon].lowercased())
}

/// The address of a `link` from the data, or nil if it is not safe to open.
public func safeURL(_ link: String) -> URL? { isSafeLink(link) ? URL(string: link) : nil }

/// The same way in an app and in the browser.
public struct RouteLink: Equatable, Sendable {
    public let app: URL
    /// For an iPhone without a navigation app.
    public let website: URL
}

/// Shows the way to a place in the navigation app that the user has chosen in the settings of iOS, usually Apple Maps.
public func routeLink(to coordinates: Coordinates) -> RouteLink {
    routeLink(to: "\(coordinates.latitude),\(coordinates.longitude)")
}

/// Shows the way to an address in the same app.
public func routeLink(to address: String) -> RouteLink {
    RouteLink(
        app: directions("geo-navigation:///directions", to: address),
        website: directions("https://maps.apple.com/directions", to: address)
    )
}

private func directions(_ base: String, to address: String) -> URL {
    var components = URLComponents(string: base)!
    components.queryItems = [URLQueryItem(name: "destination", value: address)]
    // A plus sign would arrive as a space.
    components.percentEncodedQuery = components.percentEncodedQuery?.replacing("+", with: "%2B")
    return components.url!
}

/// Drops spaces and brackets, and the "(0)" that must not be dialed after a country code.
public func phoneLink(_ phone: String) -> String {
    let number = phone.trimmedStart().hasPrefix("+") ? phone.replacing("(0)", with: "") : phone
    return "tel:" + number.filter { "0"..."9" ~= $0 || $0 == "+" }
}

/// An email to the team with the `version` of the app and the `system` of the device below the space for the text. The
/// user sees both and can delete them.
public func feedbackLink(version: String, system: String) -> String {
    var components = URLComponents(string: "mailto:bvapp@berlin-vegan.de")!
    components.queryItems = [URLQueryItem(name: "body", value: "\r\n\r\nBerlin-Vegan \(version), \(system)")]
    return components.string!
}
