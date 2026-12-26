package org.berlinvegan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.ktor.client.HttpClient
import org.berlinvegan.app.articles.ArticlesRepository
import org.berlinvegan.app.events.EventsRepository
import org.berlinvegan.app.places.FavoritesRepository
import org.berlinvegan.app.places.PlacesRepository

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Android backs up favorites. Places, events and articles can be downloaded again.
        val favorites = FavoritesRepository(FileStore(filesDir.path), favoritesOfOldApp())
        val downloads = FileStore(noBackupFilesDir.path)
        val client = HttpClient()
        val places = PlacesRepository(downloads, client)
        val events = EventsRepository(downloads, client)
        val articles = ArticlesRepository(downloads, client)
        setContent {
            App(places, favorites, events, articles)
        }
    }

    /** The app up to version 3 kept the IDs of favorites in its default preferences. */
    private fun favoritesOfOldApp(): Set<String> =
        getSharedPreferences("${packageName}_preferences", MODE_PRIVATE)
            .getStringSet("key_favorites", null).orEmpty().toSet()
}
