package com.grabbit.data.search

import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bing video search. Its results carry TikTok links, title, channel and duration, which the Brave
 * web search did not return reliably and which TikTok itself refuses without a signed-in session.
 */
@Singleton
class WebSearch
    @Inject
    constructor(
        private val http: SearchHttp,
    ) {
        suspend fun html(query: String): String {
            val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
            return http.get(BING_VIDEOS + encoded)
        }

        private companion object {
            const val BING_VIDEOS = "https://www.bing.com/videos/search?q="
        }
    }
