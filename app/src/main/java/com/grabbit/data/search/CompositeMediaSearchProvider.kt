package com.grabbit.data.search

import com.grabbit.core.AppLog
import com.grabbit.core.FetchStage
import com.grabbit.core.FetchTrace
import com.grabbit.core.MediaPlatform
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

private const val TAG = "CompositeSearch"

class CompositeMediaSearchProvider
    @Inject
    constructor(
        youtube: YouTubeMediaSearchProvider,
        tiktok: TikTokMediaSearchProvider,
        instagram: InstagramMediaSearchProvider,
        private val cache: SearchCache,
    ) : MediaSearchProvider {
        private val providers: List<MediaSearchProvider> = listOf(youtube, tiktok, instagram)

        override fun supports(platform: MediaPlatform): Boolean = providers.any { it.supports(platform) }

        override fun search(
            platform: MediaPlatform,
            query: String,
            limit: Int,
            trace: FetchTrace?,
        ): Flow<List<MediaSearchResult>> =
            flow {
                val key = SearchCache.key(platform, query, limit)
                val cacheStartedAt = FetchTrace.startedAt()
                val cached = cache.get(key)
                trace?.record(FetchStage.CACHE_LOOKUP, FetchTrace.sinceMs(cacheStartedAt))
                if (cached != null) {
                    emit(cached)
                    return@flow
                }

                val provider = providers.firstOrNull { it.supports(platform) }
                if (provider == null) {
                    // Not silently swallowed: no provider for this platform would emit nothing otherwise.
                    AppLog.e(TAG, "no search provider for platform=$platform query='${query.trim()}'")
                    return@flow
                }
                var last: List<MediaSearchResult> = emptyList()
                try {
                    provider.search(platform, query, limit, trace).collect { results ->
                        last = results
                        emit(results)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Surface provider failures: log via AppLog and rethrow, never swallow into an empty list.
                    AppLog.e(TAG, "provider=${provider.javaClass.simpleName} platform=$platform search failed", e)
                    throw e
                }
                cache.put(key, last)
            }
    }
