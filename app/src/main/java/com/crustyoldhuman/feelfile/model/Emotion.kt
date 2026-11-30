package com.crustyoldhuman.feelfile.model

import androidx.annotation.DrawableRes

enum class EmotionCategory(val displayName: String) {
    POSITIVE("Positive"),
    NEUTRAL("Neutral"),
    NEGATIVE("Negative")
}

data class Emotion(
    val id: String,
    val label: String,
    @param:DrawableRes @get:DrawableRes val iconRes: Int,
    val category: EmotionCategory
)