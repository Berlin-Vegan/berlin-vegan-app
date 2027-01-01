package org.berlinvegan.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow

/** The title of a page. The bar gets its own color as soon as something of the [content] is hidden below it. */
@Composable
internal fun TitleBar(
    title: String,
    content: ScrollableState,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    TitleBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        content = content,
        navigationIcon = navigationIcon,
        actions = actions,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TitleBar(
    title: @Composable () -> Unit,
    content: ScrollableState,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    isCentered: Boolean = false,
) {
    val modifier = Modifier.barBackground(content)
    val colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
    if (isCentered) {
        CenterAlignedTopAppBar(title, modifier, navigationIcon, actions, colors = colors)
    } else {
        TopAppBar(title, modifier, navigationIcon, actions, colors = colors)
    }
}

/**
 * The background of the title bar and of everything that belongs to it. It asks the [content] and does not count the
 * gestures like the Material bar does, because the app also jumps to a position without one.
 */
@Composable
internal fun Modifier.barBackground(content: ScrollableState): Modifier {
    // Only the change by scrolling fades, a change of the theme does not.
    val strength by animateFloatAsState(if (content.canScrollBackward) 1f else 0f)
    val resting = MaterialTheme.colorScheme.background
    val scrolled = MaterialTheme.colorScheme.surfaceContainer
    return drawBehind { drawRect(lerp(resting, scrolled, strength)) }
}
