package org.berlinvegan.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.json.Json

/** Small text files in one directory of the app. */
class FileStore(private val directory: String) {

    /** Returns null if there is no such file. */
    suspend fun read(name: String): String? = withContext(Dispatchers.IO) {
        val path = Path(directory, name)
        if (SystemFileSystem.exists(path)) SystemFileSystem.source(path).buffered().use { it.readString() } else null
    }

    /** Replaces the file in one step, so a crash cannot leave half of it behind. */
    suspend fun write(name: String, text: String) = withContext(Dispatchers.IO) {
        val temporary = Path(directory, "$name.tmp")
        SystemFileSystem.sink(temporary).buffered().use { it.writeString(text) }
        SystemFileSystem.atomicMove(temporary, Path(directory, name))
    }
}

internal val LenientJson = Json { ignoreUnknownKeys = true }

/** Null if the file is missing or damaged. */
internal suspend inline fun <reified T> FileStore.readJson(name: String): T? = ignoringErrors("Reading $name") {
    read(name)?.let { withContext(Dispatchers.Default) { LenientJson.decodeFromString<T>(it) } }
}

internal suspend inline fun <reified T> FileStore.writeJson(name: String, value: T) =
    write(name, withContext(Dispatchers.Default) { LenientJson.encodeToString(value) })
