package org.berlinvegan.app

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

/**
 * Takes the place of a card until the first download is done, so the parts below do not move. Its content has about
 * the size of the real one, in gray areas that slowly get lighter and darker.
 */
@Composable
internal fun PlaceholderCard(content: @Composable ColumnScope.() -> Unit) {
    val alpha by rememberInfiniteTransition().animateFloat(
        initialValue = 1f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1000), RepeatMode.Reverse),
    )
    RaisedCard(Modifier.clearAndSetSemantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }) {
        Column(Modifier.graphicsLayer { this.alpha = alpha }, content = content)
    }
}

@Composable
internal fun PlaceholderBox(modifier: Modifier = Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant))
}

/** Takes the place of a line of text in this [style]. The [width] is a part of the available one. */
@Composable
internal fun PlaceholderLine(style: TextStyle, width: Float) {
    Box(Modifier.fillMaxWidth(width)) {
        // Gives the line its height, also with a larger font.
        Text("", style = style)
        PlaceholderBox(Modifier.matchParentSize().padding(vertical = 3.dp).clip(RoundedCornerShape(4.dp)))
    }
}
