package org.berlinvegan.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLocale

/** The code of the chosen language, or null for the language of the system. */
private val LocalLanguageOverride = staticCompositionLocalOf<String?> { null }

/** The code of the language that the app shows, for example "de". */
internal val currentLanguage: String
    @Composable get() = LocalLanguageOverride.current ?: LocalLocale.current.language

/**
 * Shows the [content] in the [language] with this code, or in the language of the system if it is null. Compose asks the
 * system for the language of its texts, so this has to change it there, but only for this app.
 */
@Composable
internal fun LanguageOverride(language: String?, content: @Composable () -> Unit) {
    OverrideSystemLanguage(language)
    // Compose does not notice the change itself. A new value of a static local draws all of the content again, and the
    // open pages stay open.
    CompositionLocalProvider(LocalLanguageOverride provides language, content = content)
}

@Composable
internal expect fun OverrideSystemLanguage(language: String?)
