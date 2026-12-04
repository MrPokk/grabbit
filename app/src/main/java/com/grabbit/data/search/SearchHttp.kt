package com.grabbit.data.search

import com.grabbit.R
import com.grabbit.core.AppError
import com.grabbit.core.AppLog
import com.grabbit.core.ErrorMapper
import com.grabbit.core.Net
import com.grabbit.core.Timing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

private const val TAG = "SearchHttp"

/** Shared OkHttp client (connection pool + HTTP/2), bounded by the search call timeout. */
@Singleton
class SearchHttp
    @Inject
    constructor(
        baseClient: OkHttpClient,
    ) {
        private val client =
            baseClient
                .newBuilder()
                .callTimeout(Timing.SEARCH_HTTP_TIMEOUT_MS.toLong(), TimeUnit.MILLISECONDS)
                .build()

        suspend fun get(
            url: String,
            headers: Map<String, String> = emptyMap(),
        ): String =
            withContext(Dispatchers.IO) {
                val request =
                    Request
                        .Builder()
                        .url(url)
                        .header("User-Agent", Net.USER_AGENT)
                        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                        .header("Accept-Language", "en-US,en;q=0.9")
                        .apply { headers.forEach { (name, value) -> header(name, value) } }
                        .build()
                try {
                    coroutineContext.ensureActive()
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw SearchException(
                                AppError(R.string.error_search_failed, "HTTP ${response.code}"),
                            )
                        }
                        val body = response.body?.string().orEmpty()
                        AppLog.d(TAG) { "GET $url -> ${response.code} (${body.length} chars)" }
                        body
                    }
                } catch (e: SearchException) {
                    throw e
                } catch (e: IOException) {
                    AppLog.e(TAG, "search request failed", e)
                    throw SearchException(ErrorMapper.fromYtDlp(e.message), e)
                }
            }
    }
