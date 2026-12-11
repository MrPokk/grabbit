package com.grabbit.data.tiktok

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TikTokPhotoPostParserTest {
    private val pageUrl = "https://www.tiktok.com/@soundofmadk1d/photo/7717155814267538708"

    private val defaultMusic =
        """{"title":"original sound","playUrl":"https://v45.tiktokcdn-eu.com/sound.mp3","duration":158}"""

    private fun imageUrl(
        host: String,
        name: String,
    ) = "https://$host.tos-alisg-i-photomode-sg/$name" + "~tplv-photomode-image.jpeg?x-expires=1&x-signature=x"

    private fun page(
        itemStruct: String,
        scopeKey: String = "webapp.reflow.video.detail",
        statusCode: Int = 0,
    ): String =
        """
        <html><head><title>x</title></head><body>
        <script id="__UNIVERSAL_DATA_FOR_REHYDRATION__" type="application/json">
        {"__DEFAULT_SCOPE__":{"$scopeKey":{"statusCode":$statusCode,"itemInfo":{"itemStruct":$itemStruct}}}}
        </script></body></html>
        """.trimIndent()

    private fun photoItem(
        images: String,
        music: String = defaultMusic,
        extra: String = "",
    ): String =
        """
        {
            "id": "7717155814267538708",
            "desc": "happy new year",
            "author": {"uniqueId": "soundofmadk1d", "nickname": "Mad"},
            "imagePost": {
                "title": "",
                "cover": {"imageURL": {"urlList": ["${imageUrl("p16-common-sign", "cover")}"]}},
                "images": [$images]
            },
            "music": $music,
            "video": {"duration": 0}$extra
        }
        """.trimIndent()

    @Test
    fun `reads every image plus sound`() {
        val images =
            listOf("p16-common-sign", "p19-common-sign", "p16-common-sign")
                .mapIndexed { i, host -> """{"imageURL": {"urlList": ["${imageUrl(host, "img$i")}", "x"]}}""" }
                .joinToString(",")
        val html = page(photoItem(images))

        val post = TikTokPhotoPostParser.parse(html, pageUrl)!!

        assertEquals("happy new year", post.title)
        assertEquals("soundofmadk1d", post.uploader)
        assertEquals(imageUrl("p16-common-sign", "cover"), post.thumbnail)
        assertEquals("https://www.tiktok.com/@soundofmadk1d/photo/7717155814267538708", post.sourceUrl)
        assertEquals(3, post.images.size)
        assertEquals(imageUrl("p16-common-sign", "img0"), post.images.first().url)
        val music = post.music!!
        assertEquals("original sound", music.title)
        assertEquals("https://v45.tiktokcdn-eu.com/sound.mp3", music.url)
        assertEquals(158L, music.durationSeconds)
    }

    @Test
    fun `collapses exact duplicate image urls`() {
        val url = imageUrl("p16-common-sign", "img")
        val images = (1..2).joinToString(",") { """{"imageURL": {"urlList": ["$url"]}}""" }
        val post = TikTokPhotoPostParser.parse(page(photoItem(images)), pageUrl)!!
        assertEquals(1, post.images.size)
    }

    @Test
    fun `supports webapp video-detail scope`() {
        val item = photoItem("""{"imageURL": {"urlList": ["${imageUrl("p16-common-sign", "a")}"]}}""")
        val post = TikTokPhotoPostParser.parse(page(item, scopeKey = "webapp.video-detail"), pageUrl)
        assertEquals(1, post?.images?.size)
    }

    @Test
    fun `falls back to image url for thumbnail when cover missing`() {
        val url = imageUrl("p16-common-sign", "a")
        val item =
            """
            {"id": "1", "imagePost": {"images": [{"imageURL": {"urlList": ["$url"]}}]}}
            """.trimIndent()
        val post = TikTokPhotoPostParser.parse(page(item), pageUrl)!!
        assertEquals(url, post.thumbnail)
        assertEquals(url, post.images.single().url)
    }

    @Test
    fun `music is optional`() {
        val item = photoItem("""{"imageURL": {"urlList": ["${imageUrl("p16-common-sign", "a")}"]}}""", music = "null")
        assertNull(TikTokPhotoPostParser.parse(page(item), pageUrl)!!.music)
    }

    @Test
    fun `music without play url is dropped`() {
        val item =
            photoItem(
                """{"imageURL": {"urlList": ["${imageUrl("p16-common-sign", "a")}"]}}""",
                music = """{"title":"x","duration":3}""",
            )
        assertNull(TikTokPhotoPostParser.parse(page(item), pageUrl)!!.music)
    }

    @Test
    fun `returns null for video posts`() {
        val videoItem = """{"id": "1", "desc": "x", "video": {"duration": 5}}"""
        assertNull(TikTokPhotoPostParser.parse(page(videoItem), pageUrl))
    }

    @Test
    fun `returns null when no image has a url`() {
        val item = photoItem("""{"imageURL": {"urlList": []}}, {"imageURL": {"urlList": ["  "]}}""")
        assertNull(TikTokPhotoPostParser.parse(page(item), pageUrl))
    }

    @Test
    fun `returns null when status code is not zero`() {
        val item = photoItem("""{"imageURL": {"urlList": ["${imageUrl("p16-common-sign", "a")}"]}}""")
        assertNull(TikTokPhotoPostParser.parse(page(item, statusCode = 10202), pageUrl))
    }

    @Test
    fun `returns null without rehydration json`() {
        assertNull(TikTokPhotoPostParser.parse("<html><body>nope</body></html>", pageUrl))
        assertNull(
            TikTokPhotoPostParser.parse(
                """<script id="__UNIVERSAL_DATA_FOR_REHYDRATION__">{broken</script>""",
                pageUrl,
            ),
        )
    }
}
