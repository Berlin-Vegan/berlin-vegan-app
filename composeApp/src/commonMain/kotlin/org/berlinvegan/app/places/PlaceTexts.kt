package org.berlinvegan.app.places

import androidx.compose.runtime.Composable
import kotlin.math.roundToInt
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.category_accommodation
import org.berlinvegan.app.resources.category_bar
import org.berlinvegan.app.resources.category_cafe
import org.berlinvegan.app.resources.category_clothing
import org.berlinvegan.app.resources.category_groceries
import org.berlinvegan.app.resources.category_hairdresser
import org.berlinvegan.app.resources.category_ice_cream
import org.berlinvegan.app.resources.category_restaurant
import org.berlinvegan.app.resources.category_snack_bar
import org.berlinvegan.app.resources.category_sports
import org.berlinvegan.app.resources.category_supermarket
import org.berlinvegan.app.resources.category_tattoo_studio
import org.berlinvegan.app.resources.category_toiletries
import org.berlinvegan.app.resources.distance_kilometers
import org.berlinvegan.app.resources.distance_meters
import org.berlinvegan.app.resources.feature_accessible_toilet
import org.berlinvegan.app.resources.feature_breakfast
import org.berlinvegan.app.resources.feature_brunch
import org.berlinvegan.app.resources.feature_catering
import org.berlinvegan.app.resources.feature_delivery
import org.berlinvegan.app.resources.feature_dogs
import org.berlinvegan.app.resources.feature_gluten_free
import org.berlinvegan.app.resources.feature_high_chair
import org.berlinvegan.app.resources.feature_organic
import org.berlinvegan.app.resources.feature_outdoor_seats
import org.berlinvegan.app.resources.feature_wheelchair
import org.berlinvegan.app.resources.feature_wifi
import org.berlinvegan.app.resources.kind_restaurant
import org.berlinvegan.app.resources.status_closed
import org.berlinvegan.app.resources.status_open
import org.berlinvegan.app.resources.status_open_until
import org.berlinvegan.app.resources.status_opens_at
import org.berlinvegan.app.resources.switch_shops
import org.berlinvegan.app.resources.vegan_full
import org.berlinvegan.app.resources.vegan_omnivore
import org.berlinvegan.app.resources.vegan_vegetarian
import org.jetbrains.compose.resources.stringResource

internal val Place.address: String get() = "$street, $postalCode $city"

@Composable
internal fun Place.categoryText(): String =
    categories.map { stringResource(it.label) }.ifEmpty { listOf(stringResource(kind.label)) }.joinToString()

/** Category and vegan status in one line. */
@Composable
internal fun Place.summary(): String = "${categoryText()} · ${stringResource(veganStatus.label)}"

@Composable
internal fun distanceText(meters: Double): String {
    val roundedMeters = (meters / 10).roundToInt() * 10
    if (roundedMeters < 1000) return stringResource(Res.string.distance_meters, roundedMeters)
    val tenths = (meters / 100).roundToInt()
    return stringResource(Res.string.distance_kilometers, tenths / 10, tenths % 10)
}

@Composable
internal fun OpeningStatus.text(): String = when (this) {
    is OpeningStatus.Open ->
        until?.let { stringResource(Res.string.status_open_until, it.toString()) }
            ?: stringResource(Res.string.status_open)
    is OpeningStatus.Closed ->
        opensAt?.let { stringResource(Res.string.status_opens_at, it.toString()) }
            ?: stringResource(Res.string.status_closed)
}

private val PlaceKind.label
    get() = when (this) {
        PlaceKind.Restaurant -> Res.string.kind_restaurant
        PlaceKind.Shop -> Res.string.switch_shops
    }

internal val VeganStatus.label
    get() = when (this) {
        VeganStatus.FullyVegan -> Res.string.vegan_full
        VeganStatus.Vegetarian -> Res.string.vegan_vegetarian
        VeganStatus.Omnivore -> Res.string.vegan_omnivore
    }

internal val PlaceCategory.label
    get() = when (this) {
        PlaceCategory.Restaurant -> Res.string.category_restaurant
        PlaceCategory.Cafe -> Res.string.category_cafe
        PlaceCategory.SnackBar -> Res.string.category_snack_bar
        PlaceCategory.Bar -> Res.string.category_bar
        PlaceCategory.IceCream -> Res.string.category_ice_cream
        PlaceCategory.Groceries -> Res.string.category_groceries
        PlaceCategory.Supermarket -> Res.string.category_supermarket
        PlaceCategory.Toiletries -> Res.string.category_toiletries
        PlaceCategory.Clothing -> Res.string.category_clothing
        PlaceCategory.Hairdresser -> Res.string.category_hairdresser
        PlaceCategory.Sports -> Res.string.category_sports
        PlaceCategory.TattooStudio -> Res.string.category_tattoo_studio
        PlaceCategory.Accommodation -> Res.string.category_accommodation
    }

internal val PlaceFeature.label
    get() = when (this) {
        PlaceFeature.WheelchairAccessible -> Res.string.feature_wheelchair
        PlaceFeature.AccessibleToilet -> Res.string.feature_accessible_toilet
        PlaceFeature.OutdoorSeats -> Res.string.feature_outdoor_seats
        PlaceFeature.Organic -> Res.string.feature_organic
        PlaceFeature.GlutenFree -> Res.string.feature_gluten_free
        PlaceFeature.Breakfast -> Res.string.feature_breakfast
        PlaceFeature.Brunch -> Res.string.feature_brunch
        PlaceFeature.Delivery -> Res.string.feature_delivery
        PlaceFeature.Catering -> Res.string.feature_catering
        PlaceFeature.Wifi -> Res.string.feature_wifi
        PlaceFeature.DogsAllowed -> Res.string.feature_dogs
        PlaceFeature.HighChair -> Res.string.feature_high_chair
    }
