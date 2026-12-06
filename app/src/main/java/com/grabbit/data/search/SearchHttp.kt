package com.grabbit.data.search

import com.grabbit.R
import com.grabbit.core.AppError
import com.grabbit.core.AppLog
import com.grabbit.core.ErrorMapper
import com.grabbit.core.Net
import com.grabbit.core.Timing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
private const val HTTP_TOO_MANY_REQUESTS = 429
private const val HTTP_SERVICE_UNAVAILABLE = 503
private const val RETRY_AFTER_SECONDS_MS = 1_000L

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
                var attempt = 0
                while (true) {
                    coroutineContext.ensureActive()
                    val result =
                        try {
                            executeOnce(request, url)
                        } catch (e: IOException) {
                            AppLog.e(TAG, "search request failed", e)
                            throw SearchException(ErrorMapper.fromYtDlp(e.message), e)
                        }
                    if (result.success) return@withContext result.body
                    if (result.retryable && attempt < Timing.SEARCH_RETRY_MAX) {
                        attempt++
                        val waitMs =
                            (result.retryAfterMs ?: backoffMs(attempt))
                                .coerceAtMost(Timing.SEARCH_RETRY_MAX_DELAY_MS)
                        AppLog.d(TAG) {
                            "GET $url -> ${result.code}, retry $attempt/${Timing.SEARCH_RETRY_MAX} in ${waitMs}ms"
                        }
                        delay(waitMs)
                        continue
                    }
                    // Not silently swallowed: log the HTTP failure and surface it.
                    AppLog.e(TAG, "search request failed: HTTP ${result.code} $url")
                    throw SearchException(AppError(R.string.error_search_failed, "HTTP ${result.code}"))
                }
                @Suppress("UNREACHABLE_CODE")
                error("unreachable")
            }

        private fun executeOnce(
            request: Request,
            url: String,
        ): Attempt =
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    AppLog.d(TAG) { "GET $url -> ${response.code} (${body.length} chars)" }
                    Attempt(success = true, body = body, code = response.code, retryAfterMs = null)
                } else {
                    Attempt(
                        success = false,
                        body = "",
                        code = response.code,
                        retryAfterMs =
                            response.header("Retry-After")?.toLongOrNull()?.times(RETRY_AFTER_SECONDS_MS),
                        retryable =
                            response.code == HTTP_TOO_MANY_REQUESTS || response.code == HTTP_SERVICE_UNAVAILABLE,
                    )
                }
            }

        private fun backoffMs(attempt: Int): Long = Timing.SEARCH_RETRY_BASE_DELAY_MS shl (attempt - 1)

        private data class Attempt(
            val success: Boolean,
            val body: String,
            val code: Int,
            val retryAfterMs: Long?,
            val retryable: Boolean = false,
        )
    }
