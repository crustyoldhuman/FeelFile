// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.filefeels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crustyoldhuman.feelfile.data.FeelLogRepository
import com.crustyoldhuman.feelfile.model.CustomEmotion
import com.crustyoldhuman.feelfile.model.CustomEmotionIconCatalog
import com.crustyoldhuman.feelfile.model.CustomEmotionIconCategory
import com.crustyoldhuman.feelfile.model.EmotionCatalog
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.model.EmotionSortMode
import com.crustyoldhuman.feelfile.ui.common.QueuedFeelingAnimationItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FileFeelsViewModel(
    private val repository: FeelLogRepository
) : ViewModel() {

    private data class FileFeelsUiControls(
        val sortMode: EmotionSortMode,
        val selectedEmotionIds: Set<String> = emptySet(),
        val entryNote: String = "",
        val collapsedCategories: Set<EmotionCategory>,
        val isMenuExpanded: Boolean = false,
        val activeCustomEmotionMenuId: String? = null,
        val isAddFeelingDialogVisible: Boolean = false,
        val editingCustomEmotionId: String? = null,
        val newFeelingName: String = "",
        val newFeelingNameError: String? = null,
        val newFeelingCategory: EmotionCategory? = null,
        val newFeelingIconDrawableName: String? = null,
        val collapsedPickerCategories: Set<CustomEmotionIconCategory> = emptySet(),
        val savedAnimationEmotions: List<QueuedFeelingAnimationItem> = emptyList(),
        val isAddingFeeling: Boolean = false,
        val isSaving: Boolean = false,
        val isSaved: Boolean = false
    )

    private val initialSortMode = repository.getEmotionSortMode()
    private val initialCollapsedCategories = repository.getCollapsedEmotionCategories()

    private val uiControls = MutableStateFlow(
        FileFeelsUiControls(
            sortMode = initialSortMode,
            collapsedCategories = initialCollapsedCategories
        )
    )

    val uiState: StateFlow<FileFeelsUiState> = combine(
        repository.customEmotions,
        uiControls
    ) { customEmotions, controls ->
        val customEmotionModels = customEmotions.map(CustomEmotion::toEmotion)
        val emotionsById = EmotionCatalog.allEmotionsWith(customEmotionModels)
            .associateBy { it.id }
        val queuedAnimationEmotions = controls.selectedEmotionIds.mapNotNull { id ->
            emotionsById[id]?.let { emotion ->
                QueuedFeelingAnimationItem(
                    emotionId = emotion.id,
                    iconRes = emotion.iconRes,
                    category = emotion.category
                )
            }
        }
        FileFeelsUiState(
            sortMode = controls.sortMode,
            emotionSections = EmotionCatalog.sectionsByCategory(
                sortMode = controls.sortMode,
                customEmotions = customEmotionModels
            ),
            selectedEmotionIds = controls.selectedEmotionIds,
            entryNote = controls.entryNote,
            queuedAnimationEmotions = queuedAnimationEmotions,
            savedAnimationEmotions = controls.savedAnimationEmotions,
            collapsedCategories = controls.collapsedCategories,
            isMenuExpanded = controls.isMenuExpanded,
            activeCustomEmotionMenuId = controls.activeCustomEmotionMenuId,
            isAddFeelingDialogVisible = controls.isAddFeelingDialogVisible,
            editingCustomEmotionId = controls.editingCustomEmotionId,
            newFeelingName = controls.newFeelingName,
            newFeelingNameError = controls.newFeelingNameError,
            newFeelingCategory = controls.newFeelingCategory,
            newFeelingIconDrawableName = controls.newFeelingIconDrawableName,
            collapsedPickerCategories = controls.collapsedPickerCategories,
            isAddingFeeling = controls.isAddingFeeling,
            isSaving = controls.isSaving,
            isSaved = controls.isSaved
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FileFeelsUiState(
            sortMode = initialSortMode,
            emotionSections = EmotionCatalog.sectionsByCategory(
                sortMode = initialSortMode,
                customEmotions = repository.customEmotions.value.map(CustomEmotion::toEmotion)
            ),
            collapsedCategories = initialCollapsedCategories
        )
    )

    init {
        viewModelScope.launch {
            repository.ensureCustomEmotionsLoaded()
        }
    }

    fun onMenuExpandedChanged(expanded: Boolean) {
        uiControls.update { it.copy(isMenuExpanded = expanded) }
    }

    fun onSortModeToggled() {
        var updatedSortMode = EmotionSortMode.GROUPED
        uiControls.update { current ->
            updatedSortMode = when (current.sortMode) {
                EmotionSortMode.GROUPED -> EmotionSortMode.ALPHABETICAL
                EmotionSortMode.ALPHABETICAL -> EmotionSortMode.GROUPED
            }
            current.copy(sortMode = updatedSortMode)
        }
        repository.setEmotionSortMode(updatedSortMode)
    }

    fun onCustomEmotionLongPressed(emotionId: String) {
        uiControls.update {
            it.copy(
                isMenuExpanded = false,
                activeCustomEmotionMenuId = emotionId
            )
        }
    }

    fun onDismissCustomEmotionMenu() {
        uiControls.update { it.copy(activeCustomEmotionMenuId = null) }
    }

    fun onEditCustomEmotionClicked(emotionId: String) {
        val target = repository.customEmotions.value.firstOrNull { it.id == emotionId } ?: run {
            uiControls.update { it.copy(activeCustomEmotionMenuId = null) }
            return
        }
        val clampedName = target.label.take(MAX_CUSTOM_FEELING_NAME_LENGTH)
        uiControls.update {
            it.copy(
                isMenuExpanded = false,
                activeCustomEmotionMenuId = null,
                isAddFeelingDialogVisible = true,
                editingCustomEmotionId = target.id,
                newFeelingName = clampedName,
                newFeelingNameError = validateNewFeelingName(
                    name = clampedName,
                    excludeCustomEmotionId = target.id
                ),
                newFeelingCategory = target.category,
                newFeelingIconDrawableName = CustomEmotionIconCatalog.canonicalDrawableName(target.iconDrawableName),
                collapsedPickerCategories = emptySet(),
                isAddingFeeling = false
            )
        }
    }

    fun onDeleteCustomEmotionClicked(emotionId: String) {
        uiControls.update {
            it.copy(
                activeCustomEmotionMenuId = null,
                selectedEmotionIds = it.selectedEmotionIds - emotionId
            )
        }
        viewModelScope.launch {
            repository.deleteCustomEmotion(emotionId)
        }
    }

    fun onAddNewFeelingClicked() {
        uiControls.update {
            it.copy(
                isMenuExpanded = false,
                activeCustomEmotionMenuId = null,
                isAddFeelingDialogVisible = true,
                editingCustomEmotionId = null,
                newFeelingName = "",
                newFeelingNameError = null,
                newFeelingCategory = null,
                newFeelingIconDrawableName = null,
                collapsedPickerCategories = emptySet(),
                isAddingFeeling = false
            )
        }
    }

    fun onDismissAddFeelingDialog() {
        if (uiControls.value.isAddingFeeling) return
        uiControls.update {
            it.copy(
                isAddFeelingDialogVisible = false,
                editingCustomEmotionId = null,
                newFeelingName = "",
                newFeelingNameError = null,
                newFeelingCategory = null,
                newFeelingIconDrawableName = null,
                collapsedPickerCategories = emptySet()
            )
        }
    }

    fun onNewFeelingNameChanged(rawName: String) {
        val sanitized = rawName
            .replace("\n", "")
            .replace("\r", "")
            .take(MAX_CUSTOM_FEELING_NAME_LENGTH)
        uiControls.update { current ->
            val error = validateNewFeelingName(
                name = sanitized,
                excludeCustomEmotionId = current.editingCustomEmotionId
            )
            current.copy(
                newFeelingName = sanitized,
                newFeelingNameError = error
            )
        }
    }

    fun onNewFeelingCategorySelected(category: EmotionCategory) {
        uiControls.update { it.copy(newFeelingCategory = category) }
    }

    fun onNewFeelingIconSelected(drawableName: String) {
        uiControls.update { it.copy(newFeelingIconDrawableName = drawableName) }
    }

    fun onPickerCategoryToggled(category: CustomEmotionIconCategory) {
        uiControls.update { current ->
            val updated = if (category in current.collapsedPickerCategories) {
                current.collapsedPickerCategories - category
            } else {
                current.collapsedPickerCategories + category
            }
            current.copy(collapsedPickerCategories = updated)
        }
    }

    fun onConfirmAddFeeling() {
        val current = uiControls.value
        if (current.isAddingFeeling) return

        val trimmedName = current.newFeelingName.trim().take(MAX_CUSTOM_FEELING_NAME_LENGTH).trim()
        val category = current.newFeelingCategory ?: return
        val iconDrawableName = current.newFeelingIconDrawableName ?: return
        val editingId = current.editingCustomEmotionId
        if (trimmedName.isEmpty()) return
        val resolvedIcon = CustomEmotionIconCatalog.byDrawableName(iconDrawableName) ?: return

        val nameError = validateNewFeelingName(
            name = trimmedName,
            excludeCustomEmotionId = editingId
        )
        if (nameError != null) {
            uiControls.update { it.copy(newFeelingNameError = nameError) }
            return
        }

        uiControls.update { it.copy(isAddingFeeling = true, newFeelingNameError = null) }

        viewModelScope.launch {
            val saved = if (editingId != null) {
                repository.updateCustomEmotion(
                    id = editingId,
                    label = trimmedName,
                    category = category,
                    iconDrawableName = resolvedIcon.drawableName
                )
            } else {
                repository.addCustomEmotion(
                    label = trimmedName,
                    category = category,
                    iconDrawableName = resolvedIcon.drawableName
                )
            }
            if (saved != null) {
                uiControls.update {
                    it.copy(
                        isAddFeelingDialogVisible = false,
                        editingCustomEmotionId = null,
                        newFeelingName = "",
                        newFeelingNameError = null,
                        newFeelingCategory = null,
                        newFeelingIconDrawableName = null,
                        collapsedPickerCategories = emptySet(),
                        isAddingFeeling = false
                    )
                }
            } else {
                uiControls.update {
                    it.copy(
                        isAddingFeeling = false,
                        newFeelingNameError = "A feeling with this name already exists."
                    )
                }
            }
        }
    }

    private fun validateNewFeelingName(
        name: String,
        excludeCustomEmotionId: String? = null
    ): String? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val normalized = EmotionCatalog.normalizeLabel(trimmed)
        val duplicateBuiltIn = EmotionCatalog.byLabel(trimmed) != null
        val duplicateCustom = repository.customEmotions.value.any {
            it.id != excludeCustomEmotionId &&
                    EmotionCatalog.normalizeLabel(it.label) == normalized
        }
        return if (duplicateBuiltIn || duplicateCustom) {
            "A feeling with this name already exists."
        } else {
            null
        }
    }

    fun onCategoryToggled(category: EmotionCategory) {
        var updatedCollapsed: Set<EmotionCategory> = emptySet()
        uiControls.update { current ->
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
        uiControls.update { current ->
            val updated = if (emotionId in current.selectedEmotionIds) {
                current.selectedEmotionIds - emotionId
            } else {
                current.selectedEmotionIds + emotionId
            }
            current.copy(selectedEmotionIds = updated)
        }
    }

    fun onEntryNoteChanged(rawNote: String) {
        val sanitized = rawNote
            .replace("\r\n", " ")
            .replace("\n", " ")
            .replace("\r", " ")
            .take(MAX_ENTRY_NOTE_LENGTH)
        uiControls.update { it.copy(entryNote = sanitized) }
    }

    fun onClearSelection() {
        uiControls.update { it.copy(selectedEmotionIds = emptySet()) }
    }

    fun onSubmitFeels() {
        val controls = uiControls.value
        val selectedIds = controls.selectedEmotionIds
        if (selectedIds.isEmpty() || controls.isSaving) return

        val noteToSave = controls.entryNote.trim().takeIf { it.isNotEmpty() }
        val allAvailable = EmotionCatalog.allEmotionsWith(
            repository.customEmotions.value.map(CustomEmotion::toEmotion)
        )
        val orderedIds = allAvailable
            .filter { it.id in selectedIds }
            .map { it.id }
        val emotionsById = allAvailable.associateBy { it.id }
        val animationSnapshot = selectedIds.mapNotNull { id ->
            emotionsById[id]?.let { emotion ->
                QueuedFeelingAnimationItem(
                    emotionId = emotion.id,
                    iconRes = emotion.iconRes,
                    category = emotion.category
                )
            }
        }

        uiControls.update {
            it.copy(
                isMenuExpanded = false,
                activeCustomEmotionMenuId = null,
                isSaving = true
            )
        }

        viewModelScope.launch {
            repository.saveEntry(orderedIds, noteToSave)
            uiControls.update {
                it.copy(
                    selectedEmotionIds = emptySet(),
                    entryNote = "",
                    savedAnimationEmotions = animationSnapshot,
                    isSaving = false,
                    isSaved = true
                )
            }
        }
    }

    fun onSaveHandled() {
        uiControls.update {
            it.copy(
                isSaved = false,
                savedAnimationEmotions = emptyList()
            )
        }
    }

    companion object {
        const val MAX_CUSTOM_FEELING_NAME_LENGTH = EmotionCatalog.MAX_CUSTOM_FEELING_NAME_LENGTH
        const val MAX_ENTRY_NOTE_LENGTH = 100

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