package org.berlinvegan.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.retry
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun LoadFailedCard(
    message: StringResource,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MessageCard(stringResource(message), stringResource(Res.string.retry), onRetry, modifier)
}

@Composable
internal fun Hint(text: String, modifier: Modifier = Modifier, icon: DrawableResource? = null) {
    val color = MaterialTheme.colorScheme.tertiary
    val style = MaterialTheme.typography.bodyMedium
    if (icon == null) Text(text, modifier, color, style = style) else IconText(icon, text, modifier, color, style)
}

@Composable
internal fun IconText(
    icon: DrawableResource,
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
) {
    Row(modifier, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Icon(painterResource(icon), null, Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, color = color, style = style)
    }
}

/** Without an [action] there is only the message. */
@Composable
fun MessageCard(message: String, action: String?, onAction: () -> Unit, modifier: Modifier = Modifier) {
    RaisedCard(modifier) {
        Row(
            Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(message, Modifier.weight(1f))
            if (action != null) TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
fun RaisedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val click = if (onClick == null) Modifier else Modifier.clip(CardDefaults.shape).clickable(onClick = onClick)
    Card(
        modifier = modifier.then(click).fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.raised),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        content = content,
    )
}

@Composable
internal fun SmallLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondaryContainer,
) = Badge(modifier, containerColor = color) { Text(text, Modifier.padding(horizontal = 4.dp)) }
