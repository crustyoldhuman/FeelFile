// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.filefeels

import com.crustyoldhuman.feelfile.model.Emotion
import com.crustyoldhuman.feelfile.model.EmotionCatalog
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.model.EmotionSortMode

data class FileFeelsUiState(
    val sortMode: EmotionSortMode = EmotionSortMode.GROUPED,
    val emotionSections: Map<EmotionCategory, List<List<Emotion>>> =
        EmotionCatalog.sectionsByCategory(EmotionSortMode.GROUPED),
    val selectedEmotionIds: Set<String> = emptySet(),
    val collapsedCategories: Set<EmotionCategory> = emptySet(),
    val isSaving: Boolean = false,
    val isSaved: Boolean = false
)