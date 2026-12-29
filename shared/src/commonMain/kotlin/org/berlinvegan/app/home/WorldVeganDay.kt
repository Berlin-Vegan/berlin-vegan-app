package org.berlinvegan.app.home

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

// Not in the file of the card, because the first call would also create all its drawings.

fun worldVeganDay(year: Int) = LocalDate(year, Month.NOVEMBER, 1)

fun LocalDate.isWorldVeganDay() = this == worldVeganDay(year)
