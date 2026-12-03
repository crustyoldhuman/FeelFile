// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.reminders

import java.time.DayOfWeek

data class ReminderListItem(
    val id: Long,
    val formattedTime: String,
    val formattedDays: String,
    val isEnabled: Boolean
)

data class RemindersUiState(
    val reminders: List<ReminderListItem> = emptyList(),
    val selectedDays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val hour12: Int = 9,
    val minute: Int = 0,
    val isPm: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val errorMessage: String? = null
)