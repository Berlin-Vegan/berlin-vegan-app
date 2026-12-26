package org.berlinvegan.app.events

import androidx.compose.runtime.Composable

/** Opens the calendar app with a new entry for the event. Returns false if there is no calendar app. */
@Composable
internal expect fun rememberAddToCalendar(): (Event) -> Boolean
