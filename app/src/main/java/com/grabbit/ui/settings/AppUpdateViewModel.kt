package com.grabbit.ui.settings

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grabbit.BuildConfig
import com.grabbit.R
import com.grabbit.core.AppLog
import com.grabbit.data.settings.SettingsRepository
import com.grabbit.data.update.AppUpdateCheck
import com.grabbit.data.update.AppUpdateSource
import com.grabbit.data.update.UpdateInstaller
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "AppUpdateViewModel"

@HiltViewModel
class AppUpdateViewModel
    @Inject
    constructor(
        private val updateSource: AppUpdateSource,
        private val updateInstaller: UpdateInstaller,
        private val settings: SettingsRepository,
    ) : ViewModel() {
        data class UiState(
            val checking: Boolean = false,
            val downloading: Boolean = false,
            val check: AppUpdateCheck? = null,
            val installPermissionRequired: Boolean = false,
            @StringRes val errorRes: Int? = null,
        )

        val appVersion: String = BuildConfig.VERSION_NAME

        private val _state = MutableStateFlow(UiState())
        val state: StateFlow<UiState> = _state.asStateFlow()

        init {
            check(automatic = true)
        }

        /** [automatic] respects the `autoCheckUpdates` setting; [force]-style manual checks ignore it. */
        fun check(automatic: Boolean = false) {
            viewModelScope.launch {
                if (automatic && !autoChecksEnabled()) return@launch
                _state.update { it.copy(checking = true, errorRes = null, installPermissionRequired = false) }
                val result = updateSource.checkForUpdate(appVersion)
                _state.update { it.copy(checking = false, check = result) }
            }
        }

        fun updateApp() {
            val available = _state.value.check as? AppUpdateCheck.UpdateAvailable ?: return
            if (available.info.asset == null) return
            if (_state.value.downloading) return
            if (!updateInstaller.canRequestInstalls()) {
                _state.update { it.copy(installPermissionRequired = true) }
                return
            }
            _state.update { it.copy(downloading = true, errorRes = null, installPermissionRequired = false) }
            viewModelScope.launch {
                updateInstaller
                    .install(available.info)
                    .onFailure { e ->
                        AppLog.e(TAG, "app update install failed", e)
                        _state.update { s -> s.copy(downloading = false, errorRes = R.string.update_app_failed) }
                    }.onSuccess {
                        _state.update { s -> s.copy(downloading = false) }
                    }
            }
        }

        fun openInstallPermissionSettings() {
            updateInstaller.openInstallPermissionSettings()
        }

        private suspend fun autoChecksEnabled(): Boolean = settings.settings.first().autoCheckUpdates
    }
