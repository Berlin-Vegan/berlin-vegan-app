import Observation

/// Loads the places and the favorites and keeps them for the UI.
@MainActor
@Observable
public final class PlacesModel {
    public private(set) var state = PlacesState()
    public private(set) var loadState = LoadState.loading
    public var query = ""

    /// The places that are selected on the map. These are several if they share one address.
    public var selection: [Place.ID] = []

    @ObservationIgnored private var hasReadStored = false
    @ObservationIgnored private var isLoading = false
    @ObservationIgnored private var saving: Task<Void, Never>?
    private let repository: PlacesRepository
    private let favoritesRepository: FavoritesRepository

    public init(repository: PlacesRepository, favorites: FavoritesRepository) {
        self.repository = repository
        favoritesRepository = favorites
    }

    public var kind: PlaceKind {
        get { state.kind }
        set {
            guard newValue != state.kind else { return }
            state.kind = newValue
            selection = []
        }
    }

    public var filter: PlaceFilter {
        get { state.filter }
        set { state.filter = newValue }
    }

    /// Shows the stored places first, then looks for changes on the server.
    public func load() async {
        guard !isLoading else { return }
        isLoading = true
        defer { isLoading = false }

        if !hasReadStored {
            hasReadStored = true
            // The favorites first: as soon as places are visible, the user can change them.
            state.favorites = await favoritesRepository.load()
            state.places = await repository.storedPlaces() ?? []
        }
        loadState = .loading
        let repository = repository
        if let places = await awaitIgnoringErrors("Loading places", { try await repository.loadPlaces() }) {
            state.places = places
            loadState = .ready
        } else {
            loadState = .failed
        }
    }

    public func place(_ id: Place.ID) -> Place? { state.places.first { $0.id == id } }

    public func isFavorite(_ id: Place.ID) -> Bool { state.favorites.contains(id) }

    public func toggleFavorite(_ id: Place.ID) {
        state.favorites[contains: id].toggle()
        let isFavorite = isFavorite(id)
        let repository = favoritesRepository
        // One at a time, so the last change wins.
        saving = Task { [saving] in
            await saving?.value
            await awaitIgnoringErrors("Saving favorites") { try await repository.save(id, isFavorite: isFavorite) }
        }
    }

    /// Returns when all changes are on the device.
    func waitUntilSaved() async { await saving?.value }

    public func resetSearch() {
        query = ""
        filter = PlaceFilter()
    }
}
