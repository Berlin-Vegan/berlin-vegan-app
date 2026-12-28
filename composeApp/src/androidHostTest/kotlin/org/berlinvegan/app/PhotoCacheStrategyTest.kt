package org.berlinvegan.app

import android.content.ContextWrapper
import coil3.annotation.ExperimentalCoilApi
import coil3.network.NetworkRequest
import coil3.network.NetworkResponse
import coil3.request.Options
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoilApi::class)
class PhotoCacheStrategyTest {

    private val request = NetworkRequest("https://www.berlin-vegan.de/photo.jpg")

    private suspend fun stored(answer: NetworkResponse) =
        PhotoCacheStrategy.write(cacheResponse = null, request, answer, Options(ContextWrapper(null))).response

    @Test
    fun storesAPhoto() = runTest {
        val answer = NetworkResponse(code = 200)
        assertEquals(answer, stored(answer))
    }

    @Test
    fun doesNotStoreThatAPhotoIsMissing() = runTest {
        assertNull(stored(NetworkResponse(code = 404)))
    }
}
