package com.grabbit.data.search

import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WebSearch
    @Inject
    constructor(
        private val http: SearchHttp,
    ) {
        suspend fun html(query: String): String {
            val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
            return http.get(BRAVE + encoded)
        }

        private companion object {
            const val BRAVE = "https://search.brave.com/search?q="
        }
    }
