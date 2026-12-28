package org.berlinvegan.app

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** One of the [options] is always selected. */
@Composable
internal fun <T> SegmentedSwitch(
    options: List<T>,
    selected: T,
    label: (T) -> StringResource,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) = SegmentedSwitch(options, selected, onSelect, modifier) { Text(stringResource(label(it))) }

/** For small [content] if it [isCompact]: without a check mark, so only the color shows what is selected. */
@Composable
internal fun <T> SegmentedSwitch(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    content: @Composable (T) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(modifier) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    inactiveContainerColor = MaterialTheme.colorScheme.raised,
                ),
                contentPadding = if (isCompact) PaddingValues(0.dp) else SegmentedButtonDefaults.ContentPadding,
                icon = { if (!isCompact) SegmentedButtonDefaults.Icon(option == selected) },
            ) { content(option) }
        }
    }
}
