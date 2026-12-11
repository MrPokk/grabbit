package com.grabbit.data.search

import com.grabbit.core.AppLog
import com.grabbit.core.FetchStage
import com.grabbit.core.FetchTrace
import com.grabbit.core.Limits
import com.grabbit.core.MediaPlatform
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

private const val TAG = "TikTokSearch"

/**
 * TikTok refuses its own search API without a signed-in session and yt-dlp has no TikTok search
 * extractor, so the query goes to Bing video search and [TikTokSearchParser] reads the TikTok cards
 * it indexes. Emits through the same [MediaSearchProvider] contract as YouTube, so the UI needs no
 * special path.
 */
class TikTokMediaSearchProvider
    @Inject
    constructor(
        private val webSearch: WebSearch,
    ) : MediaSearchProvider {
        override fun supports(platform: MediaPlatform): Boolean = platform == MediaPlatform.TIKTOK

        override fun search(
            platform: MediaPlatform,
            query: String,
            limit: Int,
            trace: FetchTrace?,
        ): Flow<List<MediaSearchResult>> =
            flow {
                val trimmed = query.trim()
                if (trimmed.isEmpty()) {
                    emit(emptyList())
                    return@flow
                }
                val capped = limit.coerceIn(1, Limits.MAX_SEARCH_RESULTS)
                val startedAt = FetchTrace.startedAt()
                val results = TikTokSearchParser.parse(webSearch.html("tiktok $trimmed"), capped)
                trace?.record(FetchStage.SEARCH, FetchTrace.sinceMs(startedAt))
                AppLog.d(TAG) { "query=$trimmed results=${results.size}" }
                emit(results)
            }
    }
