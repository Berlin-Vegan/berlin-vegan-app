package org.berlinvegan.app

import android.content.ContextWrapper
import android.database.sqlite.SQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.berlinvegan.app.places.QT_DATABASE
import org.berlinvegan.app.places.favoritesOfOldApps
import org.junit.Assert.assertEquals
import org.junit.Test

class FavoritesOfOldAppsTest {

    private val appContext = InstrumentationRegistry.getInstrumentation().targetContext
    private val directory = File(appContext.cacheDir, UUID.randomUUID().toString())
    private val database = File(directory, QT_DATABASE).apply { parentFile!!.mkdirs() }
    private val context = object : ContextWrapper(appContext) {
        override fun getFilesDir() = directory
    }

    @Test
    fun readsTheDatabaseOfTheQtApp() {
        SQLiteDatabase.openOrCreateDatabase(database, null).use {
            it.execSQL("CREATE TABLE BerlinVegan(favorite_id TEXT)")
            it.execSQL("INSERT INTO BerlinVegan VALUES('a'), ('b'), ('a')")
        }

        assertEquals(setOf("a", "b"), oldFavorites())
    }

    @Test
    fun findsNothingInADamagedDatabase() {
        database.writeText("not a database")

        assertEquals(emptySet<String>(), oldFavorites())
        assertEquals("not a database", database.readText())
    }

    @Test
    fun findsNothingWithoutAnOldApp() = assertEquals(emptySet<String>(), oldFavorites())

    private fun oldFavorites() = runBlocking { context.favoritesOfOldApps() }
}
