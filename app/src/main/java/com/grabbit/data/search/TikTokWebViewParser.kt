package com.grabbit.data.search

import com.grabbit.core.AppLog
import com.grabbit.core.MediaPlatform
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

private const val TAG = "TikTokWebViewParser"

/**
 * Extracts TikTok videos from in-app WebView output: `search/item_list` responses, the
 * `__UNIVERSAL_DATA_FOR_REHYDRATION__` blob, or raw DOM links. Pure; unit-tested.
 */
internal object TikTokWebViewParser {
    private val json = Json { ignoreUnknownKeys = true }
    private val VIDEO_LINK = Regex("""/@([A-Za-z0-9._-]+)/video/(\d+)""")
    private val DOM_VIDEO = Regex("""https://www\.tiktok\.com/@([A-Za-z0-9._-]+)/video/(\d+)""")
    private val CAPTCHA = Regex("""(?i)captcha|secsdk|verify you|challenge""")

    // Signs of anti-bot when there's no usable payload.
    private const val REHYDRATION_ID = "__UNIVERSAL_DATA_FOR_REHYDRATION__"
    private const val ITEM_STRUCT = "itemStruct"
    private const val VIDEO_SEGMENT = "/video/"
    private const val GROUP_AUTHOR = 1
    private const val GROUP_ID = 2

    fun hasCaptcha(html: String): Boolean = CAPTCHA.containsMatchIn(html)

    /** No `itemStruct` and no `/video/` links: empty/blocked page. */
    fun hasNoResults(html: String): Boolean = !html.contains(ITEM_STRUCT) && !html.contains(VIDEO_SEGMENT)

    fun fromItemListJson(
        payload: String,
        limit: Int,
    ): List<MediaSearchResult> = collect(parse(payload), limit)

    fun fromRehydrationJson(
        payload: String,
        limit: Int,
    ): List<MediaSearchResult> = collect(parse(payload), limit)

    /** Pull `__UNIVERSAL_DATA_FOR_REHYDRATION__` out of a raw HTML page. */
    fun rehydrationJsonFromHtml(html: String): String? {
        val marker = html.indexOf("id=\"$REHYDRATION_ID\"")
        if (marker < 0) return null
        val start = html.indexOf('>', marker)
        val end = html.indexOf("</script>", start)
        if (start < 0 || end < 0) return null
        return html.substring(start + 1, end).trim().ifEmpty { null }
    }

    fun fromDom(
        html: String,
        limit: Int,
    ): List<MediaSearchResult> =
        DOM_VIDEO
            .findAll(html)
            .map { it.value }
            .distinct()
            .take(limit)
            .map { url ->
                val m = DOM_VIDEO.find(url)!!
                result(
                    id = m.groupValues[GROUP_ID],
                    url = url,
                    author = m.groupValues[GROUP_AUTHOR],
                    description = null,
                    thumbnail = null,
                )
            }.toList()

    /** Fallback for any `/@user/video/<id>` links regardless of markup. */
    fun videoLinks(
        text: String,
        limit: Int,
    ): List<MediaSearchResult> =
        VIDEO_LINK
            .findAll(text)
            .map { it.groupValues }
            .distinctBy { it[GROUP_ID] }
            .take(limit)
            .map { g ->
                result(
                    id = g[GROUP_ID],
                    url = "https://www.tiktok.com/@${g[GROUP_AUTHOR]}/video/${g[GROUP_ID]}",
                    author = g[GROUP_AUTHOR],
                    description = null,
                    thumbnail = null,
                )
            }.toList()

    private fun collect(
        root: JsonElement?,
        limit: Int,
    ): List<MediaSearchResult> {
        if (root == null) return emptyList()
        val out = LinkedHashMap<String, MediaSearchResult>()
        walk(root, out, limit)
        return out.values.take(limit)
    }

    private fun walk(
        node: JsonElement,
        out: LinkedHashMap<String, MediaSearchResult>,
        limit: Int,
    ) {
        if (out.size >= limit) return
        when (node) {
            is JsonObject -> {
                toVideo(node)?.let { out.putIfAbsent(it.id, it) }
                node.values.forEach { walk(it, out, limit) }
            }

            is JsonArray -> node.forEach { walk(it, out, limit) }
            else -> Unit
        }
    }

    private fun toVideo(obj: JsonObject): MediaSearchResult? {
        val id = obj.str("id") ?: obj.str("videoId") ?: obj.str("itemId") ?: return null
        if (id.isEmpty() || !id.all(Char::isDigit)) return null
        val video = obj["video"] as? JsonObject
        val looksLikeVideo = video != null || obj.containsKey("desc") || obj.containsKey("createTime")
        if (!looksLikeVideo) return null
        val authorObj = obj["author"] as? JsonObject
        val handle = authorObj?.str("uniqueId") ?: obj.str("uniqueId")
        val author = handle ?: authorObj?.str("nickname") ?: obj.str("authorName")
        val userPart = handle ?: author ?: return null
        val url = obj.str("shareUrl") ?: "https://www.tiktok.com/@$userPart/video/$id"
        return result(
            id = id,
            url = url,
            author = author,
            description = obj.str("desc") ?: obj.str("description"),
            thumbnail = thumbnail(obj, video),
        )
    }

    private fun thumbnail(
        obj: JsonObject,
        video: JsonObject?,
    ): String? =
        video?.str("cover") ?: video?.str("originCover") ?: video?.str("dynamicCover")
            ?: video?.str("thumbnail") ?: obj.str("cover") ?: obj.str("thumbnail")

    private fun result(
        id: String,
        url: String,
        author: String?,
        description: String?,
        thumbnail: String?,
    ): MediaSearchResult =
        MediaSearchResult(
            platform = MediaPlatform.TIKTOK,
            id = id,
            title = description?.takeIf { it.isNotBlank() } ?: url,
            url = url,
            thumbnail = thumbnail,
            durationSeconds = 0L,
            uploader = author,
        )

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf {
            it.isNotEmpty()
        }

    private fun parse(payload: String): JsonElement? =
        try {
            json.parseToJsonElement(payload)
        } catch (e: IllegalArgumentException) {
            // Malformed JSON from a partial page isn't fatal; log and treat as no payload.
            AppLog.d(TAG) { "json parse failed: ${e.message}" }
            null
        }
}
