package com.grabbit.data.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TikTokSearchParserTest {
    @Test
    fun `reads a video card from a bing video result`() {
        val html =
            card(
                title = "Cats being cats",
                channel = "catlady",
                url = "https://www.tiktok.com/@catlady/video/111",
                duration = "3:05",
            )
        val result = TikTokSearchParser.parse(html, limit = 10).single()
        assertEquals("111", result.id)
        assertEquals("Cats being cats", result.title)
        assertEquals("https://www.tiktok.com/@catlady/video/111", result.url)
        assertEquals("catlady", result.uploader)
        assertEquals(185L, result.durationSeconds)
        assertEquals("https://tse2.mm.bing.net/th?id=abc&w=354", result.thumbnail)
    }

    @Test
    fun `parses an hour long duration`() {
        val html = card(url = "https://www.tiktok.com/@user/video/222", duration = "1:02:03")
        val result = TikTokSearchParser.parse(html, limit = 10).single()
        assertEquals(3_723L, result.durationSeconds)
    }

    @Test
    fun `falls back to the url when a card has no title`() {
        val html =
            """<div id="mc_vtvc_video_1"><div class="mc_vtvc_con_rc" """ +
                """ourl="https://www.tiktok.com/@user/video/333"></div></div>"""
        val result = TikTokSearchParser.parse(html, limit = 10).single()
        assertEquals("https://www.tiktok.com/@user/video/333", result.title)
        assertNull(result.thumbnail)
        assertEquals(0L, result.durationSeconds)
    }

    @Test
    fun `reads a plain data-src thumbnail`() {
        val html = card(url = "https://www.tiktok.com/@user/video/666", thumbnailAttribute = "data-src")
        val result = TikTokSearchParser.parse(html, limit = 10).single()
        assertEquals("https://tse2.mm.bing.net/th?id=abc&w=354", result.thumbnail)
    }

    @Test
    fun `deduplicates repeated cards`() {
        val html =
            card(url = "https://www.tiktok.com/@a/video/444") +
                card(url = "https://www.tiktok.com/@a/video/444", index = 2)
        assertEquals(1, TikTokSearchParser.parse(html, limit = 10).size)
    }

    @Test
    fun `keeps video links without a card`() {
        val html = """<a href="https://www.tiktok.com/@plain/video/555">x</a>"""
        val result = TikTokSearchParser.parse(html, limit = 10).single()
        assertEquals("555", result.id)
        assertEquals("plain", result.uploader)
    }

    @Test
    fun `respects the limit`() {
        val html =
            (1..5).joinToString("\n") { index ->
                card(url = "https://www.tiktok.com/@a/video/$index", index = index)
            }
        assertEquals(2, TikTokSearchParser.parse(html, limit = 2).size)
    }

    private fun card(
        title: String = "Cat video",
        channel: String = "catlady",
        url: String,
        duration: String = "3:05",
        thumbnailAttribute: String = "data-src-hq",
        index: Int = 1,
    ): String =
        """<div id="mc_vtvc_video_$index" class="mc_vtvc b_canvas" mmeta="{}">""" +
            """<a class="mc_vtvc_link" href="/videos/related"><div class="mc_vtvc_con_rc" ourl="$url">""" +
            """<div class="mc_vtvc_th"><img $thumbnailAttribute="$THUMBNAIL" /></div>""" +
            """<div class="mc_bc_rc items">$duration</div>""" +
            """<div class="mc_vtvc_title b_promtxt" title="$title"><strong>$title</strong></div>""" +
            """<div class="mc_vtvc_meta_row"><span>TikTok</span>""" +
            """<span class="mc_vtvc_meta_row_channel">$channel</span></div>""" +
            """</div></a></div>"""

    private companion object {
        const val THUMBNAIL = "https://tse2.mm.bing.net/th?id=abc&amp;w=354"
    }
}
