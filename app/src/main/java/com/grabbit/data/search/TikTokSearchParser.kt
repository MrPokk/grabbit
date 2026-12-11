package com.grabbit.data.search

import com.grabbit.core.MediaPlatform
import com.grabbit.core.Timing

private val CARD = Regex("""id="mc_vtvc_video_\d+"""")
private val TITLE = Regex("""class="mc_vtvc_title[^"]*"[^>]*\stitle="([^"]*)"""")
private val DURATION = Regex("""mc_bc_rc items">(?:(\d+):)?(\d+):(\d+)<""")
private val THUMBNAIL = Regex("""data-src-hq="([^"]+)"""")
private val THUMBNAIL_PLAIN = Regex("""data-src="([^"]+)"""")
private val VIDEO_URL = Regex("""https://www\.tiktok\.com/@[A-Za-z0-9._-]+/video/\d+""")
private val VIDEO_ID = Regex("""/video/(\d+)""")
private val UPLOADER = Regex("""tiktok\.com/@([A-Za-z0-9._-]+)/video/""")

private const val NO_DURATION = 0L
private const val GROUP_HOURS = 1
private const val GROUP_MINUTES = 2
private const val GROUP_SECONDS = 3
private const val GROUP_TITLE = 1

/**
 * Reads the TikTok videos out of a Bing video search page. One card carries the link, its title,
 * channel, duration and thumbnail, so a search needs no request per result.
 */
internal object TikTokSearchParser {
    fun parse(
        html: String,
        limit: Int,
    ): List<MediaSearchResult> {
        val seen = mutableSetOf<String>()
        val results = mutableListOf<MediaSearchResult>()
        for (card in html.split(CARD)) {
            val url = VIDEO_URL.find(card)?.value ?: continue
            if (!seen.add(url)) continue
            results +=
                MediaSearchResult(
                    platform = MediaPlatform.TIKTOK,
                    id = videoId(url),
                    title =
                        TITLE
                            .find(card)
                            ?.groupValues
                            ?.get(GROUP_TITLE)
                            ?.let(::unescape)
                            ?.takeIf { it.isNotBlank() }
                            ?: url,
                    url = url,
                    thumbnail = thumbnail(card)?.let(::unescape),
                    durationSeconds = durationSeconds(card),
                    uploader = uploader(url),
                )
            if (results.size == limit) return results
        }
        VIDEO_URL
            .findAll(html)
            .map { it.value }
            .filter(seen::add)
            .takeWhile { results.size < limit }
            .forEach { url -> results += videoUrlResult(url) }
        return results
    }

    private fun videoUrlResult(url: String) =
        MediaSearchResult(
            platform = MediaPlatform.TIKTOK,
            id = videoId(url),
            title = url,
            url = url,
            thumbnail = null,
            durationSeconds = NO_DURATION,
            uploader = uploader(url),
        )

    private fun durationSeconds(card: String): Long {
        val match = DURATION.find(card) ?: return NO_DURATION
        val hours = match.groupValues[GROUP_HOURS].toLongOrNull() ?: 0
        val minutes = match.groupValues[GROUP_MINUTES].toLongOrNull() ?: return NO_DURATION
        val seconds = match.groupValues[GROUP_SECONDS].toLongOrNull() ?: return NO_DURATION
        return hours * Timing.MINUTES_PER_HOUR * Timing.SECONDS_PER_MINUTE +
            minutes * Timing.SECONDS_PER_MINUTE + seconds
    }

    private fun videoId(url: String): String = VIDEO_ID.find(url)?.groupValues?.get(1) ?: url

    private fun uploader(url: String): String? = UPLOADER.find(url)?.groupValues?.get(1)

    /** Bing marks the high-resolution thumbnail when it has one and plain `data-src` otherwise. */
    private fun thumbnail(card: String): String? =
        THUMBNAIL.find(card)?.groupValues?.get(1) ?: THUMBNAIL_PLAIN.find(card)?.groupValues?.get(1)

    private fun unescape(value: String): String =
        value
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .trim()
}
