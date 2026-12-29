package org.berlinvegan.app.events

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlinx.datetime.LocalDateTime

class RecurrenceTest {

    /** Otherwise one broken event would hide all others. */
    @Test
    fun failsWithAnExceptionForAnInvalidRule() {
        val start = LocalDateTime(2027, 1, 15, 19, 0)

        listOf("FREQ=NEVER", "FREQ=MONTHLY;BYYEARDAY=3", "FREQ=YEARLY;BYMONTHDAY=40").forEach { rule ->
            assertFailsWith<IllegalArgumentException>(rule) {
                recurrences(rule, start, isAllDay = false, until = LocalDateTime(2028, 1, 1, 0, 0))
            }
        }
    }
}
