package org.berlinvegan.app.more

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDateTime

class DeveloperOptionsTest {
    private val options = DeveloperOptions()

    @Test
    fun changesOnlyTheDate() {
        val now = LocalDateTime(2026, 12, 27, 14, 30)
        assertEquals(now, options.dateFor(now))
        options.isWorldVeganDay = true
        assertEquals(LocalDateTime(2026, 11, 1, 14, 30), options.dateFor(now))
    }

    @Test
    fun choosesDayOrNight() {
        val noon = LocalDateTime(2026, 11, 1, 12, 0)
        val evening = LocalDateTime(2026, 11, 1, 18, 0)
        assertFalse(options.isNight(noon))
        assertTrue(options.isNight(evening))
        options.timeOfDay = TimeOfDay.Night
        assertTrue(options.isNight(noon))
        options.timeOfDay = TimeOfDay.Day
        assertFalse(options.isNight(evening))
    }

    @Test
    fun choosesTheDesign() {
        assertTrue(options.isDark(isSystemDark = true))
        assertFalse(options.isDark(isSystemDark = false))
        options.design = Design.Light
        assertFalse(options.isDark(isSystemDark = true))
        options.design = Design.Dark
        assertTrue(options.isDark(isSystemDark = false))
    }
}
