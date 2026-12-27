// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crustyoldhuman.feelfile.BuildConfig
import com.crustyoldhuman.feelfile.data.FeelLogRepository
import com.crustyoldhuman.feelfile.data.UpdateChecker
import com.crustyoldhuman.feelfile.data.createUpdateChecker
import com.crustyoldhuman.feelfile.ui.common.PendingFiledFeelsAnimation
import com.crustyoldhuman.feelfile.ui.common.QueuedFeelingAnimationItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: FeelLogRepository,
    private val updateChecker: UpdateChecker = createUpdateChecker(),
    private val currentVersionName: String = BuildConfig.VERSION_NAME
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var updateCheckJob: Job? = null
    private var nextFiledAnimationId: Long = 0L

    fun checkForUpdatesIfDue() {
        if (!BuildConfig.ENABLE_UPDATE_CHECK) return
        if (updateCheckJob?.isActive == true) return
        val nowMillis = System.currentTimeMillis()
        val lastCheckMillis = repository.getLastUpdateCheckTimeMillis()
        if (lastCheckMillis in 1L..nowMillis &&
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
                pendingFiledAnimation = null,
                isInfoDialogVisible = false,
                isLicenseDialogVisible = false
            )
        }
    }

    fun onViewHistoryClicked() {
        _uiState.update {
            it.copy(
                activeDestination = HomeDestination.HISTORY,
                pendingFiledAnimation = null,
                isInfoDialogVisible = false,
                isLicenseDialogVisible = false
            )
        }
    }

    fun onSetRemindersClicked() {
        _uiState.update {
            it.copy(
                activeDestination = HomeDestination.REMINDERS,
                pendingFiledAnimation = null,
                isInfoDialogVisible = false,
                isLicenseDialogVisible = false
            )
        }
    }

    fun onNavigateHome() {
        _uiState.update { it.copy(activeDestination = HomeDestination.HOME) }
    }

    fun onNavigateHomeWithFiledAnimation(items: List<QueuedFeelingAnimationItem>) {
        val animation = if (items.isNotEmpty()) {
            PendingFiledFeelsAnimation(
                id = ++nextFiledAnimationId,
                items = items
            )
        } else {
            null
        }
        _uiState.update {
            it.copy(
                activeDestination = HomeDestination.HOME,
                pendingFiledAnimation = animation
            )
        }
    }

    fun onFiledAnimationCompleted(animationId: Long) {
        _uiState.update { current ->
            if (current.pendingFiledAnimation?.id == animationId) {
                current.copy(pendingFiledAnimation = null)
            } else {
                current
            }
        }
    }

    fun onResetToHome() {
        _uiState.update {
            it.copy(
                activeDestination = HomeDestination.HOME,
                pendingFiledAnimation = null,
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