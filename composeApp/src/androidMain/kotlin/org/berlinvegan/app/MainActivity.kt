package org.berlinvegan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import org.berlinvegan.app.places.FavoritesRepository
import org.berlinvegan.app.places.PlacesRepository

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Android backs up favorites. The places can be downloaded again.
        val favorites = FavoritesRepository(FileStore(filesDir.path), favoritesOfOldApp())
        val places = PlacesRepository(FileStore(noBackupFilesDir.path))
        setContent {
            App(places, favorites)
        }
    }

    /** The app up to version 3 kept the IDs of favorites in its default preferences. */
    private fun favoritesOfOldApp(): Set<String> =
        getSharedPreferences("${packageName}_preferences", MODE_PRIVATE)
            .getStringSet("key_favorites", null).orEmpty().toSet()
}
