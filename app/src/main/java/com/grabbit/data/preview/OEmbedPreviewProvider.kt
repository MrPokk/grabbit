package com.grabbit.data.preview

import com.grabbit.core.AppLog
import com.grabbit.core.Links
import com.grabbit.core.Net
import com.grabbit.core.Timing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "OEmbed"
private const val NANOS_PER_MILLI = 1_000_000.0

data class LinkPreview(
    val title: String,
    val author: String?,
    val thumbnailUrl: String?,
)

object OEmbedEndpoints {
    private const val YOUTUBE_ENDPOINT = "https://www.youtube.com/oembed?format=json&url="
    private const val TIKTOK_ENDPOINT = "https://www.tiktok.com/oembed?url="

    fun forUrl(url: String): String? =
        when {
            Links.isYouTube(url) -> YOUTUBE_ENDPOINT + encode(url)
            Links.isTikTok(url) -> TIKTOK_ENDPOINT + encode(url)
            else -> null
        }

    private fun encode(url: String): String = URLEncoder.encode(url, Charsets.UTF_8.name())
}

@Singleton
class OEmbedPreviewProvider
    @Inject
    constructor(
        baseClient: OkHttpClient,
    ) {
        // Same connection pool as the rest of the app; only the deadline is tighter.
        private val client =
            baseClient
                .newBuilder()
                .callTimeout(Timing.OEMBED_TIMEOUT_MS.toLong(), TimeUnit.MILLISECONDS)
                .build()

        private val json =
            Json {
                ignoreUnknownKeys = true
                isLenient = true
            }

        suspend fun fetch(url: String): LinkPreview? =
            withContext(Dispatchers.IO) {
                val endpoint = OEmbedEndpoints.forUrl(url) ?: return@withContext null
                val startedAt = System.nanoTime()
                try {
                    val body = request(endpoint) ?: return@withContext null
                    val preview = parse(body)
                    val elapsedMs = ((System.nanoTime() - startedAt) / NANOS_PER_MILLI).toLong()
                    AppLog.d(TAG) { "oEmbed ${if (preview != null) "hit" else "empty"} in ${elapsedMs}ms" }
                    preview
                } catch (e: IOException) {
                    logFetchError("oEmbed request failed", e)
                    null
                } catch (e: SerializationException) {
                    logFetchError("oEmbed response is not JSON", e)
                    null
                } catch (e: IllegalArgumentException) {
                    logFetchError("oEmbed request is invalid", e)
                    null
                }
            }

        private fun logFetchError(
            message: String,
            e: Exception,
        ) {
            AppLog.d(TAG) { "$message: ${e.message}" }
        }

        private fun request(endpoint: String): String? {
            val request =
                Request
                    .Builder()
                    .url(endpoint)
                    .header("User-Agent", Net.USER_AGENT)
                    .header("Accept", "application/json")
                    .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                return response.body?.string()
            }
        }

        private fun parse(body: String): LinkPreview? {
            val root = json.parseToJsonElement(body).jsonObject
            val title = root.string("title") ?: return null
            return LinkPreview(
                title = title,
                author = root.string("author_name"),
                thumbnailUrl = root.string("thumbnail_url"),
            )
        }

        private fun JsonObject.string(key: String): String? =
            (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
    }
