package org.berlinvegan.app

import kotlinx.browser.window

/**
 * The app is made for a phone: the user swipes through photos and months, and pulls a photo down to close it. Compose
 * ignores such moves of a mouse. So while its main button is pressed, the mouse counts as a finger. The wheel and
 * everything that appears below the mouse without a click stay as they are.
 */
internal fun treatMouseAsFinger() {
    var isPressed = false
    listOf("pointerdown", "pointermove", "pointerup", "pointercancel").forEach { type ->
        // This listener comes before the ones of Compose, which then read the changed type.
        window.addEventListener(type, { event ->
            val pointer = event.asDynamic()
            if (pointer.pointerType != "mouse") return@addEventListener
            if (type == "pointerdown") isPressed = pointer.button == 0
            if (isPressed) js("Object").defineProperty(event, "pointerType", js("({ value: 'touch' })"))
            if (type == "pointerup" || type == "pointercancel") isPressed = false
        }, true)
    }
}
