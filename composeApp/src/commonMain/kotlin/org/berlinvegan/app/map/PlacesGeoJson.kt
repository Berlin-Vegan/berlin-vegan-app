package org.berlinvegan.app.map

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.berlinvegan.app.places.Coordinates
import org.berlinvegan.app.places.Place
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position

internal const val PLACE_ID = "id"
internal const val PLACE_NAME = "name"
internal const val PLACE_VEGAN_STATUS = "veganStatus"

internal fun Coordinates.toPosition() = Position(longitude = longitude, latitude = latitude)

/** The data for the map source. It only carries what the map needs to draw and identify a pin. */
internal fun List<Place>.toGeoJson(): FeatureCollection<Point, JsonObject> = FeatureCollection(
    map { place ->
        Feature(
            geometry = Point(place.coordinates.toPosition()),
            properties = buildJsonObject {
                put(PLACE_ID, place.id)
                put(PLACE_NAME, place.name)
                put(PLACE_VEGAN_STATUS, place.veganStatus.name)
            },
        )
    },
)
