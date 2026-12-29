private let fileName = "favorites.json"

/// Keeps the IDs of the favorite places on the device.
public actor FavoritesRepository {
    private let files: FileStore
    private let previousFavorites: @Sendable () -> Set<String>

    /// `previousFavorites` reads the favorites from old versions of the app. They count until this one saves its own.
    public init(files: FileStore, previousFavorites: @escaping @Sendable () -> Set<String> = { [] }) {
        self.files = files
        self.previousFavorites = previousFavorites
    }

    public func load() -> Set<String> {
        files.readJSON(fileName) ?? previousFavorites()
    }

    public func save(_ placeID: String, isFavorite: Bool) throws {
        var favorites = load()
        if isFavorite { favorites.insert(placeID) } else { favorites.remove(placeID) }
        try files.writeJSON(fileName, favorites)
    }
}
