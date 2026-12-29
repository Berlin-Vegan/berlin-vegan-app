package org.berlinvegan.app

import kotlin.random.Random

actual fun temporaryFileStore(): FileStore = BrowserStore("berlin-vegan-test-${Random.nextLong().toULong()}/")
