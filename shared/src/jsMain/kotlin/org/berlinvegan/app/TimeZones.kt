package org.berlinvegan.app

/** Loading this module makes the time zones known to kotlinx-datetime. The larger one covers 300 years. */
@JsModule("@js-joda/timezone/dist/js-joda-timezone-60-year-range.esm.js")
private external object TimeZones

/** Kotlin leaves out a module that nobody uses, and an exported one counts as used. */
@OptIn(ExperimentalJsExport::class)
@JsExport
val timeZones: Any = TimeZones
