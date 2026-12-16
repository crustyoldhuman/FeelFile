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
    val category: EmotionCategory,
    val isCustom: Boolean = false
)

data class CustomEmotion(
    val id: String,
    val label: String,
    val iconDrawableName: String,
    val category: EmotionCategory,
    val createdAtMillis: Long = 0L
) {
    fun toEmotion(): Emotion {
        val resolvedIconRes = CustomEmotionIconCatalog.byDrawableName(iconDrawableName)?.iconRes
            ?: CustomEmotionIconCatalog.allIcons.first().iconRes
        return Emotion(
            id = id,
            label = label,
            iconRes = resolvedIconRes,
            category = category,
            isCustom = true
        )
    }
}