// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crustyoldhuman.feelfile.BuildConfig
import com.crustyoldhuman.feelfile.data.FeelLogRepository
import com.crustyoldhuman.feelfile.data.GitHubUpdateChecker
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: FeelLogRepository,
    private val updateChecker: GitHubUpdateChecker = GitHubUpdateChecker(),
    private val currentVersionName: String = BuildConfig.VERSION_NAME
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var updateCheckJob: Job? = null

    fun checkForUpdatesIfDue() {
        if (updateCheckJob?.isActive == true) return
        val nowMillis = System.currentTimeMillis()
        val lastCheckMillis = repository.getLastUpdateCheckTimeMillis()
        if (lastCheckMillis > 0L &&
            nowMillis >= lastCheckMillis &&
            nowMillis - lastCheckMillis < UPDATE_CHECK_INTERVAL_MILLIS
        ) {
            return
        }
        repository.setLastUpdateCheckTimeMillis(nowMillis)
        updateCheckJob = viewModelScope.launch {
            val update = updateChecker.checkForUpdate(currentVersionName) ?: return@launch
            val dismissedVersion = repository.getDismissedUpdateVersion()
            _uiState.update {
                it.copy(
                    availableUpdate = update,
                    isUpdateDialogVisible = dismissedVersion != update.latestVersion
                )
            }
        }
    }

    fun onFileFeelsClicked() {
        _uiState.update {
            it.copy(
                activeDestination = HomeDestination.FILE_FEELS,
                isInfoDialogVisible = false,
                isLicenseDialogVisible = false
            )
        }
    }

    fun onViewHistoryClicked() {
        _uiState.update {
            it.copy(
                activeDestination = HomeDestination.HISTORY,
                isInfoDialogVisible = false,
                isLicenseDialogVisible = false
            )
        }
    }

    fun onSetRemindersClicked() {
        _uiState.update {
            it.copy(
                activeDestination = HomeDestination.REMINDERS,
                isInfoDialogVisible = false,
                isLicenseDialogVisible = false
            )
        }
    }

    fun onNavigateHome() {
        _uiState.update { it.copy(activeDestination = HomeDestination.HOME) }
    }

    fun onResetToHome() {
        _uiState.update {
            it.copy(
                activeDestination = HomeDestination.HOME,
                isInfoDialogVisible = false,
                isLicenseDialogVisible = false
            )
        }
    }

    fun onOpenInfoDialog() {
        _uiState.update { it.copy(isInfoDialogVisible = true) }
    }

    fun onDismissInfoDialog() {
        _uiState.update {
            it.copy(
                isInfoDialogVisible = false,
                isLicenseDialogVisible = false
            )
        }
    }

    fun onLicenseLoaded(title: String, text: String) {
        _uiState.update {
            it.copy(
                licenseDialogTitle = title,
                licenseText = text,
                isLicenseDialogVisible = true
            )
        }
    }

    fun onDismissLicenseDialog() {
        _uiState.update { it.copy(isLicenseDialogVisible = false) }
    }

    fun onDownloadUpdateClicked() {
        _uiState.update { it.copy(isUpdateDialogVisible = false) }
    }

    fun onCancelUpdateDialog() {
        val version = _uiState.value.availableUpdate?.latestVersion
        if (version != null) {
            repository.setDismissedUpdateVersion(version)
        }
        _uiState.update { it.copy(isUpdateDialogVisible = false) }
    }

    fun onDismissUpdateDialog() {
        _uiState.update { it.copy(isUpdateDialogVisible = false) }
    }

    companion object {
        private const val UPDATE_CHECK_INTERVAL_MILLIS = 24L * 60L * 60L * 1_000L

        fun factory(repository: FeelLogRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
                        return requireNotNull(modelClass.cast(HomeViewModel(repository)))
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
        }
    }
}