package org.berlinvegan.app

/** Keeps the files in memory. The tests of the module shared use the real stores. */
class MemoryStore : FileStore {
    private val files = mutableMapOf<String, String>()

    override suspend fun read(name: String): String? = files[name]

    override suspend fun write(name: String, text: String) {
        files[name] = text
    }
}
