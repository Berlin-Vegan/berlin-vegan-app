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
import org.berlinvegan.app.resources.action_add_to_calendar
import org.berlinvegan.app.resources.action_review
import org.berlinvegan.app.resources.action_share
import org.berlinvegan.app.resources.add_favorite
import org.berlinvegan.app.resources.address
import org.berlinvegan.app.resources.all_places
import org.berlinvegan.app.resources.back
import org.berlinvegan.app.resources.close_photo
import org.berlinvegan.app.resources.event_has_description
import org.berlinvegan.app.resources.filter_favorites
import org.berlinvegan.app.resources.next_events
import org.berlinvegan.app.resources.next_month
import org.berlinvegan.app.resources.photo_description
import org.berlinvegan.app.resources.remove_favorite
import org.berlinvegan.app.resources.search_hint
import org.berlinvegan.app.resources.tab_events
import org.berlinvegan.app.resources.tab_home
import org.berlinvegan.app.resources.tab_magazine
import org.berlinvegan.app.resources.tab_map
import org.berlinvegan.app.resources.today
import org.berlinvegan.app.resources.view_month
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
        find(By.text(text(Res.string.search_hint)))
    }

    @After
    fun closeApp() {
        // Otherwise an error here would hide why the app did not start.
        if (::activity.isInitialized) activity.finish()
    }

    @Test
    fun opensAPlaceFromTheMapAndComesBackToTheSameSection() {
        // The heading of the list makes room for the selected place.
        val listHeading = By.text(text(Res.string.all_places))
        val address = By.text(text(Res.string.address))

        openSection(Res.string.tab_map)
        find(listHeading)
        // The pin appears as soon as the map is ready.
        val end = System.currentTimeMillis() + MAP_TIMEOUT
        do {
            tapCenterPin()
        } while (!device.wait(Until.gone(listHeading), 2_000) && System.currentTimeMillis() < end)
        find(By.text("Café Mitte")).click()
        find(address)

        device.pressBack()
        find(By.text("Café Mitte"))
        assertGone(address)
        assertGone(listHeading)

        // The pin is still at the same position, and another tap on it opens the place.
        tapCenterPin()
        find(address)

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
        val bistro = By.text("Bistro Spandau")

        // The search of the start screen opens the list, ready for the first letter.
        find(By.text(text(Res.string.search_hint))).click()
        find(By.clazz(EditText::class.java).focused(true)).text = "spandau"
        device.pressEnter()
        find(bistro)
        assertGone(By.text("Café Mitte"))

        find(By.desc(text(Res.string.add_favorite))).click()
        val remove = By.desc(text(Res.string.remove_favorite))
        find(remove)
        find(By.text(text(Res.string.filter_favorites))).click()
        find(bistro)

        find(remove).click()
        assertGone(bistro)
    }

    @Test
    fun opensAnArticleAndAnotherOneFromItsText() {
        val review = By.text("Test review")
        val articleText = By.text("What we ate")
        // On Android 10 the button of the system has the same description.
        val back = By.desc(text(Res.string.back)).pkg(instrumentation.targetContext.packageName)

        openSection(Res.string.tab_magazine)
        find(By.text("Test walk"))
        find(review).click()
        find(articleText)
        find(By.textEndsWith(" · Kim"))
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
        assertGone(review)
        val walk = By.text("Test walk")
        find(walk)
        device.pressBack()
        // Until the page has moved away, there are two buttons to go back.
        assertGone(walk)
        find(review)
        find(back).click()
        assertGone(back)

        // A section starts again where the user left it, and the way back leads to the start screen.
        openSection(Res.string.tab_home)
        find(By.text(text(Res.string.next_events)))
        openSection(Res.string.tab_magazine)
        find(review)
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
        device.pressBack()
        assertGone(addToCalendar)

        // The month opens with today, the event is tomorrow.
        find(By.text(text(Res.string.view_month))).click()
        assertGone(event)
        val tomorrow = berlinTime().date.plus(DatePeriod(days = 1))
        if (tomorrow.day == 1) find(By.desc(text(Res.string.next_month))).click()
        else find(dayCell(tomorrow)).click()
        // On a small screen the events are below the visible part.
        scrollDown()
        find(event)

        // A swipe below the month shows the next day or the one before.
        swipeLeft(device.displayHeight * 2 / 3)
        assertGone(event)
        swipeRight(device.displayHeight * 2 / 3)
        find(event)

        // A swipe to the next month selects its first day.
        swipeLeft(device.displayHeight / 3)
        val workshop = By.text("Test workshop")
        find(workshop)
        assertGone(event)

        openEventsAgain()
        assertGone(workshop)
        scrollDown()
        find(By.textStartsWith(text(Res.string.today).substringBefore('%')))

        device.pressBack()
        find(By.text(text(Res.string.next_events)))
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

    /** A tap on the open section goes back to today. */
    private fun openEventsAgain() = openSection(Res.string.tab_events)

    /** The title of the screen can have the same text as the button at the bottom. */
    private fun openSection(name: StringResource) {
        find(By.text(text(name)))
        device.findObjects(By.text(text(name))).maxBy { it.visibleCenter.y }.click()
    }

    /** The day in the month or above the list. Its description also has the year and the number of events. */
    private fun dayCell(day: LocalDate) = By.desc(Pattern.compile(".* ${day.day}(?!\\d).*vents: .*"))

    private fun swipeLeft(y: Int) = swipe(device.displayWidth * 4 / 5, device.displayWidth / 5, y)

    private fun swipeRight(y: Int) = swipe(device.displayWidth / 5, device.displayWidth * 4 / 5, y)

    private fun swipe(fromX: Int, toX: Int, y: Int) = device.swipe(fromX, y, toX, y, 20)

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

    private fun assertGone(selector: BySelector) =
        assertTrue("Still on the screen: $selector", device.wait(Until.gone(selector), TIMEOUT))

    private fun text(resource: StringResource) = runBlocking { getString(resource) }
}
