@file:JsModule("ical.js")

package org.berlinvegan.app.events

import kotlin.js.Date

/** The parts of the library ical.js that the app uses. */
@JsName("default")
internal external object Ical {

    class Time {
        val year: Int
        val month: Int
        val day: Int
        val hour: Int
        val minute: Int
        val second: Int
        val isDate: Boolean
        val zone: Zone?

        companion object {
            /** For example "2027-01-15". */
            fun fromDateString(text: String): Time

            /** For example "2027-01-15T19:00:00". */
            fun fromDateTimeString(text: String): Time

            /** Without the parts of a second. */
            fun fromJSDate(date: Date, useUTC: Boolean): Time
        }
    }

    class Zone {
        val tzid: String
    }

    class Recur {
        var until: Time?
        fun iterator(start: Time): RecurIterator

        companion object {
            fun fromString(text: String): Recur
        }
    }

    class RecurIterator {
        fun next(): Time?
    }

    class Component(name: String) {
        fun addPropertyWithValue(name: String, value: Any)
        fun addSubcomponent(component: Component)
        override fun toString(): String
    }
}
