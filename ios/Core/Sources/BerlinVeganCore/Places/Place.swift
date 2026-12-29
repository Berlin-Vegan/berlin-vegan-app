public enum PlaceKind: CaseIterable, Sendable { case restaurant, shop }

public enum VeganStatus: CaseIterable, Sendable { case fullyVegan, vegetarian, omnivore }

public enum PlaceCategory: CaseIterable, Sendable {
    case restaurant, cafe, snackBar, bar, iceCream, groceries, supermarket, toiletries, clothing, hairdresser
    case sports, tattooStudio, accommodation

    /// They make a category findable in German and English.
    var searchWords: String {
        switch self {
        case .restaurant: "restaurant"
        case .cafe: "cafe coffee"
        case .snackBar: "imbiss snack bar"
        case .bar: "bar kneipe"
        case .iceCream: "eiscafe eis ice cream"
        case .groceries: "lebensmittel food groceries"
        case .supermarket: "supermarkt supermarket"
        case .toiletries: "drogerie kosmetik cosmetics toiletries"
        case .clothing: "kleidung schuhe clothing clothes shoes"
        case .hairdresser: "friseur hairdresser"
        case .sports: "sport fitness"
        case .tattooStudio: "tattoo"
        case .accommodation: "hotel unterkunft accommodation"
        }
    }
}

public enum PlaceFeature: CaseIterable, Sendable {
    case wheelchairAccessible, accessibleToilet, outdoorSeats, organic, glutenFree, breakfast, brunch, delivery
    case catering, wifi, dogsAllowed, highChair
}

public struct Place: Identifiable, Hashable, Sendable {
    public let id: String
    public let kind: PlaceKind
    public let name: String
    public let street: String
    public let postalCode: String
    public let city: String
    public let coordinates: Coordinates
    public let veganStatus: VeganStatus
    public let categories: Set<PlaceCategory>
    public let descriptionGerman: String?
    public let descriptionEnglish: String?
    public let openingHours: OpeningHours
    /// Only features that the source confirms. A missing one can also mean "unknown".
    public let features: Set<PlaceFeature>
    /// Features that the place does not have for sure, but only those that matter before a visit.
    public let missingFeatures: Set<PlaceFeature>
    public let photos: [Photo]
    public let publicTransport: String?
    public let phone: String?
    public let email: String?
    public let website: String?
    public let reviewURL: String?
    /// The day it was added to the list. Only restaurants have one.
    public let added: LocalDate?
    /// Nil if the source does not name a number.
    public let seatsIndoor: Int?
    public let seatsOutdoor: Int?

    /// Everything that the search looks at. It is ready before the user types, because there are many places.
    private let searchText: String

    init(
        id: String,
        kind: PlaceKind,
        name: String,
        street: String,
        postalCode: String,
        city: String,
        coordinates: Coordinates,
        veganStatus: VeganStatus,
        categories: Set<PlaceCategory> = [],
        descriptionGerman: String? = nil,
        descriptionEnglish: String? = nil,
        openingHours: OpeningHours = OpeningHours(),
        features: Set<PlaceFeature> = [],
        missingFeatures: Set<PlaceFeature> = [],
        photos: [Photo] = [],
        publicTransport: String? = nil,
        phone: String? = nil,
        email: String? = nil,
        website: String? = nil,
        reviewURL: String? = nil,
        added: LocalDate? = nil,
        seatsIndoor: Int? = nil,
        seatsOutdoor: Int? = nil
    ) {
        self.id = id
        self.kind = kind
        self.name = name
        self.street = street
        self.postalCode = postalCode
        self.city = city
        self.coordinates = coordinates
        self.veganStatus = veganStatus
        self.categories = categories
        self.descriptionGerman = descriptionGerman
        self.descriptionEnglish = descriptionEnglish
        self.openingHours = openingHours
        self.features = features
        self.missingFeatures = missingFeatures
        self.photos = photos
        self.publicTransport = publicTransport
        self.phone = phone
        self.email = email
        self.website = website
        self.reviewURL = reviewURL
        self.added = added
        self.seatsIndoor = seatsIndoor
        self.seatsOutdoor = seatsOutdoor
        let texts = [name, street, postalCode, city, descriptionGerman, descriptionEnglish, publicTransport]
        // A fixed order, because equal places have to have equal texts.
        let words = PlaceCategory.allCases.filter(categories.contains).map(\.searchWords)
        searchText = (texts.compactMap(\.self) + words).joined(separator: "\n").simplified()
    }

    /// True if every word of `query` is in the name, address, category, description or directions.
    public func matches(_ query: String) -> Bool { searchText.containsWords(query) }

    /// True for the first six months after the place was added.
    public func isNew(on today: LocalDate) -> Bool {
        added.map { $0 > today.adding(.month, -6) } ?? false
    }
}
