import Foundation

public let website = "https://www.berlin-vegan.de"

private let safeSchemes: Set = ["https", "http", "mailto", "tel"]

/// Many people can write into the calendars. So a link must not reach into other apps, or open a file.
public func isSafeLink(_ link: String) -> Bool {
    guard let colon = link.firstIndex(of: ":") else { return false }
    return safeSchemes.contains(link[..<colon].lowercased())
}

/// Opens a place in Apple Maps.
public func mapsLink(to coordinates: Coordinates, name: String) -> URL {
    mapsLink([
        URLQueryItem(name: "ll", value: "\(coordinates.latitude),\(coordinates.longitude)"),
        URLQueryItem(name: "q", value: name),
    ])
}

/// Searches an address in Apple Maps.
public func mapsLink(searching address: String) -> URL {
    mapsLink([URLQueryItem(name: "q", value: address)])
}

private func mapsLink(_ items: [URLQueryItem]) -> URL {
    var components = URLComponents(string: "https://maps.apple.com/")!
    components.queryItems = items
    // A plus sign would arrive as a space.
    components.percentEncodedQuery = components.percentEncodedQuery?.replacing("+", with: "%2B")
    return components.url!
}

/// Drops spaces and brackets, and the "(0)" that must not be dialed after a country code.
public func phoneLink(_ phone: String) -> String {
    let number = phone.trimmedStart().hasPrefix("+") ? phone.replacing("(0)", with: "") : phone
    return "tel:" + number.filter { "0"..."9" ~= $0 || $0 == "+" }
}
