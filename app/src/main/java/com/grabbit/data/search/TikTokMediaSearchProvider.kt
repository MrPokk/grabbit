package com.grabbit.data.search

import com.grabbit.core.FetchTrace
import com.grabbit.core.MediaPlatform
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/**
 * TikTok search. Backend is an in-app WebView ([TikTokWebViewSearch], free, no API key, persisted
 * cookies + captcha passthrough), embedded in the existing provider chain; other sources unaffected.
 */
class TikTokMediaSearchProvider
    @Inject
    constructor(
        private val tiktokWebView: TikTokWebViewSearch,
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
                emit(tiktokWebView.search(trimmed, limit, trace))
            }
    }
