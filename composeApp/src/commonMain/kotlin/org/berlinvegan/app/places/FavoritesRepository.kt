package org.berlinvegan.app.places

import kotlinx.serialization.json.Json
import org.berlinvegan.app.FileStore
import org.berlinvegan.app.ignoringErrors

private const val FILE_NAME = "favorites.json"

/**
 * Keeps the IDs of the favorite places on the device.
 *
 * @param previousFavorites Favorites from the old app. They count until this app saves its own.
 */
class FavoritesRepository(private val files: FileStore, private val previousFavorites: Set<String> = emptySet()) {

    suspend fun load(): Set<String> = ignoringErrors("Reading favorites") {
        files.read(FILE_NAME)?.let { Json.decodeFromString<Set<String>>(it) }
    } ?: previousFavorites

    suspend fun save(placeIds: Set<String>) = files.write(FILE_NAME, Json.encodeToString(placeIds))
}
