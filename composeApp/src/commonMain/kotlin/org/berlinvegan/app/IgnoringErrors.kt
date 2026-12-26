package org.berlinvegan.app

import kotlinx.coroutines.CancellationException

/** Returns null and writes a log line if [block] fails. [action] says what the app was doing. */
internal suspend fun <T> ignoringErrors(action: String, block: suspend () -> T?): T? = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    println("$action failed: $e")
    null
}
