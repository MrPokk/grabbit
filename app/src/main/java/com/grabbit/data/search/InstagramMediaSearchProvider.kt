package com.grabbit.data.search

import com.grabbit.core.AppLog
import com.grabbit.core.ErrorMapper
import com.grabbit.core.FetchStage
import com.grabbit.core.FetchTrace
import com.grabbit.core.Limits
import com.grabbit.core.MediaPlatform
import com.grabbit.data.ytdlp.InfoException
import com.grabbit.data.ytdlp.YtDlpEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

private const val TAG = "InstagramSearch"

internal object InstagramSearchQuery {
    fun hashtag(query: String): String? =
        query
            .trim()
            .removePrefix("#")
            .filter { it.isLetterOrDigit() || it == '_' }
            .lowercase(Locale.ROOT)
            .take(Limits.MAX_HASHTAG_LENGTH)
            .ifEmpty { null }
}

class InstagramMediaSearchProvider
    @Inject
    constructor(
        private val ytDlp: YtDlpEngine,
    ) : MediaSearchProvider {
        override fun supports(platform: MediaPlatform): Boolean = platform == MediaPlatform.INSTAGRAM

        override fun search(
            platform: MediaPlatform,
            query: String,
            limit: Int,
            trace: FetchTrace?,
        ): Flow<List<MediaSearchResult>> =
            flow {
                val tag = InstagramSearchQuery.hashtag(query)
                if (tag == null) {
                    emit(emptyList())
                    return@flow
                }
                val startedAt = FetchTrace.startedAt()
                val results =
                    try {
                        ytDlp
                            .fetch(
                                "https://www.instagram.com/explore/tags/$tag/",
                                loadMixAsPlaylist = false,
                                processId = UUID.randomUUID().toString(),
                                bypassCache = false,
                                trace = trace,
                            ).toSearchResults(platform)
                            .take(limit)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: InfoException) {
                        throw SearchException(e.error, e)
                    } catch (e: Exception) {
                        AppLog.e(TAG, "search failed", e)
                        throw SearchException(ErrorMapper.fromThrowable(e), e)
                    }
                trace?.record(FetchStage.SEARCH, FetchTrace.sinceMs(startedAt))
                emit(results)
            }
    }
