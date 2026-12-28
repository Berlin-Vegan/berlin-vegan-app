package org.berlinvegan.app

import android.os.LocaleList
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

/** The language belongs to the process, which can outlive the screen that changed it. */
private var isOverridden = false

@Composable
internal actual fun OverrideSystemLanguage(language: String?) {
    if (language == null && !isOverridden) return
    // The configuration keeps the languages of the system, and those that the user chose for this app.
    val locales = if (language == null) LocalConfiguration.current.locales else LocaleList.forLanguageTags(language)
    if (LocaleList.getDefault() != locales) LocaleList.setDefault(locales)
    isOverridden = language != null
}
