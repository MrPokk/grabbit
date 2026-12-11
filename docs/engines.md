# Engines

Two extraction backends sit behind one contract. [`ExtractionEngine`](../app/src/main/java/com/grabbit/data/extract/ExtractionEngine.kt) exposes `fetch`, `download`, `cancelFetch`, `cancelDownload` and `kind`. Callers depend on that interface, never on an engine.

## Routing

`EngineRouting` in `data/extract/EngineRouter.kt` is pure and unit-tested; `EngineRouter` applies it with I/O.

- Non-YouTube always uses yt-dlp. YouTube hosts (`youtube.com`, `youtu.be`, `music.youtube.com`) use NewPipe only in `AUTO`; `YTDLP_ONLY` forces yt-dlp everywhere.
- A NewPipe fetch that throws or returns no playable format retries once on yt-dlp. A fetch result without any audio or video format is a fallback trigger, not an error.
- A NewPipe download failure retries once on yt-dlp. `DownloadCancelledException` and coroutine cancellation never fall back.
- Subtitles and SponsorBlock force yt-dlp because NewPipe does not implement them. Do not add an option that one path silently ignores; route or reject it.
- The engine that produced a result is recorded on `FetchTrace` and logged as `engine=... fallback=...`.

## Contracts

- Both engines throw `InfoException`, `DownloadException` and `DownloadCancelledException`, each carrying an `AppError`. Callers map nothing themselves; anything else is unexpected and may be logged with a stack trace.
- Only `data/newpipe/` may import `org.schabi.newpipe`. `NewPipeMapper` converts extractor output into `MediaInfo`, `FormatInfo` and `FetchedMedia`.
- Engines own URL normalization, mix and radio handling, caching and fetch cancellation. Callers pass the URL as the user gave it.
- Changing `EngineRouting.kindFor` or `hasUsableFormats` requires updating `EngineRouterTest` in the same change.

## yt-dlp path

`YtDlpEngine` wraps `youtubedl-android` with its bundled Python and FFmpeg.

- `ensureInitialized` runs once under a `Mutex`; every request awaits it before starting.
- Fetch builds its request in `RequestFactory`: `--dump-single-json`, `--flat-playlist`, a playlist cap from `Limits`, socket timeout, extractor retries, and the `youtube:player_client` extractor argument with its fallback client.
- Fetch cache key is `<normalized url>|<loadMixAsPlaylist>`. It checks `FetchMemoryCache` first, then the Room-backed `FetchCacheDao`. `bypassCache` skips both on an explicit refresh.
- Info JSON is written to files inside the info cache directory for `Cache.INFO_JSON_TTL` and kept for `Cache.INFO_JSON_RETENTION`. A download reuses it through `--load-info-json` so the format URLs match what the user picked.
- Download adds `--continue`, `--retries`, `--concurrent-fragments`, a socket timeout and `--print-to-file after_move:filepath` pointing at a marker file. The marker is how the engine reports the final path after merging, so do not remove it.

## TikTok photo posts

`TikTokPhotoPostExtractor` (`data/tiktok/`, checked before the engines in `EngineRouter.fetch`) handles TikTok photo posts that yt-dlp cannot extract.

- Triggers: `/@user/photo/<id>` URLs, `vt.tiktok.com` / `vm.tiktok.com` short links. A short link that resolves to `/video/` (or anything else) returns null and falls through to yt-dlp. A recognized photo post that cannot be read throws `InfoException`.
- Resolution: the short link is followed, the id is taken from `/photo/<id>`, then `https://m.tiktok.com/v/<id>.html` is fetched. `TikTokPhotoPostParser` (pure + tested) reads `__UNIVERSAL_DATA_FOR_REHYDRATION__` → `__DEFAULT_SCOPE__['webapp.video-detail' | 'webapp.reflow.video.detail']['itemInfo']['itemStruct']`: `imagePost.images[]` (`imageURL.urlList`), `imagePost.cover`, `desc`, `author.uniqueId`, `music` (`title`, `playUrl`, `duration`). Non-zero `statusCode`, missing `imagePost`, or no image URLs means no photo post.
- Result: `FetchedMedia.PhotoPost` with one `PhotoImage` per image (1–35; exact duplicate URLs collapsed), `PhotoMusic?`, title/uploader/thumbnail, canonical `https://www.tiktok.com/@<user>/photo/<id>`. `sourceUrl` for short links is rebuilt from `id` + `author.uniqueId`.
- Download: `HomeActions.startDownload` expands a photo post into one `DownloadOptions.direct` task per image (`MediaType.IMAGE`, `fileName` `<name>-NN`), plus one `MediaType.AUDIO` sound task (`<name>-sound`) when `DownloadOptions.includePhotoMusic`. `DownloadEngine.runDirectTask` streams each URL to disk (`DirectFileDownloader`, OkHttp; `MediaType.IMAGE` saves as image); no yt-dlp, no conversion. `FetchedMedia.PhotoPost` in `HomeSections`, photo mode in `FormatSheet`. Both images and sound are ordinary per-file tasks: pause, cancel, delete and share work per file.
- Quick download for photo posts uses `Image` / `Sound`: `MediaType.IMAGE` downloads images only, `MediaType.AUDIO` downloads the post sound only. The photo-post `FormatSheet` `Image` + `Download sound` flow saves images plus optional sound.
- `DownloadOptions.historyGroupId` is shared by files from one expansion. History groups `MediaType.IMAGE` entries with the same id into one `HistoryListEntry.PhotoGroup`, ordered `-NN`; `PhotoGalleryDialog` uses `HorizontalPager`, `FittedRoundedImage` with `MaterialTheme.shapes.large`, and `DownloadActionsMenu` targets the currently viewed file. `PhotoPagerControls` sits at the bottom center over the photo: separate previous/next `FilledTonalIconButton`s flank a rounded `surfaceContainerHigh` dots capsule; buttons use `surfaceContainerHigh`/`onSurface`, disabled at the ends. Previous/next call `animateScrollToPage`. Animated active (`primary`, slightly larger) and inactive (`onSurfaceVariant`) dots show progress; at most 7 are visible, with shrunken leading/trailing dots when the window has hidden pages. Swipe, arrow navigation, and left/right photo taps share `pagerState`; tapping the left/right half moves back/forward.
- Known limitation: image/music CDN URLs are signed and expire (`x-expires`); history re-download after expiry will fail. Nothing is re-resolved.

## NewPipe path

`NewPipeEngine` handles YouTube without a Python process.

- Fetch reduces a radio or mix URL to its single video when the mix is not requested, and keeps the playlist otherwise.
- Download re-extracts stream URLs, plans byte ranges with `ChunkPlanner`, fetches them in parallel with `OkHttpDownloader`, then merges or converts with `FfmpegRunner`.
- A combined stream keeps its own container. When it does not match the requested output container, the file is remuxed with FFmpeg before it is named; never just rename a stream into a different extension.
- `StreamSelection` mirrors yt-dlp's `bv*+ba/b`: prefer a video-only stream plus a separate best audio track, cap the height, prefer the requested container, then the highest resolution, fps and bitrate.
- Progress constants at the top of `NewPipeEngine` scale video, audio, merge and conversion steps into one 0 to 1 value. Keep the bar monotonic when changing them.
- Cache entries use the `newpipe|` prefix so they never collide with yt-dlp entries for the same URL.

## Settings and limits

- Timeouts, retries, fragment counts, cache sizes and caps live in `Timing`, `YtDlpArgs`, `Cache` and `Limits` in `core/Config.kt`. Never inline one in an engine.
- Cookies, proxy and the output template come from `AppSettings`; `DownloadEngine` passes them in `DownloadSpec`. Do not read download options from settings inside an engine. The one exception is the yt-dlp update check, which records its timestamp through `SettingsRepository`.
- `ExtractionEnginePreference` is the only user-facing engine switch. Hiding an engine must not remove its code path; the router still needs the fallback.

## Search

`MediaSearchProvider` is bound to `CompositeMediaSearchProvider`, which routes `MediaPlatform` (YOUTUBE/TIKTOK/INSTAGRAM) to `providers.firstOrNull { it.supports(platform) }`: `YouTubeMediaSearchProvider`, `TikTokMediaSearchProvider`, `InstagramMediaSearchProvider`. Platform + trimmed query are passed through; no provider is hardcoded. Provider errors are logged (`AppLog`, `CompositeSearch`, `SearchHttp`, `TikTokSearch`, `AppLog.redact`) and rethrown, never silently empty. `SearchHttp` does bounded 429/503 retry + `Retry-After`. `RequestFactory.safeUrl` guards URLs (http(s) + `ytsearchN:` only). `SearchTargets.youtube`.

**TikTok search backend: Bing video search.** TikTok refuses its own search API without a signed-in, request-signed session (`blocked=true`, empty `item_list`), and yt-dlp has no TikTok search extractor, so `TikTokMediaSearchProvider` queries Bing video search (`WebSearch`, `bing.com/videos/search?q=tiktok <query>`) and reads the TikTok cards with `TikTokSearchParser` (pure + tested; link, title, channel, duration, cover), no per-item requests. Bing video search is used instead of the Brave web search because Brave answers the app's HTTP client with `429` on device, while Bing returns cards; the `tiktok` keyword must lead the query, because Bing drops most video results when it trails. The provider emits one finished list through the same `MediaSearchProvider` contract as YouTube, so the shared ViewModel state and search UI need no TikTok branch. A query yields a handful of results, fewer than YouTube.
