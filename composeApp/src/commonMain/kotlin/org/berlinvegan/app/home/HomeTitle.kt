package org.berlinvegan.app.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.berlinvegan.app.more.HomeTitleStyle
import org.berlinvegan.app.more.NamePosition
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.app_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The name of the app, the logo or both. */
@Composable
internal fun HomeTitle(style: HomeTitleStyle) {
    val name = stringResource(Res.string.app_title)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        // Screen readers get the name in one piece, from the logo if the name is not in front of it.
        val isNameInFront = style.namePosition == NamePosition.Before
        val isNameAround = style.namePosition == NamePosition.Around
        if (isNameInFront) NamePart(name)
        if (isNameAround) NamePart(name.substringBefore('-'), Modifier.clearAndSetSemantics {})
        style.logo?.let { Image(painterResource(it), contentDescription = name.takeUnless { isNameInFront }) }
        if (isNameAround) NamePart(name.substringAfter('-'), Modifier.clearAndSetSemantics {})
    }
}

@Composable
private fun RowScope.NamePart(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
}
