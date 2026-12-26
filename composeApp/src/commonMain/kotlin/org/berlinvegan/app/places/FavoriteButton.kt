package org.berlinvegan.app.places

import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.add_favorite
import org.berlinvegan.app.resources.favorite
import org.berlinvegan.app.resources.favorite_border
import org.berlinvegan.app.resources.remove_favorite
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FavoriteButton(isFavorite: Boolean, onToggle: () -> Unit) {
    IconToggleButton(
        checked = isFavorite,
        onCheckedChange = { onToggle() },
        colors = IconButtonDefaults.iconToggleButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = Color.Transparent,
            checkedContentColor = MaterialTheme.colorScheme.primary,
        ),
    ) {
        Icon(
            painterResource(if (isFavorite) Res.drawable.favorite else Res.drawable.favorite_border),
            stringResource(if (isFavorite) Res.string.remove_favorite else Res.string.add_favorite),
        )
    }
}
