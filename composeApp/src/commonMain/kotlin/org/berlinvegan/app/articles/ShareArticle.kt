package org.berlinvegan.app.articles

import androidx.compose.runtime.Composable

/** Opens the share menu of the system with the link to the article. Null if the system has none. */
@Composable
internal expect fun rememberShareArticle(): ((Article) -> Unit)?
