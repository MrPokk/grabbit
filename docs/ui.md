# UI

Compose Material 3, one activity, a flat navigation graph and a shared theme. Screens render state; they do not own logic.

## Entry and navigation

- `MainActivity` is the only activity. It applies a stored language, handles the incoming link, and sets `GrabbitTheme` around `AppRoot`.
- `ui/Routes.kt` holds every route constant: `DOWNLOAD`, `QUEUE`, `HISTORY`, `SETTINGS`, `SETTINGS_APPEARANCE`, `SETTINGS_LANGUAGE`, `SETTINGS_DOWNLOADS`, `SETTINGS_EXTRAS`, `SETTINGS_NETWORK`, `SETTINGS_UPDATES`, `SETTINGS_TOOLS`, `SETTINGS_ABOUT`, `CONVERT`. Do not put route strings anywhere else.
- `AppRoot` builds the `Scaffold` and `NavHost` with `Routes.DOWNLOAD` as the start destination. `AppBottomBar` shows only on `DOWNLOAD`, `HISTORY` and `SETTINGS`; `QUEUE` and `CONVERT` are pushed screens with their own back handling.
- Top-level navigation goes through `navigateToTopLevel`, which pops to the start destination so saved state is not restored for the tab being left. Use it for every bottom-bar destination.
- Navigation transitions use `Motion.NavSpec` and `Motion.NavSlideSpec`. Do not hand-write a duration in a screen.

## Screens

- Queue does not render a screen-level title. Settings subscreens keep only back navigation plus their subsection title.

| Screen | Files |
| --- | --- |
| Download / home | `ui/home/HomeScreen.kt`, `HomeSections.kt`, `HomeCards.kt`, `HomeSearch.kt`, `FormatSheet.kt`, `PlatformSelector.kt`, `HomeActions.kt`, `HomeViewModel.kt` |
| Queue | `ui/queue/QueueScreen.kt`, `QueueSections.kt`, `QueueViewModel.kt` |
| History | `ui/history/HistoryScreen.kt`, `HistoryViewModel.kt`, `HistoryListEntry.kt` |
| Settings | `ui/settings/SettingsScreen.kt`, `SettingsSubScreen.kt`, `SettingsSubscreens.kt`, `SettingsSections.kt`, `SettingsMoreSections.kt`, `SettingsWidgets.kt`, `AppUpdateCard.kt`, `AppUpdateViewModel.kt`, `SettingsViewModel.kt` |
| Convert | `ui/convert/ConvertScreen.kt`, `ConvertSections.kt`, `ConvertViewModel.kt` |

- One screen pairs `XxxScreen.kt` with `XxxViewModel.kt`. Split a screen over about 300 lines into same-package composables, not a new package.
- ViewModels inject their `data`-layer dependencies through Hilt — a repository when one exists (`DownloadRepository`, `SettingsRepository`, ...), otherwise the `DAO` or engine directly (`HistoryDao`, `SavedFileDeleter`, `FfmpegRunner`, `MediaSaver`, `EngineRouter`, ...) — and expose `StateFlow` built with `stateInUi`. Screens collect with `collectAsStateWithLifecycle()`.
- A composable takes state and lambdas. Do not call a repository, start a download or format a user string inside it.
- `AppViewModel` owns app-wide settings and `QueueSummary`; the queue screen gets a shared `QueueViewModel` from `AppRoot`, so opening the floating overlay and the queue screen shows the same state.

## Settings

- Main Settings renders `Material3MenuGroup` rows for real subsections; rows have icon, title, short description and first/middle/last card rounding.
- Main Settings categories: Interface (Appearance; Language); Content / Downloads (Downloads; Default extras; Network); Application & About (Updates; Tools; About). Each category has a `SectionHeader` and its own `Material3MenuGroup`.
- `SettingsCategorySpacing` is `Dimens.xs` (8 dp), applied with `Arrangement.spacedBy` between categories; with the `SectionHeader` top padding a new category starts `Dimens.xl` below the previous card. Rows inside a Settings menu group are separated by `Dimens.xxs` (4 dp), the same gap History uses; other `Material3MenuGroup` call sites keep the default 2 dp. Main Settings rows use `Dimens.md` horizontal and `Dimens.sm` vertical padding, and a row height is a minimum, never fixed, so a wrapped title or description grows the card instead of clipping. Folder and cookie rows put their action buttons on a second row so a long path or description keeps the full width.
- `SettingsSubScreen` renders back + subsection title. `SettingsBlock` renders a `SectionHeader` plus a grouped block. Settings with a fixed list of values use `SettingDropdown` rows (`SettingDropdown` in `ui/components/SettingDropdown.kt`) instead of chips: download quality, container, audio format, bitrate and extraction engine sit in one Downloads card, Language is a dropdown, and the Appearance theme and palette rows are dropdowns too. Sliders stay sliders. This keeps long option lists bounded and shows the current value in the row.

## Theme and dimensions

- `GrabbitTheme(themeMode, dynamicColor, pureBlack, seedColor, paletteStyle, contrastLevel)` applies `MaterialExpressiveTheme` with `MotionScheme.expressive()`, `animateColorScheme`, generated `themeColorScheme` (materialKolor; `MetrolistPaletteStyles`, `PaletteStyle`, `contrastLevel`, `seedColor`) and `pureBlack()`. `ThemeMode`: `SYSTEM` / `LIGHT` / `DARK` / `BLACK`; separate `pureBlack` applies pure black over dark; `BLACK` forces pure black; pure black clears `surface`, `background`, `surfaceDim`, `surfaceContainerLowest`, `surfaceTint`; `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`, `surfaceBright`, `surfaceVariant`, `outline`, `inverseSurface`, `inverseOnSurface`, fixed/variant fields stay generated, so cards and sheets keep a visible edge above the black background; dynamic Light/Dark uses `dynamicLightColorScheme`/`dynamicDarkColorScheme` on Android 12+. Settings persist `pureBlack`, `paletteStyle`, `contrastLevel`. Fallback schemes are in `Color.kt`. `pureBlack` applies when `darkTheme`. The base scheme is computed inside `remember(themeMode, darkTheme, dynamicColor, seedColor, paletteStyle, contrastLevel)`, and the animated scheme inside `remember(baseScheme, darkTheme, applyPureBlack)`: `ColorScheme` has no structural equality, so an unstable scheme made `animateColorScheme`'s `LaunchedEffect(colorScheme)` restart every frame and swallowed theme switches. `surfaceTint`, `outline`, `outlineVariant`, `inverseSurface`, `inverseOnSurface`, `scrim`, fixed/variant fields are interpolated by `animateColorScheme`.
- Appearance shows the theme as a `SettingDropdown` whose options carry a miniature screen preview: a light thumbnail, a dark one, a pure black one with a hairline outline, and a split light/dark thumbnail for `SYSTEM`. The palette dropdown lists every `MetrolistPaletteStyles` entry with a four-swatch preview generated from that palette, and it is only shown while `dynamicColor` is off because Material You replaces the seed palette.
- Typography lives in `ui/theme/Type.kt`. Never set `fontSize` in a screen.
- Spacing comes from `ui/theme/Dimens.kt`: `xxs` 4, `xs` 8, `sm` 12, `md` 16, `lg` 24, `xl` 32, plus named icon, panel and blob sizes. Component-only sizes may be private constants.
- Shapes come from `MaterialTheme.shapes` (`ui/theme/Shape.kt`, Metrolist-style `extraSmall` 16 / `small` 20 / `medium` 24 / `large` 28 / `extraLarge` 32) plus `ComponentShapes`. Grouped rows take their shape from `ComponentShapes.groupedItemShape(index, count)` or `menuGroupItemShape(index, count)`, which round the first and last row; do not repeat that `when` in a screen. Colors come from `MaterialTheme.colorScheme`. No `Color(0x...)` outside `ui/theme/`.
- `Motion.kt` holds spring specs shared by every screen. All animation specs are springs (no `tween`); spring parameters are named constants. `ProgressChangeSpec` stays a `tween` only for the protected per-task download progress bar. `NavSpec`/`NavSlideSpec`, list, press, dialog, sheet, FAB, platform and empty-state specs reuse the shared springs; app navigation uses scale + fade springs. Known timing reuses `core/Timing`.
- The system bars and insets are handled once in `MainActivity`/`AppRoot`. Do not add a second status-bar or navigation-bar spacer in a screen. `AppRoot` pads pushed routes, which have no bottom bar, with the navigation-bar inset, and pads the queue route with the status-bar inset because that screen has no top app bar.

## Shared components

Reuse before adding. `ui/components/` already has `Thumbnail`, `EmptyState`, `ErrorCard`, `SectionHeader` (all in `Components.kt`), `AppBottomBar`, `FloatingNavigationBar`, `CollapsingTopAppBar`, `ConnectedButtonGroup`, `ConnectedSegmentedGroup`, `ExpressiveSwitch`, `ChipShelf`, `GroupedListItem`, `Material3MenuGroup`, `LoadingIndicator`, `PopupVisibility`, `PopupMotion`, `ExpressiveDropdownMenu` (popup shell), `SettingDropdown` with `DropdownOption`, `ThemeModePreview` and `PaletteStylePreview` (`SettingDropdown.kt`), `ExpressiveAlertDialog`, `DownloadQueuePanel`, `QuickDownloadControls`, `DownloadFab`, `DownloadActions`, `DeleteConfirmationDialog`, `GooeyEdgeBlob`, `ListItemTransition`, `WordTruncatedText`, `FloatingDownloadOverlay` with `FloatingDownloadState`.

- `SettingDropdown` is the settings-facing row: it shows title, selected value, optional preview and chevron, and opens an `ExpressiveDropdownMenu` popup sized to the row. A `DropdownOption` carries the value, label and an optional `@Composable` preview, so a new previewed setting only supplies options. Theme and palette previews derive their colors from `themeColorScheme`/`pureBlack`; do not hardcode preview colors.

- Single-line search and link inputs use `surfaceContainer`, no border, and compact padding; History's search field uses the same compact height as the shared `Dimens.iconButton`.
- `CollapsingTopAppBar` is a compact 64 dp `TopAppBar` with a 22 sp title that wraps to at most two lines; it is not a large flexible bar. History keeps the title bar fixed and puts its search field in the `LazyColumn`, so the search scrolls away with the rows while the bar stays.
- Download link Paste + Fetch/Download buttons are two full-width `weight(1f)` halves in a connected group, with the same horizontal insets as the input; their button styling is unchanged.
- `FloatingDownloadOverlay` is shown from `AppRoot` only on the download and history routes while the queue is non-empty, and collapses when the queue empties or the route changes. Keep that rule in `AppRoot`, not in a screen.
- `DownloadQueuePanel` is shared by the overlay and the queue screen. Change queue behavior there once.
- List/card press and hover indication is an inset rounded rectangle inside the rounded block. Shared `insetRoundedClickable`, `insetRoundedCombinedClickable`, `InsetRoundedDropdownMenuItem`, `GroupedListItem`, `Material3MenuGroup`, History, Queue, search results, settings rows, `PlaylistRow`, FormatSheet toggles and similar lists use this pattern. The shape comes from the block, not from each screen: a container wraps its rows in `ProvideInsetHighlightShape` and `rememberInsetRoundedRipple` reads it. `SettingsCard` provides the card's `MaterialTheme.shapes.large`, `ExpressiveDropdownMenu` provides the popup shape, `GroupedListItem` and `Material3MenuGroupItem` provide their grouped item shape, so a row's highlight follows the rounded corners of the block it sits in; when there is no such container the shared `ComponentShapes.HighlightShape` (12 dp) applies, never a local small radius. Pass `shape` only when the clickable's block is not the ambient container. Only circular/pill buttons, chips, Paste/Download, ButtonGroup and other button shapes keep indication matching their own shape.
- `GroupedListItem` has no extra internal gap when list spacing is supplied; History and Home search results use `Dimens.xxs`; other Home content uses `Dimens.sm`. Home list horizontal inset is `Dimens.md`, the same as the download input.
- Queue panels use a scrim, a `surface` panel, and `surfaceContainer` task cards. Task actions are compact connected buttons; each download keeps its existing progress rendering. `Open settings` is a separate `Material3MenuGroup` item.
- Copying a 3-line layout is fine; copying a component with behavior is not. Extract it into `ui/components/`.

## Rules

- No hardcoded text, colors, sizes or durations. See [`code-style.md`](code-style.md) and [`strings.md`](strings.md).
- Accessibility text is a string resource too, including content descriptions for icon-only buttons.
- Preview functions are not used in this project; verify layout through a build and a manual check, not a preview.
- Do not add a screen-specific theme, a second scaffold or a nested `NavHost`.
