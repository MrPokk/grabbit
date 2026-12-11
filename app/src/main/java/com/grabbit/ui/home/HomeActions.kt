package com.grabbit.ui.home

import androidx.lifecycle.viewModelScope
import com.grabbit.core.AppLog
import com.grabbit.core.Links
import com.grabbit.core.suspendRunCatching
import com.grabbit.data.download.DownloadOptions
import com.grabbit.data.download.DownloadRequest
import com.grabbit.data.download.MediaType
import com.grabbit.data.settings.toDownloadOptions
import com.grabbit.data.ytdlp.FetchedMedia
import com.grabbit.data.ytdlp.availableHeights
import com.grabbit.ui.home.HomeViewModel.UiState
import kotlinx.coroutines.launch

internal fun HomeViewModel.toggleLoadAsMix() {
    val originalUrl = state.value.urlForPlaylistToggle
    if (originalUrl.isBlank() || !Links.isRadioPlaylist(originalUrl)) return
    updateState { it.copy(loadAsMix = !it.loadAsMix, media = null, loading = false) }
    fetch()
}

internal fun HomeViewModel.updateYtDlpAndRetry() {
    viewModelScope.launch {
        suspendRunCatching { ytDlp.update() }
            .onFailure { e -> AppLog.e(HOME_TAG, "yt-dlp update failed", e) }
        fetch()
    }
}

internal fun HomeViewModel.toggleSelection(index: Int) {
    updateState { state ->
        val selected = state.selectedIndices.toMutableSet()
        if (!selected.add(index)) selected.remove(index)
        state.copy(selectedIndices = selected)
    }
}

internal fun HomeViewModel.selectAll() {
    val media = state.value.media as? FetchedMedia.Collection ?: return
    updateState { it.copy(selectedIndices = media.items.map { item -> item.index }.toSet()) }
}

internal fun HomeViewModel.deselectAll() {
    updateState { it.copy(selectedIndices = emptySet()) }
}

internal fun HomeViewModel.openSheet() {
    if (state.value.media == null) return
    updateState { it.copy(showSheet = true) }
}

internal fun HomeViewModel.dismissSheet() {
    updateState { it.copy(showSheet = false) }
}

internal fun HomeViewModel.setQuickMediaType(type: MediaType) {
    viewModelScope.launch { settingsRepository.setQuickMediaType(type) }
}

internal fun HomeViewModel.quickDownload() {
    val media = state.value.media ?: return
    val settings = settings.value
    val quickMediaType = settings.quickMediaType
    val options = settings.toDownloadOptions(quickMediaType, media.availableHeights())
    if (media !is FetchedMedia.PhotoPost) {
        startDownload(options)
        return
    }

    val soundOnly = quickMediaType == MediaType.AUDIO
    startDownload(
        options.copy(
            mediaType = if (soundOnly) MediaType.AUDIO else MediaType.IMAGE,
            includePhotoMusic = soundOnly,
        ),
    )
}

internal fun HomeViewModel.startDownload(options: DownloadOptions) {
    val current = state.value
    val media = current.media ?: return
    val requests =
        when (media) {
            is FetchedMedia.Single ->
                listOf(
                    DownloadRequest(
                        url = media.info.url,
                        title = media.title,
                        uploader = media.uploader,
                        thumbnail = media.thumbnail,
                        durationSeconds = media.info.durationSeconds,
                        site = media.info.site,
                        options = options,
                        infoJsonPath = media.infoJsonPath,
                        infoFetchedAtMs = media.infoFetchedAtMs,
                    ),
                )

            is FetchedMedia.Collection ->
                media.items
                    .filter { it.index in current.selectedIndices }
                    .map { item ->
                        DownloadRequest(
                            url = item.url,
                            title = item.title,
                            uploader = media.uploader,
                            thumbnail = item.thumbnail ?: media.thumbnail,
                            durationSeconds = item.durationSeconds,
                            site = null,
                            options = options,
                            playlistIndex = item.index,
                        )
                    }

            is FetchedMedia.PhotoPost -> photoPostRequests(media, options)
        }

    if (requests.isEmpty()) return
    downloads.enqueue(requests)
    cancelPreview()
    trace = null
    resetPreviewReports()
    replaceState(UiState())
}

private const val PHOTO_SEQUENCE_PAD_WIDTH = 2

/** One direct-download task per image, plus one for the post sound when requested. */
private fun photoPostRequests(
    media: FetchedMedia.PhotoPost,
    options: DownloadOptions,
): List<DownloadRequest> {
    if (media.images.isEmpty()) return emptyList()
    val baseName = options.fileName?.takeIf { it.isNotBlank() } ?: media.title.ifBlank { "photo-post" }
    val site = Links.host(media.sourceUrl).ifBlank { null }
    val historyGroupId = "photo-${java.util.UUID.randomUUID()}"
    val photoOptions =
        options.copy(
            mediaType = MediaType.IMAGE,
            direct = true,
            maxHeight = 0,
            fileName = null,
            historyGroupId = historyGroupId,
        )
    val soundOnly = options.mediaType == MediaType.AUDIO
    val numbered =
        if (soundOnly) {
            emptyList()
        } else {
            media.images.mapIndexed { index, image ->
                DownloadRequest(
                    url = image.url,
                    title = media.title,
                    uploader = media.uploader,
                    thumbnail = image.url,
                    durationSeconds = 0L,
                    site = site,
                    options =
                        photoOptions.copy(
                            fileName = "$baseName-${(index + 1).toString().padStart(PHOTO_SEQUENCE_PAD_WIDTH, '0')}",
                        ),
                )
            }
        }
    val music = media.music
    if ((!soundOnly && !options.includePhotoMusic) || music == null) return numbered
    return numbered +
        DownloadRequest(
            url = music.url,
            title = media.title,
            uploader = media.uploader,
            thumbnail = media.thumbnail,
            durationSeconds = music.durationSeconds,
            site = site,
            options =
                photoOptions.copy(
                    mediaType = MediaType.AUDIO,
                    fileName = "$baseName-sound",
                ),
        )
}
