package org.berlinvegan.app

import androidx.compose.ui.platform.UriHandler
import kotlinx.browser.window

/** Opens links in a new tab. The handler of Compose would let the opened website replace the page of the app. */
internal object BrowserLinks : UriHandler {
    override fun openUri(uri: String) {
        window.open(uri, "_blank", "noopener")
    }
}
