package com.grabbit.data.newpipe

import com.grabbit.data.ytdlp.FetchedMedia
import com.grabbit.data.ytdlp.FormatInfo
import com.grabbit.data.ytdlp.MediaInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadSourceTest {
    @Test
    fun mapsCachedFormatsToStreams() {
        val source =
            DownloadSource.from(
                media(
                    video(height = 1080, videoOnly = true, url = "https://v/1080"),
                    video(height = 720, videoOnly = false, url = "https://v/720"),
                    audio(url = "https://a/128", bitrate = 128.0),
                ),
            )

        assertTrue(source != null)
        assertEquals(2, source?.videos?.size)
        assertEquals(1, source?.audios?.size)
        assertTrue(source?.videos?.first()?.videoOnly == true)
        assertFalse(source?.videos?.last()?.videoOnly == true)
        assertEquals(1080, source?.videos?.first()?.height)
        assertEquals("m4a", source?.audios?.first()?.container)
    }

    @Test
    fun keepsTitleUploaderAndThumbnail() {
        val source = DownloadSource.from(media(video(height = 720, videoOnly = true, url = "https://v")))
        assertEquals("Title", source?.title)
        assertEquals("Uploader", source?.uploader)
        assertEquals("https://thumb", source?.thumbnailUrl)
    }

    @Test
    fun rejectsFormatsWithoutDirectUrls() {
        val source =
            DownloadSource.from(
                media(
                    video(height = 1080, videoOnly = true, url = null),
                    audio(url = null, bitrate = 128.0),
                ),
            )
        assertNull(source)
    }

    @Test
    fun combinedVideosServeAsAudioFallback() {
        val source =
            DownloadSource.from(
                media(
                    video(height = 360, videoOnly = false, url = "https://v/360"),
                    video(height = 1080, videoOnly = true, url = "https://v/1080"),
                ),
            )
        val combined = source?.combinedAsAudio().orEmpty()
        assertEquals(1, combined.size)
        assertEquals("https://v/360", combined.first().url)
    }

    private fun media(vararg formats: FormatInfo) =
        FetchedMedia.Single(
            MediaInfo(
                id = "id",
                url = "https://youtu.be/id",
                title = "Title",
                uploader = "Uploader",
                durationSeconds = 1L,
                thumbnail = "https://thumb",
                site = "YouTube",
                formats = formats.toList(),
            ),
        )

    private fun video(
        height: Int,
        videoOnly: Boolean,
        url: String?,
    ) = FormatInfo(
        id = "v$height",
        ext = "mp4",
        height = height,
        fps = 30,
        vcodec = "avc1",
        acodec = if (videoOnly) null else "mp4a",
        abr = 0.0,
        tbr = 1000.0,
        fileSize = 0L,
        note = null,
        url = url,
    )

    private fun audio(
        url: String?,
        bitrate: Double,
    ) = FormatInfo(
        id = "a",
        ext = "m4a",
        height = 0,
        fps = 0,
        vcodec = null,
        acodec = "mp4a",
        abr = bitrate,
        tbr = bitrate,
        fileSize = 0L,
        note = null,
        url = url,
    )
}
