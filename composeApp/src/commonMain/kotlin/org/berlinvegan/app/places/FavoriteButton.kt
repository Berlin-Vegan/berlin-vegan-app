package org.berlinvegan.app.places

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch
import org.berlinvegan.app.WithTooltip
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.add_favorite
import org.berlinvegan.app.resources.favorite
import org.berlinvegan.app.resources.favorite_border
import org.berlinvegan.app.resources.remove_favorite
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Pushes the heart to about 1.3 times its size before it springs back. */
private const val BOUNCE_SPEED = 10f

/** How the heart and a selected pin spring. */
internal val Bounce = spring<Float>(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow)

/** The heart springs and the phone vibrates shortly, so the user sees and feels the tap. */
@Composable
internal fun FavoriteButton(isFavorite: Boolean, onToggle: () -> Unit) {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val haptics = LocalHapticFeedback.current
    val label = stringResource(if (isFavorite) Res.string.remove_favorite else Res.string.add_favorite)
    WithTooltip(label) {
        IconToggleButton(
            checked = isFavorite,
            onCheckedChange = { isChecked ->
                val feedback = if (isChecked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                haptics.performHapticFeedback(feedback)
                scope.launch { scale.animateTo(1f, Bounce, initialVelocity = BOUNCE_SPEED) }
                onToggle()
            },
            colors = IconButtonDefaults.iconToggleButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                checkedContainerColor = Color.Transparent,
                checkedContentColor = MaterialTheme.colorScheme.primary,
            ),
        ) {
            Icon(
                painterResource(if (isFavorite) Res.drawable.favorite else Res.drawable.favorite_border),
                label,
                Modifier.graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
            )
        }
    }
}
