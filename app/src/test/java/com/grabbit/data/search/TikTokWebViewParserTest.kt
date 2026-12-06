package com.grabbit.data.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TikTokWebViewParserTest {
    @Test
    fun `parses search item_list payload`() {
        val json =
            """
            {"item_list":[{"id":"1234567890123456789","desc":"funny cats",
            "author":{"uniqueId":"catlover","nickname":"Cat Lover"},
            "video":{"cover":"https://img.example/c.jpg","duration":7}}]}
            """.trimIndent()
        val result = TikTokWebViewParser.fromItemListJson(json, 10).single()
        assertEquals("1234567890123456789", result.id)
        assertEquals("https://www.tiktok.com/@catlover/video/1234567890123456789", result.url)
        assertEquals("catlover", result.uploader)
        assertEquals("funny cats", result.title)
        assertEquals("https://img.example/c.jpg", result.thumbnail)
    }

    @Test
    fun `parses rehydration itemStruct`() {
        val json =
            """
            {"__DEFAULT_SCOPE__":{"webapp.video-search":{"itemList":[
            {"id":"9876543210","desc":"d","author":{"uniqueId":"u"},"video":{"originCover":"https://img.example/o.jpg"}}
            ]}}}
            """.trimIndent()
        val result = TikTokWebViewParser.fromRehydrationJson(json, 10).single()
        assertEquals("9876543210", result.id)
        assertEquals("u", result.uploader)
        assertEquals("https://img.example/o.jpg", result.thumbnail)
    }

    @Test
    fun `dom fallback finds user video links`() {
        val html = """<a href="https://www.tiktok.com/@bob/video/111">x</a>"""
        val result = TikTokWebViewParser.fromDom(html, 10).single()
        assertEquals("111", result.id)
        assertEquals("bob", result.uploader)
    }

    @Test
    fun `captcha and empty detection`() {
        assertTrue(TikTokWebViewParser.hasCaptcha("<div id='captcha'>"))
        assertTrue(TikTokWebViewParser.hasCaptcha("secsdk-lastest.umd.js"))
        assertTrue(TikTokWebViewParser.hasNoResults("<html>nothing</html>"))
        assertFalse(TikTokWebViewParser.hasNoResults("<a href='/@u/video/1'>"))
    }

    @Test
    fun `malformed json yields empty not throw`() {
        assertEquals(emptyList<MediaSearchResult>(), TikTokWebViewParser.fromItemListJson("{not json", 10))
    }
}
