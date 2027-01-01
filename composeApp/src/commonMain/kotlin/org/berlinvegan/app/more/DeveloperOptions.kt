package org.berlinvegan.app.more

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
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
import org.berlinvegan.app.resources.developer_title_logo
import org.berlinvegan.app.resources.developer_title_logo_between
import org.berlinvegan.app.resources.developer_title_name
import org.berlinvegan.app.resources.developer_title_name_logo
import org.berlinvegan.app.resources.developer_title_name_plain_logo
import org.berlinvegan.app.resources.developer_title_plain_logo
import org.berlinvegan.app.resources.light_mode
import org.berlinvegan.app.resources.logo
import org.berlinvegan.app.resources.logo_plain
import org.berlinvegan.app.resources.schedule
import org.berlinvegan.app.resources.smartphone
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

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

/** Where the name of the app is, seen from the logo. */
internal enum class NamePosition { Before, Around, Missing }

/** What the start screen shows as its title. */
internal enum class HomeTitleStyle(
    val label: StringResource,
    val namePosition: NamePosition,
    val logo: DrawableResource?,
) {
    Name(Res.string.developer_title_name, NamePosition.Before, null),
    NameAndLogo(Res.string.developer_title_name_logo, NamePosition.Before, Res.drawable.logo),
    NameAndPlainLogo(Res.string.developer_title_name_plain_logo, NamePosition.Before, Res.drawable.logo_plain),
    Logo(Res.string.developer_title_logo, NamePosition.Missing, Res.drawable.logo),
    PlainLogo(Res.string.developer_title_plain_logo, NamePosition.Missing, Res.drawable.logo_plain),
    LogoBetween(Res.string.developer_title_logo_between, NamePosition.Around, Res.drawable.logo_plain),
    ;

    val isCentered: Boolean get() = namePosition != NamePosition.Before
}

/** The [code] is null for the language of the system. */
internal enum class Language(val label: StringResource, val code: String?) {
    System(Res.string.developer_language_system, null),
    German(Res.string.developer_language_german, "de"),
    English(Res.string.developer_language_english, "en"),
}

/**
 * Shows parts of the app that otherwise appear only at certain times or with other settings of the system. Only the app
 * for testers has them. Nothing is stored, so a restart of the app resets everything.
 */
internal class DeveloperOptions : ViewModel() {
    var timeOfDay by mutableStateOf(TimeOfDay.Automatic)
    var isWorldVeganDay by mutableStateOf(false)
    var design by mutableStateOf(Design.System)
    var language by mutableStateOf(Language.System)
    var homeTitle by mutableStateOf(HomeTitleStyle.NameAndLogo)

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
