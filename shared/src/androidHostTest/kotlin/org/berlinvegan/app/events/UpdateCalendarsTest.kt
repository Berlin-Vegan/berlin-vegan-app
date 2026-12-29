package org.berlinvegan.app.events

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class UpdateCalendarsTest {
    /** Otherwise the web preview would ask its server for a calendar that is not there. */
    @Test
    fun theScriptForTheServerCopiesBothCalendars() {
        val script = File("../web/update-calendars.sh").readText()

        assertTrue("\"$MAIN_CALENDAR_ID\"" in script)
        assertTrue("\"$FACEBOOK_CALENDAR_ID\"" in script)
    }
}
