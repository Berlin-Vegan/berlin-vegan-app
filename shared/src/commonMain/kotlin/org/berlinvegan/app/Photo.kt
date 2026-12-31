package org.berlinvegan.app

/**
 * The [largeUrl] is for the full screen, where the user can zoom in. The [previewUrl] is the one that a row shows, so it
 * can stand in until the photo is loaded.
 */
data class Photo(
    val url: String,
    val width: Int,
    val height: Int,
    val caption: String? = null,
    val largeUrl: String = url,
    val previewUrl: String = url,
) {
    val aspectRatio: Float get() = width.toFloat() / height
}
