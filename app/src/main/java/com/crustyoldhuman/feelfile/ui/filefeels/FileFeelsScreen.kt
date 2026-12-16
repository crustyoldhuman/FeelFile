// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.filefeels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crustyoldhuman.feelfile.model.CustomEmotionIcon
import com.crustyoldhuman.feelfile.model.CustomEmotionIconCatalog
import com.crustyoldhuman.feelfile.model.CustomEmotionIconCategory
import com.crustyoldhuman.feelfile.model.Emotion
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.model.EmotionSortMode
import com.crustyoldhuman.feelfile.ui.common.FiledEmoteBitmapCache
import com.crustyoldhuman.feelfile.ui.common.rememberStaggeredRiseEntrance
import com.crustyoldhuman.feelfile.ui.common.staggeredRiseEntrance
import com.crustyoldhuman.feelfile.ui.home.LocalSwirlPauseController
import com.crustyoldhuman.feelfile.ui.theme.FeelFileCardDefaults
import com.crustyoldhuman.feelfile.ui.theme.FeelFileTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

private const val MAX_STAGGER_INDEX = 24
private const val FILE_FEELS_STAGGER_STEP_MS = 14.75f
private const val FILE_FEELS_ITEM_DURATION_MS = 326f
private const val DEFAULT_COLUMNS = 4
private val MIN_TILE_HEIGHT = 86.dp
private val BASE_EMOJI_SIZE = 36.dp
private val BASE_LABEL_TOP_SPACING = 8.dp
private val CHIP_HORIZONTAL_PADDING = 4.dp
private val CHIP_VERTICAL_PADDING = 10.dp
private val LABEL_WIDTH_BUFFER = 2.dp
private val HORIZONTAL_GRID_SPACING = 8.dp
private val VERTICAL_GRID_SPACING = 6.dp
private val GRID_SIDE_INSET = 6.dp
private val GROUP_SEPARATOR_WIDTH = 2.dp
private val GROUP_SEPARATOR_VERTICAL_INSET = 12.dp
private const val GROUP_SEPARATOR_ALPHA = 0.4f
private val GROUP_SEPARATOR_SHAPE = RoundedCornerShape(999.dp)
private val TILE_SHAPE = RoundedCornerShape(10.dp)
private val HEADER_SHAPE = RoundedCornerShape(8.dp)
private val UNSELECTED_BORDER_WIDTH = 1.dp
private val SELECTED_BORDER_WIDTH = 1.5.dp
private const val PICKER_ICON_COLUMNS = 5

@Composable
fun FileFeelsScreen(
    uiState: FileFeelsUiState,
    onMenuExpandedChange: (Boolean) -> Unit,
    onToggleSortMode: () -> Unit,
    onAddNewFeelingClick: () -> Unit,
    onCustomEmotionLongPress: (String) -> Unit,
    onDismissCustomEmotionMenu: () -> Unit,
    onEditCustomEmotionClick: (String) -> Unit,
    onDeleteCustomEmotionClick: (String) -> Unit,
    onDismissAddFeelingDialog: () -> Unit,
    onNewFeelingNameChange: (String) -> Unit,
    onNewFeelingCategorySelect: (EmotionCategory) -> Unit,
    onNewFeelingIconSelect: (String) -> Unit,
    onPickerCategoryToggle: (CustomEmotionIconCategory) -> Unit,
    onConfirmAddFeeling: () -> Unit,
    onCategoryToggle: (EmotionCategory) -> Unit,
    onEmotionToggle: (String) -> Unit,
    onClearSelection: () -> Unit,
    onSubmitFeels: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val swirlPauseController = LocalSwirlPauseController.current
    val scrollPauseToken = remember { Any() }
    val viewportMetrics = remember { EntranceViewportMetrics() }
    val isInspection = LocalInspectionMode.current
    val resources = LocalResources.current
    val density = LocalDensity.current
    val queuedBitmapTargetPx = remember(density.density) {
        FiledEmoteBitmapCache.recommendedTargetSizePx(density.density)
    }

    LaunchedEffect(uiState.queuedAnimationEmotions, uiState.isSaving, uiState.isSaved, isInspection) {
        if (isInspection || uiState.isSaving || uiState.isSaved) return@LaunchedEffect
        FiledEmoteBitmapCache.syncSelection(
            resources = resources,
            selectedResIds = uiState.queuedAnimationEmotions.map { it.iconRes },
            targetSizePx = queuedBitmapTargetPx
        )
    }
    val entranceState = rememberStaggeredRiseEntrance(
        key = uiState.sortMode,
        maxStaggerIndex = MAX_STAGGER_INDEX,
        staggerStepMs = FILE_FEELS_STAGGER_STEP_MS,
        itemDurationMs = FILE_FEELS_ITEM_DURATION_MS
    )
    val labelTextStyle = MaterialTheme.typography.labelSmall
    val textMeasurer = rememberTextMeasurer()
    val allDisplayedEmotions = remember(uiState.emotionSections) {
        EmotionCategory.entries.flatMap { category ->
            uiState.emotionSections[category].orEmpty().flatten()
        }
    }
    val tileMetrics = with(LocalDensity.current) {
        remember(textMeasurer, labelTextStyle, allDisplayedEmotions, this) {
            val scale = fontScale.coerceAtLeast(1f)
            val emojiSize = BASE_EMOJI_SIZE * scale
            val labelTopSpacing = BASE_LABEL_TOP_SPACING * scale
            var maxLabelWidthPx = 0
            var maxLabelHeightPx = 0

            allDisplayedEmotions.forEach { emotion ->
                val result = textMeasurer.measure(
                    text = emotion.label,
                    style = labelTextStyle,
                    maxLines = 1,
                    softWrap = false
                )
                if (result.size.width > maxLabelWidthPx) {
                    maxLabelWidthPx = result.size.width
                }
                if (result.size.height > maxLabelHeightPx) {
                    maxLabelHeightPx = result.size.height
                }
            }

            val horizontalPaddingPx = CHIP_HORIZONTAL_PADDING.roundToPx() * 2
            val labelWidthBufferPx = LABEL_WIDTH_BUFFER.roundToPx()
            val emojiSizePx = emojiSize.roundToPx()
            val minTileWidthPx = maxOf(
                maxLabelWidthPx + labelWidthBufferPx,
                emojiSizePx
            ) + horizontalPaddingPx

            val verticalPaddingPx = CHIP_VERTICAL_PADDING.roundToPx() * 2
            val labelTopSpacingPx = labelTopSpacing.roundToPx()
            val tileHeightPx = maxOf(
                MIN_TILE_HEIGHT.roundToPx(),
                emojiSizePx + labelTopSpacingPx + maxLabelHeightPx + verticalPaddingPx
            )

            EmotionTileMetrics(
                minTileWidthPx = minTileWidthPx,
                tileHeightPx = tileHeightPx,
                emojiSize = emojiSize,
                labelTopSpacing = labelTopSpacing
            )
        }
    }

    val firstAnimatedIndex = if (LocalInspectionMode.current) {
        0
    } else {
        with(LocalDensity.current) {
            remember(uiState.sortMode, tileMetrics.tileHeightPx, this) {
                if (scrollState.value == 0) {
                    0
                } else {
                    viewportMetrics.findFirstVisibleIndex(
                        scrollY = scrollState.value.toFloat(),
                        topPaddingPx = 16.dp.toPx(),
                        rowStridePx = tileMetrics.tileHeightPx + VERTICAL_GRID_SPACING.toPx(),
                        emotionSections = uiState.emotionSections,
                        collapsedCategories = uiState.collapsedCategories
                    )
                }
            }
        }
    }

    LaunchedEffect(swirlPauseController, scrollState) {
        if (swirlPauseController != null) {
            snapshotFlow { scrollState.isScrollInProgress }
                .distinctUntilChanged()
                .collect { paused ->
                    swirlPauseController.setPaused(scrollPauseToken, paused)
                }
        }
    }

    DisposableEffect(swirlPauseController) {
        onDispose {
            swirlPauseController?.setPaused(scrollPauseToken, false)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                BackArrowIcon()
            }

            Text(
                text = "File your Feels",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.align(Alignment.Center)
            )

            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                IconButton(onClick = { onMenuExpandedChange(true) }) {
                    ThreeDotMenuIcon()
                }

                DropdownMenu(
                    expanded = uiState.isMenuExpanded,
                    onDismissRequest = { onMenuExpandedChange(false) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Sort:",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = onToggleSortMode,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = LocalContentColor.current
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.semantics {
                                contentDescription = when (uiState.sortMode) {
                                    EmotionSortMode.GROUPED -> "Sort mode: Group. Tap to sort alphabetically."
                                    EmotionSortMode.ALPHABETICAL -> "Sort mode: Alphabetical. Tap to sort by similar emotions."
                                }
                            }
                        ) {
                            SortToggleIcon(modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Box(contentAlignment = Alignment.CenterStart) {
                                Text(
                                    text = "Group",
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .alpha(0f)
                                        .clearAndSetSemantics {}
                                )
                                Text(
                                    text = "A–Z",
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .alpha(0f)
                                        .clearAndSetSemantics {}
                                )
                                Text(
                                    text = when (uiState.sortMode) {
                                        EmotionSortMode.GROUPED -> "Group"
                                        EmotionSortMode.ALPHABETICAL -> "A–Z"
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    DropdownMenuItem(
                        text = { Text(text = "+ Add New Feeling") },
                        onClick = onAddNewFeelingClick
                    )
                }
            }
        }

        HorizontalDivider()

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 6.dp, vertical = 16.dp)
        ) {
            var runningIndex = 0
            EmotionCategory.entries.forEachIndexed { categoryIndex, category ->
                val sections = uiState.emotionSections[category].orEmpty()
                val emotions = remember(sections) { sections.flatten() }
                val groupEndIndices = remember(sections) {
                    if (sections.size <= 1) {
                        emptySet()
                    } else {
                        buildSet {
                            var count = 0
                            for (sectionIndex in 0 until sections.lastIndex) {
                                count += sections[sectionIndex].size
                                if (count > 0) {
                                    add(count - 1)
                                }
                            }
                        }
                    }
                }
                val categorySelectedCount = emotions.count { it.id in uiState.selectedEmotionIds }
                val isCollapsed = category in uiState.collapsedCategories
                val categoryStartIndex = runningIndex
                runningIndex += if (isCollapsed) 1 else emotions.size + 1

                val headerEntranceModifier = Modifier.staggeredRiseEntrance(
                    state = entranceState,
                    staggerIndex = categoryStartIndex - firstAnimatedIndex
                )

                Row(
                    modifier = Modifier
                        .onPlaced { coordinates ->
                            viewportMetrics.headerBottomInContent[categoryIndex] =
                                coordinates.positionInParent().y + coordinates.size.height
                        }
                        .then(headerEntranceModifier)
                        .fillMaxWidth()
                        .padding(
                            start = 6.dp,
                            end = 6.dp,
                            top = if (categoryIndex == 0) 0.dp else 22.dp,
                            bottom = 12.dp
                        )
                        .clip(HEADER_SHAPE)
                        .clickable { onCategoryToggle(category) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (categorySelectedCount > 0) {
                            "${category.displayName} ($categorySelectedCount)"
                        } else {
                            category.displayName
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isCollapsed) "▼" else "▲",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(
                    visible = !isCollapsed,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                    modifier = Modifier.onPlaced { coordinates ->
                        val top = coordinates.positionInParent().y
                        viewportMetrics.gridTopInContent[categoryIndex] = top
                        viewportMetrics.gridBottomInContent[categoryIndex] =
                            top + coordinates.size.height
                    }
                ) {
                    EmotionCategoryGrid(
                        minCellWidthPx = tileMetrics.minTileWidthPx,
                        cellHeightPx = tileMetrics.tileHeightPx,
                        groupEndIndices = groupEndIndices,
                        onColumnsResolved = { viewportMetrics.columns = it },
                        modifier = Modifier.fillMaxWidth(),
                        separator = { afterTileIndex ->
                            val staggerIndex =
                                categoryStartIndex + 1 + afterTileIndex - firstAnimatedIndex
                            Box(
                                modifier = Modifier
                                    .staggeredRiseEntrance(entranceState, staggerIndex)
                                    .clip(GROUP_SEPARATOR_SHAPE)
                                    .background(LocalContentColor.current.copy(alpha = GROUP_SEPARATOR_ALPHA))
                            )
                        }
                    ) {
                        emotions.forEachIndexed { localIndex, emotion ->
                            val staggerIndex =
                                categoryStartIndex + 1 + localIndex - firstAnimatedIndex
                            val onChipClick = remember(emotion.id, onEmotionToggle) {
                                { onEmotionToggle(emotion.id) }
                            }
                            val onChipLongClick = remember(emotion.id, onCustomEmotionLongPress) {
                                { onCustomEmotionLongPress(emotion.id) }
                            }
                            val onChipEditClick = remember(emotion.id, onEditCustomEmotionClick) {
                                { onEditCustomEmotionClick(emotion.id) }
                            }
                            val onChipDeleteClick = remember(emotion.id, onDeleteCustomEmotionClick) {
                                { onDeleteCustomEmotionClick(emotion.id) }
                            }
                            EmotionChip(
                                emotion = emotion,
                                isSelected = emotion.id in uiState.selectedEmotionIds,
                                isActionMenuExpanded = uiState.activeCustomEmotionMenuId == emotion.id,
                                labelTextStyle = labelTextStyle,
                                emojiSize = tileMetrics.emojiSize,
                                labelTopSpacing = tileMetrics.labelTopSpacing,
                                onClick = onChipClick,
                                onLongClick = onChipLongClick,
                                onDismissActionMenu = onDismissCustomEmotionMenu,
                                onEditClick = onChipEditClick,
                                onDeleteClick = onChipDeleteClick,
                                modifier = Modifier.staggeredRiseEntrance(entranceState, staggerIndex)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        val selectedCount = uiState.selectedEmotionIds.size
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = selectedCount > 0,
                enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
                exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onClearSelection,
                        enabled = !uiState.isSaving,
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text(text = "Clear")
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                }
            }

            Button(
                onClick = onSubmitFeels,
                enabled = selectedCount > 0 && !uiState.isSaving,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text(
                    text = when {
                        uiState.isSaving -> "Saving..."
                        selectedCount > 0 -> "File Feels ($selectedCount)"
                        else -> "Select Feels"
                    }
                )
            }
        }
    }

    if (uiState.isAddFeelingDialogVisible) {
        AddNewFeelingDialog(
            isEditMode = uiState.editingCustomEmotionId != null,
            name = uiState.newFeelingName,
            nameError = uiState.newFeelingNameError,
            selectedCategory = uiState.newFeelingCategory,
            selectedIconDrawableName = uiState.newFeelingIconDrawableName,
            collapsedCategories = uiState.collapsedPickerCategories,
            isSubmitting = uiState.isAddingFeeling,
            onNameChange = onNewFeelingNameChange,
            onCategorySelect = onNewFeelingCategorySelect,
            onIconSelect = onNewFeelingIconSelect,
            onToggleCategory = onPickerCategoryToggle,
            onDismiss = onDismissAddFeelingDialog,
            onConfirm = onConfirmAddFeeling
        )
    }
}

private class EntranceViewportMetrics {
    var columns: Int = 4
    val headerBottomInContent = FloatArray(EmotionCategory.entries.size)
    val gridTopInContent = FloatArray(EmotionCategory.entries.size)
    val gridBottomInContent = FloatArray(EmotionCategory.entries.size)

    fun findFirstVisibleIndex(
        scrollY: Float,
        topPaddingPx: Float,
        rowStridePx: Float,
        emotionSections: Map<EmotionCategory, List<List<Emotion>>>,
        collapsedCategories: Set<EmotionCategory>
    ): Int {
        val safeColumns = columns.coerceAtLeast(1)
        var running = 0
        EmotionCategory.entries.forEachIndexed { categoryIndex, category ->
            val isCollapsed = category in collapsedCategories
            val emotionCount = emotionSections[category].orEmpty().sumOf { it.size }
            val headerIndex = running

            val headerBottom = topPaddingPx + headerBottomInContent[categoryIndex]
            if (headerBottom > scrollY) {
                return headerIndex
            }

            if (isCollapsed) {
                running += 1
            } else {
                val gridTop = topPaddingPx + gridTopInContent[categoryIndex]
                val gridBottom = topPaddingPx + gridBottomInContent[categoryIndex]
                if (gridBottom > scrollY && rowStridePx > 0f && emotionCount > 0) {
                    val visibleOffset = (scrollY - gridTop).coerceAtLeast(0f)
                    val firstVisibleRow = (visibleOffset / rowStridePx).toInt().coerceAtLeast(0)
                    val firstVisibleTile = (firstVisibleRow * safeColumns)
                        .coerceAtMost(emotionCount - 1)
                    return headerIndex + 1 + firstVisibleTile
                }
                running += 1 + emotionCount
            }
        }
        return 0
    }
}

private data class EmotionTileMetrics(
    val minTileWidthPx: Int,
    val tileHeightPx: Int,
    val emojiSize: Dp,
    val labelTopSpacing: Dp
)

@Composable
private fun EmotionCategoryGrid(
    minCellWidthPx: Int,
    cellHeightPx: Int,
    groupEndIndices: Set<Int>,
    modifier: Modifier = Modifier,
    onColumnsResolved: (Int) -> Unit = {},
    separator: @Composable (afterTileIndex: Int) -> Unit = {},
    content: @Composable () -> Unit
) {
    val orderedGroupEnds = remember(groupEndIndices) { groupEndIndices.sorted() }

    Layout(
        contents = listOf(
            content,
            {
                orderedGroupEnds.forEach { afterTileIndex ->
                    separator(afterTileIndex)
                }
            }
        ),
        modifier = modifier
    ) { (tileMeasurables, separatorMeasurables), constraints ->
        val maxWidth = constraints.maxWidth
        if (tileMeasurables.isEmpty() || maxWidth <= 0) {
            return@Layout layout(maxWidth.coerceAtLeast(0), 0) {}
        }

        val sideInsetPx = GRID_SIDE_INSET.roundToPx()
        val contentWidth = (maxWidth - sideInsetPx * 2).coerceAtLeast(0)
        if (contentWidth <= 0) {
            return@Layout layout(maxWidth, 0) {}
        }

        val hSpacingPx = HORIZONTAL_GRID_SPACING.roundToPx()
        val vSpacingPx = VERTICAL_GRID_SPACING.roundToPx()
        val safeMinCellWidthPx = minCellWidthPx.coerceAtLeast(1)
        val safeCellHeightPx = cellHeightPx.coerceAtLeast(1)
        val separatorWidthPx = GROUP_SEPARATOR_WIDTH.roundToPx()
        val separatorHeightPx =
            (safeCellHeightPx - GROUP_SEPARATOR_VERTICAL_INSET.roundToPx() * 2).coerceAtLeast(1)

        val maxFittingColumns =
            ((contentWidth + hSpacingPx) / (safeMinCellWidthPx + hSpacingPx)).coerceAtLeast(1)
        val columns = maxFittingColumns.coerceAtMost(DEFAULT_COLUMNS)
        onColumnsResolved(columns)
        val totalHSpacing = hSpacingPx * (columns - 1)
        val availableForCells = (contentWidth - totalHSpacing).coerceAtLeast(0)
        val baseCellWidth = availableForCells / columns
        val extraWidthCount = availableForCells % columns

        val columnWidths = IntArray(columns) { col ->
            baseCellWidth + if (col < extraWidthCount) 1 else 0
        }
        val columnX = IntArray(columns)
        var xCursor = sideInsetPx
        for (col in 0 until columns) {
            columnX[col] = xCursor
            xCursor += columnWidths[col] + hSpacingPx
        }

        val tilePlaceables = tileMeasurables.mapIndexed { index, measurable ->
            val col = index % columns
            measurable.measure(
                Constraints.fixed(width = columnWidths[col], height = safeCellHeightPx)
            )
        }

        val separatorPlaceables = separatorMeasurables.map { measurable ->
            measurable.measure(
                Constraints.fixed(width = separatorWidthPx, height = separatorHeightPx)
            )
        }

        val rows = (tileMeasurables.size + columns - 1) / columns
        val totalHeight = rows * safeCellHeightPx + (rows - 1).coerceAtLeast(0) * vSpacingPx

        layout(width = maxWidth, height = totalHeight) {
            tilePlaceables.forEachIndexed { index, placeable ->
                val row = index / columns
                val col = index % columns
                placeable.placeRelative(
                    x = columnX[col],
                    y = row * (safeCellHeightPx + vSpacingPx)
                )
            }

            separatorPlaceables.forEachIndexed { sepIndex, placeable ->
                val tileIndex = orderedGroupEnds.getOrNull(sepIndex) ?: return@forEachIndexed
                if (tileIndex !in tilePlaceables.indices) return@forEachIndexed

                val row = tileIndex / columns
                val col = tileIndex % columns
                val centerX = columnX[col] + columnWidths[col] + hSpacingPx / 2
                val sepX = centerX - separatorWidthPx / 2
                val sepY =
                    row * (safeCellHeightPx + vSpacingPx) + (safeCellHeightPx - separatorHeightPx) / 2
                placeable.placeRelative(x = sepX, y = sepY)
            }
        }
    }
}

@Composable
private fun EmotionChip(
    emotion: Emotion,
    isSelected: Boolean,
    isActionMenuExpanded: Boolean,
    labelTextStyle: TextStyle,
    emojiSize: Dp,
    labelTopSpacing: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDismissActionMenu: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardColors = FeelFileCardDefaults.outlinedCardColors()
    val hapticFeedback = LocalHapticFeedback.current

    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = FeelFileCardDefaults.CONTAINER_ALPHA)
    } else {
        cardColors.containerColor
    }

    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        cardColors.contentColor
    }

    val borderModifier = if (isSelected) {
        Modifier.border(SELECTED_BORDER_WIDTH, MaterialTheme.colorScheme.primary, TILE_SHAPE)
    } else {
        Modifier.border(UNSELECTED_BORDER_WIDTH, MaterialTheme.colorScheme.outlineVariant, TILE_SHAPE)
    }

    val interactionModifier = if (emotion.isCustom) {
        Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongClick()
            }
        )
    } else {
        Modifier.clickable(onClick = onClick)
    }

    Box(
        modifier = modifier
            .clip(TILE_SHAPE)
            .background(containerColor)
            .then(borderModifier)
            .then(interactionModifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = CHIP_HORIZONTAL_PADDING,
                    vertical = CHIP_VERTICAL_PADDING
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = emotion.iconRes),
                contentDescription = null,
                modifier = Modifier.size(emojiSize)
            )
            Text(
                text = emotion.label,
                style = labelTextStyle,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = labelTopSpacing)
            )
        }

        if (emotion.isCustom) {
            CustomFeelingMenuIcon(
                color = contentColor.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .size(10.dp)
            )

            DropdownMenu(
                expanded = isActionMenuExpanded,
                onDismissRequest = onDismissActionMenu
            ) {
                DropdownMenuItem(
                    text = { Text(text = "Edit") },
                    onClick = onEditClick
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Delete",
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = onDeleteClick
                )
            }
        }
    }
}

@Composable
private fun CustomFeelingMenuIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 1.25.dp.toPx()
        val startX = size.width * 0.12f
        val endX = size.width * 0.88f
        val rowY = floatArrayOf(0.20f, 0.50f, 0.80f)
        for (fraction in rowY) {
            val y = size.height * fraction
            drawLine(
                color = color,
                start = Offset(startX, y),
                end = Offset(endX, y),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun BackArrowIcon(modifier: Modifier = Modifier) {
    val iconColor = LocalContentColor.current
    Canvas(
        modifier = modifier
            .size(28.dp)
            .semantics { contentDescription = "Back" }
    ) {
        val strokeWidth = 2.5.dp.toPx()
        val cy = size.height / 2f
        val leftX = size.width * 0.18f
        val rightX = size.width * 0.82f
        val wingX = size.width * 0.44f
        val topY = size.height * 0.24f
        val bottomY = size.height * 0.76f

        val path = Path().apply {
            moveTo(rightX, cy)
            lineTo(leftX, cy)
            moveTo(wingX, topY)
            lineTo(leftX, cy)
            lineTo(wingX, bottomY)
        }
        drawPath(
            path = path,
            color = iconColor,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
private fun ThreeDotMenuIcon(modifier: Modifier = Modifier) {
    val dotColor = LocalContentColor.current
    Column(
        modifier = modifier.semantics { contentDescription = "More options" },
        verticalArrangement = Arrangement.spacedBy(3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .background(color = dotColor, shape = CircleShape)
            )
        }
    }
}

@Composable
private fun SortToggleIcon(modifier: Modifier = Modifier) {
    val iconColor = LocalContentColor.current
    Canvas(modifier = modifier) {
        val strokeWidth = 1.6.dp.toPx()
        val topY = size.height * 0.2f
        val bottomY = size.height * 0.8f
        val leftX = size.width * 0.28f
        val rightX = size.width * 0.72f
        val wingX = size.width * 0.15f
        val wingY = size.height * 0.22f

        val path = Path().apply {
            moveTo(leftX, bottomY)
            lineTo(leftX, topY)
            moveTo(leftX - wingX, topY + wingY)
            lineTo(leftX, topY)
            lineTo(leftX + wingX, topY + wingY)

            moveTo(rightX, topY)
            lineTo(rightX, bottomY)
            moveTo(rightX - wingX, bottomY - wingY)
            lineTo(rightX, bottomY)
            lineTo(rightX + wingX, bottomY - wingY)
        }
        drawPath(
            path = path,
            color = iconColor,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

private data class CategoryChipVisualColors(
    val selectedBackground: Color,
    val content: Color,
    val border: Color
)

@Composable
private fun categoryChipVisualColors(category: EmotionCategory): CategoryChipVisualColors {
    val darkTheme = isSystemInDarkTheme()
    return when (category) {
        EmotionCategory.POSITIVE -> if (darkTheme) {
            CategoryChipVisualColors(
                selectedBackground = Color(0xFF1A3B28),
                content = Color(0xFF7AD99E),
                border = Color(0xFF4FBF7E)
            )
        } else {
            CategoryChipVisualColors(
                selectedBackground = Color(0xFFE7F6EC),
                content = Color(0xFF1B6B3A),
                border = Color(0xFF1B6B3A)
            )
        }
        EmotionCategory.NEUTRAL -> if (darkTheme) {
            CategoryChipVisualColors(
                selectedBackground = Color(0xFF1F2F42),
                content = Color(0xFF8CB4E0),
                border = Color(0xFF6395CC)
            )
        } else {
            CategoryChipVisualColors(
                selectedBackground = Color(0xFFEBF1F8),
                content = Color(0xFF345275),
                border = Color(0xFF345275)
            )
        }
        EmotionCategory.NEGATIVE -> if (darkTheme) {
            CategoryChipVisualColors(
                selectedBackground = Color(0xFF421F23),
                content = Color(0xFFF08E92),
                border = Color(0xFFD96B70)
            )
        } else {
            CategoryChipVisualColors(
                selectedBackground = Color(0xFFFDECEC),
                content = Color(0xFF9C2B2B),
                border = Color(0xFF9C2B2B)
            )
        }
    }
}

@Composable
private fun AddNewFeelingDialog(
    isEditMode: Boolean,
    name: String,
    nameError: String?,
    selectedCategory: EmotionCategory?,
    selectedIconDrawableName: String?,
    collapsedCategories: Set<CustomEmotionIconCategory>,
    isSubmitting: Boolean,
    onNameChange: (String) -> Unit,
    onCategorySelect: (EmotionCategory) -> Unit,
    onIconSelect: (String) -> Unit,
    onToggleCategory: (CustomEmotionIconCategory) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val pickerListState = rememberLazyListState()
    val swirlPauseController = LocalSwirlPauseController.current
    val pickerPauseToken = remember { Any() }
    val iconRowsByCategory = remember {
        CustomEmotionIconCatalog.iconsByCategory.mapValues { (_, icons) ->
            icons.chunked(PICKER_ICON_COLUMNS)
        }
    }
    val isReadyToSubmit = name.trim().isNotEmpty() &&
            nameError == null &&
            selectedCategory != null &&
            selectedIconDrawableName != null

    LaunchedEffect(Unit) {
        if (isEditMode && selectedIconDrawableName != null) {
            var flatIndex = 0
            for (category in CustomEmotionIconCatalog.categories) {
                flatIndex += 1
                val rows = iconRowsByCategory[category].orEmpty()
                val matchRow = rows.indexOfFirst { row ->
                    row.any { it.drawableName == selectedIconDrawableName }
                }
                if (matchRow >= 0) {
                    pickerListState.scrollToItem((flatIndex + matchRow - 1).coerceAtLeast(0))
                    break
                }
                flatIndex += rows.size
            }
        }
    }

    LaunchedEffect(swirlPauseController, pickerListState) {
        if (swirlPauseController != null) {
            snapshotFlow { pickerListState.isScrollInProgress }
                .distinctUntilChanged()
                .collect { paused ->
                    swirlPauseController.setPaused(pickerPauseToken, paused)
                }
        }
    }

    DisposableEffect(swirlPauseController) {
        onDispose {
            swirlPauseController?.setPaused(pickerPauseToken, false)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Text(
                    text = if (isEditMode) "Edit Feeling" else "Add New Feeling",
                    style = MaterialTheme.typography.headlineSmall
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    enabled = !isSubmitting,
                    singleLine = true,
                    isError = nameError != null,
                    placeholder = { Text(text = "name your feeling") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (nameError != null) {
                    Text(
                        text = nameError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Where does this feeling belong?",
                    style = MaterialTheme.typography.titleSmall
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EmotionCategory.entries.forEach { category ->
                        val isSelected = selectedCategory == category
                        val visual = categoryChipVisualColors(category)
                        FilterChip(
                            selected = isSelected,
                            onClick = { onCategorySelect(category) },
                            enabled = !isSubmitting,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = visual.selectedBackground.copy(alpha = 0.35f),
                                labelColor = visual.content,
                                selectedContainerColor = visual.selectedBackground,
                                selectedLabelColor = visual.content
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = !isSubmitting,
                                selected = isSelected,
                                borderColor = visual.border.copy(alpha = 0.45f),
                                selectedBorderColor = visual.border,
                                borderWidth = 1.dp,
                                selectedBorderWidth = 1.5.dp
                            ),
                            label = {
                                Text(
                                    text = category.displayName,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Pick an emote:",
                    style = MaterialTheme.typography.titleSmall
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    state = pickerListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    CustomEmotionIconCatalog.categories.forEachIndexed { categoryIndex, category ->
                        val rows = iconRowsByCategory[category].orEmpty()
                        val isCollapsed = category in collapsedCategories

                        item(
                            key = "picker_header_${category.name}",
                            contentType = "picker_category_header"
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        top = if (categoryIndex == 0) 0.dp else 10.dp,
                                        bottom = 6.dp
                                    )
                                    .clip(HEADER_SHAPE)
                                    .clickable { onToggleCategory(category) }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = category.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isCollapsed) "▼" else "▲",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!isCollapsed) {
                            itemsIndexed(
                                items = rows,
                                key = { rowIndex, _ -> "picker_row_${category.name}_$rowIndex" },
                                contentType = { _, _ -> "picker_icon_row" }
                            ) { _, rowIcons ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    for (slotIndex in 0 until PICKER_ICON_COLUMNS) {
                                        val icon = rowIcons.getOrNull(slotIndex)
                                        if (icon != null) {
                                            EmotePickerChip(
                                                icon = icon,
                                                isSelected = selectedIconDrawableName == icon.drawableName,
                                                enabled = !isSubmitting,
                                                onClick = { onIconSelect(icon.drawableName) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting
                    ) {
                        Text(text = "Cancel")
                    }

                    AnimatedVisibility(
                        visible = isReadyToSubmit,
                        enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
                        exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Button(
                                onClick = onConfirm,
                                enabled = isReadyToSubmit && !isSubmitting
                            ) {
                                Text(
                                    text = when {
                                        isSubmitting && isEditMode -> "Updating..."
                                        isSubmitting -> "Adding..."
                                        isEditMode -> "Update Feeling"
                                        else -> "Add Feeling"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmotePickerChip(
    icon: CustomEmotionIcon,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardColors = FeelFileCardDefaults.outlinedCardColors()

    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = FeelFileCardDefaults.CONTAINER_ALPHA)
    } else {
        cardColors.containerColor
    }

    val borderModifier = if (isSelected) {
        Modifier.border(SELECTED_BORDER_WIDTH, MaterialTheme.colorScheme.primary, TILE_SHAPE)
    } else {
        Modifier.border(UNSELECTED_BORDER_WIDTH, MaterialTheme.colorScheme.outlineVariant, TILE_SHAPE)
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(TILE_SHAPE)
            .background(containerColor)
            .then(borderModifier)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = icon.label },
        contentAlignment = Alignment.Center
    ) {
        PickerEmotionIconImage(
            iconRes = icon.iconRes,
            modifier = Modifier.size(34.dp)
        )
    }
}

private object PickerEmotionIconCache {
    private const val TARGET_ICON_SIZE_PX = 96
    private val cache = ConcurrentHashMap<Int, ImageBitmap>()

    fun get(resId: Int): ImageBitmap? = cache[resId]

    suspend fun load(resources: Resources, resId: Int): ImageBitmap? {
        cache[resId]?.let { return it }
        return withContext(Dispatchers.IO) {
            cache[resId]?.let { return@withContext it }
            val decoded = decodeSampledBitmap(resources, resId)
            if (decoded != null) {
                cache.putIfAbsent(resId, decoded) ?: decoded
            } else {
                null
            }
        }
    }

    private fun decodeSampledBitmap(
        resources: Resources,
        resId: Int
    ): ImageBitmap? {
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeResource(resources, resId, boundsOptions)
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
            return null
        }

        var sampleSize = 1
        val halfWidth = boundsOptions.outWidth / 2
        val halfHeight = boundsOptions.outHeight / 2
        while (halfWidth / sampleSize >= TARGET_ICON_SIZE_PX && halfHeight / sampleSize >= TARGET_ICON_SIZE_PX) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        return BitmapFactory.decodeResource(resources, resId, decodeOptions)?.asImageBitmap()
    }
}

@Composable
private fun PickerEmotionIconImage(
    @DrawableRes iconRes: Int,
    modifier: Modifier = Modifier
) {
    if (LocalInspectionMode.current) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            modifier = modifier
        )
        return
    }

    val resources = LocalResources.current
    var bitmap by remember(iconRes) { mutableStateOf(PickerEmotionIconCache.get(iconRes)) }
    var fallbackToPainter by remember(iconRes) { mutableStateOf(false) }

    LaunchedEffect(iconRes) {
        if (bitmap == null) {
            val loaded = PickerEmotionIconCache.load(resources, iconRes)
            if (loaded != null) {
                bitmap = loaded
            } else {
                fallbackToPainter = true
            }
        }
    }

    val currentBitmap = bitmap
    when {
        currentBitmap != null -> {
            Image(
                bitmap = currentBitmap,
                contentDescription = null,
                modifier = modifier
            )
        }
        fallbackToPainter -> {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = modifier
            )
        }
        else -> {
            Box(modifier = modifier)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FileFeelsScreenPreview() {
    FeelFileTheme {
        FileFeelsScreen(
            uiState = FileFeelsUiState(
                selectedEmotionIds = setOf("happy", "calm", "anxious")
            ),
            onMenuExpandedChange = {},
            onToggleSortMode = {},
            onAddNewFeelingClick = {},
            onCustomEmotionLongPress = {},
            onDismissCustomEmotionMenu = {},
            onEditCustomEmotionClick = {},
            onDeleteCustomEmotionClick = {},
            onDismissAddFeelingDialog = {},
            onNewFeelingNameChange = {},
            onNewFeelingCategorySelect = {},
            onNewFeelingIconSelect = {},
            onPickerCategoryToggle = {},
            onConfirmAddFeeling = {},
            onCategoryToggle = {},
            onEmotionToggle = {},
            onClearSelection = {},
            onSubmitFeels = {},
            onBackClick = {}
        )
    }
}