package org.berlinvegan.app

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.load_failed
import org.berlinvegan.app.resources.retry
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun LoadFailedCard(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    message: StringResource = Res.string.load_failed,
) {
    MessageCard(stringResource(message), stringResource(Res.string.retry), onRetry, modifier)
}

@Composable
internal fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun MessageCard(message: String, action: String, onAction: () -> Unit, modifier: Modifier = Modifier) {
    RaisedCard(modifier) {
        Row(
            Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(message, Modifier.weight(1f))
            TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
fun RaisedCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.raised),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        content = content,
    )
}
