package org.berlinvegan.app

import android.content.Intent
import android.graphics.Point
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
import org.berlinvegan.app.resources.add_favorite
import org.berlinvegan.app.resources.address
import org.berlinvegan.app.resources.all_places
import org.berlinvegan.app.resources.event_has_description
import org.berlinvegan.app.resources.filter_favorites
import org.berlinvegan.app.resources.next_month
import org.berlinvegan.app.resources.remove_favorite
import org.berlinvegan.app.resources.tab_events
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
        find(By.clazz(EditText::class.java))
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
    }

    @Test
    fun findsAPlaceInTheListAndKeepsItAsFavorite() {
        val bistro = By.text("Bistro Spandau")

        find(By.clazz(EditText::class.java)).apply {
            click()
            text = "spandau"
        }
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
    fun opensAnEventAndShowsItInTheMonth() {
        val event = By.text("Test brunch")
        val address = By.text("Teststr. 3")
        val addToCalendar = By.text(text(Res.string.action_add_to_calendar))

        find(By.text(text(Res.string.tab_events))).click()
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
        find(By.text(text(Res.string.all_places)))
    }

    @Test
    fun jumpsToADayInTheListOfEvents() {
        val event = By.text("Test brunch")
        val tomorrow = berlinTime().date.plus(DatePeriod(days = 1))
        find(By.text(text(Res.string.tab_events))).click()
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

    /** A tap on the open section goes back to today. The title of the screen has the same text as the button. */
    private fun openEventsAgain() =
        device.findObjects(By.text(text(Res.string.tab_events))).maxBy { it.visibleCenter.y }.click()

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

    private fun tapCenterPin() = activity.centerPin.let { device.click(it.x, it.y) }

    private fun find(selector: BySelector): UiObject2 =
        checkNotNull(device.wait(Until.findObject(selector), TIMEOUT)) { "Not on the screen: $selector" }

    private fun assertGone(selector: BySelector) =
        assertTrue("Still on the screen: $selector", device.wait(Until.gone(selector), TIMEOUT))

    private fun text(resource: StringResource) = runBlocking { getString(resource) }
}
