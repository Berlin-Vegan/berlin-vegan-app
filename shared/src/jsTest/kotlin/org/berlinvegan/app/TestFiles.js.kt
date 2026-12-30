package org.berlinvegan.app

import kotlin.random.Random
import org.w3c.xhr.XMLHttpRequest

actual fun temporaryFileStore(): FileStore = BrowserStore("berlin-vegan-test-${Random.nextLong().toULong()}/")

/** The server of the tests has the folder, see `karma.config.d/testdata.js`. */
actual fun readTestData(name: String): String {
    val request = XMLHttpRequest()
    request.open("GET", "/testdata/$name", async = false)
    request.send()
    check(request.status == 200.toShort()) { "Loading $name failed with status ${request.status}" }
    return request.responseText
}
