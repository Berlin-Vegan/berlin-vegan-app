package org.berlinvegan.app

import androidx.compose.runtime.Composable
import kotlinx.browser.window
import org.w3c.dom.events.Event

private var overriddenLanguage: String? = null

@Composable
internal actual fun OverrideSystemLanguage(language: String?) = overrideBrowserLanguage(language)

/** Hides the languages of the browser behind the [language], or shows them again if it is null. */
internal fun overrideBrowserLanguage(language: String?) {
    if (language == overriddenLanguage) return
    overriddenLanguage = language
    val navigator: dynamic = window.navigator
    if (language == null) {
        js("delete navigator.languages")
    } else {
        js("Object.defineProperty(navigator, 'languages', { value: [language], configurable: true })")
    }
    // Compose reads the languages again only after this event.
    window.dispatchEvent(Event("languagechange"))
}
