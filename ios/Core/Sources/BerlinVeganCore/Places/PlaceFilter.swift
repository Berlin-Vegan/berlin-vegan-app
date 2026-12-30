/// What the user has chosen above the map and the list. An empty set means no restriction.
public struct PlaceFilter: Hashable, Sendable {
    public var favoritesOnly = false
    public var openNow = false
    public var newOnly = false
    /// A place needs one of these.
    public var categories: Set<PlaceCategory> = []
    /// A place needs one of these.
    public var veganStatuses: Set<VeganStatus> = []
    /// A place needs all of these.
    public var features: Set<PlaceFeature> = []

    /// Restaurants and shops have different options. Only two exist for both.
    func forOtherKind() -> PlaceFilter {
        var filter = PlaceFilter()
        filter.favoritesOnly = favoritesOnly
        filter.openNow = openNow
        return filter
    }

    /// The number of options that are set in the filter sheet. The others are above the map.
    public var sheetCount: Int { veganStatuses.count + features.count }

    public mutating func clearSheet() {
        veganStatuses = []
        features = []
    }

    public func matches(_ place: Place, favorites: Set<String>, now: LocalDateTime) -> Bool {
        (!favoritesOnly || favorites.contains(place.id)) &&
            (!openNow || place.openingHours.isOpen(at: now)) &&
            (!newOnly || place.isNew(on: now.date)) &&
            (categories.isEmpty || !categories.isDisjoint(with: place.categories)) &&
            (veganStatuses.isEmpty || veganStatuses.contains(place.veganStatus)) &&
            features.isSubset(of: place.features)
    }
}

extension Set {
    /// Lets a switch add and remove one element.
    public subscript(contains element: Element) -> Bool {
        get { contains(element) }
        set { if newValue { insert(element) } else { remove(element) } }
    }
}
