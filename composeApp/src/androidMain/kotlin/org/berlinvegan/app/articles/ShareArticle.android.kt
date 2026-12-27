package org.berlinvegan.app.articles

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberShareArticle(): ((Article) -> Unit)? {
    val context = LocalContext.current
    return { article ->
        val message = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, article.link)
            // Mail apps use it as the subject, and the menu shows it above the link.
            .putExtra(Intent.EXTRA_SUBJECT, article.title)
            .putExtra(Intent.EXTRA_TITLE, article.title)
        // The menu itself says so if no app can share a text.
        context.startActivity(Intent.createChooser(message, null))
    }
}
