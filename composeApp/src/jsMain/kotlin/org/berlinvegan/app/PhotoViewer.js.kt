package org.berlinvegan.app

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.DialogProperties

/** The viewer darkens the page itself. */
@OptIn(ExperimentalComposeUiApi::class)
internal actual val FullScreenDialog = DialogProperties(
    usePlatformDefaultWidth = false,
    usePlatformInsets = false,
    scrimColor = Color.Transparent,
)
