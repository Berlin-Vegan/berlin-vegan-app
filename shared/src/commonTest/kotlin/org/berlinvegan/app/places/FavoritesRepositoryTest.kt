package org.berlinvegan.app.places

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.berlinvegan.app.temporaryFileStore

class FavoritesRepositoryTest {

    private val files = temporaryFileStore()

    @Test
    fun usesFavoritesOfTheOldAppUntilTheFirstChange() = runTest {
        val repository = FavoritesRepository(files, previousFavorites = { setOf("old") })
        assertEquals(setOf("old"), repository.load())

        repository.save("old", isFavorite = false)

        assertEquals(emptySet(), FavoritesRepository(files, previousFavorites = { setOf("old") }).load())
    }

    @Test
    fun startsEmptyIfTheFileIsBroken() = runTest {
        files.write("favorites.json", "[\"a\"")

        assertEquals(emptySet(), FavoritesRepository(files).load())
    }
}
