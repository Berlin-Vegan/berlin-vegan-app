package org.berlinvegan.app

import androidx.compose.ui.text.intl.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

@Suppress("DEPRECATION") // Compose looks up the language for the texts in the same place.
class LanguageOverrideTest {

    @AfterTest
    fun reset() = overrideBrowserLanguage(null)

    @Test
    fun changesTheLanguageAndBringsBackTheOneOfTheBrowser() {
        val languageOfBrowser = Locale.current
        overrideBrowserLanguage("de")
        assertEquals("de", Locale.current.language)
        overrideBrowserLanguage("en")
        assertEquals("en", Locale.current.language)
        overrideBrowserLanguage(null)
        assertEquals(languageOfBrowser, Locale.current)
    }
}
