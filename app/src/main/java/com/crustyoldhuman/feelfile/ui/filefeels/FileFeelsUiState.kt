package com.crustyoldhuman.feelfile.ui.filefeels

import com.crustyoldhuman.feelfile.model.Emotion
import com.crustyoldhuman.feelfile.model.EmotionCatalog
import com.crustyoldhuman.feelfile.model.EmotionCategory

data class FileFeelsUiState(
    val groupedEmotions: Map<EmotionCategory, List<Emotion>> = EmotionCatalog.groupedByCategory(),
    val selectedEmotionIds: Set<String> = emptySet(),
    val collapsedCategories: Set<EmotionCategory> = emptySet(),
    val isSaving: Boolean = false,
    val isSaved: Boolean = false
)