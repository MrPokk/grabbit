package com.grabbit.data.search

import com.grabbit.core.AppLog
import com.grabbit.core.FetchStage
import com.grabbit.core.FetchTrace
import com.grabbit.core.Limits
import com.grabbit.core.MediaPlatform
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

private const val TAG = "TikTokSearch"

class TikTokMediaSearchProvider
    @Inject
    constructor(
        private val webSearch: WebSearch,
        private val metaReader: TikTokVideoMetaReader,
    ) : MediaSearchProvider {
        override fun supports(platform: MediaPlatform): Boolean = platform == MediaPlatform.TIKTOK

        override fun search(
            platform: MediaPlatform,
            query: String,
            limit: Int,
            trace: FetchTrace?,
        ): Flow<List<MediaSearchResult>> =
            channelFlow {
                val trimmed = query.trim()
                if (trimmed.isEmpty()) {
                    send(emptyList())
                    return@channelFlow
                }
                val capped = minOf(limit, Limits.MAX_SEARCH_RESULTS)

                val searchStartedAt = FetchTrace.startedAt()
                val html = webSearch.html("site:tiktok.com video $trimmed")
                val base = TikTokSearchParser.parse(html, capped)
                trace?.record(FetchStage.SEARCH, FetchTrace.sinceMs(searchStartedAt))
                AppLog.d(TAG) { "query=$trimmed html=${html.length} results=${base.size}" }

                // Show the bare list first: enrichment costs one request per item.
                send(base)
                if (base.isEmpty()) return@channelFlow

                val enrichStartedAt = FetchTrace.startedAt()
                val lock = Mutex()
                val enriched = HashMap<Int, MediaSearchResult>()
                coroutineScope {
                    base.forEachIndexed { index, result ->
                        launch {
                            val updated = enrich(result)
                            val snapshot =
                                lock.withLock {
                                    enriched[index] = updated
                                    base.mapIndexed { i, item -> enriched[i] ?: item }
                                }
                            send(snapshot)
                        }
                    }
                }
                trace?.record(FetchStage.SEARCH_ENRICH, FetchTrace.sinceMs(enrichStartedAt))
            }

        private suspend fun enrich(result: MediaSearchResult): MediaSearchResult {
            val meta =
                try {
                    metaReader.read(result.url)
                } catch (e: SearchException) {
                    AppLog.d(TAG) { "metadata failed for ${result.url}: ${e.message}" }
                    null
                } ?: return result
            return result.copy(
                title = meta.title?.takeIf { it.isNotBlank() } ?: result.title,
                thumbnail = meta.thumbnail ?: result.thumbnail,
                uploader = meta.uploader ?: result.uploader,
                durationSeconds = meta.durationSeconds ?: result.durationSeconds,
            )
        }
    }
