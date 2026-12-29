package org.berlinvegan.app

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID

@OptIn(ExperimentalForeignApi::class)
actual fun temporaryFileStore(): FileStore {
    val directory = "${NSTemporaryDirectory()}berlin-vegan-test-${NSUUID().UUIDString}"
    check(NSFileManager.defaultManager.createDirectoryAtPath(directory, true, attributes = null, error = null))
    return DirectoryStore(directory)
}
