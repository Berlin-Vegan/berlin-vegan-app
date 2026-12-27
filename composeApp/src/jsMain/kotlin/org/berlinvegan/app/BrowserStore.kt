package org.berlinvegan.app

import kotlinx.browser.localStorage

/**
 * Keeps the files in the storage of the browser. The website uses the same storage, so all names start with [prefix].
 */
class BrowserStore(private val prefix: String) : FileStore {

    override suspend fun read(name: String): String? = localStorage.getItem(prefix + name)

    override suspend fun write(name: String, text: String) {
        try {
            localStorage.setItem(prefix + name, text)
        } catch (e: Throwable) {
            // An error of the browser is no Exception in Kotlin. The usual reason is that the storage is full.
            throw IllegalStateException("The browser cannot store $name", e)
        }
    }
}
