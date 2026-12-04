# Development

Code map, build setup and checks. [`AGENTS.md`](../AGENTS.md) sets behavior, [`code-style.md`](code-style.md) sets style rules. Update this file when structure or a command changes.

## Areas

| Area | Work here for |
| --- | --- |
| `app/.../core/` | Shared helpers: `AppLog`, `Config` (`Timing`, `Defaults`, `Limits`, `Cache`, `Storage`), `Formatters`, `Errors`, `Links`, `FileName`, `FilenameTemplate`, `FlowExt`, `SuspendRunCatching`, `Languages`, `MimeTypes` |
| `app/.../data/ytdlp/` | yt-dlp process, youtube-dl-android requests, info JSON parsing and caches, download specs |
| `app/.../data/newpipe/` | Native YouTube path: `NewPipeEngine`, mapper, chunked downloader, stream selection, source building |
| `app/.../data/extract/` | `ExtractionEngine` contract, `EngineRouter`, pure `EngineRouting` policy, engine preference |
| `app/.../data/download/` | `DownloadEngine` queue and task state, request and option models, `DownloadRepository`, `QueueSummary` |
| `app/.../data/db/` | `HistoryEntity`, `HistoryDao`, `AppDatabase`, `Migrations` |
| `app/.../data/convert/`, `app/.../data/media/` | `FfmpegRunner` (merge, convert, embed, thumbnails), `MediaSaver`, `SavedFileDeleter` |
| `app/.../data/search/`, `app/.../data/preview/` | YouTube/TikTok/Instagram search providers, search cache, oEmbed previews |
| `app/.../data/settings/`, `app/.../data/update/` | DataStore settings and download defaults, GitHub release check and APK install |
| `app/.../service/` | Foreground `DownloadService`, `DownloadNotificationManager` |
| `app/.../di/` | Hilt modules |
| `app/.../ui/` | Compose: `AppRoot`, screens with ViewModels, `components/`, `theme/` |
| `app/src/main/i18n/<code>/` | Translation source XML; Gradle generates `values*` from it |
| `version.properties` | Version source of truth |
| `.github/workflows/`, `RELEASING.md` | Checks and release pipeline |

`core` must not depend on `ui` or `data`. Dependencies go `ui → data, core` and `data → core`. Only `data/newpipe/` imports `org.schabi.newpipe`.

Screens pair `XxxScreen.kt` with `XxxViewModel.kt`; shared UI lives in `ui/components/`. Routes are in `ui/Routes.kt`. Keep file order: constants, public API, private details. Split a screen over about 300 lines into same-package composables.

## Build

JDK 17 and Android SDK platform 36. `local.properties` provides `sdk.dir` only. It is untracked and stays that way.

Release signing reads `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` from the environment, never from `local.properties`. Without all four, `assembleRelease` produces an unsigned APK and the release workflow refuses it. A key is validated with `keytool -importkeystore` before the build and every APK is checked with `apksigner verify`, so a wrong password fails early instead of at upload.

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-arm64-v8a-debug.apk
```

- ABI splits produce `app-<abi>-debug.apk` for `arm64-v8a`, `armeabi-v7a` and `x86_64`, plus `app-universal-debug.apk`. Only these three ABIs ship: the bundled yt-dlp, Python and FFmpeg binaries exist for them.
- Debug builds use `applicationIdSuffix .debug` and `versionNameSuffix -debug`, so they install beside a release build.
- `jniLibs.useLegacyPackaging = true` is required because youtubedl-android executes the bundled binaries from the native library directory.
- Release builds enable R8 and `shrinkResources`; the version comes from `version.properties`. See [`RELEASING.md`](../RELEASING.md).

## Checks

| Command | Covers |
| --- | --- |
| `./gradlew ktlintCheck` | Kotlin style; config in `.editorconfig`, 120 character lines, trailing commas |
| `./gradlew detekt` | Smells; `buildUponDefaultConfig`, `maxIssues: 0`, config in `app/config/detekt.yml` |
| `./gradlew lintDebug` | Android lint; `MissingTranslation`, `ExtraTranslation` and `PluralsCandidate` are errors |
| `./gradlew testDebugUnitTest` | Unit tests |
| `./gradlew :app:assembleDebug` | Compiles the app and runs resource generation |

CI (`.github/workflows/checks.yml`) runs the first four on JDK 17 with a 4 GB Gradle heap, and `Release` depends on that workflow. Run the checks your change affects, then `./gradlew ktlintFormat` for style. Report anything you did not run.

## Tests

The suite covers pure logic only, because engine and UI checks are slow. A test belongs here when a silent regression would corrupt data or break an external contract:

- yt-dlp info JSON parsing, request args, fetch and info caches.
- Engine routing and fallback, NewPipe chunk planning, stream selection, download source.
- Search parsers and targets, search cache, oEmbed endpoints.
- File and filename templates, link parsing, version comparison, error signals, download defaults.
- Database migrations.
- Update asset selection.

Do not test Compose UI, ViewModels, navigation, layout, animation, constants or mappings. Do not assert call order on mocks, compute expected values with production code, or add a suite for a single fix; extend the existing test beside the code. Verify on CI and report unverified behavior instead of writing a test to prove a change works.
