package org.berlinvegan.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Small text files of the app. */
interface FileStore {

    /** Returns null if there is no such file. */
    suspend fun read(name: String): String?

    /** Replaces the file in one step, so a crash cannot leave half of it behind. */
    suspend fun write(name: String, text: String)
}

internal val LenientJson = Json { ignoreUnknownKeys = true }

/** Null if the file is missing or damaged. */
internal suspend inline fun <reified T> FileStore.readJson(name: String): T? = ignoringErrors("Reading $name") {
    read(name)?.let { withContext(Dispatchers.Default) { LenientJson.decodeFromString<T>(it) } }
}

internal suspend inline fun <reified T> FileStore.writeJson(name: String, value: T) =
    write(name, withContext(Dispatchers.Default) { LenientJson.encodeToString(value) })
