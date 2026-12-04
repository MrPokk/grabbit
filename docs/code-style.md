# Code style

Rules for Kotlin in this repository, enforced by ktlint, detekt and Android lint. [`development.md`](development.md) covers structure and commands, [`strings.md`](strings.md) covers localization.

## Numbers and constants

- **No magic numbers.** Never write unnamed numeric literals except `0`, `1` and obvious math. Name timeouts, retries, delays, debounce, buffers, limits, bitrates, thresholds, notification IDs and size or progress conversions, with the unit in the name (`_MS`, `_BYTES`, `_KBPS`) or as a `Duration` (`60.seconds`).
- One-file constants are top-level `private const val`. Shared constants go in `core/Config.kt` under `Timing`, `Defaults`, `Limits`, `Storage`, `Formatting`, `Cache`, `YtDlpArgs`, `FfmpegArgs`, `UiValues` or `AppUpdate`, grouped by purpose. Never duplicate a value.
- **No raw dimensions in screens.** Never write `.dp` literals there. Use `ui/theme/Dimens.kt` and its 4 dp grid (`xxs` 4, `xs` 8, `sm` 12, `md` 16, `lg` 24, `xl` 32). A component-only size may be a private constant; line thickness may be a named 1 dp or 2 dp constant.
- **No custom colors or text sizes.** Never write `Color(0x...)` outside `ui/theme/` or `fontSize = N.sp` outside `ui/theme/Type.kt`. Use `MaterialTheme.shapes`, `colorScheme` and `typography`. Reuse or extract a shared component instead of restyling.

## Logging and errors

- **No direct logging.** Never use `Log.*`, `println`, `printStackTrace` or `BuildConfig.DEBUG` outside `core/AppLog.kt`. Tags are `private const val TAG`; debug messages use lambdas. Never log secrets, cookie contents or tokens.
- **No swallowed cancellation.** Never use `runCatching` in suspend code unless the helper rethrows `CancellationException`. Catch `Throwable` only at a yt-dlp, FFmpeg or NewPipe process boundary, after `catch (e: CancellationException) { throw e }`. `core/SuspendRunCatching.kt` exists for the safe case.
- **No `!!` or empty `catch`.** Handle null explicitly and log handled errors with `AppLog.e`.
- **No raw tool output in user errors.** User-facing failures are `AppError` with a `@StringRes` message. Raw yt-dlp, FFmpeg or NewPipe output belongs only in `AppError.technical`, truncated with the `Limits` constants. Add mapping rules to `ErrorMapper` and signals to `ErrorSignals`, not to screens.
- **No duplicated flow boilerplate.** ViewModel flows use `stateInUi(viewModelScope, initial)` from `core/FlowExt.kt` with `Timing.FLOW_SUBSCRIPTION_GRACE`. Never write `stateIn(...WhileSubscribed(5_000)...)` by hand.
- **No hand-rolled formatting.** Use `Formatters.percent`, `Formatters.bytes`, `Formatters.duration` and `Formatters.resolution`. Never write `(x * 100).toInt()`.

## Layers and shared code

- **No layer violations.** `core` must not depend on `ui` or `data`. Dependencies go `ui → data, core` and `data → core`. Feature logic in `data` must not import Compose or Android UI types.
- **No engine leaks.** Only `data/newpipe/` imports `org.schabi.newpipe`. Callers use `ExtractionEngine`, `EngineRouter` and engine-neutral models. Both engines keep `InfoException`, `DownloadException` and `DownloadCancelledException` semantics.
- **No forwarding-only aliases or copy-paste.** Extract a helper when the same three lines recur for a third time. Do not add a wrapper that only renames a call.
- **No `while (true)` loops.** Put the exit condition in the loop header so a reader can see why the loop ends; do not hide termination behind an unconditional `break`.
- **No destructive migrations.** Never use `fallbackToDestructiveMigration`, not even for a disposable cache. Room keeps `exportSchema`, schemas are committed under `app/schemas/`, and every schema change adds an explicit `Migration` in `data/db/Migrations.kt`.
- **No new Gradle module** without a written reason and an agreed change. The app is a single `:app` module on purpose.

## Resources

- **No hardcoded user-facing text.** Compose, descriptions, notifications, toasts and errors all come from resources, with positional formats (`%1$s`, `%1$d`). Never build a sentence by interpolation.
- **No edits to generated resources.** Sources live in `app/src/main/i18n/<code>/*.xml`; Gradle generates `values*` under `build/`. Never edit or commit generated files, and never create `res/values*/strings.xml`.
- **No hardcoded language lists.** Never duplicate a language list in Kotlin. `Languages` and `BuildConfig.SUPPORTED_LANGUAGES` come from the `i18n/` directories. `Languages.DEFAULT_LANGUAGE` is the only named default.
- Follow [`strings.md`](strings.md) for keys, plurals, formats and validation.

## Imports and comments

- **No wildcard or unused imports.** Sort imports, use trailing commas and keep lines within 120 characters where practical. Import a class and use its short name instead of an inline fully qualified name.
- **No pointless comments.** Default is no comments. Add one only in exceptional cases, when the logic is extremely non-obvious and has very strong gotchas with real risk of breaking it: a platform quirk, a workaround, a hidden invariant, a complex regex or a suppression reason. Keep it short. No comments restating code, redundant KDoc, section banners or region markers, commented-out code, author notes or TODO/FIXME without a concrete reason. Remove such comments when touching a file.
- **No blanket suppressions.** Use the narrowest `@Suppress` with a one-line reason, for style only. Never disable rules globally, lower severity or edit a baseline to pass. Never waive build errors, translation or plural errors, swallowed cancellation, `!!`, destructive migrations, secret logging, layer violations or hardcoded user text.
- Report every waiver in the final message: rule, location, reason.

## Tool limits

`app/config/detekt.yml` sets `maxIssues: 0` and excludes only `Dimens.kt`, `Config.kt`, `ui/theme/**` and tests from the scoped rules.

| Rule | Limit |
| --- | --- |
| `ComplexCondition` | 5 |
| `CyclomaticComplexMethod` | 20 |
| `LongMethod` | 160 lines |
| `LongParameterList` | 8 parameters, defaults ignored |
| `TooManyFunctions` | 25 per file, class, interface, object or enum |
| `ReturnCount` | 5 |
| `ThrowsCount` | 8 |
| `LoopWithTooManyJumpStatements` | 2 |
| `MagicNumber` | `-1`, `0` and `1` allowed |

`MagicNumber` and `TooGenericExceptionCaught` stay enabled. Keep the exclusions permanent; do not add a file to them to silence one finding.
