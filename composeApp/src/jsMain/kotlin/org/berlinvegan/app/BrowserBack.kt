package org.berlinvegan.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.navigationevent.NavigationEventHistory
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.browser.window
import org.w3c.dom.PopStateEvent
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent

/**
 * Lets the back button of the browser and the Escape key do the same as the back button of Android. Compose handles
 * Escape too, but not while the user writes or has just used the map.
 */
@Composable
internal fun BrowserBackHandler() {
    val dispatcher = checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
    DisposableEffect(dispatcher) {
        val input = BrowserBackInput()
        dispatcher.addInput(input)
        onDispose { dispatcher.removeInput(input) }
    }
}

/**
 * The browser only tells a page about its back button if it leaves an entry of the page in its history. So every step
 * into the app adds an entry. They are only counted, the app itself knows the way back. If there are too many, the last
 * step back leaves the page and skips them.
 *
 * The navigation library can do this too, but only for pages. It does not know that "back" also closes a photo, the
 * filters or the list on the map.
 */
private class BrowserBackInput : NavigationEventInput() {

    /** The number of entries below the current one that belong to the app. A reload keeps it. */
    private var position = window.history.state as? Int ?: 0
    private var canGoBack = false

    /** Chrome skips entries that a page adds without a click or a key. */
    private var hasUserActed = false
    private val onPointerDown: (Event) -> Unit = { hasUserActed = true }
    private val onKeyDown: (Event) -> Unit = {
        hasUserActed = true
        // During the input of some languages, Escape only closes the suggestions.
        if ((it as KeyboardEvent).key == "Escape" && !it.isComposing) {
            it.preventDefault()
            it.stopImmediatePropagation()
            if (canGoBack) dispatchOnBackCompleted()
        }
    }
    private val onPopState: (Event) -> Unit = { goTo((it as PopStateEvent).state as? Int ?: 0) }

    init {
        window.addEventListener("pointerdown", onPointerDown, true)
        window.addEventListener("keydown", onKeyDown, true)
        window.addEventListener("popstate", onPopState)
    }

    override fun onRemoved() {
        window.removeEventListener("pointerdown", onPointerDown, true)
        window.removeEventListener("keydown", onKeyDown, true)
        window.removeEventListener("popstate", onPopState)
    }

    override fun onHasEnabledHandlersChanged(hasEnabledHandlers: Boolean) {
        canGoBack = hasEnabledHandlers
        addEntry()
    }

    override fun onHistoryChanged(history: NavigationEventHistory) = addEntry()

    private fun addEntry() {
        if (canGoBack && hasUserActed) push()
    }

    private fun push() = window.history.pushState(++position, "")

    private fun goTo(newPosition: Int) {
        val isBack = newPosition < position
        position = newPosition
        hasUserActed = false
        if (!isBack) return
        if (!canGoBack) return window.history.go(-position - 1)
        dispatchOnBackCompleted()
        // Without an entry, the next step back would leave the page.
        if (position == 0 && canGoBack) push()
    }
}
