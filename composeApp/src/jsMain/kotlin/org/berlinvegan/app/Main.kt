package org.berlinvegan.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.window.ComposeViewport
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import org.berlinvegan.app.articles.ArticlesRepository
import org.berlinvegan.app.events.EventsRepository
import org.berlinvegan.app.places.FavoritesRepository
import org.berlinvegan.app.places.PlacesRepository
import org.jetbrains.skiko.wasm.onWasmReady
import org.maplibre.compose.browser.installMaplibreCompose

/** The element of index.html that has the size of a phone. Everything the app shows stays inside it. */
private const val FRAME_ID = "app"

@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoilApi::class)
fun main() {
    treatMouseAsFinger()
    onWasmReady {
        // The map draws into the same canvas as the app, so this must run before Compose creates it.
        installMaplibreCompose()
        val files = BrowserStore("berlin-vegan-app/")
        val client = browserHttpClient()
        val places = PlacesRepository(files, client)
        val favorites = FavoritesRepository(files)
        val events = EventsRepository(files, client)
        val articles = ArticlesRepository(files, client)
        ComposeViewport(
            viewportContainerId = FRAME_ID,
            // Otherwise the app would load missing fonts from Google.
            configure = { fontFallbackUrl = null },
        ) {
            setSingletonImageLoaderFactory { context ->
                ImageLoader.Builder(context).components { add(KtorNetworkFetcherFactory(client)) }.build()
            }
            BrowserBackHandler()
            val browser = LocalUriHandler.current
            CompositionLocalProvider(LocalUriHandler provides remember(browser) { MapLinks(browser) }) {
                App(
                    placesRepository = places,
                    favoritesRepository = favorites,
                    eventsRepository = events,
                    articlesRepository = articles,
                    searchFiles = files,
                    version = "4 (web preview)",
                )
            }
        }
    }
}
