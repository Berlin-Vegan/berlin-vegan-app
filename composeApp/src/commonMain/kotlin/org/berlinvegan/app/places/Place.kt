package org.berlinvegan.app.places

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.berlinvegan.app.Photo
import org.berlinvegan.app.simplified

enum class PlaceKind { Restaurant, Shop }

enum class VeganStatus { FullyVegan, Vegetarian, Omnivore }

/** The [searchWords] make a category findable in German and English. */
enum class PlaceCategory(val searchWords: String) {
    Restaurant("restaurant"),
    Cafe("cafe coffee"),
    SnackBar("imbiss snack bar"),
    Bar("bar kneipe"),
    IceCream("eiscafe eis ice cream"),
    Groceries("lebensmittel food groceries"),
    Supermarket("supermarkt supermarket"),
    Toiletries("drogerie kosmetik cosmetics toiletries"),
    Clothing("kleidung schuhe clothing clothes shoes"),
    Hairdresser("friseur hairdresser"),
    Sports("sport fitness"),
    TattooStudio("tattoo"),
    Accommodation("hotel unterkunft accommodation"),
}

enum class PlaceFeature {
    WheelchairAccessible,
    AccessibleToilet,
    OutdoorSeats,
    Organic,
    GlutenFree,
    Breakfast,
    Brunch,
    Delivery,
    Catering,
    Wifi,
    DogsAllowed,
    HighChair,
}

data class Place(
    val id: String,
    val kind: PlaceKind,
    val name: String,
    val street: String,
    val postalCode: String,
    val city: String,
    val coordinates: Coordinates,
    val veganStatus: VeganStatus,
    val categories: Set<PlaceCategory> = emptySet(),
    val descriptionGerman: String? = null,
    val descriptionEnglish: String? = null,
    val openingHours: OpeningHours = OpeningHours(),
    /** Only features that the source confirms. A missing one can also mean "unknown". */
    val features: Set<PlaceFeature> = emptySet(),
    /** Features that the place does not have for sure, but only those that matter before a visit. */
    val missingFeatures: Set<PlaceFeature> = emptySet(),
    val photos: List<Photo> = emptyList(),
    val publicTransport: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val website: String? = null,
    val reviewUrl: String? = null,
    /** The day it was added to the list. Only restaurants have one. */
    val added: LocalDate? = null,
    /** Null if the source does not name a number. */
    val seatsIndoor: Int? = null,
    val seatsOutdoor: Int? = null,
) {
    /** Everything that the search looks at, see [matchesQuery]. */
    internal val searchText: String by lazy {
        val words = listOf(name, street, postalCode, city, descriptionGerman, descriptionEnglish, publicTransport)
        (words.filterNotNull() + categories.map { it.searchWords }).joinToString("\n").simplified()
    }
}

/** True for the first six months after the place was added. */
internal fun Place.isNew(today: LocalDate): Boolean = added != null && added > today.minus(DatePeriod(months = 6))
