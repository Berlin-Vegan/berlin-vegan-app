package org.berlinvegan.app

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val ScreenPadding = 16.dp

/** With [ScreenPadding] on both sides as wide as the list above the map. */
@OptIn(ExperimentalMaterial3Api::class)
private val MaxContentWidth = BottomSheetDefaults.SheetMaxWidth - ScreenPadding * 2

/** The space left and right of the content. On tablets it grows, so the content stays easy to read. */
internal val SidePadding: Dp
    @Composable get() = maxOf(ScreenPadding, (LocalWindowInfo.current.containerDpSize.width - MaxContentWidth) / 2)

/** The space around the content. */
internal val PagePadding: PaddingValues
    @Composable get() = PaddingValues(horizontal = SidePadding, vertical = ScreenPadding)

/** The same for a page whose first item brings its own space above. */
internal val PagePaddingWithoutTop: PaddingValues
    @Composable get() = PaddingValues(start = SidePadding, end = SidePadding, bottom = ScreenPadding)
