// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.model

import androidx.annotation.DrawableRes

enum class EmotionCategory(val displayName: String) {
    POSITIVE("Positive"),
    NEUTRAL("Neutral"),
    NEGATIVE("Negative")
}

enum class EmotionSortMode {
    GROUPED,
    ALPHABETICAL
}

data class Emotion(
    val id: String,
    val label: String,
    @param:DrawableRes @get:DrawableRes val iconRes: Int,
    val category: EmotionCategory
)