package com.example.feelfile.ui.filefeels

import com.example.feelfile.model.Emotion
import com.example.feelfile.model.EmotionCatalog
import com.example.feelfile.model.EmotionCategory

data class FileFeelsUiState(
    val groupedEmotions: Map<EmotionCategory, List<Emotion>> = EmotionCatalog.groupedByCategory(),
    val selectedEmotionIds: Set<String> = emptySet(),
    val collapsedCategories: Set<EmotionCategory> = emptySet(),
    val isSaving: Boolean = false,
    val isSaved: Boolean = false
)