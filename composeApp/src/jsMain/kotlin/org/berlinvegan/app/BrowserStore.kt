package org.berlinvegan.app

import kotlinx.browser.localStorage

/**
 * Keeps the files in the storage of the browser. The website uses the same storage, so all names start with [prefix].
 */
class BrowserStore(private val prefix: String) : FileStore {

    override suspend fun read(name: String): String? = withBrowserErrors { localStorage.getItem(prefix + name) }

    override suspend fun write(name: String, text: String) =
        withBrowserErrors { localStorage.setItem(prefix + name, text) }

    /** An error of the browser is no Exception in Kotlin. The storage can be full, or the user has blocked it. */
    private fun <T> withBrowserErrors(block: () -> T): T = try {
        block()
    } catch (e: Throwable) {
        throw IllegalStateException("The browser does not store data", e)
    }
}
