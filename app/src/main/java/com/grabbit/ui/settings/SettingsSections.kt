package com.grabbit.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.grabbit.R
import com.grabbit.core.Languages
import com.grabbit.core.UiValues
import com.grabbit.data.extract.ExtractionEnginePreference
import com.grabbit.data.settings.AppSettings
import com.grabbit.data.settings.ThemeMode
import com.grabbit.ui.components.ExpressiveSwitch
import com.grabbit.ui.components.Material3MenuGroup
import com.grabbit.ui.components.Material3MenuItemData
import com.grabbit.ui.theme.Dimens
import com.grabbit.ui.theme.MetrolistPaletteStyles

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AppearanceSection(
    settings: AppSettings,
    viewModel: SettingsViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.sm)) {
        ChipSetting(
            title = stringResource(R.string.settings_theme),
            options = ThemeMode.entries.toList(),
            selected = settings.themeMode,
            label = { mode -> themeLabel(mode) },
            onSelect = viewModel::setTheme,
        )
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
                }
            }
        }
        PaletteStyleSetting(settings = settings, viewModel = viewModel)
        ContrastSetting(
            value = settings.contrastLevel,
            onChange = viewModel::setContrastLevel,
        )
    }
}

@Composable
internal fun PaletteStyleSetting(
    settings: AppSettings,
    viewModel: SettingsViewModel,
) {
    val options = MetrolistPaletteStyles
    val selected =
        options.firstOrNull { it.name == settings.paletteStyle }
            ?: com.materialkolor.PaletteStyle.TonalSpot
    ChipSetting(
        title = stringResource(R.string.settings_palette_style),
        options = options,
        selected = selected,
        label = { it.name },
        onSelect = { viewModel.setPaletteStyle(it.name) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DownloadsSection(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    onFilename: () -> Unit,
    onPickFolder: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.sm)) {
        ChipSetting(
            title = stringResource(R.string.settings_default_quality),
            options = UiValues.VIDEO_HEIGHTS,
            selected = settings.defaultVideoHeight,
            label = { if (it == 0) stringResource(R.string.option_best) else "${it}p" },
            onSelect = viewModel::setVideoHeight,
        )
        ChipSetting(
            title = stringResource(R.string.settings_default_container),
            options = UiValues.CONTAINERS,
            selected = settings.defaultVideoContainer,
            label = { it.uppercase() },
            onSelect = viewModel::setVideoContainer,
        )
        ChipSetting(
            title = stringResource(R.string.settings_default_audio),
            options = UiValues.AUDIO_FORMATS,
            selected = settings.defaultAudioFormat,
            label = { it.uppercase() },
            onSelect = viewModel::setAudioFormat,
        )
        ChipSetting(
            title = stringResource(R.string.settings_default_bitrate),
            options = UiValues.BITRATES,
            selected = settings.defaultAudioBitrate,
            label = { stringResource(R.string.bitrate_kbps, it) },
            onSelect = viewModel::setAudioBitrate,
        )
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
        ChipSetting(
            title = stringResource(R.string.settings_extraction_engine),
            options = ExtractionEnginePreference.entries,
            selected = settings.extractionEngine,
            label = { extractionEngineLabel(it) },
            onSelect = viewModel::setExtractionEngine,
        )
        FolderRow(
            settings = settings,
            onPick = onPickFolder,
            onClear = viewModel::clearCustomFolder,
        )
    }
}

@Composable
private fun extractionEngineLabel(preference: ExtractionEnginePreference): String =
    stringResource(
        when (preference) {
            ExtractionEnginePreference.AUTO -> R.string.extraction_engine_auto
            ExtractionEnginePreference.YTDLP_ONLY -> R.string.extraction_engine_ytdlp_only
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun LanguageSection(
    settings: AppSettings,
    viewModel: SettingsViewModel,
) {
    SettingsBlock(title = stringResource(R.string.settings_language)) {
        SettingsCard {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(Dimens.md),
                horizontalArrangement = Arrangement.spacedBy(Dimens.xs),
                verticalArrangement = Arrangement.spacedBy(Dimens.xs),
            ) {
                FilterChip(
                    selected = settings.language == null,
                    onClick = { viewModel.setLanguage(null) },
                    label = { Text(stringResource(R.string.settings_language_system), maxLines = 1, softWrap = false) },
                )
                Languages.SUPPORTED.forEach { tag ->
                    FilterChip(
                        selected = settings.language == tag,
                        onClick = { viewModel.setLanguage(tag) },
                        label = { Text(Languages.displayName(tag), maxLines = 1, softWrap = false) },
                    )
                }
            }
        }
    }
}
