package com.grabbit.data.search

import com.grabbit.core.MediaPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchCacheTest {
    private val results = listOf(result("a"))

    @Test
    fun returnsEntryWithinTtl() {
        val cache = SearchCache(maxSize = 2, ttlMs = 1_000L, clock = { 0L })
        cache.put("k", results)
        assertEquals(results, cache.get("k"))
    }

    @Test
    fun expiresEntryAfterTtl() {
        var now = 0L
        val cache = SearchCache(maxSize = 2, ttlMs = 1_000L, clock = { now })
        cache.put("k", results)
        now = 1_001L
        assertNull(cache.get("k"))
    }

    @Test
    fun evictsLeastRecentlyUsedEntry() {
        val cache = SearchCache(maxSize = 2, ttlMs = 10_000L, clock = { 0L })
        cache.put("a", results)
        cache.put("b", listOf(result("b")))

        assertEquals(results, cache.get("a"))
        cache.put("c", listOf(result("c")))
        assertNull(cache.get("b"))
        assertEquals(results, cache.get("a"))
    }

    @Test
    fun ignoresEmptyResults() {
        val cache = SearchCache(maxSize = 2, ttlMs = 1_000L, clock = { 0L })
        cache.put("k", emptyList())
        assertNull(cache.get("k"))
    }

    @Test
    fun keyIgnoresQueryCaseAndSurroundingSpaces() {
        val lower = SearchCache.key(MediaPlatform.YOUTUBE, "lofi hip hop", 20)
        val padded = SearchCache.key(MediaPlatform.YOUTUBE, "  Lofi Hip Hop ", 20)
        assertEquals(lower, padded)
    }

    @Test
    fun keySeparatesPlatformsAndLimits() {
        val youtube = SearchCache.key(MediaPlatform.YOUTUBE, "q", 20)
        val tiktok = SearchCache.key(MediaPlatform.TIKTOK, "q", 20)
        val fewer = SearchCache.key(MediaPlatform.YOUTUBE, "q", 5)
        assertEquals(3, setOf(youtube, tiktok, fewer).size)
    }

    private fun result(id: String) =
        MediaSearchResult(
            platform = MediaPlatform.YOUTUBE,
            id = id,
            title = id,
            url = "https://youtu.be/$id",
            thumbnail = null,
            durationSeconds = 0L,
            uploader = null,
        )
}
