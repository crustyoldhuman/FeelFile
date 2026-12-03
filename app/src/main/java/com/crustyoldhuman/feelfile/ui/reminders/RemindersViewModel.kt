// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crustyoldhuman.feelfile.data.FeelLogRepository
import com.crustyoldhuman.feelfile.reminders.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class RemindersViewModel(
    private val repository: FeelLogRepository,
    private val scheduler: ReminderScheduler
) : ViewModel() {

    private data class EditorState(
        val selectedDays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
        val hour12: Int = 9,
        val minute: Int = 0,
        val isPm: Boolean = false,
        val hasNotificationPermission: Boolean = true,
        val canScheduleExactAlarms: Boolean = true,
        val errorMessage: String? = null
    )

    private val initialSelectedDays: Set<DayOfWeek> = repository.getSelectedReminderDays()

    private val editorState = MutableStateFlow(
        EditorState(selectedDays = initialSelectedDays)
    )

    val uiState: StateFlow<RemindersUiState> = combine(
        repository.reminders,
        editorState
    ) { reminders, editor ->
        RemindersUiState(
            reminders = reminders.map { reminder ->
                ReminderListItem(
                    id = reminder.id,
                    formattedTime = formatTime(reminder.hour, reminder.minute),
                    formattedDays = formatDays(reminder.daysOfWeek),
                    isEnabled = reminder.isEnabled
                )
            },
            selectedDays = editor.selectedDays,
            hour12 = editor.hour12,
            minute = editor.minute,
            isPm = editor.isPm,
            hasNotificationPermission = editor.hasNotificationPermission,
            canScheduleExactAlarms = editor.canScheduleExactAlarms,
            errorMessage = editor.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RemindersUiState(selectedDays = initialSelectedDays)
    )

    init {
        viewModelScope.launch {
            repository.loadReminders()
        }
    }

    fun onDayToggled(day: DayOfWeek) {
        var updatedDays: Set<DayOfWeek> = emptySet()
        editorState.update { current ->
            val updated = if (day in current.selectedDays) {
                current.selectedDays - day
            } else {
                current.selectedDays + day
            }
            updatedDays = updated
            current.copy(
                selectedDays = updated,
                errorMessage = null
            )
        }
        repository.setSelectedReminderDays(updatedDays)
    }

    fun onHourChanged(delta: Int) {
        editorState.update { current ->
            val nextHour = (current.hour12 - 1 + delta).mod(12) + 1
            current.copy(hour12 = nextHour)
        }
    }

    fun onMinuteChanged(delta: Int) {
        editorState.update { current ->
            val nextMinute = (current.minute + delta).mod(60)
            current.copy(minute = nextMinute)
        }
    }

    fun onMinuteSelected(minute: Int) {
        editorState.update { current ->
            current.copy(minute = minute.coerceIn(0, 59))
        }
    }

    fun onAmPmSelected(isPm: Boolean) {
        editorState.update { current ->
            current.copy(isPm = isPm)
        }
    }

    fun onPermissionsUpdated(
        hasNotificationPermission: Boolean,
        canScheduleExactAlarms: Boolean
    ) {
        val previouslyAllowedExact = editorState.value.canScheduleExactAlarms
        editorState.update { current ->
            current.copy(
                hasNotificationPermission = hasNotificationPermission,
                canScheduleExactAlarms = canScheduleExactAlarms
            )
        }
        if (!previouslyAllowedExact && canScheduleExactAlarms) {
            scheduler.rescheduleAll(repository.reminders.value)
        }
    }

    fun onAddReminder() {
        val current = editorState.value
        if (current.selectedDays.isEmpty()) {
            editorState.update { it.copy(errorMessage = "Select at least one day.") }
            return
        }

        val hour24 = toHour24(current.hour12, current.isPm)
        val minute = current.minute
        val days = current.selectedDays

        editorState.update {
            it.copy(errorMessage = null)
        }

        viewModelScope.launch {
            val saved = repository.addReminder(
                daysOfWeek = days,
                hour = hour24,
                minute = minute
            )
            scheduler.scheduleReminder(saved)
        }
    }

    fun onToggleReminderEnabled(reminderId: Long, isEnabled: Boolean) {
        viewModelScope.launch {
            val updated = repository.setReminderEnabled(reminderId, isEnabled)
            if (updated != null && updated.isEnabled) {
                scheduler.scheduleReminder(updated)
            } else {
                scheduler.cancelReminder(reminderId)
            }
        }
    }

    fun onDeleteReminder(reminderId: Long) {
        scheduler.cancelReminder(reminderId)
        viewModelScope.launch {
            repository.deleteReminder(reminderId)
        }
    }

    private fun toHour24(hour12: Int, isPm: Boolean): Int {
        return when {
            !isPm && hour12 == 12 -> 0
            isPm && hour12 == 12 -> 12
            isPm -> hour12 + 12
            else -> hour12
        }
    }

    private fun formatTime(hour: Int, minute: Int): String {
        val formatter = DateTimeFormatter.ofPattern(TIME_PATTERN, Locale.getDefault())
        return formatter.format(LocalTime.of(hour, minute))
    }

    private fun formatDays(days: Set<DayOfWeek>): String {
        if (days.size == DAYS_SUNDAY_TO_SATURDAY.size) return "Every day"
        return DAYS_SUNDAY_TO_SATURDAY
            .filter { it in days }
            .joinToString(", ") { shortDayLabel(it) }
    }

    companion object {
        private const val TIME_PATTERN = "h:mm a"

        val DAYS_SUNDAY_TO_SATURDAY: List<DayOfWeek> = listOf(
            DayOfWeek.SUNDAY,
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY
        )

        fun shortDayLabel(day: DayOfWeek): String {
            return when (day) {
                DayOfWeek.SUNDAY -> "Sun"
                DayOfWeek.MONDAY -> "Mon"
                DayOfWeek.TUESDAY -> "Tue"
                DayOfWeek.WEDNESDAY -> "Wed"
                DayOfWeek.THURSDAY -> "Thu"
                DayOfWeek.FRIDAY -> "Fri"
                DayOfWeek.SATURDAY -> "Sat"
            }
        }

        fun factory(
            repository: FeelLogRepository,
            scheduler: ReminderScheduler
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(RemindersViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    return requireNotNull(
                        modelClass.cast(RemindersViewModel(repository, scheduler))
                    )
                }
            }
        }
    }
}