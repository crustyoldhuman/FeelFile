// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.model

import java.time.DayOfWeek

data class FeelReminder(
    val id: Long,
    val daysOfWeek: Set<DayOfWeek>,
    val hour: Int,
    val minute: Int,
    val isEnabled: Boolean
)