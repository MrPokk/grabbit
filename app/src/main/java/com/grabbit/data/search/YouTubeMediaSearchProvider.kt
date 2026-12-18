package com.grabbit.data.search

import com.grabbit.core.AppLog
import com.grabbit.core.ErrorMapper
import com.grabbit.core.FetchStage
import com.grabbit.core.FetchTrace
import com.grabbit.core.Limits
import com.grabbit.core.MediaPlatform
import com.grabbit.data.extract.EngineKind
import com.grabbit.data.extract.ExtractionEnginePreference
import com.grabbit.data.newpipe.NewPipeEngine
import com.grabbit.data.settings.SettingsRepository
import com.grabbit.data.ytdlp.FetchedMedia
import com.grabbit.data.ytdlp.InfoException
import com.grabbit.data.ytdlp.YtDlpEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.UUID
import javax.inject.Inject

private const val TAG = "YouTubeSearch"

object SearchTargets {
    fun youtube(
        query: String,
        limit: Int,
    ): String = "ytsearch${limit.coerceIn(1, Limits.MAX_SEARCH_RESULTS)}:${query.trim()}"
}

/**
 * YouTube search. NewPipeExtractor's InnerTube search answers in one request; yt-dlp is only the
 * fallback because spawning the Python process costs seconds on device.
 */
class YouTubeMediaSearchProvider
    @Inject
    constructor(
        private val ytDlp: YtDlpEngine,
        private val newPipe: NewPipeEngine,
        private val settings: SettingsRepository,
    ) : MediaSearchProvider {
        override fun supports(platform: MediaPlatform): Boolean = platform == MediaPlatform.YOUTUBE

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
                emit(results(trimmed, limit, trace))
            }

        private suspend fun results(
            query: String,
            limit: Int,
            trace: FetchTrace?,
        ): List<MediaSearchResult> {
            val startedAt = FetchTrace.startedAt()
            val newPipeFirst = settings.current().extractionEngine == ExtractionEnginePreference.AUTO
            val fast = if (newPipeFirst) searchWithNewPipe(query, limit, trace) else emptyList()
            val results =
                if (fast.isNotEmpty()) {
                    trace?.setEngine(EngineKind.NEWPIPE.logName)
                    fast
                } else {
                    val fallback = searchWithYtDlp(query, limit, trace)
                    trace?.setEngine(EngineKind.YTDLP.logName)
                    fallback
                }
            trace?.record(FetchStage.SEARCH, FetchTrace.sinceMs(startedAt))
            return results
        }

        @Suppress("TooGenericExceptionCaught") // NewPipe boundary: old-Android Errors fall back, not crash.
        private suspend fun searchWithNewPipe(
            query: String,
            limit: Int,
            trace: FetchTrace?,
        ): List<MediaSearchResult> =
            try {
                newPipe.searchYouTube(query, limit, trace)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                AppLog.e(TAG, "newpipe search failed, falling back to yt-dlp", e)
                emptyList()
            }

        @Suppress("TooGenericExceptionCaught") // yt-dlp boundary: old-Android Errors become search errors, not crashes.
        private suspend fun searchWithYtDlp(
            query: String,
            limit: Int,
            trace: FetchTrace?,
        ): List<MediaSearchResult> =
            try {
                ytDlp
                    .fetch(
                        SearchTargets.youtube(query, limit),
                        loadMixAsPlaylist = false,
                        processId = UUID.randomUUID().toString(),
                        bypassCache = false,
                        trace = trace,
                    ).toSearchResults(MediaPlatform.YOUTUBE)
            } catch (e: CancellationException) {
                throw e
            } catch (e: InfoException) {
                throw SearchException(e.error, e)
            } catch (e: Throwable) {
                AppLog.e(TAG, "search failed", e)
                throw SearchException(ErrorMapper.fromThrowable(e), e)
            }
    }

internal fun FetchedMedia.toSearchResults(platform: MediaPlatform): List<MediaSearchResult> =
    when (this) {
        is FetchedMedia.Single ->
            listOf(
                MediaSearchResult(
                    platform = platform,
                    id = info.id,
                    title = info.title,
                    url = info.url,
                    thumbnail = info.thumbnail,
                    durationSeconds = info.durationSeconds,
                    uploader = info.uploader,
                ),
            )

        is FetchedMedia.Collection ->
            items.map { item ->
                MediaSearchResult(
                    platform = platform,
                    id = item.id,
                    title = item.title,
                    url = item.url,
                    thumbnail = item.thumbnail ?: thumbnail,
                    durationSeconds = item.durationSeconds,
                    uploader = uploader,
                )
            }

        is FetchedMedia.PhotoPost -> emptyList()
    }
