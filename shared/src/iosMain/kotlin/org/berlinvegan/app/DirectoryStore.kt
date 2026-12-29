package org.berlinvegan.app

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.writeToFile

/** Keeps the files in one directory of the app, which has to exist. */
@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class)
class DirectoryStore(private val directory: String) : FileStore {

    override suspend fun read(name: String): String? = withContext(Dispatchers.IO) {
        val path = "$directory/$name"
        if (!NSFileManager.defaultManager.fileExistsAtPath(path)) return@withContext null
        checkNotNull(NSString.stringWithContentsOfFile(path, NSUTF8StringEncoding, error = null)) {
            "$name is not readable"
        }
    }

    override suspend fun write(name: String, text: String): Unit = withContext(Dispatchers.IO) {
        val isWritten = NSString.create(string = text)
            .writeToFile("$directory/$name", atomically = true, encoding = NSUTF8StringEncoding, error = null)
        check(isWritten) { "$name is not writable" }
    }
}
