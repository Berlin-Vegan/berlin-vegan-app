package org.berlinvegan.app.places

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

data class Photo(val url: String, val width: Int, val height: Int)

data class Place(
    val id: String,
    val kind: PlaceKind,
    val name: String,
    val street: String,
    val postalCode: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val veganStatus: VeganStatus,
    val categories: Set<PlaceCategory> = emptySet(),
    val descriptionGerman: String? = null,
    val descriptionEnglish: String? = null,
    val openingHours: OpeningHours = OpeningHours(),
    /** Only features that the source confirms. A missing one can also mean "unknown". */
    val features: Set<PlaceFeature> = emptySet(),
    val photos: List<Photo> = emptyList(),
    val publicTransport: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val website: String? = null,
    val reviewUrl: String? = null,
) {
    val coordinates: Coordinates get() = Coordinates(latitude, longitude)

    /** Everything that the search looks at, see [matchesQuery]. */
    internal val searchText: String by lazy {
        val words = listOf(name, street, postalCode, city, descriptionGerman, descriptionEnglish, publicTransport)
        (words.filterNotNull() + categories.map { it.searchWords }).joinToString("\n").simplified()
    }
}
