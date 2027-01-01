package org.berlinvegan.app.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.berlinvegan.app.more.HomeTitleStyle
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.app_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The name of the app, the logo or both. */
@Composable
internal fun HomeTitle(style: HomeTitleStyle) {
    val name = stringResource(Res.string.app_title)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (style.showsName) {
            Text(name, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        style.logo?.let { Image(painterResource(it), contentDescription = name.takeUnless { style.showsName }) }
    }
}
