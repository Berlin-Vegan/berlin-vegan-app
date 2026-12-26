package org.berlinvegan.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.arrow_back
import org.berlinvegan.app.resources.back
import org.berlinvegan.app.resources.no_app_found
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal val ScreenPadding = 16.dp

/**
 * A page about one place, event or article. The [content] gets a function that tells the user that no installed
 * app can do what they tapped on. Links inside the page do that themselves.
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
    val showNoAppFound = rememberNoAppMessage(snackbar)
    CompositionLocalProvider(LocalUriHandler provides rememberUriHandler(showNoAppFound)) {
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
        ) { padding -> content(padding, showNoAppFound) }
    }
}

/** Takes the place of the content while there is none. Closes the page if the website has removed the item. */
@Composable
internal fun MissingContent(
    loadState: LoadState,
    message: StringResource,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    if (loadState == LoadState.Failed) {
        LoadFailedCard(message, onRetry, modifier.padding(ScreenPadding))
    } else {
        if (loadState == LoadState.Ready) LaunchedEffect(Unit) { onBack() }
        LoadingCircle(modifier)
    }
}

/** Tells the user that no installed app can do what they tapped on. */
@Composable
internal fun rememberNoAppMessage(snackbar: SnackbarHostState): () -> Unit {
    val scope = rememberCoroutineScope()
    val message = stringResource(Res.string.no_app_found)
    return { scope.launch { snackbar.showSnackbar(message) } }
}

/** Opens links with [target], and calls [onNoAppFound] instead of failing. */
@Composable
internal fun rememberUriHandler(onNoAppFound: () -> Unit): UriHandler {
    val target = LocalUriHandler.current
    val currentOnNoAppFound by rememberUpdatedState(onNoAppFound)
    return remember(target) {
        object : UriHandler {
            override fun openUri(uri: String) {
                try {
                    target.openUri(uri)
                } catch (e: IllegalArgumentException) {
                    println("No app for ${uri.substringBefore(':')} links: $e")
                    currentOnNoAppFound()
                }
            }
        }
    }
}

@Composable
internal fun linkStyles() =
    TextLinkStyles(SpanStyle(MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline))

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
