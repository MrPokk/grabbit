package com.grabbit.ui.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.grabbit.R
import com.grabbit.ui.Routes
import com.grabbit.ui.components.Material3MenuGroup
import com.grabbit.ui.components.Material3MenuItemData
import com.grabbit.ui.theme.Dimens

private data class SettingsSubsection(
    val route: String,
    val titleRes: Int,
    val descriptionRes: Int,
    val icon: ImageVector,
)

private val SettingsSubsections =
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
    )

@Composable
fun SettingsScreen(
    onOpenSection: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Dimens.md, top = Dimens.sm, end = Dimens.md, bottom = Dimens.xl),
    ) {
        item {
            Material3MenuGroup(
                items =
                    SettingsSubsections.map { subsection ->
                        Material3MenuItemData(
                            icon = { Icon(subsection.icon, contentDescription = null) },
                            title = { Text(stringResource(subsection.titleRes)) },
                            description = { Text(stringResource(subsection.descriptionRes)) },
                            onClick = { onOpenSection(subsection.route) },
                        )
                    },
            )
        }
    }
}
