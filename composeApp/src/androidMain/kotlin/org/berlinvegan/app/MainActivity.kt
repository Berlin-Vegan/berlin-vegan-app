package org.berlinvegan.app

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import coil3.compose.setSingletonImageLoaderFactory
import io.ktor.client.HttpClient
import org.berlinvegan.app.articles.ArticlesRepository
import org.berlinvegan.app.events.EventsRepository
import org.berlinvegan.app.places.FavoritesRepository
import org.berlinvegan.app.places.PlacesRepository
import org.berlinvegan.app.places.favoritesOfOldApps

/** Rather an unfinished screen than one that seems to hang. */
private const val LONGEST_SPLASH_MILLIS = 1000L

/** Every other ID belongs to a build for tests. */
private const val ID_IN_STORE = "org.berlin_vegan.bvapp"

class MainActivity : ComponentActivity() {

    private var isReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Android backs up favorites. Places, events and articles can be downloaded again, searches stay private.
        val favorites = FavoritesRepository(DirectoryStore(filesDir.path), applicationContext::favoritesOfOldApps)
        val localFiles = DirectoryStore(noBackupFilesDir.path)
        val client = HttpClient()
        val places = PlacesRepository(localFiles, client)
        val events = EventsRepository(localFiles, client)
        val articles = ArticlesRepository(localFiles, client)
        val version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        setContent {
            setSingletonImageLoaderFactory(::photoLoader)
            App(
                placesRepository = places,
                favoritesRepository = favorites,
                eventsRepository = events,
                articlesRepository = articles,
                searchFiles = localFiles,
                version = version,
                system = "Android ${Build.VERSION.RELEASE}",
                // Only the app for testers has them.
                hasDeveloperOptions = packageName != ID_IN_STORE,
                onReady = { isReady = true },
                onDesignChange = ::showSystemBars,
            )
        }
        // After a return to the app, any screen can be the first one.
        if (savedInstanceState == null) keepSplashScreen()
    }

    /** Gives the bars of the system symbols that fit the design of the app, which can differ from the system. */
    private fun showSystemBars(isDark: Boolean) {
        val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    /** Keeps the splash screen until the stored data is ready, so that the parts do not appear one by one. */
    private fun keepSplashScreen() {
        val content = findViewById<View>(android.R.id.content)
        val end = SystemClock.uptimeMillis() + LONGEST_SPLASH_MILLIS
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                val isOver = isReady || SystemClock.uptimeMillis() >= end
                if (isOver) content.viewTreeObserver.removeOnPreDrawListener(this)
                return isOver
            }
        })
    }
}
