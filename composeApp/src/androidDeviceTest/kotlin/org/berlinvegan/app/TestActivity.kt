package org.berlinvegan.app

import android.graphics.Point
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import java.io.File
import java.util.UUID
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.berlinvegan.app.articles.ArticlesRepository
import org.berlinvegan.app.events.EventsRepository
import org.berlinvegan.app.map.BerlinCenter
import org.berlinvegan.app.map.mapInsets
import org.berlinvegan.app.places.FavoritesRepository
import org.berlinvegan.app.places.PlacesRepository

private val restaurants = """[
    {"id":"a","name":"Café Mitte","street":"Teststr. 1","cityCode":"10117","city":"Berlin",
     "latCoord":${BerlinCenter.latitude},"longCoord":${BerlinCenter.longitude},"vegan":5,"tags":["Cafe"],
     "reviewURL":"0"},
    {"id":"b","name":"Bistro Spandau","street":"Teststr. 2","cityCode":"13597","city":"Berlin",
     "latCoord":52.535,"longCoord":13.2,"vegan":5,"tags":["Imbiss"]}]"""
private const val SHOPS = "[]"

private val articles = listOf(
    // The review of the first restaurant.
    "Test dinner" to "rezension",
    "Test picnic" to "blog",
    "Test walk" to "blog",
).mapIndexed { index, (title, part) ->
    """{"id":$index,"date":"2026-01-01T10:00:00","modified":"2026-01-01T10:00:00","title":{"rendered":"$title"},
        "link":"https://www.berlin-vegan.de/$part/$index/","author":1,"featured_media":0}"""
}.toString()
private const val AUTHORS = """[{"id":1,"name":"Kim"}]"""
private const val ARTICLE_TEXT = """{"content":{"rendered":"<p>What we ate</p>""" +
    "<p><img src='https://example.invalid/photo.jpg' width='400' height='100'></p>" +
    """<p><a href='https://www.berlin-vegan.de/blog/2/'>Read about the walk</a></p>"}}"""

/**
 * Starts tomorrow, because the app hides events that are over: one event only then, one on the first day of the next
 * month, and one every day, so that the list is long. Each test creates it again, because midnight can be in between.
 */
private fun calendar() = berlinTime().date.plus(DatePeriod(days = 1)).let { tomorrow ->
    val day = tomorrow.toString().replace("-", "")
    val firstOfNextMonth = LocalDate(tomorrow.year, tomorrow.month, 1).plus(DatePeriod(months = 1))
        .toString().replace("-", "")
    """
    BEGIN:VCALENDAR
    BEGIN:VEVENT
    UID:1
    SUMMARY:Test brunch
    DESCRIPTION:Bring something
    LOCATION:Teststr. 3
    URL:https://example.org/brunch
    DTSTART;TZID=Europe/Berlin:${day}T110000
    DTEND;TZID=Europe/Berlin:${day}T140000
    END:VEVENT
    BEGIN:VEVENT
    UID:3
    SUMMARY:Test run
    DTSTART;TZID=Europe/Berlin:${day}T200000
    DTEND;TZID=Europe/Berlin:${day}T210000
    RRULE:FREQ=DAILY;COUNT=40
    END:VEVENT
    BEGIN:VEVENT
    UID:2
    SUMMARY:Test workshop
    DTSTART;TZID=Europe/Berlin:${firstOfNextMonth}T180000
    DTEND;TZID=Europe/Berlin:${firstOfNextMonth}T200000
    END:VEVENT
    END:VCALENDAR
    """.trimIndent()
}

/** The height that Material gives the bar at the bottom. */
private val BottomBarHeight = 80.dp

/** The whole app with fixed data and empty storage, so a change on the website cannot break a test. */
class TestActivity : ComponentActivity() {

    /** The pin of "Café Mitte" on the screen. The map starts with this place in its center. */
    @Volatile
    lateinit var centerPin: Point
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The emulator with Android 10 sometimes starts with only 16 MB of Java memory per app. The library below the
        // map does not start if the app uses more than four times as much.
        System.setProperty("org.bytedeco.javacpp.maxPhysicalBytes", "0")
        enableEdgeToEdge()
        val directory = File(cacheDir, UUID.randomUUID().toString()).apply { mkdirs() }
        val files = DirectoryStore(directory.path)
        val client = HttpClient(
            MockEngine { request ->
                val path = request.url.encodedPath
                respond(
                    when {
                        path.endsWith(".ics") -> calendar()
                        path.endsWith("/posts") -> articles
                        path.endsWith("/users") -> AUTHORS
                        "/posts/" in path || "/pages/" in path -> ARTICLE_TEXT
                        "Gastro" in path -> restaurants
                        else -> SHOPS
                    },
                )
            },
        )
        setContent {
            val insets = mapInsets
            val density = LocalDensity.current
            val window = LocalWindowInfo.current.containerSize
            val top = insets.getTop(density)
            val bottom = WindowInsets.systemBars.getBottom(density) + with(density) { BottomBarHeight.roundToPx() }
            // The coordinate is at the tip of the pin, a tap should hit its body.
            val aboveTip = with(density) { 20.dp.roundToPx() }
            centerPin = Point(window.width / 2, top + (window.height - top - bottom) / 2 - aboveTip)
            App(
                placesRepository = PlacesRepository(files, client),
                favoritesRepository = FavoritesRepository(files),
                eventsRepository = EventsRepository(files, client),
                articlesRepository = ArticlesRepository(files, client),
                searchFiles = files,
                version = "1.2.3",
                system = "Android",
            )
        }
    }
}
