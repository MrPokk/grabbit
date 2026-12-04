# Strings and translations

All user-facing text is an Android resource. Sources live in `app/src/main/i18n/<code>/`, Gradle generates `values*` from them, and nothing else may define UI strings.

## Sources and generation

- `app/src/main/i18n/<code>/*.xml` holds one language. A language may split its keys across several files by area, as `en/strings.xml`, `en/strings_save-location.xml` and `en/strings_extraction-engine.xml` do. Every language uses the same file names.
- `en` is the reference catalog: a key exists there first, then in every other language.
- `generateI18nRes` copies every XML file into `app/build/generated/i18n/res/`. `en` becomes `values/`; another code becomes `values-<code with -r>`, so `ru` maps to `values-ru` and `pt-BR` would map to `values-pt-rBR`. The task runs before resource, extract and source-set tasks.
- Never edit or commit generated files under `build/`. Never create `res/values*/strings.xml`; `app/src/main/res/values/` holds only `colors.xml` and `themes.xml`.

## Languages

- Folder names drive the language list: `BuildConfig.SUPPORTED_LANGUAGES` is generated from the directories, `Languages.SUPPORTED` reads it, and the settings picker lists those tags. `Languages.DEFAULT_LANGUAGE = "en"` is the only named default.
- Adding a language means creating `i18n/<ISO-code>/` with every key. `BuildConfig.SUPPORTED_LANGUAGES` and `androidResources.localeFilters` are both derived from the `i18n/` directories (`localeCodes` in `app/build.gradle.kts`); no language is named twice.
- `Languages.tagOf` falls back to the system language, then the default. Never hardcode a locale or country code in a feature.
- Show language names in their own locale: `Languages.displayName(tag)` uses `locale.getDisplayName(locale)`.

## Keys

- Use `<area>_<meaning>` with an existing area: `settings_`, `error_`, `action_`, `notif_`, `status_`, `nav_`, `convert_`, `history_`, `queue_`, `unit_`. Add a new area only when it names a real screen or subsystem.
- Keep only app-owned strings. Do not translate library names, format labels such as `MP4` or `1080p`, or brand names; mark those `translatable="false"`.
- Keys and positional placeholders must match across languages. A new key must exist in every language in the same change.

## Text and formatting

- Never hardcode a sentence in Kotlin. `stringResource(R.string.<key>)` and `pluralStringResource(...)` only.
- Never build a sentence by concatenation or interpolation. Use positional formats (`%1$s`, `%1$d`) so translators can reorder them.
- These files are Android resource XML copied verbatim, so Android escaping applies: write `\'` for an apostrophe and `%%` for a literal percent sign.
- Use full CLDR plural categories: `ru` needs `one`, `few`, `many`, `other`; `en` needs `one`, `other`. Never pick a form with a conditional.
- File sizes go through `Formatters.bytes(resources, bytes)`: base 1024, one decimal, locale-aware number and a translated `unit_b`, `unit_kb`, `unit_mb`, `unit_gb` or `unit_tb`.
- Keep time (`1:15`), resolutions (`1080p`, `4K`) and yt-dlp speed strings unchanged; they are not translated.

## Validation

- Android lint treats `MissingTranslation`, `ExtraTranslation` and `PluralsCandidate` as errors. Do not disable them; fix the resource.
- `./gradlew lintDebug` catches missing keys within one language directory only. Cross-language key + placeholder parity is enforced by `I18nParityTest` (`app/src/test`, runs with `testDebugUnitTest`), which compares every `i18n/<code>/` against `en`.
- A new string needs a `strings_*.xml` file addition only when it belongs to a new area; otherwise extend the matching file in every language.
