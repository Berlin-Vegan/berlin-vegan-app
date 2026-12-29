/// The places and everything that decides which of them are visible.
public struct PlacesState: Sendable {
    public var places: [Place] = []
    public var favorites: Set<String> = []
    public var kind = PlaceKind.restaurant {
        didSet { if kind != oldValue { filter = filter.forOtherKind() } }
    }
    public var filter = PlaceFilter()

    private var placesOfKind: [Place] { places.filter { $0.kind == kind } }

    /// The choices that make sense for the current `kind`, the most common category first.
    public var categories: [PlaceCategory] {
        let counts = Dictionary(placesOfKind.flatMap(\.categories).map { ($0, 1) }, uniquingKeysWith: +)
        return PlaceCategory.allCases.filter { counts[$0] != nil }.sorted { -counts[$0]! }
    }

    public var veganStatuses: [VeganStatus] {
        let known = Set(placesOfKind.map(\.veganStatus))
        return VeganStatus.allCases.filter(known.contains)
    }

    public var features: [PlaceFeature] {
        let known = Set(placesOfKind.flatMap(\.features))
        return PlaceFeature.allCases.filter(known.contains)
    }

    /// False for shops, because the source does not say when they were added.
    public func hasNewPlaces(on today: LocalDate) -> Bool {
        placesOfKind.contains { $0.isNew(on: today) }
    }

    /// The places of the current `kind` that match the filter and the search.
    public func visiblePlaces(query: String, now: LocalDateTime) -> [Place] {
        placesOfKind.filter { filter.matches($0, favorites: favorites, now: now) && $0.matches(query) }
    }
}
