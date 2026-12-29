package org.berlinvegan.app.more

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class BerlinNightTest {
    /** Times from sunrise-sunset.org. */
    @Test
    fun theNightEndsAtSunriseAndStartsAtSunset() {
        listOf(
            "2026-03-20T05:08:32Z" to "2026-03-20T17:19:08Z",
            "2026-06-21T02:43:04Z" to "2026-06-21T19:33:19Z",
            "2026-09-23T04:54:06Z" to "2026-09-23T17:03:24Z",
            "2026-12-27T07:16:52Z" to "2026-12-27T14:57:56Z",
        ).forEach { (sunriseText, sunsetText) ->
            val sunrise = Instant.parse(sunriseText)
            val sunset = Instant.parse(sunsetText)
            assertTrue(isNightInBerlin(sunrise - 3.minutes), "before $sunrise")
            assertFalse(isNightInBerlin(sunrise + 3.minutes), "after $sunrise")
            assertFalse(isNightInBerlin(sunset - 3.minutes), "before $sunset")
            assertTrue(isNightInBerlin(sunset + 3.minutes), "after $sunset")
        }
    }
}
