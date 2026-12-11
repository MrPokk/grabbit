package com.grabbit.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grabbit.R

@Composable
fun SettingsAppearanceScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SettingsSubScreen(
        titleRes = R.string.settings_section_appearance,
        onBack = onBack,
        viewModel = viewModel,
    ) {
        AppearanceSection(settings, viewModel)
    }
}

@Composable
fun SettingsLanguageScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SettingsSubScreen(
        titleRes = R.string.settings_language,
        onBack = onBack,
        viewModel = viewModel,
    ) {
        LanguageSection(settings, viewModel)
    }
}

@Composable
fun SettingsDownloadsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var showFilenameDialog by remember { mutableStateOf(false) }
    val folderPicker =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocumentTree(),
        ) { uri -> uri?.let(viewModel::setCustomFolder) }

    SettingsSubScreen(
        titleRes = R.string.settings_section_downloads,
        onBack = onBack,
        viewModel = viewModel,
    ) {
        DownloadsSection(
            settings = settings,
            viewModel = viewModel,
            onFilename = { showFilenameDialog = true },
            onPickFolder = { folderPicker.launch(null) },
        )
    }

    TextInputDialog(
        expanded = showFilenameDialog,
        title = stringResource(R.string.settings_filename),
        initial = settings.filenameTemplate,
        onDismiss = { showFilenameDialog = false },
        onConfirm = {
            viewModel.setFilenameTemplate(it)
            showFilenameDialog = false
        },
    )
}

@Composable
fun SettingsExtrasScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SettingsSubScreen(
        titleRes = R.string.settings_section_extras,
        onBack = onBack,
        viewModel = viewModel,
    ) {
        ExtrasSection(settings, viewModel)
    }
}

@Composable
fun SettingsNetworkScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var showProxyDialog by remember { mutableStateOf(false) }
    val cookiePicker =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri -> uri?.let(viewModel::importCookies) }

    SettingsSubScreen(
        titleRes = R.string.settings_section_network,
        onBack = onBack,
        viewModel = viewModel,
    ) {
        NetworkSection(
            settings = settings,
            viewModel = viewModel,
            onProxy = { showProxyDialog = true },
            cookiePicker = cookiePicker,
        )
    }

    TextInputDialog(
        expanded = showProxyDialog,
        title = stringResource(R.string.settings_proxy),
        initial = settings.proxy,
        placeholder = stringResource(R.string.settings_proxy_desc),
        onDismiss = { showProxyDialog = false },
        onConfirm = {
            viewModel.setProxy(it)
            showProxyDialog = false
        },
    )
}

@Composable
fun SettingsUpdatesScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val version by viewModel.ytDlpVersion.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    SettingsSubScreen(
        titleRes = R.string.settings_section_updates,
        onBack = onBack,
        viewModel = viewModel,
    ) {
        UpdatesSection(version, updateState, settings, viewModel)
    }
}

@Composable
fun SettingsToolsScreen(
    onBack: () -> Unit,
    onOpenConvert: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    SettingsSubScreen(
        titleRes = R.string.settings_section_tools,
        onBack = onBack,
        viewModel = viewModel,
    ) {
        ToolsSection(onOpenConvert)
    }
}

@Composable
fun SettingsAboutScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    SettingsSubScreen(
        titleRes = R.string.settings_section_about,
        onBack = onBack,
        viewModel = viewModel,
    ) {
        AboutSection()
    }
}
