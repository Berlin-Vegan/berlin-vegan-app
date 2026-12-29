package org.berlinvegan.app

import kotlin.io.path.createTempDirectory

actual fun temporaryFileStore(): FileStore = DirectoryStore(createTempDirectory("berlin-vegan-test-").toString())
