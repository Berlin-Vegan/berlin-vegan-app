package org.berlinvegan.app.more

import androidx.compose.animation.core.EaseOutBack
import kotlin.test.Test
import kotlin.test.assertEquals

class SkylineTest {
    @Test
    fun partsOfAnAnimationReachTheirEnd() {
        // The second number is just below 1 in a browser, where a Float has as many digits as a Double.
        for (seconds in listOf(1f, (1 - 1e-16).toFloat(), (1 - 1e-8).toFloat(), 2f)) {
            assertEquals(1f, part(seconds, start = 0f, duration = 1f, easing = EaseOutBack))
        }
    }
}
