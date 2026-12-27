package org.berlinvegan.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString

/** Keeps the files in one directory of the app. */
class DirectoryStore(private val directory: String) : FileStore {

    override suspend fun read(name: String): String? = withContext(Dispatchers.IO) {
        val path = Path(directory, name)
        if (SystemFileSystem.exists(path)) SystemFileSystem.source(path).buffered().use { it.readString() } else null
    }

    override suspend fun write(name: String, text: String) = withContext(Dispatchers.IO) {
        val temporary = Path(directory, "$name.tmp")
        SystemFileSystem.sink(temporary).buffered().use { it.writeString(text) }
        SystemFileSystem.atomicMove(temporary, Path(directory, name))
    }
}
