package com.grabbit.data.search

import com.grabbit.core.FetchStage
import com.grabbit.core.FetchTrace
import com.grabbit.core.MediaPlatform
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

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

                val provider = providers.firstOrNull { it.supports(platform) } ?: return@flow
                var last: List<MediaSearchResult> = emptyList()
                provider.search(platform, query, limit, trace).collect { results ->
                    last = results
                    emit(results)
                }
                cache.put(key, last)
            }
    }
