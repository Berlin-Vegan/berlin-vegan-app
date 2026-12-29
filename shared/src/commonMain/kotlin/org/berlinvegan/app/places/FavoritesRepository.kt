package org.berlinvegan.app.places

import org.berlinvegan.app.FileStore
import org.berlinvegan.app.readJson
import org.berlinvegan.app.writeJson

private const val FILE_NAME = "favorites.json"

/**
 * Keeps the IDs of the favorite places on the device.
 *
 * @param previousFavorites Reads the favorites from old versions of the app. They count until this one saves its own.
 */
class FavoritesRepository(
    private val files: FileStore,
    private val previousFavorites: suspend () -> Set<String> = { emptySet() },
) {

    suspend fun load(): Set<String> = files.readJson(FILE_NAME) ?: previousFavorites()

    /** Changes only this place, because the app can be open in two tabs of a browser. */
    suspend fun save(placeId: String, isFavorite: Boolean) {
        val stored = load()
        files.writeJson(FILE_NAME, if (isFavorite) stored + placeId else stored - placeId)
    }
}
