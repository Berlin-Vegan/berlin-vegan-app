package org.berlinvegan.app

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WebLinksTest {

    @Test
    fun opensOnlySafeLinks() {
        listOf("https://example.org", "HTTP://example.org", "mailto:a@example.org", "tel:+4930", "geo:0,0?q=Berlin")
            .forEach { assertTrue(isSafeLink(it), it) }
        listOf("file:///data/x", "content://x/y", "intent://x#Intent;end", "sms:1", "javascript:1", "www.example.org", "")
            .forEach { assertFalse(isSafeLink(it), it) }
    }
}
