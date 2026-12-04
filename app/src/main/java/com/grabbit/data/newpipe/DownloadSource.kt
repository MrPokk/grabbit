package com.grabbit.data.newpipe

import com.grabbit.data.ytdlp.FetchedMedia
import com.grabbit.data.ytdlp.FormatInfo

/**
 * Everything a download needs, built either from a cached fetch (no network) or a fresh extraction.
 *
 * Reusing the cached stream list skips a whole extraction between "fetch metadata" and "download".
 */
internal data class DownloadSource(
    val title: String,
    val uploader: String?,
    val thumbnailUrl: String?,
    val videos: List<VideoStreamInfo>,
    val audios: List<AudioStreamInfo>,
) {
    val isUsable: Boolean get() = videos.isNotEmpty() || audios.isNotEmpty()

    /** Combined (muxed) videos still carry an audio track; use them when no separate audio exists. */
    fun combinedAsAudio(): List<AudioStreamInfo> =
        videos
            .filter { !it.videoOnly }
            .map { AudioStreamInfo(it.url, it.container, it.codec, it.bitrateKbps, it.id) }

    companion object {
        fun from(media: FetchedMedia.Single): DownloadSource? {
            val formats = media.info.formats
            val videos = formats.filter { it.isVideo }.mapNotNull { format -> format.toVideoStreamInfo() }
            val audios = formats.filter { it.isAudio }.mapNotNull { format -> format.toAudioStreamInfo() }
            return DownloadSource(
                title = media.info.title,
                uploader = media.info.uploader,
                thumbnailUrl = media.info.thumbnail,
                videos = videos,
                audios = audios,
            ).takeIf { it.isUsable }
        }

        private fun FormatInfo.toVideoStreamInfo(): VideoStreamInfo? {
            val streamUrl = url?.takeIf { it.isNotBlank() } ?: return null
            return VideoStreamInfo(
                url = streamUrl,
                container = ext.takeIf { it.isNotBlank() },
                codec = vcodec,
                width = 0,
                height = height,
                fps = fps,
                bitrateKbps = tbr.toInt(),
                videoOnly = acodec == null,
                id = id,
            )
        }

        private fun FormatInfo.toAudioStreamInfo(): AudioStreamInfo? {
            val streamUrl = url?.takeIf { it.isNotBlank() } ?: return null
            return AudioStreamInfo(
                url = streamUrl,
                container = ext.takeIf { it.isNotBlank() },
                codec = acodec,
                bitrateKbps = abr.toInt(),
                id = id,
            )
        }
    }
}
