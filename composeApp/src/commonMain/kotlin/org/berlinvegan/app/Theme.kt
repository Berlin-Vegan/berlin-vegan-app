package org.berlinvegan.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Color roles from the Stitch design, see docs/design. */
private val LightColors = lightColorScheme(
    primary = Color(0xFF426600),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF588017),
    onPrimaryContainer = Color(0xFFFAFFE9),
    inversePrimary = Color(0xFFA7D564),
    secondary = Color(0xFF3B692B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB9EEA1),
    onSecondaryContainer = Color(0xFF3F6E2F),
    tertiary = Color(0xFF7B5500),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF9B6C00),
    onTertiaryContainer = Color(0xFFFFFBFF),
    background = Color(0xFFFBF9F1),
    onBackground = Color(0xFF1B1C17),
    surface = Color(0xFFFBF9F1),
    onSurface = Color(0xFF1B1C17),
    surfaceVariant = Color(0xFFE4E3DB),
    onSurfaceVariant = Color(0xFF434939),
    surfaceTint = Color(0xFF446900),
    inverseSurface = Color(0xFF30312C),
    inverseOnSurface = Color(0xFFF2F1E9),
    outline = Color(0xFF747968),
    outlineVariant = Color(0xFFC3C9B5),
    surfaceBright = Color(0xFFFBF9F1),
    surfaceDim = Color(0xFFDBDAD2),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF5F4EC),
    surfaceContainer = Color(0xFFEFEEE6),
    surfaceContainerHigh = Color(0xFFEAE8E0),
    surfaceContainerHighest = Color(0xFFE4E3DB),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
)

/** The design has no dark screens. These are the matching dark tones of the same Material colors. */
private val DarkColors = darkColorScheme(
    primary = Color(0xFFA7D564),
    onPrimary = Color(0xFF213600),
    primaryContainer = Color(0xFF324F00),
    onPrimaryContainer = Color(0xFFC2F27D),
    inversePrimary = Color(0xFF446900),
    secondary = Color(0xFFA0D48A),
    onSecondary = Color(0xFF0B3900),
    secondaryContainer = Color(0xFF245015),
    onSecondaryContainer = Color(0xFFBCF1A4),
    tertiary = Color(0xFFFABC4D),
    onTertiary = Color(0xFF422C00),
    tertiaryContainer = Color(0xFF5F4100),
    onTertiaryContainer = Color(0xFFFFDEAC),
    background = Color(0xFF13140F),
    onBackground = Color(0xFFE4E3DB),
    surface = Color(0xFF13140F),
    onSurface = Color(0xFFE4E3DB),
    surfaceVariant = Color(0xFF434939),
    onSurfaceVariant = Color(0xFFC3C9B5),
    surfaceTint = Color(0xFFA7D564),
    inverseSurface = Color(0xFFE4E3DB),
    inverseOnSurface = Color(0xFF30312C),
    outline = Color(0xFF8D9380),
    outlineVariant = Color(0xFF434939),
    surfaceBright = Color(0xFF393A34),
    surfaceDim = Color(0xFF13140F),
    surfaceContainerLowest = Color(0xFF0D0F0A),
    surfaceContainerLow = Color(0xFF1B1C17),
    surfaceContainer = Color(0xFF1F201B),
    surfaceContainerHigh = Color(0xFF2A2B25),
    surfaceContainerHighest = Color(0xFF353630),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

val ColorScheme.isDark: Boolean get() = surface.luminance() < 0.5f

/** For cards and controls above the map or the list: white, or a lighter gray in the dark theme. */
val ColorScheme.raised: Color get() = if (isDark) surfaceContainerHigh else surfaceContainerLowest

/**
 * From few events on a day to many. The steps differ clearly in lightness (L* 94, 81, 68, 55 and in the dark theme 22,
 * 32, 42, 60), so people with a color vision deficiency can tell them apart.
 */
val ColorScheme.eventLevels: List<Color> get() = if (isDark) DarkEventLevels else LightEventLevels

private val LightEventLevels = listOf(Color(0xFFE9F1D7), Color(0xFFBBD192), Color(0xFF8FB156), Color(0xFF68902A))
private val DarkEventLevels = listOf(Color(0xFF303723), Color(0xFF42502A), Color(0xFF556A32), Color(0xFF7A9C42))

@Composable
fun BerlinVeganTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}
