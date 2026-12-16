// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.home

import com.crustyoldhuman.feelfile.data.AppUpdateInfo
import com.crustyoldhuman.feelfile.ui.common.PendingFiledFeelsAnimation

enum class HomeDestination {
    HOME,
    FILE_FEELS,
    HISTORY,
    REMINDERS
}

data class HomeUiState(
    val title: String = "What did you feel lately?",
    val activeDestination: HomeDestination = HomeDestination.HOME,
    val pendingFiledAnimation: PendingFiledFeelsAnimation? = null,
    val isInfoDialogVisible: Boolean = false,
    val isLicenseDialogVisible: Boolean = false,
    val licenseDialogTitle: String = "",
    val licenseText: String = "",
    val availableUpdate: AppUpdateInfo? = null,
    val isUpdateDialogVisible: Boolean = false
)