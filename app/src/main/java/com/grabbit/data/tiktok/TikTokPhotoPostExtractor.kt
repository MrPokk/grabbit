package com.grabbit.data.tiktok

import com.grabbit.R
import com.grabbit.core.AppError
import com.grabbit.core.AppLog
import com.grabbit.core.ErrorMapper
import com.grabbit.core.Links
import com.grabbit.core.Net
import com.grabbit.data.ytdlp.FetchedMedia
import com.grabbit.data.ytdlp.InfoException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "TikTokPhoto"
private const val MOBILE_POST_URL = "https://m.tiktok.com/v/%s.html"

/**
 * Loads a TikTok photo post (`/@user/photo/<id>`, usually reached through a `vt.`/`vm.` short link).
 *
 * yt-dlp cannot extract these posts, so the images and the post sound come from the mobile page's
 * rehydration JSON ([TikTokPhotoPostParser]). A short link that resolves to a video returns null and
 * the normal engine path handles it.
 */
@Singleton
class TikTokPhotoPostExtractor
    @Inject
    constructor(
        baseClient: OkHttpClient,
    ) {
        private val client = baseClient

        suspend fun fetch(url: String): FetchedMedia.PhotoPost? {
            if (!Links.isTikTok(url)) return null
            val photoPage =
                when {
                    Links.tiktokPhotoId(url) != null -> url
                    Links.isTikTokShortLink(url) -> resolveShortLink(url) ?: return null
                    else -> return null
                }
            val id = Links.tiktokPhotoId(photoPage) ?: return null
            return fetchPost(id, photoPage)
        }

        private suspend fun fetchPost(
            id: String,
            pageUrl: String,
        ): FetchedMedia.PhotoPost {
            val html =
                try {
                    get(MOBILE_POST_URL.format(id))
                } catch (e: IOException) {
                    AppLog.e(TAG, "photo post request failed", e)
                    throw InfoException(ErrorMapper.fromYtDlp(e.message, pageUrl), e)
                }
            return TikTokPhotoPostParser.parse(html, pageUrl)
                ?: throw InfoException(
                    AppError(R.string.error_photo_post, "no photo post data for $id"),
                )
        }

        private suspend fun resolveShortLink(url: String): String? =
            try {
                withContext(Dispatchers.IO) {
                    execute(url).use { response -> response.request.url.toString() }
                }
            } catch (e: IOException) {
                AppLog.d(TAG) { "could not resolve the short link: ${e.message}" }
                null
            }

        private suspend fun get(url: String): String =
            withContext(Dispatchers.IO) {
                execute(url).use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code} $url")
                    }
                    response.body?.string().orEmpty()
                }
            }

        private suspend fun execute(url: String): Response =
            withContext(Dispatchers.IO) {
                val request =
                    Request
                        .Builder()
                        .url(url)
                        .header("User-Agent", Net.USER_AGENT)
                        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                        .header("Accept-Language", "en-US,en;q=0.9")
                        .build()
                val call = client.newCall(request)
                suspendCancellableCoroutine { continuation ->
                    continuation.invokeOnCancellation { call.cancel() }
                    call.enqueue(
                        object : Callback {
                            override fun onFailure(
                                call: Call,
                                e: IOException,
                            ) {
                                if (!continuation.isCancelled) continuation.resumeWithException(e)
                            }

                            override fun onResponse(
                                call: Call,
                                response: Response,
                            ) {
                                continuation.resume(response) { _, value, _ -> value.close() }
                            }
                        },
                    )
                }
            }
    }
