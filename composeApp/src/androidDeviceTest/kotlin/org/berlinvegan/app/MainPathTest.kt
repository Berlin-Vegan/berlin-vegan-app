package org.berlinvegan.app

import android.content.Intent
import android.graphics.Point
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.widget.EditText
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.about_app
import org.berlinvegan.app.resources.action_add_to_calendar
import org.berlinvegan.app.resources.action_review
import org.berlinvegan.app.resources.action_share
import org.berlinvegan.app.resources.add_favorite
import org.berlinvegan.app.resources.address
import org.berlinvegan.app.resources.app_title
import org.berlinvegan.app.resources.back
import org.berlinvegan.app.resources.close_photo
import org.berlinvegan.app.resources.developer
import org.berlinvegan.app.resources.developer_date_world_vegan_day
import org.berlinvegan.app.resources.developer_language_system
import org.berlinvegan.app.resources.developer_night
import org.berlinvegan.app.resources.developer_title_plain_logo
import org.berlinvegan.app.resources.event_has_description
import org.berlinvegan.app.resources.event_organizer
import org.berlinvegan.app.resources.filter_favorites
import org.berlinvegan.app.resources.licenses
import org.berlinvegan.app.resources.link_privacy
import org.berlinvegan.app.resources.link_report_event
import org.berlinvegan.app.resources.map_sources
import org.berlinvegan.app.resources.nearby_card_action
import org.berlinvegan.app.resources.next_events
import org.berlinvegan.app.resources.next_month
import org.berlinvegan.app.resources.nothing_found
import org.berlinvegan.app.resources.photo_description
import org.berlinvegan.app.resources.recent_searches
import org.berlinvegan.app.resources.remove_favorite
import org.berlinvegan.app.resources.reset
import org.berlinvegan.app.resources.search_all_hint
import org.berlinvegan.app.resources.search_events
import org.berlinvegan.app.resources.show_all
import org.berlinvegan.app.resources.suggest_place_action
import org.berlinvegan.app.resources.tab_events
import org.berlinvegan.app.resources.tab_home
import org.berlinvegan.app.resources.tab_magazine
import org.berlinvegan.app.resources.tab_map
import org.berlinvegan.app.resources.tab_more
import org.berlinvegan.app.resources.today
import org.berlinvegan.app.resources.view_list
import org.berlinvegan.app.resources.view_month
import org.berlinvegan.app.resources.world_vegan_day_title_night
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val TIMEOUT = 15_000L
private const val MAP_TIMEOUT = 90_000L

/** Uses the app from the outside, like a person: it reads the screen and taps on it. */
class MainPathTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private lateinit var activity: TestActivity

    @Before
    fun startApp() {
        val intent = Intent(instrumentation.targetContext, TestActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        activity = instrumentation.startActivitySync(intent) as TestActivity
        find(By.text(text(Res.string.search_all_hint)))
    }

    @After
    fun closeApp() {
        // Otherwise an error here would hide why the app did not start.
        if (::activity.isInitialized) activity.finish()
    }

    @Test
    fun opensAPlaceFromTheMapAndComesBackToTheSameSection() {
        val selectedPlace = placeNamed("Café Mitte")
        val address = By.text(text(Res.string.address))

        openSection(Res.string.tab_map)
        // The pin appears as soon as the map is ready.
        val end = System.currentTimeMillis() + MAP_TIMEOUT
        do {
            tapCenterPin()
        } while (!device.wait(Until.hasObject(selectedPlace), 2_000) && System.currentTimeMillis() < end)
        find(selectedPlace).click()
        find(address)
        // On a slow device, the address is already there while the page still opens. A person would wait for it.
        device.waitForIdle()

        device.pressBack()
        find(selectedPlace)
        assertGone(address)

        // The pin is still at the same position, and another tap on it opens the place.
        tapCenterPin()
        find(address)
        // While the page still moves, a tap would miss the button.
        device.waitForIdle()

        // The review opens in the app, and the way back leads to the place again.
        find(By.text(text(Res.string.action_review))).click()
        val review = By.text("What we ate")
        find(review)
        device.pressBack()
        assertGone(review)
        find(address)
    }

    @Test
    fun findsAPlaceInTheListAndKeepsItAsFavorite() {
        val bistro = placeNamed("Bistro Spandau")

        openSection(Res.string.tab_map)
        // While the pages fade, a tap still goes to the old one. On a slow device this can take longer.
        val focusedField = By.clazz(EditText::class.java).focused(true)
        repeatUntilShown(focusedField) { find(By.clazz(EditText::class.java)).click() }
        find(focusedField).text = "spandau"
        // The search key only closes the keyboard, which covers the button for the list. The key can get lost while
        // the keyboard still starts.
        val list = By.desc(text(Res.string.view_list))
        repeatUntilShown(list) { device.pressEnter() }
        find(list).click()
        find(bistro)
        assertGone(placeNamed("Café Mitte"))
        // The end of the list, also after a search. On a small screen, the hint on a public holiday moves it out of sight.
        val suggest = By.text(text(Res.string.suggest_place_action))
        if (!device.wait(Until.hasObject(suggest), 3_000)) scrollDown()
        find(suggest)

        find(By.desc(text(Res.string.add_favorite))).click()
        val remove = By.desc(text(Res.string.remove_favorite))
        find(remove)
        find(By.text(text(Res.string.filter_favorites))).click()
        find(bistro)

        find(remove).click()
        assertGone(bistro)

        find(By.text(text(Res.string.reset))).click()
        find(placeNamed("Café Mitte"))

        // The button leads to the map and back to the list. The section has the same name, but as a text.
        find(By.desc(text(Res.string.tab_map))).click()
        assertGone(placeNamed("Café Mitte"))
        find(By.desc(text(Res.string.view_list))).click()
        find(placeNamed("Café Mitte"))
    }

    @Test
    fun searchesEverythingFromTheStartScreen() {
        val search = By.text(text(Res.string.search_all_hint))
        val place = placeNamed("Bistro Spandau")
        val address = By.text(text(Res.string.address))

        // The app does not ask for the location on its own.
        find(By.text(text(Res.string.nearby_card_action)))
        find(search).click()
        enterSearch("spandau")
        find(place).click()
        find(address)
        device.pressBack()
        assertGone(address)
        find(place)

        // One search finds events and articles too.
        find(By.clazz(EditText::class.java)).text = "test"
        find(By.text("Test brunch"))
        find(By.text(text(Res.string.show_all))).click()
        assertGone(By.text(text(Res.string.show_all)))
        find(By.clazz(EditText::class.java)).text = "walk"
        find(By.text("Test walk"))
        assertGone(place)
        device.pressBack()
        find(By.text(text(Res.string.next_events)))

        // Only the search that led to a place is kept.
        find(search).click()
        find(By.text(text(Res.string.recent_searches)))
        assertGone(By.text("walk"))
        find(By.text("spandau")).click()
        find(place)
    }

    @Test
    fun searchesOnlyEvents() {
        openSection(Res.string.tab_events)
        find(By.desc(text(Res.string.search_events))).click()
        // Finds words of the description as well.
        enterSearch("bring")
        find(By.text("Test brunch"))
        find(By.clazz(EditText::class.java)).text = "spandau"
        find(By.text(text(Res.string.nothing_found)))
    }

    @Test
    fun showsTheVersionAndTheLicenses() {
        openSection(Res.string.tab_more)
        find(By.text(text(Res.string.link_report_event)))
        scrollDown()
        find(By.text(text(Res.string.about_app))).click()
        find(By.textEndsWith(" 1.2.3"))
        // The app shows the text of the website itself.
        find(By.text(text(Res.string.link_privacy))).click()
        find(By.text("What we ate"))
        device.pressBack()
        find(By.text(text(Res.string.map_sources))).click()
        find(By.text("OpenFreeMap"))
        device.pressBack()
        find(By.text(text(Res.string.licenses))).click()
        find(By.text("Activity")).click()
        // The text of the license is part of the app.
        find(By.textContains("TERMS AND CONDITIONS"))
    }

    @Test
    fun theDeveloperModeShowsWorldVeganDay() {
        openDeveloperOptions()
        find(By.desc(text(Res.string.developer_date_world_vegan_day))).click()
        find(By.desc(text(Res.string.developer_night))).click()
        device.pressBack()

        openSection(Res.string.tab_home)
        find(By.text(text(Res.string.world_vegan_day_title_night)))
        openSection(Res.string.tab_events)
        find(By.text(text(Res.string.view_month))).click()
        find(dayCell(LocalDate(berlinTime().year, 11, 1)).checked(true))
    }

    @Test
    fun theDeveloperModeChangesTheTitleOfTheStartScreen() {
        val name = text(Res.string.app_title)
        find(By.text(name))
        openDeveloperOptions()
        find(By.desc(text(Res.string.developer_title_plain_logo))).click()
        device.pressBack()

        openSection(Res.string.tab_home)
        // The logo has the name for screen readers if the name itself is not there.
        find(By.desc(name))
        assertGone(By.text(name))
    }

    @Test
    fun theDeveloperModeChangesTheLanguage() {
        // Read before the change, because the language belongs to the process that also runs this test.
        val title = text(Res.string.developer)
        val system = text(Res.string.developer_language_system)
        openDeveloperOptions()
        // The design has a choice with the same name, but the language comes first.
        val systemButton = find(By.desc(system)).visibleCenter
        try {
            find(By.desc("Deutsch")).click()
            find(By.text("Entwickleroptionen"))
            find(By.desc("English")).click()
            find(By.text("Developer options"))
        } finally {
            device.click(systemButton.x, systemButton.y)
        }
        find(By.text(title))
    }

    private fun openDeveloperOptions() {
        openSection(Res.string.tab_more)
        find(By.text(text(Res.string.link_report_event)))
        scrollDown()
        find(By.text(text(Res.string.developer))).click()
    }

    @Test
    fun opensAnArticleAndAnotherOneFromItsText() {
        val picnic = By.text("Test picnic")
        val articleText = By.text("What we ate")
        // On Android 10 the button of the system has the same description.
        val back = By.desc(text(Res.string.back)).pkg(instrumentation.targetContext.packageName)

        openSection(Res.string.tab_magazine)
        find(By.text("Test walk"))
        // The blog leaves out the reviews of restaurants.
        assertGone(By.text("Test dinner"))
        find(picnic).click()
        find(articleText)
        find(By.textEndsWith("2026 · Kim"))
        find(By.desc(text(Res.string.action_share)))

        // A tap on a photo shows it on the full screen.
        val close = By.desc(text(Res.string.close_photo))
        val photo = By.desc(runBlocking { getString(Res.string.photo_description, 1, 1) })
        find(photo).click()
        find(close)
        device.pressBack()
        assertGone(close)
        // Pulling it down closes it too.
        find(photo).click()
        find(close)
        pullDown()
        assertGone(close)

        find(By.text("Read about the walk")).click()
        assertGone(picnic)
        val walk = By.text("Test walk")
        find(walk)
        device.pressBack()
        // Until the page has moved away, there are two buttons to go back.
        assertGone(walk)
        find(picnic)
        find(back).click()
        assertGone(back)

        // A section starts again where the user left it, and the way back leads to the start screen.
        openSection(Res.string.tab_home)
        find(By.text(text(Res.string.next_events)))
        openSection(Res.string.tab_magazine)
        find(picnic)
        device.pressBack()
        find(By.text(text(Res.string.next_events)))
    }

    @Test
    fun opensAnEventAndShowsItInTheMonth() {
        val event = By.text("Test brunch")
        val address = By.text("Teststr. 3")
        val addToCalendar = By.text(text(Res.string.action_add_to_calendar))

        openSection(Res.string.tab_events)
        find(By.desc(text(Res.string.event_has_description)))
        find(event).click()
        find(addToCalendar)
        find(By.text("Bring something"))
        find(address)
        find(By.text(text(Res.string.event_organizer)))
        find(By.text("https://example.org/brunch"))
        device.pressBack()
        assertGone(addToCalendar)

        // The month opens with today, the event is tomorrow.
        find(By.text(text(Res.string.view_month))).click()
        assertGone(event)
        val tomorrow = berlinTime().date.plus(DatePeriod(days = 1))
        if (tomorrow.day == 1) find(By.desc(text(Res.string.next_month))).click()
        else find(dayCell(tomorrow)).click()
        // Until then, the parts below the month still change their height.
        find(dayCell(tomorrow).checked(true))
        device.waitForIdle()
        // On a small screen the events are below the visible part.
        scrollDown()
        // On the event, because a swipe on the month would change the month.
        val below = find(event).visibleCenter.y

        // A swipe below the month shows the next day or the one before.
        swipeLeft(below)
        assertGone(event)
        assertSelected(tomorrow.plus(DatePeriod(days = 1)))
        swipeRight(below)
        find(event)

        // A swipe to the next month selects its first day, also while the days still move from the last swipe.
        assertSelected(tomorrow)
        // The other day has to be in the same month.
        if (tomorrow.day == 1) swipeLeft(below) else swipeRight(below)
        swipeLeft(device.displayHeight / 3, waits = false)
        val workshop = By.text("Test workshop")
        find(workshop)
        assertGone(event)

        openEventsAgain()
        assertGone(workshop)
        scrollDown()
        find(By.textStartsWith(text(Res.string.today).substringBefore('%')))

        device.pressBack()
        find(By.text(text(Res.string.search_all_hint)))
    }

    @Test
    fun jumpsToADayInTheListOfEvents() {
        val event = By.text("Test brunch")
        val tomorrow = berlinTime().date.plus(DatePeriod(days = 1))
        openSection(Res.string.tab_events)
        find(event)

        val later = tomorrow.plus(DatePeriod(days = 3))
        find(dayCell(later)).click()
        assertGone(event)
        find(dayCell(later).checked(true))

        find(dayCell(tomorrow.plus(DatePeriod(days = 2)))).click()
        find(dayCell(tomorrow.plus(DatePeriod(days = 1)))).click()
        find(dayCell(tomorrow)).click()
        find(event)

        find(dayCell(later)).click()
        assertGone(event)
        openEventsAgain()
        find(event)
    }

    /** The field is ready for the first letter without another tap. */
    private fun enterSearch(query: String) {
        find(By.clazz(EditText::class.java).focused(true)).text = query
        device.pressEnter()
    }

    /** A tap on the open section goes back to today. */
    private fun openEventsAgain() = openSection(Res.string.tab_events)

    /** The title of the screen can have the same text as the button at the bottom. */
    private fun openSection(name: StringResource) {
        find(By.text(text(name)))
        device.findObjects(By.text(text(name))).maxBy { it.visibleCenter.y }.click()
    }

    /** The day in the month or above the list. Its description also has the year and the number of events. */
    private fun dayCell(day: LocalDate) = By.desc(Pattern.compile(".* ${day.day}(?!\\d).*vents: .*"))

    /** On a small screen, the first weeks of the month can be above the visible part. */
    private fun assertSelected(day: LocalDate) {
        val cell = dayCell(day).checked(true)
        if (device.wait(Until.hasObject(cell), 3_000)) return
        val x = device.displayWidth / 2
        val end = Point(x, device.displayHeight * 2 / 3)
        device.swipe(arrayOf(Point(x, device.displayHeight / 3), end, end), 20)
        find(cell)
        scrollDown()
    }

    private fun swipeLeft(y: Int, waits: Boolean = true) =
        swipe(device.displayWidth * 4 / 5, device.displayWidth / 5, y, waits)

    private fun swipeRight(y: Int) = swipe(device.displayWidth / 5, device.displayWidth * 4 / 5, y)

    /** Usually [waits] for the screen to settle. After a swipe between days, also wait until the day is checked. */
    private fun swipe(fromX: Int, toX: Int, y: Int, waits: Boolean = true) {
        if (waits) device.waitForIdle()
        device.swipe(fromX, y, toX, y, 20)
    }

    /** The finger rests at the end, so the list stands still. Otherwise the next touch would only stop it. */
    private fun scrollDown() {
        val x = device.displayWidth / 2
        val end = Point(x, device.displayHeight / 3)
        device.swipe(arrayOf(Point(x, device.displayHeight * 2 / 3), end, end), 20)
    }

    /** Like a finger, which still moves when it leaves the screen. A swipe of UI Automator stops before that. */
    private fun pullDown() {
        val start = SystemClock.uptimeMillis()
        fun send(action: Int, step: Int, wait: Boolean) {
            val y = device.displayHeight / 2f + device.displayHeight / 40f * step
            val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, device.displayWidth / 2f, y, 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            instrumentation.uiAutomation.injectInputEvent(event, wait)
        }
        send(MotionEvent.ACTION_DOWN, step = 0, wait = true)
        for (step in 1..8) send(MotionEvent.ACTION_MOVE, step, wait = true)
        send(MotionEvent.ACTION_MOVE, step = 9, wait = false)
        send(MotionEvent.ACTION_UP, step = 9, wait = false)
    }

    private fun tapCenterPin() = activity.centerPin.let { device.click(it.x, it.y) }

    private fun find(selector: BySelector): UiObject2 =
        checkNotNull(device.wait(Until.findObject(selector), TIMEOUT)) { "Not on the screen: $selector" }

    /** For touches and keys that a slow device can miss. */
    private fun repeatUntilShown(selector: BySelector, action: () -> Unit) {
        val end = System.currentTimeMillis() + TIMEOUT
        do {
            action()
        } while (!device.wait(Until.hasObject(selector), 2_000) && System.currentTimeMillis() < end)
        find(selector)
    }

    private fun assertGone(selector: BySelector) =
        assertTrue("Still on the screen: $selector", device.wait(Until.gone(selector), TIMEOUT))

    /** On its page, or on its card, where the category follows. */
    private fun placeNamed(name: String) = By.textStartsWith(name)

    private fun text(resource: StringResource) = runBlocking { getString(resource) }
}
