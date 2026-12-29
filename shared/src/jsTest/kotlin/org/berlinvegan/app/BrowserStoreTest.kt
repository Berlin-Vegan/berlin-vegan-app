package org.berlinvegan.app

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class BrowserStoreTest {

    /** The app continues without stored data only after an Exception, which the errors of a browser are not. */
    @Test
    fun turnsErrorsOfTheBrowserIntoExceptions() = runTest {
        val storage = js("Object.getOwnPropertyDescriptor(window, 'localStorage')")
        val blocked = js("({ configurable: true, get: function() { throw new Error('blocked') } })")
        js("Object.defineProperty(window, 'localStorage', blocked)")
        try {
            assertFailsWith<IllegalStateException> { BrowserStore("test/").read("a") }
            assertFailsWith<IllegalStateException> { BrowserStore("test/").write("a", "b") }
        } finally {
            js("Object.defineProperty(window, 'localStorage', storage)")
        }
        assertNull(BrowserStore("test/").read("a"))
    }
}
