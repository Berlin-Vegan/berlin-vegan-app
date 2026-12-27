package org.berlinvegan.app.articles

import androidx.compose.runtime.Composable
import kotlinx.browser.window

/** Not every browser has a share menu, for example Firefox on a computer. */
@Composable
internal actual fun rememberShareArticle(): ((Article) -> Unit)? {
    val navigator = window.navigator.asDynamic()
    if (navigator.share == undefined) return null
    return { article ->
        val message = js("({})")
        message.title = article.title
        message.url = article.link
        // It also fails if the user closes the menu, which is no problem.
        navigator.share(message).catch { e: Throwable -> println("Not shared: $e") }
    }
}
