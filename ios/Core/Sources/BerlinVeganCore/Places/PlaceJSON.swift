import Foundation

/// The fields of the Berlin-Vegan JSON format that the app uses so far. The full format is specified
/// in https://github.com/Berlin-Vegan/berlin-vegan-data-js.
private struct PlaceJSON: Decodable {
    struct Picture: Decodable {
        let url: String
        let width: Int
        let height: Int
    }

    let id: String
    let name: String
    let street: String
    let cityCode: String
    let city: String
    let latCoord: Double
    let longCoord: Double
    let vegan: Int
    let tags: [String]?
    let comment: String?
    let commentEnglish: String?
    let otMon: String?
    let otTue: String?
    let otWed: String?
    let otThu: String?
    let otFri: String?
    let otSat: String?
    let otSun: String?
    let openComment: String?
    let pictures: [Picture]?
    let publicTransport: String?
    let telephone: String?
    let email: String?
    let website: String?
    let reviewURL: String?
    let created: String?
    let seatsIndoor: Int?
    let seatsOutdoor: Int?
    // 1 means yes, 0 means no and -1 means unknown.
    let breakfast: Int?
    let brunch: Int?
    let catering: Int?
    let childChair: Int?
    let delivery: Int?
    let dog: Int?
    let glutenFree: Int?
    let handicappedAccessible: Int?
    let handicappedAccessibleWc: Int?
    let organic: Int?
    let wlan: Int?
}

/// Decodes to nil instead of failing, so one mistake does not spoil the whole list.
private struct Lenient<Value: Decodable>: Decodable {
    let value: Value?

    init(from decoder: any Decoder) throws {
        value = ignoringErrors("Reading an entry") { try Value(from: decoder) }
    }
}

private let categoriesByTag: [String: PlaceCategory] = [
    "Restaurant": .restaurant,
    "Cafe": .cafe,
    "Imbiss": .snackBar,
    "Bar": .bar,
    "Eiscafe": .iceCream,
    "foods": .groceries,
    "supermarket": .supermarket,
    "toiletries": .toiletries,
    "clothing": .clothing,
    "hairdressers": .hairdresser,
    "sports": .sports,
    "tattoostudio": .tattooStudio,
    "accommodation": .accommodation,
]

/// Skips a place with a mistake in its data, so all others stay visible. Fails if none can be read.
func parsePlaces(_ data: Data, kind: PlaceKind) throws -> [Place] {
    let entries = try JSONDecoder().decode([Lenient<PlaceJSON>].self, from: data)
    let places = entries.compactMap { entry in
        entry.value.flatMap { json in ignoringErrors("Reading place \(json.id)") { try json.place(kind) } }
    }.distinct(by: \.id)
    if places.isEmpty, !entries.isEmpty { throw AppError("None of the \(entries.count) places can be read") }
    return places
}

extension PlaceJSON {
    fileprivate func place(_ kind: PlaceKind) throws -> Place {
        Place(
            id: id,
            kind: kind,
            name: name,
            street: street,
            postalCode: cityCode,
            city: city,
            coordinates: Coordinates(latitude: latCoord, longitude: longCoord),
            veganStatus: try veganStatus(),
            categories: Set((tags ?? []).compactMap { categoriesByTag[$0] }),
            descriptionGerman: comment.value,
            descriptionEnglish: commentEnglish.value,
            openingHours: OpeningHours(
                days: try [otMon, otTue, otWed, otThu, otFri, otSat, otSun].map(openingTime),
                note: openComment.value
            ),
            features: features(),
            missingFeatures: missingFeatures(),
            photos: (pictures ?? []).map { Photo(url: $0.url, width: $0.width, height: $0.height) },
            publicTransport: publicTransport.value,
            phone: telephone.value,
            email: email.value,
            website: website.value,
            reviewURL: reviewURL.value.map { "https://www.berlin-vegan.de/rezension/\($0)/" },
            added: created.flatMap(LocalDate.init(iso:)),
            seatsIndoor: seatsIndoor.flatMap { $0 > 0 ? $0 : nil },
            seatsOutdoor: seatsOutdoor.flatMap { $0 > 0 ? $0 : nil }
        )
    }

    private func veganStatus() throws -> VeganStatus {
        switch vegan {
        case 5: .fullyVegan
        case 4: .vegetarian
        case 2: .omnivore
        default: throw AppError("Unknown vegan code \(vegan)")
        }
    }

    private func openingTime(_ text: String?) throws -> OpeningTime? {
        guard let text = text.value else { return nil }
        guard let time = OpeningTime(text) else { throw AppError("Not an opening time: \(text)") }
        return time
    }

    private func features() -> Set<PlaceFeature> {
        let values: [PlaceFeature: Int?] = [
            .wheelchairAccessible: handicappedAccessible,
            .accessibleToilet: handicappedAccessibleWc,
            .organic: organic,
            .glutenFree: glutenFree,
            .breakfast: breakfast,
            .brunch: brunch,
            .delivery: delivery,
            .catering: catering,
            .wifi: wlan,
            .dogsAllowed: dog,
            .highChair: childChair,
        ]
        var features = Set(values.filter { $0.value == 1 }.keys)
        if let seatsOutdoor, seatsOutdoor > 0 { features.insert(.outdoorSeats) }
        return features
    }

    private func missingFeatures() -> Set<PlaceFeature> {
        var missing: Set<PlaceFeature> = []
        if handicappedAccessible == 0 { missing.insert(.wheelchairAccessible) }
        if handicappedAccessibleWc == 0 { missing.insert(.accessibleToilet) }
        return missing
    }
}

extension String? {
    /// The source uses empty strings for missing values.
    fileprivate var value: String? { self?.trimmed().nilIfEmpty }
}
