package com.grabbit.data.download

import com.grabbit.core.Net
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

private const val COPY_BUFFER_BYTES = 64 * 1024
private const val PERCENT_SCALE = 100f

private val MIME_TO_EXT =
    mapOf(
        "image/jpeg" to "jpeg",
        "image/jpg" to "jpeg",
        "image/png" to "png",
        "image/webp" to "webp",
        "image/heic" to "heic",
        "image/heif" to "heif",
        "image/gif" to "gif",
        "audio/mpeg" to "mp3",
        "audio/mp3" to "mp3",
        "audio/mp4" to "m4a",
        "audio/aac" to "aac",
        "audio/ogg" to "ogg",
        "audio/wav" to "wav",
    )

private val KNOWN_EXTENSIONS = MIME_TO_EXT.values.toSet() + setOf("jpg", "jpeg", "png", "webp")

/**
 * Streams a plain file (image, sound, ...) from a URL to disk with progress, unlike the yt-dlp path.
 * Cancellation cancels the HTTP call; a paused or cancelled task restarts from scratch on resume.
 */
@Singleton
class DirectFileDownloader
    @Inject
    constructor(
        baseClient: OkHttpClient,
    ) {
        private val client = baseClient

        suspend fun download(
            url: String,
            targetDir: File,
            baseName: String,
            fallbackExt: String,
            onProgress: (progress: Float, etaSeconds: Long, line: String) -> Unit,
        ): File =
            withContext(Dispatchers.IO) {
                targetDir.mkdirs()
                val request =
                    Request
                        .Builder()
                        .url(url)
                        .header("User-Agent", Net.USER_AGENT)
                        .header("Referer", "https://www.tiktok.com/")
                        .header("Accept", "*/*")
                        .build()
                val call = client.newCall(request)
                val unregister =
                    coroutineContext[Job]?.invokeOnCompletion { call.cancel() }
                try {
                    call.execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IOException("HTTP ${response.code} $url")
                        }
                        val body = response.body ?: throw IOException("Empty response $url")
                        val total = body.contentLength()
                        val ext = extensionFor(response.header("Content-Type"), url, fallbackExt)
                        val target = File(targetDir, "$baseName.$ext").apply { delete() }
                        var read = 0L
                        var lastPercent = -1f
                        target.outputStream().use { output ->
                            body.byteStream().use { input ->
                                val buffer = ByteArray(COPY_BUFFER_BYTES)
                                while (true) {
                                    if (!coroutineContext.isActive) throw CancellationException("cancelled")
                                    val count =
                                        try {
                                            input.read(buffer)
                                        } catch (e: IOException) {
                                            if (!coroutineContext.isActive) throw CancellationException("cancelled")
                                            throw e
                                        }
                                    if (count < 0) break
                                    output.write(buffer, 0, count)
                                    read += count
                                    if (total > 0) {
                                        val percent = read.toFloat() / total * PERCENT_SCALE
                                        if (percent - lastPercent >= 1f || read == total) {
                                            lastPercent = percent
                                            onProgress(percent, 0L, "")
                                        }
                                    } else {
                                        onProgress(-1f, 0L, "")
                                    }
                                }
                            }
                        }
                        onProgress(PERCENT_SCALE, 0L, "")
                        target
                    }
                } finally {
                    unregister?.dispose()
                    call.cancel()
                }
            }

        private fun extensionFor(
            contentType: String?,
            url: String,
            fallback: String,
        ): String {
            val mime = contentType?.substringBefore(';')?.trim()?.lowercase()
            MIME_TO_EXT[mime]?.let { return it }
            val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
            val ext =
                path
                    .substringAfterLast('.', "")
                    .lowercase()
                    .takeIf { it in KNOWN_EXTENSIONS }
            return ext ?: fallback
        }
    }
