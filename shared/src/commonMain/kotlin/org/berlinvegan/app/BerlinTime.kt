package org.berlinvegan.app

import kotlin.time.Clock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime

val BerlinTimeZone: TimeZone = TimeZoneContext.System.get("Europe/Berlin")

/** All times in the app are local times in Berlin, also if the phone uses another time zone. */
fun berlinTime(): LocalDateTime = Clock.System.now().toLocalDateTime(BerlinTimeZone)
