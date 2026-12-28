package org.berlinvegan.app

import android.content.Context
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.network.CacheStrategy
import coil3.network.NetworkRequest
import coil3.network.NetworkResponse
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.Options

@OptIn(ExperimentalCoilApi::class)
internal fun photoLoader(context: Context): ImageLoader = ImageLoader.Builder(context)
    .components { add(OkHttpNetworkFetcherFactory(cacheStrategy = { PhotoCacheStrategy })) }
    .build()

/**
 * Coil also stores answers like "not found" and never asks again. But a photo can be missing only for a while, for
 * example if somebody adds a place before its photos.
 */
@OptIn(ExperimentalCoilApi::class)
internal object PhotoCacheStrategy : CacheStrategy by CacheStrategy.DEFAULT {

    override suspend fun write(
        cacheResponse: NetworkResponse?,
        networkRequest: NetworkRequest,
        networkResponse: NetworkResponse,
        options: Options,
    ): CacheStrategy.WriteResult =
        if (networkResponse.code >= 400) CacheStrategy.WriteResult.DISABLED
        else CacheStrategy.DEFAULT.write(cacheResponse, networkRequest, networkResponse, options)
}
