package org.berlinvegan.app.more

import androidx.compose.animation.core.EaseOutBack
import kotlin.test.Test
import kotlin.test.assertEquals

class SkylineTest {
    @Test
    fun partsOfAnAnimationReachTheirEnd() {
        // The second number is the largest Float below 1.
        for (seconds in listOf(1f, 0.99999994f, 2f)) {
            assertEquals(1f, part(seconds, start = 0f, duration = 1f, easing = EaseOutBack))
        }
    }
}
