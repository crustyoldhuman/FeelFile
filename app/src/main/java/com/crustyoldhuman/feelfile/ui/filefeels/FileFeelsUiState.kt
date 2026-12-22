// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.filefeels

import com.crustyoldhuman.feelfile.model.CustomEmotionIconCategory
import com.crustyoldhuman.feelfile.model.Emotion
import com.crustyoldhuman.feelfile.model.EmotionCatalog
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.model.EmotionSortMode
import com.crustyoldhuman.feelfile.ui.common.QueuedFeelingAnimationItem

data class FileFeelsUiState(
    val sortMode: EmotionSortMode = EmotionSortMode.GROUPED,
    val emotionSections: Map<EmotionCategory, List<List<Emotion>>> =
        EmotionCatalog.sectionsByCategory(EmotionSortMode.GROUPED),
    val selectedEmotionIds: Set<String> = emptySet(),
    val entryNote: String = "",
    val queuedAnimationEmotions: List<QueuedFeelingAnimationItem> = emptyList(),
    val savedAnimationEmotions: List<QueuedFeelingAnimationItem> = emptyList(),
    val collapsedCategories: Set<EmotionCategory> = emptySet(),
    val isMenuExpanded: Boolean = false,
    val activeCustomEmotionMenuId: String? = null,
    val isAddFeelingDialogVisible: Boolean = false,
    val editingCustomEmotionId: String? = null,
    val newFeelingName: String = "",
    val newFeelingNameError: String? = null,
    val newFeelingCategory: EmotionCategory? = null,
    val newFeelingIconDrawableName: String? = null,
    val collapsedPickerCategories: Set<CustomEmotionIconCategory> = emptySet(),
    val isAddingFeeling: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false
)