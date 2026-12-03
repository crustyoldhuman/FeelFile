// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.filefeels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crustyoldhuman.feelfile.data.FeelLogRepository
import com.crustyoldhuman.feelfile.model.EmotionCatalog
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.model.EmotionSortMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FileFeelsViewModel(
    private val repository: FeelLogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        run {
            val initialSortMode = repository.getEmotionSortMode()
            FileFeelsUiState(
                sortMode = initialSortMode,
                emotionSections = EmotionCatalog.sectionsByCategory(initialSortMode),
                collapsedCategories = repository.getCollapsedEmotionCategories()
            )
        }
    )
    val uiState: StateFlow<FileFeelsUiState> = _uiState.asStateFlow()

    fun onSortModeToggled() {
        var updatedSortMode = EmotionSortMode.GROUPED
        _uiState.update { current ->
            updatedSortMode = when (current.sortMode) {
                EmotionSortMode.GROUPED -> EmotionSortMode.ALPHABETICAL
                EmotionSortMode.ALPHABETICAL -> EmotionSortMode.GROUPED
            }
            current.copy(
                sortMode = updatedSortMode,
                emotionSections = EmotionCatalog.sectionsByCategory(updatedSortMode)
            )
        }
        repository.setEmotionSortMode(updatedSortMode)
    }

    fun onCategoryToggled(category: EmotionCategory) {
        var updatedCollapsed: Set<EmotionCategory> = emptySet()
        _uiState.update { current ->
            updatedCollapsed = if (category in current.collapsedCategories) {
                current.collapsedCategories - category
            } else {
                current.collapsedCategories + category
            }
            current.copy(collapsedCategories = updatedCollapsed)
        }
        repository.setCollapsedEmotionCategories(updatedCollapsed)
    }

    fun onEmotionToggled(emotionId: String) {
        _uiState.update { current ->
            val updated = if (emotionId in current.selectedEmotionIds) {
                current.selectedEmotionIds - emotionId
            } else {
                current.selectedEmotionIds + emotionId
            }
            current.copy(selectedEmotionIds = updated)
        }
    }

    fun onClearSelection() {
        _uiState.update { it.copy(selectedEmotionIds = emptySet()) }
    }

    fun onSubmitFeels() {
        val selectedIds = _uiState.value.selectedEmotionIds
        if (selectedIds.isEmpty() || _uiState.value.isSaving) return

        val orderedIds = EmotionCatalog.allEmotions
            .filter { it.id in selectedIds }
            .map { it.id }

        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            repository.saveEntry(orderedIds)
            _uiState.update {
                it.copy(
                    selectedEmotionIds = emptySet(),
                    isSaving = false,
                    isSaved = true
                )
            }
        }
    }

    fun onSaveHandled() {
        _uiState.update { it.copy(isSaved = false) }
    }

    companion object {
        fun factory(repository: FeelLogRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(FileFeelsViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    return requireNotNull(modelClass.cast(FileFeelsViewModel(repository)))
                }
            }
        }
    }
}