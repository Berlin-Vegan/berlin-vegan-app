package org.berlinvegan.app

import android.content.Intent
import android.widget.EditText
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import kotlinx.coroutines.runBlocking
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.add_favorite
import org.berlinvegan.app.resources.address
import org.berlinvegan.app.resources.all_places
import org.berlinvegan.app.resources.filter_favorites
import org.berlinvegan.app.resources.remove_favorite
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

    private fun tapCenterPin() = activity.centerPin.let { device.click(it.x, it.y) }

    private fun find(selector: BySelector): UiObject2 =
        checkNotNull(device.wait(Until.findObject(selector), TIMEOUT)) { "Not on the screen: $selector" }

    private fun assertGone(selector: BySelector) =
        assertTrue("Still on the screen: $selector", device.wait(Until.gone(selector), TIMEOUT))

    private fun text(resource: StringResource) = runBlocking { getString(resource) }
}
