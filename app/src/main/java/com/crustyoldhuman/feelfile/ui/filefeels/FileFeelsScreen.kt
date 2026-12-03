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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.crustyoldhuman.feelfile.model.Emotion
import com.crustyoldhuman.feelfile.model.EmotionCatalog
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.model.EmotionSortMode
import com.crustyoldhuman.feelfile.ui.common.rememberStaggeredRiseEntrance
import com.crustyoldhuman.feelfile.ui.common.staggeredRiseEntrance
import com.crustyoldhuman.feelfile.ui.home.LocalSwirlPauseController
import com.crustyoldhuman.feelfile.ui.theme.FeelFileCardDefaults
import com.crustyoldhuman.feelfile.ui.theme.FeelFileTheme
import kotlinx.coroutines.flow.distinctUntilChanged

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

@Composable
fun FileFeelsScreen(
    uiState: FileFeelsUiState,
    onToggleSortMode: () -> Unit,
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
    val entranceState = rememberStaggeredRiseEntrance(
        key = uiState.sortMode,
        maxStaggerIndex = MAX_STAGGER_INDEX,
        staggerStepMs = FILE_FEELS_STAGGER_STEP_MS,
        itemDurationMs = FILE_FEELS_ITEM_DURATION_MS
    )
    val labelTextStyle = MaterialTheme.typography.labelSmall
    val textMeasurer = rememberTextMeasurer()
    val tileMetrics = with(LocalDensity.current) {
        remember(textMeasurer, labelTextStyle, this) {
            val scale = fontScale.coerceAtLeast(1f)
            val emojiSize = BASE_EMOJI_SIZE * scale
            val labelTopSpacing = BASE_LABEL_TOP_SPACING * scale
            var maxLabelWidthPx = 0
            var maxLabelHeightPx = 0

            EmotionCatalog.allEmotions.forEach { emotion ->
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

            TextButton(
                onClick = onToggleSortMode,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = LocalContentColor.current
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .semantics {
                        contentDescription = when (uiState.sortMode) {
                            EmotionSortMode.GROUPED -> "Sort mode: Grouped. Tap to sort alphabetically."
                            EmotionSortMode.ALPHABETICAL -> "Sort mode: Alphabetical. Tap to sort by similar emotions."
                        }
                    }
            ) {
                SortToggleIcon(modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = when (uiState.sortMode) {
                        EmotionSortMode.GROUPED -> "Grouped"
                        EmotionSortMode.ALPHABETICAL -> "A–Z"
                    }
                )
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
                            EmotionChip(
                                emotion = emotion,
                                isSelected = emotion.id in uiState.selectedEmotionIds,
                                labelTextStyle = labelTextStyle,
                                emojiSize = tileMetrics.emojiSize,
                                labelTopSpacing = tileMetrics.labelTopSpacing,
                                onClick = onChipClick,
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
    labelTextStyle: TextStyle,
    emojiSize: Dp,
    labelTopSpacing: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardColors = FeelFileCardDefaults.outlinedCardColors()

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

    Column(
        modifier = modifier
            .clip(TILE_SHAPE)
            .background(containerColor)
            .then(borderModifier)
            .clickable(onClick = onClick)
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

@Preview(showBackground = true)
@Composable
private fun FileFeelsScreenPreview() {
    FeelFileTheme {
        FileFeelsScreen(
            uiState = FileFeelsUiState(
                selectedEmotionIds = setOf("happy", "calm", "anxious")
            ),
            onToggleSortMode = {},
            onCategoryToggle = {},
            onEmotionToggle = {},
            onClearSelection = {},
            onSubmitFeels = {},
            onBackClick = {}
        )
    }
}