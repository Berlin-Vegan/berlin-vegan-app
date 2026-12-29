package org.berlinvegan.app

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Keeps the files in one directory of the app. */
class DirectoryStore(private val directory: String) : FileStore {

    override suspend fun read(name: String): String? = withContext(Dispatchers.IO) {
        File(directory, name).takeIf { it.exists() }?.readText()
    }

    override suspend fun write(name: String, text: String): Unit = withContext(Dispatchers.IO) {
        val temporary = File(directory, "$name.tmp")
        temporary.outputStream().use {
            it.write(text.encodeToByteArray())
            // Otherwise the file could be empty if the phone turns off right after the move.
            it.fd.sync()
        }
        Files.move(temporary.toPath(), File(directory, name).toPath(), StandardCopyOption.ATOMIC_MOVE)
    }
}
