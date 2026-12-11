package com.grabbit.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinksTest {
    @Test
    fun extractsPlainUrl() {
        assertEquals("https://youtu.be/abc123", Links.extract("https://youtu.be/abc123"))
    }

    @Test
    fun extractsUrlFromShareText() {
        val shared = "Смотри что нашёл: https://www.tiktok.com/@user/video/12345?is_from_webapp=1 — топ!"
        assertEquals(
            "https://www.tiktok.com/@user/video/12345?is_from_webapp=1",
            Links.extract(shared),
        )
    }

    @Test
    fun stripsTrailingPunctuation() {
        assertEquals("https://example.com/video", Links.extract("(https://example.com/video)."))
    }

    @Test
    fun rejectsTextWithoutUrl() {
        assertNull(Links.extract("no link here"))
        assertNull(Links.extract(null))
    }

    @Test
    fun validatesHosts() {
        assertTrue(Links.looksLikeUrl("https://youtube.com/watch?v=1"))
        assertFalse(Links.looksLikeUrl("https://localhost"))
        assertFalse(Links.looksLikeUrl("ftp://example.com"))
    }

    @Test
    fun detectsTikTokShortLinks() {
        assertTrue(Links.isTikTokShortLink("https://vt.tiktok.com/ZSGLUd1M8/"))
        assertTrue(Links.isTikTokShortLink("https://vm.tiktok.com/ZSGLUd1M8"))
        assertFalse(Links.isTikTokShortLink("https://www.tiktok.com/@user/video/123"))
        assertFalse(Links.isTikTokShortLink("https://example.com/vt.tiktok.com"))
    }

    @Test
    fun extractsTikTokPhotoId() {
        assertEquals(
            "7717155814267538708",
            Links.tiktokPhotoId("https://www.tiktok.com/@soundofmadk1d/photo/7717155814267538708?_r=1"),
        )
        assertEquals("7717155814267538708", Links.tiktokPhotoId("https://m.tiktok.com/@user/photo/7717155814267538708"))
        assertNull(Links.tiktokPhotoId("https://www.tiktok.com/@user/video/7717155814267538708"))
        assertNull(Links.tiktokPhotoId("https://example.com/photo/7717155814267538708"))
        assertNull(Links.tiktokPhotoId("https://vt.tiktok.com/ZSGLUd1M8/"))
    }

    @Test
    fun extractsYouTubeVideoId() {
        assertEquals("dQw4w9WgXcQ", Links.youtubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=RD"))
        assertEquals("dQw4w9WgXcQ", Links.youtubeVideoId("https://youtu.be/dQw4w9WgXcQ?si=abc"))
        assertEquals("abc123", Links.youtubeVideoId("https://www.youtube.com/shorts/abc123"))
        assertEquals("abc123", Links.youtubeVideoId("https://www.youtube.com/embed/abc123"))
        assertEquals("abc123", Links.youtubeVideoId("https://www.youtube.com/live/abc123"))
        assertNull(Links.youtubeVideoId("https://www.youtube.com/feed/subscriptions"))
        assertNull(Links.youtubeVideoId("https://example.com/watch?v=x"))
    }
}
