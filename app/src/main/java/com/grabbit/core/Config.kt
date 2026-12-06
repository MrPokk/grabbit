package com.grabbit.core

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

object Timing {
    val FETCH_TIMEOUT: Duration = 60.seconds
    val PROGRESS_THROTTLE: Duration = 250.milliseconds
    val SERVICE_STOP_GRACE: Duration = 1500.milliseconds
    val UPDATE_CHECK_INTERVAL: Duration = 1.days
    val FLOW_SUBSCRIPTION_GRACE: Duration = 5.seconds
    val SEARCH_DEBOUNCE: Duration = 150.milliseconds

    const val OEMBED_TIMEOUT_MS = 3_000
    const val NAV_ANIMATION_DURATION_MS = 250
    const val FLOATING_SNAP_DURATION_MS = 220
    const val QUEUE_PANEL_ANIMATION_DURATION_MS = 220

    const val FETCH_SOCKET_TIMEOUT_SECONDS = 20
    const val DOWNLOAD_SOCKET_TIMEOUT_SECONDS = 30
    const val STDERR_JOIN_MS = 500L

    const val PLATFORM_TRANSITION_DURATION_MS = 320
    const val PLATFORM_COLOR_DURATION_MS = 300
    const val SEARCH_HTTP_TIMEOUT_MS = 15_000

    /** Bounded retry for transient search HTTP failures (429 rate limit, 503). */
    const val SEARCH_RETRY_MAX = 2
    const val SEARCH_RETRY_BASE_DELAY_MS = 500L
    const val SEARCH_RETRY_MAX_DELAY_MS = 5_000L

    /** Max concurrent per-item requests (TikTok enrichment) so a search can't rate-limit itself. */
    const val SEARCH_ENRICH_CONCURRENCY = 4

    /** TikTok in-app WebView search: load timeout, captcha-verification wait, page-settle delay. */
    const val TIKTOK_WEBVIEW_TIMEOUT_MS = 20_000L
    const val TIKTOK_WEBVIEW_VERIFY_TIMEOUT_MS = 120_000L
    const val TIKTOK_WEBVIEW_SETTLE_MS = 800L

    const val SECONDS_PER_MINUTE = 60
    const val MINUTES_PER_HOUR = 60
}

object Net {
    const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/120.0 Safari/537.36"

    /** Normal mobile Chrome UA for in-app WebView (TikTok serves results to mobile, not anti-bot fallback). */
    const val MOBILE_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
}

object Defaults {
    const val MIN_AUDIO_BITRATE_KBPS = 128
    const val AUDIO_BITRATE_KBPS = 192
    const val MAX_AUDIO_BITRATE_KBPS = 320
    const val VIDEO_HEIGHT = 1080
    const val VIDEO_HEIGHT_720 = 720
    const val VIDEO_HEIGHT_480 = 480
    const val VIDEO_CONTAINER = "mp4"
    const val AUDIO_FORMAT = "mp3"
    const val CONCURRENT_DOWNLOADS = 3
}

object Limits {
    const val MAX_PLAYLIST_ITEMS = 200
    const val MIX_PLAYLIST_END = 50
    const val MAX_SEARCH_RESULTS = 20
    const val MAX_HASHTAG_LENGTH = 50
    const val ERROR_TECHNICAL_TAIL_CHARS = 1200
    const val ERROR_TECHNICAL_DETAIL_CHARS = 600

    const val MIN_CONCURRENT_DOWNLOADS = 1
    const val MAX_CONCURRENT_DOWNLOADS = 5
    const val COOKIE_HEADER_LINES = 4
    const val MIN_HOST_LENGTH = 3
}

object Storage {
    const val COPY_BUFFER_BYTES = 64 * 1024
    const val COOKIES_FILE_NAME = "cookies.txt"
}

object Formatting {
    const val BYTES_BASE = 1024
    const val BYTES_PRECISION = 10
    const val PERCENT_SCALE = 100
    const val PERCENT_SCALE_F = 100f
    const val PROGRESS_MAX_PERCENT = 100
    const val PROGRESS_CONVERT_MAX_PERCENT = 99
    const val MICROS_PER_MILLIS = 1000.0
    const val MILLIS_PER_SECOND = 1000

    const val RESOLUTION_8K_HEIGHT = 4320
    const val RESOLUTION_4K_HEIGHT = 2160
    const val RESOLUTION_1440_HEIGHT = 1440
    const val FPS_THRESHOLD = 50
}

object Cache {
    const val FETCH_MEMORY_ENTRIES = 20

    val FETCH_TTL: Duration = 5.minutes

    const val SEARCH_MEMORY_ENTRIES = 32

    val SEARCH_TTL: Duration = 10.minutes

    const val FETCH_EVICT_MULTIPLIER = 4

    val INFO_JSON_TTL: Duration = 1.hours

    val INFO_JSON_RETENTION: Duration = 6.hours

    const val INFO_DIR = "info-json"
}

object YtDlpArgs {
    const val FETCH_EXTRACTOR_RETRIES = 2
    const val DOWNLOAD_RETRIES = 5
    const val CONCURRENT_FRAGMENTS = 4
    const val PLAYLIST_INDEX_PAD = 2

    // Fastest YouTube player client for metadata; fallback order: android_music > android > mweb > tv_embedded.
    const val FETCH_PLAYER_CLIENT = "android_music"
    const val FETCH_PLAYER_CLIENT_FALLBACK = "android"

    const val EXPERIMENTAL_YOUTUBE_EXTRACTOR_ARGS = "youtube:player_skip=webpage,configs,js;player_client=ios"
    const val EXPERIMENTAL_YOUTUBE_CLIENT_ENABLED = false
}

object FfmpegArgs {
    const val CRF = 22
    const val VP9_CRF = 34
    const val VP9_BITRATE_KBPS = Defaults.MIN_AUDIO_BITRATE_KBPS
    const val STDERR_LIMIT_BYTES = 8000
    const val FASTSTART_AUDIO_BITRATE_KBPS = Defaults.AUDIO_BITRATE_KBPS
}

object UiValues {
    const val FOREGROUND_NOTIFICATION_ID = 1000
    const val PROGRESS_MAX = Formatting.PERCENT_SCALE
    const val MIN_DOWNLOADS = Limits.MIN_CONCURRENT_DOWNLOADS
    const val MAX_DOWNLOADS = Limits.MAX_CONCURRENT_DOWNLOADS
    const val CONCURRENCY_SLIDER_STEPS = 3
    const val THUMBNAIL_ASPECT_RATIO = 16f / 9f
    const val DETAILS_MAX_LINES = 12

    const val MIDPOINT = 0.5f
    const val NAV_DOWNLOAD_UNSELECTED_SCALE = 0.92f
    const val FLOATING_INITIAL_VERTICAL_FRACTION = 0.35f
    const val FLOATING_EDGE_SNAP_FRACTION = MIDPOINT
    const val FLOATING_SCRIM_ALPHA = 0.32f

    val BITRATES =
        listOf(
            Defaults.MIN_AUDIO_BITRATE_KBPS,
            Defaults.AUDIO_BITRATE_KBPS,
            256,
            Defaults.MAX_AUDIO_BITRATE_KBPS,
        )
    val VIDEO_HEIGHTS =
        listOf(
            0,
            Formatting.RESOLUTION_4K_HEIGHT,
            Formatting.RESOLUTION_1440_HEIGHT,
            Defaults.VIDEO_HEIGHT,
            Defaults.VIDEO_HEIGHT_720,
            Defaults.VIDEO_HEIGHT_480,
        )
    val FALLBACK_HEIGHTS =
        listOf(
            Formatting.RESOLUTION_4K_HEIGHT,
            Formatting.RESOLUTION_1440_HEIGHT,
            Defaults.VIDEO_HEIGHT,
            Defaults.VIDEO_HEIGHT_720,
            Defaults.VIDEO_HEIGHT_480,
            360,
            240,
            144,
        )
    val CONTAINERS = listOf("mp4", "mkv", "webm")
    val AUDIO_FORMATS = listOf("mp3", "m4a", "opus", "flac")
}

object AppUpdate {
    // Canonical release source; releases publish `grabbit-<abi>-release.apk` + `grabbit-universal-release.apk`.
    const val GITHUB_API_BASE = "https://api.github.com"
    const val REPO_OWNER = "MrPokk"
    const val REPO_NAME = "grabbit"
    const val LATEST_RELEASE_PATH = "/repos/$REPO_OWNER/$REPO_NAME/releases/latest"

    const val ASSET_PREFIX = "grabbit-"
    const val ASSET_SUFFIX = "-release.apk"
    const val UNIVERSAL_ASSET_NAME = "grabbit-universal-release.apk"
    const val SHA256SUMS_ASSET_NAME = "sha256sums.txt"
    const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    const val UPDATE_DIR_NAME = "apk-updates"

    const val HTTP_TIMEOUT_SECONDS = 30L

    const val NOTIFICATION_ID_APP_UPDATE = 4_200
}
