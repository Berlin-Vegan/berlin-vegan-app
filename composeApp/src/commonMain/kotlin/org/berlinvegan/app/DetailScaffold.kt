package org.berlinvegan.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.arrow_back
import org.berlinvegan.app.resources.back
import org.berlinvegan.app.resources.no_app_found
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal val ScreenPadding = 16.dp

/**
 * A page about one place or event. [content] gets the padding and a function that tells the user that no
 * installed app can do what they tapped on.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DetailScaffold(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues, showNoAppFound: () -> Unit) -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val noAppFound = stringResource(Res.string.no_app_found)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(Res.drawable.arrow_back), stringResource(Res.string.back))
                    }
                },
                actions = actions,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        content(padding) { scope.launch { snackbar.showSnackbar(noAppFound) } }
    }
}

/** Opens links in other apps. */
@Composable
internal fun rememberUriOpener(onNoAppFound: () -> Unit): (String) -> Unit {
    val uriHandler = LocalUriHandler.current
    return { uri ->
        try {
            uriHandler.openUri(uri)
        } catch (e: IllegalArgumentException) {
            println("No app for ${uri.substringBefore(':')} links: $e")
            onNoAppFound()
        }
    }
}

@Composable
internal fun LoadingCircle(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
}

@Composable
internal fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        content()
    }
}
