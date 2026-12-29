package org.berlinvegan.app.places

import kotlinx.datetime.LocalTime

/** An [end] before the [start] is on the next day. */
data class OpeningTime(val start: LocalTime, val end: LocalTime) {
    /** The source uses 00:00 - 00:00 for places that never close. */
    val isAllDay: Boolean get() = start == end
}

/** Reads a time of the source such as "12:00 - 22:00". */
internal fun String.toOpeningTime() =
    OpeningTime(LocalTime.parse(substringBefore(" - ")), LocalTime.parse(substringAfter(" - ")))

/** The opening times for Monday to Sunday. Null means that no time is given. */
data class OpeningHours(
    val days: List<OpeningTime?> = List(DAYS_PER_WEEK) { null },
    val note: String? = null,
) {
    init {
        require(days.size == DAYS_PER_WEEK) { "Expected $DAYS_PER_WEEK days, got ${days.size}" }
    }

    /** False if the source gives no times. That does not mean that the place is closed. */
    val hasTimes: Boolean get() = days.any { it != null }

    /** Neighboring days with the same time as one entry. */
    fun grouped(): List<OpeningDays> = buildList {
        days.forEachIndexed { day, time ->
            val previous = lastOrNull()
            if (previous != null && previous.time == time) {
                set(lastIndex, previous.copy(lastDay = day))
            } else {
                add(OpeningDays(firstDay = day, lastDay = day, time = time))
            }
        }
    }

    companion object {
        const val DAYS_PER_WEEK = 7
        const val SUNDAY = 6
    }
}

/** Day 0 is Monday. */
data class OpeningDays(val firstDay: Int, val lastDay: Int, val time: OpeningTime?)
