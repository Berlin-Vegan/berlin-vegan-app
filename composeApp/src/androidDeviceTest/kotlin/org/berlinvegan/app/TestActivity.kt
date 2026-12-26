package org.berlinvegan.app

import android.graphics.Point
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import java.io.File
import java.util.UUID
import org.berlinvegan.app.map.BerlinCenter
import org.berlinvegan.app.map.mapInsets
import org.berlinvegan.app.places.FavoritesRepository
import org.berlinvegan.app.places.PlacesRepository

private val restaurants = """[
    {"id":"a","name":"Café Mitte","street":"Teststr. 1","cityCode":"10117","city":"Berlin",
     "latCoord":${BerlinCenter.latitude},"longCoord":${BerlinCenter.longitude},"vegan":5,"tags":["Cafe"]},
    {"id":"b","name":"Bistro Spandau","street":"Teststr. 2","cityCode":"13597","city":"Berlin",
     "latCoord":52.535,"longCoord":13.2,"vegan":5,"tags":["Imbiss"]}]"""
private const val SHOPS = "[]"

/** The whole app with fixed places and empty storage, so a change on the website cannot break a test. */
class TestActivity : ComponentActivity() {

    /** The pin of "Café Mitte" on the screen. The map starts with this place in its center. */
    @Volatile
    lateinit var centerPin: Point
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val directory = File(cacheDir, UUID.randomUUID().toString()).apply { mkdirs() }
        val files = FileStore(directory.path)
        val client = HttpClient(
            MockEngine { request -> respond(if ("Gastro" in request.url.encodedPath) restaurants else SHOPS) },
        )
        setContent {
            val insets = mapInsets
            val density = LocalDensity.current
            val window = LocalWindowInfo.current.containerSize
            val top = insets.getTop(density)
            val bottom = insets.getBottom(density)
            // The coordinate is at the tip of the pin, a tap should hit its body.
            val aboveTip = with(density) { 20.dp.roundToPx() }
            centerPin = Point(window.width / 2, top + (window.height - top - bottom) / 2 - aboveTip)
            App(PlacesRepository(files, client), FavoritesRepository(files))
        }
    }
}
