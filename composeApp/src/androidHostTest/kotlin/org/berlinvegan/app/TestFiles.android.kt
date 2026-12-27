package org.berlinvegan.app

import kotlin.random.Random
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory

actual fun temporaryFileStore(): FileStore {
    val directory = Path(SystemTemporaryDirectory, "berlin-vegan-test-${Random.nextLong().toULong()}")
    SystemFileSystem.createDirectories(directory)
    return DirectoryStore(directory.toString())
}
