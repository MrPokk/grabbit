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

`MediaSearchProvider` is bound to `CompositeMediaSearchProvider`, which routes `MediaPlatform` (YOUTUBE/TIKTOK/INSTAGRAM) to `providers.firstOrNull { it.supports(platform) }`: `YouTubeMediaSearchProvider`, `TikTokMediaSearchProvider`, `InstagramMediaSearchProvider`. Platform + trimmed query are passed through; no provider is hardcoded. Provider errors are logged (`AppLog`, `CompositeSearch`, `SearchHttp`, `TikTokSearch`, `AppLog.redact`) and rethrown, never silently empty. `SearchHttp` does bounded 429/503 retry + `Retry-After`. `RequestFactory.safeUrl` guards URLs (http(s) + `ytsearchN:`/`ttsearchN:` style only). `SearchTargets.youtube`/`tiktok`.

**TikTok search backend: in-app WebView, free, no API key.** `TikTokMediaSearchProvider` delegates to `TikTokWebViewSearch` (`@Singleton`). It loads `https://www.tiktok.com/search?q=<query>` in an Android `WebView` on the main thread with `applicationContext`: JS + DOM storage on, normal mobile Chrome UA (`Net.MOBILE_USER_AGENT`), `CookieManager` cookies persisted across launches (never reset per request, `flush()`), `safeUrl`, `AppLog` logging. Extraction priority: (a) injected JS hook on `window.fetch`/`XMLHttpRequest` + `shouldInterceptRequest` capturing `search/item_list`; (b) `__UNIVERSAL_DATA_FOR_REHYDRATION__`; (c) DOM `/@user/video/<id>`. Results: id, url, author, description, preview. One request at a time (`Mutex`), `withTimeout(Timing.TIKTOK_WEBVIEW_TIMEOUT_MS…)`, cancellable; `close()` on `ViewModel.onCleared`, `cancel()` on screen exit. Captcha/anti-bot (`captcha`, `secsdk`, empty `itemStruct`, no `/video/`): `needsVerification`, a Compose dialog shows the same WebView (`webViewForVerification`) for manual verification; `completeVerification()` resumes + `CookieManager.flush()` + reload, no second captcha once cookies are set. `TikTokWebViewParser` is pure + tested. Tunables in `core/Config.kt` (`Timing.TIKTOK_WEBVIEW_*`); no magic numbers. Other sources unaffected.
