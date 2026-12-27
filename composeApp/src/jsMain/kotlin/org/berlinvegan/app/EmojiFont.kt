package org.berlinvegan.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.InternalComposeApi
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.text.platform.WebUnresolvedSymbolsRegistry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.berlinvegan.app.resources.Res

/** Each file has a part of the emojis. */
private const val FILE_COUNT = 10

/**
 * Loads the font for emojis, which Compose does not have in browsers. Compose can load missing fonts from a server, but
 * it asks for a file that is not there several times per second and does not stop.
 */
@OptIn(InternalComposeApi::class)
@Composable
internal fun EmojiFont() {
    val resolver = LocalFontFamilyResolver.current
    LaunchedEffect(resolver) {
        repeat(FILE_COUNT) { index ->
            launch {
                try {
                    val name = "emoji-$index"
                    resolver.preload(FontFamily(Font(name, Res.readBytes("files/$name.woff2"))))
                    // Draws the text on the screen again. Compose does the same after loading a font.
                    WebUnresolvedSymbolsRegistry.onNewFontInstalled()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    // An error of the browser is no Exception in Kotlin.
                    println("Loading the font for emojis failed: $e")
                }
            }
        }
    }
}
