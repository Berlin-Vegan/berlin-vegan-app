package org.berlinvegan.app.more

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.berlinvegan.app.BerlinTimeZone
import org.berlinvegan.app.home.worldVeganDay
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.dark_mode
import org.berlinvegan.app.resources.developer_automatic
import org.berlinvegan.app.resources.developer_day
import org.berlinvegan.app.resources.developer_design_dark
import org.berlinvegan.app.resources.developer_design_light
import org.berlinvegan.app.resources.developer_design_system
import org.berlinvegan.app.resources.developer_language_english
import org.berlinvegan.app.resources.developer_language_german
import org.berlinvegan.app.resources.developer_language_system
import org.berlinvegan.app.resources.developer_night
import org.berlinvegan.app.resources.light_mode
import org.berlinvegan.app.resources.schedule
import org.berlinvegan.app.resources.smartphone
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

private const val TAPS_TO_UNLOCK = 3
private val LongestPause = 1.seconds

/** Which version of an animation to show. */
internal enum class TimeOfDay(val label: StringResource, val icon: DrawableResource) {
    Automatic(Res.string.developer_automatic, Res.drawable.schedule),
    Day(Res.string.developer_day, Res.drawable.light_mode),
    Night(Res.string.developer_night, Res.drawable.dark_mode),
}

internal enum class Design(val label: StringResource, val icon: DrawableResource) {
    System(Res.string.developer_design_system, Res.drawable.smartphone),
    Light(Res.string.developer_design_light, Res.drawable.light_mode),
    Dark(Res.string.developer_design_dark, Res.drawable.dark_mode),
}

/** The [code] is null for the language of the system. */
internal enum class Language(val label: StringResource, val code: String?) {
    System(Res.string.developer_language_system, null),
    German(Res.string.developer_language_german, "de"),
    English(Res.string.developer_language_english, "en"),
}

/**
 * Shows parts of the app that otherwise appear only at certain times or with other settings of the system. Three quick
 * taps on "More" unlock them if they are available. Nothing is stored, so a restart of the app resets everything.
 */
internal class DeveloperOptions(
    private val timeSource: TimeSource = TimeSource.Monotonic,
    private val isAvailable: Boolean = true,
) : ViewModel() {
    var isUnlocked by mutableStateOf(false)
        private set
    var timeOfDay by mutableStateOf(TimeOfDay.Automatic)
    var isWorldVeganDay by mutableStateOf(false)
    var design by mutableStateOf(Design.System)
    var language by mutableStateOf(Language.System)

    private var tapCount = 0
    private var lastTap: TimeMark? = null

    fun onMoreTapped() {
        val isQuick = lastTap?.let { it.elapsedNow() <= LongestPause } ?: false
        tapCount = if (isQuick) tapCount + 1 else 1
        lastTap = timeSource.markNow()
        if (isAvailable && tapCount >= TAPS_TO_UNLOCK) isUnlocked = true
    }

    /** The date for all screens. The time of day stays the real one. */
    fun dateFor(now: LocalDateTime): LocalDateTime =
        if (isWorldVeganDay) LocalDateTime(worldVeganDay(now.year), now.time) else now

    /** Whether the animations show the night, for the [now] of the screens. */
    fun isNight(now: LocalDateTime): Boolean = when (timeOfDay) {
        TimeOfDay.Automatic -> isNightInBerlin(now.toInstant(BerlinTimeZone, TransitionHandler.USE_OFFSET_BEFORE))
        TimeOfDay.Day -> false
        TimeOfDay.Night -> true
    }

    fun isDark(isSystemDark: Boolean): Boolean = when (design) {
        Design.System -> isSystemDark
        Design.Light -> false
        Design.Dark -> true
    }
}
