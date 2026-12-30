package org.berlinvegan.app

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Keeps the files in memory. The tests of the module shared use the real stores. */
class MemoryStore : FileStore {
    private val files = mutableMapOf<String, String>()

    /** The repositories store several files at once, in the tests also from several threads. */
    private val lock = Mutex()

    override suspend fun read(name: String): String? = lock.withLock { files[name] }

    override suspend fun write(name: String, text: String) = lock.withLock { files[name] = text }
}
