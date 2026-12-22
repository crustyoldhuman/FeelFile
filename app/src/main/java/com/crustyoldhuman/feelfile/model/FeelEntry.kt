// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.model

data class FeelEntry(
    val id: Long,
    val timestampMillis: Long,
    val emotionIds: List<String>,
    val note: String? = null
)