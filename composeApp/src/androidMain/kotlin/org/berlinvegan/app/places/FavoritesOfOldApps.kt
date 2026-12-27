package org.berlinvegan.app.places

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.berlinvegan.app.ignoringErrors

/** Qt names the file after the MD5 hash of the database name "BerlinVeganDB". */
internal const val QT_DATABASE = "QML/OfflineStorage/Databases/a8549d5a3c6d3773f50b581a528f7587.sqlite"

/** The IDs of the favorites that earlier versions of the app left on the device. */
internal suspend fun Context.favoritesOfOldApps(): Set<String> = withContext(Dispatchers.IO) {
    favoritesOfJavaApp() + ignoringErrors("Reading the favorites of the Qt app") { favoritesOfQtApp() }.orEmpty()
}

/** Version 2 kept them in its default preferences. */
private fun Context.favoritesOfJavaApp(): Set<String> =
    getSharedPreferences("${packageName}_preferences", Context.MODE_PRIVATE)
        .getStringSet("key_favorites", null).orEmpty().toSet()

/** Version 3 kept them in a database. */
private fun Context.favoritesOfQtApp(): Set<String> {
    val file = File(filesDir, QT_DATABASE)
    if (!file.exists()) return emptySet()
    // Writable, so that SQLite can finish a change that the old app did not. Without the last
    // argument, Android would delete a damaged file.
    val database = SQLiteDatabase.openDatabase(
        file.path,
        null,
        SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
    ) {}
    return database.use {
        it.rawQuery("SELECT favorite_id FROM BerlinVegan WHERE favorite_id IS NOT NULL", null).use { rows ->
            buildSet { while (rows.moveToNext()) add(rows.getString(0)) }
        }
    }
}
