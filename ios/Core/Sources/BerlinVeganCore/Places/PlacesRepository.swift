import Foundation

private let dataURL = "\(website)/app/data"

/// Loads the places and keeps a copy in `files`, so the app also works without a connection.
public actor PlacesRepository {
    private struct Copy {
        let lastModified: String
        let places: [Place]
    }

    private let files: FileStore
    private let client: HTTPClient

    /// What the files contain, so each one is read and parsed only once.
    private var copies: [PlaceKind: Copy] = [:]

    public init(files: FileStore, client: HTTPClient) {
        self.files = files
        self.client = client
    }

    /// The places from the last successful download. Nil if a file is missing.
    public func storedPlaces() -> [Place]? {
        let places = PlaceKind.allCases.compactMap { copy(of: $0)?.places }
        return places.count == PlaceKind.allCases.count ? places.flatMap(\.self) : nil
    }

    /// Downloads what has changed. Fails as a whole if one of the two requests fails.
    public func loadPlaces() async throws -> [Place] {
        async let restaurants = load(.restaurant)
        async let shops = load(.shop)
        return try await restaurants + shops
    }

    private func load(_ kind: PlaceKind) async throws -> [Place] {
        let copy = copy(of: kind)
        // The server ignores its own ETag for compressed files, but it respects the date.
        let headers = copy.map { ["If-Modified-Since": $0.lastModified] } ?? [:]
        let response = try await client.send("\(dataURL)/\(kind.fileName)", headers: headers)
        if let copy, response.http.statusCode == 304 { return copy.places }
        try response.http.checkSuccess()

        let places = try parsePlaces(response.data, kind: kind)
        if let lastModified = response.http.value(forHTTPHeaderField: "Last-Modified") {
            copies[kind] = Copy(lastModified: lastModified, places: places)
            ignoringErrors("Storing \(kind.fileName)") {
                try files.write(kind.fileName, Data("\(lastModified)\n".utf8) + response.data)
            }
        }
        return places
    }

    /// The first line of a stored file is the date from the server, the rest is the original JSON. If the
    /// file is unusable, the app can still download the places.
    private func copy(of kind: PlaceKind) -> Copy? {
        if let copy = copies[kind] { return copy }
        let copy = ignoringErrors("Reading \(kind.fileName)") { () -> Copy? in
            guard let (lastModified, json) = try files.read(kind.fileName)?.splitFirstLine() else { return nil }
            return Copy(lastModified: lastModified, places: try parsePlaces(json, kind: kind))
        }
        copies[kind] = copy
        return copy
    }
}

extension Data {
    /// The first line as text and everything after it.
    func splitFirstLine() -> (String, Data)? {
        guard let end = firstIndex(of: UInt8(ascii: "\n")) else { return nil }
        return (String(decoding: self[..<end], as: UTF8.self), Data(self[(end + 1)...]))
    }
}

extension PlaceKind {
    fileprivate var fileName: String {
        switch self {
        case .restaurant: "GastroLocations.json"
        case .shop: "ShoppingLocations.json"
        }
    }
}
