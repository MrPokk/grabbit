package com.grabbit.data.tiktok

import com.grabbit.data.ytdlp.FetchedMedia
import com.grabbit.data.ytdlp.PhotoImage
import com.grabbit.data.ytdlp.PhotoMusic
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

private const val TIKTOK_PHOTO_URL = "https://www.tiktok.com/@"

/**
 * Reads a TikTok photo post out of the mobile page's `__UNIVERSAL_DATA_FOR_REHYDRATION__` JSON.
 *
 * yt-dlp has no extractor for `/photo/` posts, so this is the only source for the images and the
 * post sound. Returns null when the page carries no usable photo post (video post, blocked page,
 * non-zero status, or no images).
 */
object TikTokPhotoPostParser {
    private val rehydration =
        Regex(
            """<script id="__UNIVERSAL_DATA_FOR_REHYDRATION__"[^>]*>(.*?)</script>""",
            RegexOption.DOT_MATCHES_ALL,
        )

    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    fun parse(
        html: String,
        pageUrl: String,
    ): FetchedMedia.PhotoPost? {
        val item = extractItem(html) ?: return null
        val imagePost = item["imagePost"]?.jsonObjectOrNull() ?: return null
        val images =
            imagePost["images"]
                ?.arrayOrNull()
                .orEmpty()
                .mapNotNull { it.imageUrl() }
                .distinct()
                .map(::PhotoImage)
        if (images.isEmpty()) return null

        val id = item.string("id")
        val uploader = item["author"]?.jsonObjectOrNull()?.string("uniqueId")
        val music = item["music"]?.jsonObjectOrNull()?.let(::music)
        return FetchedMedia.PhotoPost(
            title = item.string("desc") ?: imagePost.string("title") ?: id ?: pageUrl,
            uploader = uploader,
            thumbnail = imagePost["cover"]?.imageUrl() ?: images.first().url,
            sourceUrl = if (id != null && uploader != null) "$TIKTOK_PHOTO_URL$uploader/photo/$id" else pageUrl,
            images = images,
            music = music,
        )
    }

    private fun extractItem(html: String): JsonObject? =
        extractDetail(html)
            ?.get("itemInfo")
            ?.jsonObjectOrNull()
            ?.get("itemStruct")
            ?.jsonObjectOrNull()

    private fun extractDetail(html: String): JsonObject? {
        val scope = rehydrationScope(html) ?: return null
        val detail =
            (scope["webapp.video-detail"] ?: scope["webapp.reflow.video.detail"])
                ?.jsonObjectOrNull() ?: return null
        if ((detail.int("statusCode") ?: 0) != 0) return null
        return detail
    }

    private fun rehydrationScope(html: String): JsonObject? {
        val raw = rehydration.find(html)?.groupValues?.get(1) ?: return null
        val root = raw.jsonObjectOrNull() ?: return null
        return root["__DEFAULT_SCOPE__"]?.jsonObjectOrNull()
    }

    private fun music(obj: JsonObject): PhotoMusic? {
        val url = obj.string("playUrl") ?: return null
        return PhotoMusic(
            title = obj.string("title") ?: obj.string("originalSoundName") ?: "",
            url = url,
            durationSeconds = obj.long("duration") ?: obj.long("preciseDuration") ?: 0L,
        )
    }

    private fun kotlinx.serialization.json.JsonElement.imageUrl(): String? {
        val obj = jsonObjectOrNull() ?: return null
        val urlList = obj["imageURL"]?.jsonObjectOrNull()?.get("urlList") ?: obj["urlList"]
        return urlList
            ?.arrayOrNull()
            ?.firstNotNullOfOrNull { (it as? JsonPrimitive)?.contentOrNull }
            ?.takeIf { it.isNotBlank() }
    }

    private fun String.jsonObjectOrNull(): JsonObject? =
        runCatching { json.parseToJsonElement(this).jsonObject }.getOrNull()

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()

    private fun kotlinx.serialization.json.JsonElement.arrayOrNull(): JsonArray? = this as? JsonArray

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull

    private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.longOrNull
}
