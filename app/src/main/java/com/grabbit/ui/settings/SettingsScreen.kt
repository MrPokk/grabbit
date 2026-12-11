package com.grabbit.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.grabbit.R
import com.grabbit.ui.Routes
import com.grabbit.ui.components.CollapsingTopAppBar
import com.grabbit.ui.components.Material3MenuGroup
import com.grabbit.ui.components.Material3MenuItemData
import com.grabbit.ui.components.SectionHeader
import com.grabbit.ui.theme.Dimens

private val SettingsCategorySpacing = Dimens.md

private data class SettingsSubsection(
    val route: String,
    val titleRes: Int,
    val descriptionRes: Int,
    val icon: ImageVector,
)

private data class SettingsCategory(
    val titleRes: Int,
    val subsections: List<SettingsSubsection>,
)

private val SettingsCategories =
    listOf(
        SettingsCategory(
            titleRes = R.string.settings_category_interface,
            subsections =
                listOf(
                    SettingsSubsection(
                        route = Routes.SETTINGS_APPEARANCE,
                        titleRes = R.string.settings_section_appearance,
                        descriptionRes = R.string.settings_section_appearance_desc,
                        icon = Icons.Rounded.Palette,
                    ),
                    SettingsSubsection(
                        route = Routes.SETTINGS_LANGUAGE,
                        titleRes = R.string.settings_language,
                        descriptionRes = R.string.settings_section_language_desc,
                        icon = Icons.Rounded.Language,
                    ),
                ),
        ),
        SettingsCategory(
            titleRes = R.string.settings_category_content_downloads,
            subsections =
                listOf(
                    SettingsSubsection(
                        route = Routes.SETTINGS_DOWNLOADS,
                        titleRes = R.string.settings_section_downloads,
                        descriptionRes = R.string.settings_section_downloads_desc,
                        icon = Icons.Rounded.Download,
                    ),
                    SettingsSubsection(
                        route = Routes.SETTINGS_EXTRAS,
                        titleRes = R.string.settings_section_extras,
                        descriptionRes = R.string.settings_section_extras_desc,
                        icon = Icons.Rounded.Tune,
                    ),
                    SettingsSubsection(
                        route = Routes.SETTINGS_NETWORK,
                        titleRes = R.string.settings_section_network,
                        descriptionRes = R.string.settings_section_network_desc,
                        icon = Icons.Rounded.Public,
                    ),
                ),
        ),
        SettingsCategory(
            titleRes = R.string.settings_category_application_about,
            subsections =
                listOf(
                    SettingsSubsection(
                        route = Routes.SETTINGS_UPDATES,
                        titleRes = R.string.settings_section_updates,
                        descriptionRes = R.string.settings_section_updates_desc,
                        icon = Icons.Rounded.SystemUpdate,
                    ),
                    SettingsSubsection(
                        route = Routes.SETTINGS_TOOLS,
                        titleRes = R.string.settings_section_tools,
                        descriptionRes = R.string.settings_section_tools_desc,
                        icon = Icons.Rounded.SwapHoriz,
                    ),
                    SettingsSubsection(
                        route = Routes.SETTINGS_ABOUT,
                        titleRes = R.string.settings_section_about,
                        descriptionRes = R.string.settings_section_about_desc,
                        icon = Icons.Rounded.Info,
                    ),
                ),
        ),
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onOpenSection: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        CollapsingTopAppBar(title = stringResource(R.string.settings_title))

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = Dimens.md, top = Dimens.sm, end = Dimens.md, bottom = Dimens.xl),
            verticalArrangement = Arrangement.spacedBy(SettingsCategorySpacing),
        ) {
            SettingsCategories.forEach { category ->
                item(key = category.titleRes) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader(text = stringResource(category.titleRes))
                        Material3MenuGroup(
                            items =
                                category.subsections.map { subsection ->
                                    Material3MenuItemData(
                                        icon = { Icon(subsection.icon, contentDescription = null) },
                                        title = { Text(stringResource(subsection.titleRes)) },
                                        description = { Text(stringResource(subsection.descriptionRes)) },
                                        onClick = { onOpenSection(subsection.route) },
                                    )
                                },
                            rowHorizontalPadding = Dimens.xs,
                            rowVerticalPadding = Dimens.xxs,
                            rowHeight = Dimens.iconButton,
                        )
                    }
                }
            }
        }
    }
}
