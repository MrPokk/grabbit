package com.grabbit.ui.settings

import androidx.activity.result.ActivityResultLauncher
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.grabbit.BuildConfig
import com.grabbit.R
import com.grabbit.data.settings.AppSettings
import com.grabbit.ui.components.LoadingIndicator
import com.grabbit.ui.components.Material3MenuGroup
import com.grabbit.ui.components.Material3MenuItemData
import com.grabbit.ui.theme.Dimens

@Composable
internal fun NetworkSection(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    onProxy: () -> Unit,
    cookiePicker: ActivityResultLauncher<Array<String>>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.sm)) {
        ValueRow(
            title = stringResource(R.string.settings_proxy),
            value = settings.proxy.ifBlank { stringResource(R.string.settings_proxy_not_set) },
            subtitle = stringResource(R.string.settings_proxy_desc),
            onClick = onProxy,
        )
        SettingsBlock(title = stringResource(R.string.settings_cookies)) {
            SettingsCard {
                Column(Modifier.fillMaxWidth().padding(Dimens.md)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Key, contentDescription = null)
                        Spacer(Modifier.width(Dimens.sm))
                        Text(
                            text =
                                settings.cookiesName?.let {
                                    stringResource(R.string.settings_cookies_loaded, it)
                                } ?: stringResource(R.string.settings_cookies_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (settings.cookiesPath != null) {
                            TextButton(onClick = viewModel::clearCookies) {
                                Text(stringResource(R.string.action_remove))
                            }
                        }
                        TextButton(onClick = { cookiePicker.launch(arrayOf("*/*")) }) {
                            Text(stringResource(R.string.action_import))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun UpdatesSection(
    version: String?,
    updateState: SettingsViewModel.UpdateState,
    settings: AppSettings,
    viewModel: SettingsViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.sm)) {
        SettingsBlock(title = stringResource(R.string.settings_ytdlp_version)) {
            SettingsCard {
                Column(Modifier.padding(Dimens.md)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = version ?: stringResource(R.string.settings_ytdlp_version_unknown),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = viewModel::updateYtDlp,
                            enabled = !updateState.running,
                        ) {
                            if (updateState.running) {
                                LoadingIndicator(
                                    modifier = Modifier.size(Dimens.iconSm),
                                )
                                Spacer(Modifier.width(Dimens.xs))
                                Text(stringResource(R.string.settings_updating))
                            } else {
                                Text(stringResource(R.string.settings_update_now))
                            }
                        }
                    }
                    Spacer(Modifier.height(Dimens.xs))
                    Text(
                        text = stringResource(R.string.settings_update_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    when {
                        updateState.updated -> ResultText(stringResource(R.string.settings_update_done))
                        updateState.upToDate -> ResultText(stringResource(R.string.settings_update_latest))
                        updateState.error != null ->
                            ResultText(
                                stringResource(R.string.settings_update_failed, updateState.error.orEmpty()),
                            )
                    }
                }
            }
        }
        SettingsBlock(title = stringResource(R.string.settings_check_updates)) {
            SettingsCard {
                SwitchRow(
                    title = stringResource(R.string.settings_check_updates),
                    checked = settings.autoCheckUpdates,
                    onCheckedChange = viewModel::setAutoCheckUpdates,
                )
            }
        }
        SettingsBlock(title = stringResource(R.string.settings_section_app_updates)) {
            SettingsCard {
                AppUpdateContent()
            }
        }
    }
}

@Composable
internal fun ToolsSection(onOpenConvert: () -> Unit) {
    SettingsBlock(title = stringResource(R.string.settings_section_tools)) {
        Material3MenuGroup(
            items =
                listOf(
                    Material3MenuItemData(
                        icon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null) },
                        title = { Text(stringResource(R.string.settings_convert)) },
                        description = { Text(stringResource(R.string.settings_convert_desc)) },
                        onClick = onOpenConvert,
                    ),
                ),
            modifier = Modifier.padding(horizontal = Dimens.md),
            itemGap = Dimens.xxs,
        )
    }
}

@Composable
internal fun AboutSection() {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.sm)) {
        SettingsBlock(title = stringResource(R.string.settings_version)) {
            SettingsCard {
                Row(Modifier.fillMaxWidth().padding(Dimens.md), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, contentDescription = null)
                    Spacer(Modifier.width(Dimens.sm))
                    Text(
                        text = BuildConfig.VERSION_NAME,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        SettingsBlock(title = stringResource(R.string.settings_section_legal)) {
            SettingsCard {
                Text(
                    text = stringResource(R.string.settings_legal, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(Dimens.md),
                )
            }
        }
        SettingsBlock(title = stringResource(R.string.settings_section_attributions)) {
            SettingsCard {
                Column {
                    Text(
                        text = stringResource(R.string.settings_legal_newpipe_attribution),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(Dimens.md),
                    )
                    Text(
                        text = stringResource(R.string.settings_legal_newpipe),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(Dimens.md),
                    )
                }
            }
        }
    }
}
