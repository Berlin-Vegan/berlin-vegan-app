package org.berlinvegan.app

import java.io.File
import kotlin.io.path.createTempDirectory

actual fun temporaryFileStore(): FileStore = DirectoryStore(createTempDirectory("berlin-vegan-test-").toString())

actual fun readTestData(name: String): String = File("../testdata/$name").readText()
