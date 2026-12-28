package org.berlinvegan.app

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

/** A list from a server and the day of its download. Without a day, a part is missing and the app tries again soon. */
@Serializable
data class Daily<T>(val loadedOn: LocalDate?, val items: List<T>)

/** Downloads a list at most once a day and passes it to [show], first the [stored] one. */
internal class DailyLoader<T>(
    private val scope: CoroutineScope,
    private val now: () -> LocalDateTime,
    private val stored: suspend () -> Daily<T>?,
    private val download: suspend (LocalDateTime) -> Daily<T>,
    private val show: (List<T>, LoadState) -> Unit,
) {
    private var loading: Job? = null
    private var current: Daily<T>? = null
    private var state = LoadState.Loading

    /** Downloads the list again on the next day, after a failure, if a part is missing or with [force]. */
    fun load(force: Boolean = false) {
        if (loading?.isActive == true) return
        loading = scope.launch {
            if (current == null) current = stored()
            if (force || state == LoadState.Failed || current?.loadedOn != now().date) {
                show(LoadState.Loading)
                val loaded = ignoringErrors("Downloading a list") { download(now()) }
                if (loaded != null) current = loaded
                show(if (loaded == null) LoadState.Failed else LoadState.Ready)
            } else {
                show(LoadState.Ready)
            }
        }
    }

    private fun show(newState: LoadState) {
        state = newState
        show(current?.items.orEmpty(), newState)
    }
}
