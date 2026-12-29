package org.berlinvegan.app.places

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.decodeFromJsonElement
import org.berlinvegan.app.LenientJson
import org.berlinvegan.app.Photo

/**
 * The fields of the Berlin-Vegan JSON format that the app uses so far. The full format is specified
 * in https://github.com/Berlin-Vegan/berlin-vegan-data-js.
 */
@Serializable
private class PlaceJson(
    val id: String,
    val name: String,
    val street: String,
    val cityCode: String,
    val city: String,
    val latCoord: Double,
    val longCoord: Double,
    val vegan: Int,
    val tags: List<String> = emptyList(),
    val comment: String? = null,
    val commentEnglish: String? = null,
    val otMon: String? = null,
    val otTue: String? = null,
    val otWed: String? = null,
    val otThu: String? = null,
    val otFri: String? = null,
    val otSat: String? = null,
    val otSun: String? = null,
    val openComment: String? = null,
    val pictures: List<PictureJson>? = null,
    val publicTransport: String? = null,
    val telephone: String? = null,
    val email: String? = null,
    val website: String? = null,
    val reviewURL: String? = null,
    val created: String? = null,
    val seatsIndoor: Int = 0,
    val seatsOutdoor: Int = 0,
    val breakfast: Int = UNKNOWN,
    val brunch: Int = UNKNOWN,
    val catering: Int = UNKNOWN,
    val childChair: Int = UNKNOWN,
    val delivery: Int = UNKNOWN,
    val dog: Int = UNKNOWN,
    val glutenFree: Int = UNKNOWN,
    val handicappedAccessible: Int = UNKNOWN,
    val handicappedAccessibleWc: Int = UNKNOWN,
    val organic: Int = UNKNOWN,
    val wlan: Int = UNKNOWN,
)

@Serializable
private class PictureJson(val url: String, val width: Int, val height: Int)

/** Values of the feature fields. */
private const val NO = 0
private const val YES = 1
private const val UNKNOWN = -1

private val categoriesByTag = mapOf(
    "Restaurant" to PlaceCategory.Restaurant,
    "Cafe" to PlaceCategory.Cafe,
    "Imbiss" to PlaceCategory.SnackBar,
    "Bar" to PlaceCategory.Bar,
    "Eiscafe" to PlaceCategory.IceCream,
    "foods" to PlaceCategory.Groceries,
    "supermarket" to PlaceCategory.Supermarket,
    "toiletries" to PlaceCategory.Toiletries,
    "clothing" to PlaceCategory.Clothing,
    "hairdressers" to PlaceCategory.Hairdresser,
    "sports" to PlaceCategory.Sports,
    "tattoostudio" to PlaceCategory.TattooStudio,
    "accommodation" to PlaceCategory.Accommodation,
)

private const val REVIEW_URL = "https://www.berlin-vegan.de/rezension"

/** Skips a place with a mistake in its data, so all others stay visible. Fails if none can be read. */
fun parsePlaces(text: String, kind: PlaceKind): List<Place> {
    val entries = LenientJson.decodeFromString<JsonArray>(text)
    val places = entries.mapNotNull { entry ->
        try {
            LenientJson.decodeFromJsonElement<PlaceJson>(entry).toPlace(kind)
        } catch (e: IllegalArgumentException) {
            println("Skipping a place: $e")
            null
        }
    }.distinctBy { it.id }
    require(places.isNotEmpty() || entries.isEmpty()) { "None of the ${entries.size} places can be read" }
    return places
}

private fun PlaceJson.toPlace(kind: PlaceKind) = Place(
    id = id,
    kind = kind,
    name = name,
    street = street,
    postalCode = cityCode,
    city = city,
    coordinates = Coordinates(latCoord, longCoord),
    veganStatus = when (vegan) {
        5 -> VeganStatus.FullyVegan
        4 -> VeganStatus.Vegetarian
        2 -> VeganStatus.Omnivore
        else -> throw IllegalArgumentException("Unknown vegan code $vegan for place $id")
    },
    categories = tags.mapNotNull { categoriesByTag[it] }.toSet(),
    descriptionGerman = comment.orNull(),
    descriptionEnglish = commentEnglish.orNull(),
    openingHours = OpeningHours(
        days = listOf(otMon, otTue, otWed, otThu, otFri, otSat, otSun).map { it.orNull()?.toOpeningTime() },
        note = openComment.orNull(),
    ),
    features = features(),
    photos = pictures.orEmpty().map { Photo(it.url, it.width, it.height) },
    publicTransport = publicTransport.orNull(),
    phone = telephone.orNull(),
    email = email.orNull(),
    website = website.orNull(),
    reviewUrl = reviewURL.orNull()?.let { "$REVIEW_URL/$it/" },
    seatsIndoor = seatsIndoor.takeIf { it > 0 },
    seatsOutdoor = seatsOutdoor.takeIf { it > 0 },
    missingFeatures = buildSet {
        if (handicappedAccessible == NO) add(PlaceFeature.WheelchairAccessible)
        if (handicappedAccessibleWc == NO) add(PlaceFeature.AccessibleToilet)
    },
    added = created?.let { LocalDate.Formats.ISO.parseOrNull(it) },
)

private fun PlaceJson.features(): Set<PlaceFeature> = buildSet {
    if (handicappedAccessible == YES) add(PlaceFeature.WheelchairAccessible)
    if (handicappedAccessibleWc == YES) add(PlaceFeature.AccessibleToilet)
    if (seatsOutdoor > 0) add(PlaceFeature.OutdoorSeats)
    if (organic == YES) add(PlaceFeature.Organic)
    if (glutenFree == YES) add(PlaceFeature.GlutenFree)
    if (breakfast == YES) add(PlaceFeature.Breakfast)
    if (brunch == YES) add(PlaceFeature.Brunch)
    if (delivery == YES) add(PlaceFeature.Delivery)
    if (catering == YES) add(PlaceFeature.Catering)
    if (wlan == YES) add(PlaceFeature.Wifi)
    if (dog == YES) add(PlaceFeature.DogsAllowed)
    if (childChair == YES) add(PlaceFeature.HighChair)
}

/** The source uses empty strings for missing values. */
private fun String?.orNull(): String? = this?.trim()?.ifEmpty { null }
