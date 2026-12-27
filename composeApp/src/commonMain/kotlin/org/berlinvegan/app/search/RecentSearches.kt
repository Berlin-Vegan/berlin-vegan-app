package org.berlinvegan.app.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.berlinvegan.app.SegmentedRow
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.clear_recent_searches
import org.berlinvegan.app.resources.history
import org.berlinvegan.app.resources.recent_searches
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The last searches. A tap repeats one of them. */
@Composable
internal fun RecentSearches(
    searches: List<String>,
    onSelect: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.recent_searches),
                modifier = Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            TextButton(onClick = onClear) { Text(stringResource(Res.string.clear_recent_searches)) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            searches.forEachIndexed { index, search ->
                SegmentedRow(
                    index = index,
                    count = searches.size,
                    onClick = { onSelect(search) },
                    leadingContent = { Icon(painterResource(Res.drawable.history), contentDescription = null) },
                ) { Text(search, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
    }
}
