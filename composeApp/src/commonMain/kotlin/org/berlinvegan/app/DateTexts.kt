package org.berlinvegan.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import org.berlinvegan.app.resources.Res
import org.berlinvegan.app.resources.date
import org.berlinvegan.app.resources.date_with_weekday
import org.berlinvegan.app.resources.date_with_year
import org.berlinvegan.app.resources.day_with_events
import org.berlinvegan.app.resources.month_and_year
import org.berlinvegan.app.resources.months
import org.berlinvegan.app.resources.weekdays_long
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** Loads the texts for dates once. The month shows about 100 dates at the same time, loading each text is too slow. */
@Composable
internal fun rememberDateTexts(): DateTexts {
    val months = stringArrayResource(Res.array.months)
    val weekdays = stringArrayResource(Res.array.weekdays_long)
    val date = stringResource(Res.string.date)
    val dateWithYear = stringResource(Res.string.date_with_year)
    val dateWithWeekday = stringResource(Res.string.date_with_weekday)
    val monthAndYear = stringResource(Res.string.month_and_year)
    val dayWithEvents = stringResource(Res.string.day_with_events)
    return remember(months, weekdays, date, dateWithYear, dateWithWeekday, monthAndYear, dayWithEvents) {
        DateTexts(months, weekdays, date, dateWithYear, dateWithWeekday, monthAndYear, dayWithEvents)
    }
}

internal class DateTexts(
    private val months: List<String>,
    private val weekdays: List<String>,
    private val date: String,
    private val dateWithYear: String,
    private val dateWithWeekday: String,
    private val monthAndYear: String,
    private val dayWithEvents: String,
) {
    /** For example "January 3", with the year if it is not the current one. */
    fun date(date: LocalDate, today: LocalDate): String =
        if (date.year == today.year) withoutYear(date) else withYear(date)

    /** For example "January 3, 2026". */
    fun withYear(date: LocalDate): String = dateWithYear.fill(withoutYear(date), date.year)

    fun withWeekday(date: LocalDate, today: LocalDate): String =
        dateWithWeekday.fill(weekdays.getOrElse(date.dayOfWeek.isoDayNumber - 1) { "" }, date(date, today))

    fun month(date: LocalDate): String = monthAndYear.fill(monthName(date), date.year)

    fun withEvents(date: LocalDate, today: LocalDate, count: Int): String =
        dayWithEvents.fill(withWeekday(date, today), count)

    private fun withoutYear(date: LocalDate) = this.date.fill(date.day, monthName(date))

    private fun monthName(date: LocalDate) = months.getOrElse(date.month.ordinal) { "" }
}

private val Placeholder = Regex("""%(\d)\$[ds]""")

private fun String.fill(vararg values: Any): String =
    Placeholder.replace(this) { values[it.groupValues[1].toInt() - 1].toString() }

@Composable
internal fun dateText(date: LocalDate, today: LocalDate): String = rememberDateTexts().date(date, today)

@Composable
internal fun dateWithYear(date: LocalDate): String = rememberDateTexts().withYear(date)

@Composable
internal fun dateWithWeekday(date: LocalDate, today: LocalDate): String = rememberDateTexts().withWeekday(date, today)
