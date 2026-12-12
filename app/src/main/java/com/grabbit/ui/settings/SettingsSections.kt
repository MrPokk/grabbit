package com.grabbit.ui.settings

import android.content.res.Resources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.grabbit.R
import com.grabbit.core.Languages
import com.grabbit.core.UiValues
import com.grabbit.data.extract.ExtractionEnginePreference
import com.grabbit.data.settings.AppSettings
import com.grabbit.data.settings.ThemeMode
import com.grabbit.ui.components.DropdownOption
import com.grabbit.ui.components.ExpressiveSwitch
import com.grabbit.ui.components.Material3MenuGroup
import com.grabbit.ui.components.Material3MenuItemData
import com.grabbit.ui.components.PaletteStylePreview
import com.grabbit.ui.components.SettingDropdown
import com.grabbit.ui.components.ThemeModePreview
import com.grabbit.ui.theme.Dimens
import com.grabbit.ui.theme.MetrolistPaletteStyles
import com.materialkolor.PaletteStyle

@Composable
internal fun AppearanceSection(
    settings: AppSettings,
    viewModel: SettingsViewModel,
) {
    val resources = LocalContext.current.resources
    val themeOptions =
        listOf(
            DropdownOption(
                value = ThemeMode.SYSTEM,
                label = stringResource(R.string.theme_system),
                preview = { ThemeModePreview(ThemeMode.SYSTEM) },
            ),
            DropdownOption(
                value = ThemeMode.LIGHT,
                label = stringResource(R.string.theme_light),
                preview = { ThemeModePreview(ThemeMode.LIGHT) },
            ),
            DropdownOption(
                value = ThemeMode.DARK,
                label = stringResource(R.string.theme_dark),
                preview = { ThemeModePreview(ThemeMode.DARK) },
            ),
            DropdownOption(
                value = ThemeMode.BLACK,
                label = stringResource(R.string.theme_black),
                preview = { ThemeModePreview(ThemeMode.BLACK) },
            ),
        )
    val paletteOptions =
        MetrolistPaletteStyles.map { style ->
            DropdownOption(
                value = style.name,
                label = paletteStyleLabel(resources, style),
                preview = { PaletteStylePreview(style) },
            )
        }

    Column(verticalArrangement = Arrangement.spacedBy(Dimens.sm)) {
        SettingsCard {
            SettingDropdown(
                title = stringResource(R.string.settings_theme),
                selectedValue = settings.themeMode,
                options = themeOptions,
                onSelect = viewModel::setTheme,
            )
        }
        SettingsBlock(title = stringResource(R.string.settings_section_colors)) {
            SettingsCard {
                Column {
                    SwitchRow(
                        title = stringResource(R.string.settings_dynamic_color),
                        subtitle = stringResource(R.string.settings_dynamic_color_desc),
                        checked = settings.dynamicColor,
                        onCheckedChange = viewModel::setDynamicColor,
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = stringResource(R.string.settings_pure_black),
                        checked = settings.pureBlack,
                        onCheckedChange = viewModel::setPureBlack,
                    )
                    if (!settings.dynamicColor) {
                        HorizontalDivider()
                        SettingDropdown(
                            title = stringResource(R.string.settings_palette_style),
                            selectedValue = settings.paletteStyle,
                            options = paletteOptions,
                            onSelect = viewModel::setPaletteStyle,
                        )
                    }
                }
            }
        }
        ContrastSetting(
            value = settings.contrastLevel,
            onChange = viewModel::setContrastLevel,
        )
    }
}

@Composable
internal fun DownloadsSection(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    onFilename: () -> Unit,
    onPickFolder: () -> Unit,
) {
    val resources = LocalContext.current.resources
    val bestLabel = stringResource(R.string.option_best)
    val videoHeightOptions =
        UiValues.VIDEO_HEIGHTS.map { height ->
            DropdownOption(height, if (height == 0) bestLabel else "${height}p")
        }
    val containerOptions = UiValues.CONTAINERS.map { container -> DropdownOption(container, container.uppercase()) }
    val audioFormatOptions = UiValues.AUDIO_FORMATS.map { format -> DropdownOption(format, format.uppercase()) }
    val bitrateOptions =
        UiValues.BITRATES.map { bitrate ->
            DropdownOption(bitrate, resources.getString(R.string.bitrate_kbps, bitrate))
        }
    val extractionEngineOptions =
        ExtractionEnginePreference.entries.map { engine ->
            DropdownOption(engine, extractionEngineLabel(resources, engine))
        }

    Column(verticalArrangement = Arrangement.spacedBy(Dimens.sm)) {
        SettingsCard {
            Column {
                SettingDropdown(
                    title = stringResource(R.string.settings_default_quality),
                    selectedValue = settings.defaultVideoHeight,
                    options = videoHeightOptions,
                    onSelect = viewModel::setVideoHeight,
                )
                HorizontalDivider()
                SettingDropdown(
                    title = stringResource(R.string.settings_default_container),
                    selectedValue = settings.defaultVideoContainer,
                    options = containerOptions,
                    onSelect = viewModel::setVideoContainer,
                )
                HorizontalDivider()
                SettingDropdown(
                    title = stringResource(R.string.settings_default_audio),
                    selectedValue = settings.defaultAudioFormat,
                    options = audioFormatOptions,
                    onSelect = viewModel::setAudioFormat,
                )
                HorizontalDivider()
                SettingDropdown(
                    title = stringResource(R.string.settings_default_bitrate),
                    selectedValue = settings.defaultAudioBitrate,
                    options = bitrateOptions,
                    onSelect = viewModel::setAudioBitrate,
                )
            }
        }
        ConcurrencySetting(
            value = settings.concurrentDownloads,
            onChange = viewModel::setConcurrency,
        )
        ValueRow(
            title = stringResource(R.string.settings_filename),
            value = settings.filenameTemplate,
            subtitle = stringResource(R.string.settings_filename_desc),
            onClick = onFilename,
        )
        SettingsCard {
            SettingDropdown(
                title = stringResource(R.string.settings_extraction_engine),
                selectedValue = settings.extractionEngine,
                options = extractionEngineOptions,
                onSelect = viewModel::setExtractionEngine,
            )
        }
        FolderRow(
            settings = settings,
            onPick = onPickFolder,
            onClear = viewModel::clearCustomFolder,
        )
    }
}

private fun extractionEngineLabel(
    resources: Resources,
    preference: ExtractionEnginePreference,
): String =
    resources.getString(
        when (preference) {
            ExtractionEnginePreference.AUTO -> R.string.extraction_engine_auto
            ExtractionEnginePreference.YTDLP_ONLY -> R.string.extraction_engine_ytdlp_only
        },
    )

private fun paletteStyleLabel(
    resources: Resources,
    style: PaletteStyle,
): String =
    resources.getString(
        when (style) {
            PaletteStyle.TonalSpot -> R.string.settings_palette_tonal_spot
            PaletteStyle.Neutral -> R.string.settings_palette_neutral
            PaletteStyle.Vibrant -> R.string.settings_palette_vibrant
            PaletteStyle.Expressive -> R.string.settings_palette_expressive
            PaletteStyle.Rainbow -> R.string.settings_palette_rainbow
            PaletteStyle.FruitSalad -> R.string.settings_palette_fruit_salad
            PaletteStyle.Monochrome -> R.string.settings_palette_monochrome
            PaletteStyle.Fidelity -> R.string.settings_palette_fidelity
            PaletteStyle.Content -> R.string.settings_palette_content
        },
    )

@Composable
internal fun ExtrasSection(
    settings: AppSettings,
    viewModel: SettingsViewModel,
) {
    SettingsBlock(title = stringResource(R.string.settings_section_extras)) {
        Material3MenuGroup(
            items =
                listOf(
                    Material3MenuItemData(
                        icon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                        title = { Text(stringResource(R.string.settings_embed_thumbnail)) },
                        trailingContent = {
                            ExpressiveSwitch(
                                checked = settings.embedThumbnail,
                                onCheckedChange = viewModel::setEmbedThumbnail,
                            )
                        },
                    ),
                    Material3MenuItemData(
                        icon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                        title = { Text(stringResource(R.string.settings_embed_metadata)) },
                        trailingContent = {
                            ExpressiveSwitch(
                                checked = settings.embedMetadata,
                                onCheckedChange = viewModel::setEmbedMetadata,
                            )
                        },
                    ),
                    Material3MenuItemData(
                        icon = { Icon(Icons.Rounded.ClosedCaption, contentDescription = null) },
                        title = { Text(stringResource(R.string.settings_subtitles)) },
                        trailingContent = {
                            ExpressiveSwitch(
                                checked = settings.subtitles,
                                onCheckedChange = viewModel::setSubtitles,
                            )
                        },
                    ),
                    Material3MenuItemData(
                        icon = { Icon(Icons.Rounded.Block, contentDescription = null) },
                        title = { Text(stringResource(R.string.settings_sponsorblock)) },
                        trailingContent = {
                            ExpressiveSwitch(
                                checked = settings.sponsorBlock,
                                onCheckedChange = viewModel::setSponsorBlock,
                            )
                        },
                    ),
                ),
            modifier = Modifier.padding(horizontal = Dimens.md),
            itemGap = Dimens.xxs,
        )
    }
}

@Composable
internal fun LanguageSection(
    settings: AppSettings,
    viewModel: SettingsViewModel,
) {
    val systemLabel = stringResource(R.string.settings_language_system)
    val languageOptions =
        buildList {
            add(DropdownOption<String?>(null, systemLabel))
            Languages.SUPPORTED.forEach { tag ->
                add(DropdownOption<String?>(tag, Languages.displayName(tag)))
            }
        }
    SettingsCard {
        SettingDropdown(
            title = stringResource(R.string.settings_language),
            selectedValue = settings.language,
            options = languageOptions,
            onSelect = viewModel::setLanguage,
        )
    }
}
