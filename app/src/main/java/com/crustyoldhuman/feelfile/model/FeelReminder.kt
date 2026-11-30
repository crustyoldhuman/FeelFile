package com.crustyoldhuman.feelfile.model

import java.time.DayOfWeek

data class FeelReminder(
    val id: Long,
    val daysOfWeek: Set<DayOfWeek>,
    val hour: Int,
    val minute: Int,
    val isEnabled: Boolean
)