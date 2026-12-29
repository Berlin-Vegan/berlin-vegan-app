import BerlinVeganCore
import SwiftUI

extension Place {
    var address: String { "\(street), \(postalCode) \(city)" }

    var categoryText: String {
        let labels = PlaceCategory.allCases.filter(categories.contains).map(\.label)
        return (labels.isEmpty ? [kind.label] : labels).map { String(localized: $0) }.joined(separator: ", ")
    }

    /// Category and vegan status in one line.
    var summary: String { "\(categoryText) · \(String(localized: veganStatus.label))" }

    /// In the language of the app, or in the other one if it is missing.
    var description: String? {
        Bundle.main.preferredLocalizations.first == "de"
            ? descriptionGerman ?? descriptionEnglish
            : descriptionEnglish ?? descriptionGerman
    }
}

func distanceText(_ meters: Double) -> String {
    let rounded = Int((meters / 10).rounded()) * 10
    if rounded < 1000 { return String(localized: .distanceMeters(rounded)) }
    let tenths = Int((meters / 100).rounded())
    return String(localized: .distanceKilometers(tenths / 10, tenths % 10))
}

extension OpeningStatus {
    var text: LocalizedStringResource {
        switch self {
        case .open(let until?): .statusOpenUntil("\(until)")
        case .open: .statusOpen
        case .closed(let opensAt?): .statusOpensAt("\(opensAt)")
        case .closed: .statusClosed
        }
    }
}

extension PlaceKind {
    var label: LocalizedStringResource { self == .restaurant ? .kindRestaurant : .switchShops }
    var switchLabel: LocalizedStringResource { self == .restaurant ? .switchRestaurants : .switchShops }
}

extension VeganStatus {
    var label: LocalizedStringResource {
        switch self {
        case .fullyVegan: .veganFull
        case .vegetarian: .veganVegetarian
        case .omnivore: .veganOmnivore
        }
    }
}

extension PlaceCategory {
    var label: LocalizedStringResource {
        switch self {
        case .restaurant: .categoryRestaurant
        case .cafe: .categoryCafe
        case .snackBar: .categorySnackBar
        case .bar: .categoryBar
        case .iceCream: .categoryIceCream
        case .groceries: .categoryGroceries
        case .supermarket: .categorySupermarket
        case .toiletries: .categoryToiletries
        case .clothing: .categoryClothing
        case .hairdresser: .categoryHairdresser
        case .sports: .categorySports
        case .tattooStudio: .categoryTattooStudio
        case .accommodation: .categoryAccommodation
        }
    }
}

extension PlaceFeature {
    var label: LocalizedStringResource {
        switch self {
        case .wheelchairAccessible: .featureWheelchair
        case .accessibleToilet: .featureAccessibleToilet
        case .outdoorSeats: .featureOutdoorSeats
        case .organic: .featureOrganic
        case .glutenFree: .featureGlutenFree
        case .breakfast: .featureBreakfast
        case .brunch: .featureBrunch
        case .delivery: .featureDelivery
        case .catering: .featureCatering
        case .wifi: .featureWifi
        case .dogsAllowed: .featureDogs
        case .highChair: .featureHighChair
        }
    }
}
