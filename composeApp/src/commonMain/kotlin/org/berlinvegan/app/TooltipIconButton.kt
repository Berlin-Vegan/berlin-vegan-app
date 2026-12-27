package org.berlinvegan.app

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** A button that has only an [icon]. A long press shows its [label]. */
@Composable
internal fun TooltipIconButton(
    icon: DrawableResource,
    label: StringResource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
) {
    val text = stringResource(label)
    WithTooltip(text, modifier) {
        IconButton(onClick, enabled = enabled, colors = colors) { Icon(painterResource(icon), text) }
    }
}

/** Shows the [label] after a long press on the [button]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WithTooltip(label: String, modifier: Modifier = Modifier, button: @Composable () -> Unit) {
    // The tooltip box does not pass on the position in the parent.
    Box(modifier) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
            tooltip = { PlainTooltip { Text(label) } },
            state = rememberTooltipState(),
            content = button,
        )
    }
}
