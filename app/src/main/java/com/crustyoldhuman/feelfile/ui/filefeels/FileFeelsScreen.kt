package com.crustyoldhuman.feelfile.ui.filefeels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.crustyoldhuman.feelfile.model.Emotion
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.model.EmotionSortMode
import com.crustyoldhuman.feelfile.ui.home.LocalSwirlPauseController
import com.crustyoldhuman.feelfile.ui.theme.FeelFileTheme
import kotlinx.coroutines.flow.distinctUntilChanged

private const val ENTRANCE_DURATION_MS = 680
private const val MAX_STAGGER_INDEX = 24
private const val STAGGER_SPAN_FRACTION = 0.52f
private const val ITEM_DURATION_FRACTION = 0.48f
private val RISE_DISTANCE = 120.dp
private val MIN_TILE_WIDTH = 84.dp
private val TILE_HEIGHT = 86.dp
private val HORIZONTAL_GRID_SPACING = 8.dp
private val VERTICAL_GRID_SPACING = 6.dp
private val GRID_SIDE_INSET = 6.dp
private val GROUP_SEPARATOR_WIDTH = 2.dp
private val GROUP_SEPARATOR_VERTICAL_INSET = 12.dp
private const val GROUP_SEPARATOR_ALPHA = 0.4f
private val GROUP_SEPARATOR_SHAPE = RoundedCornerShape(999.dp)
private val TILE_SHAPE = RoundedCornerShape(10.dp)
private val HEADER_SHAPE = RoundedCornerShape(8.dp)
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
    val viewportMetrics = remember { EntranceViewportMetrics() }
    val entranceProgress = if (LocalInspectionMode.current) {
        remember(uiState.sortMode) { Animatable(1f) }
    } else {
        remember(uiState.sortMode) { Animatable(0f) }
    }
    var entranceFinished by if (LocalInspectionMode.current) {
        remember(uiState.sortMode) { mutableStateOf(true) }
    } else {
        remember(uiState.sortMode) { mutableStateOf(false) }
    }
    val firstAnimatedIndex = if (LocalInspectionMode.current) {
        0
    } else {
        with(LocalDensity.current) {
            remember(uiState.sortMode, this) {
                if (scrollState.value == 0) {
                    0
                } else {
                    viewportMetrics.findFirstVisibleIndex(
                        scrollY = scrollState.value.toFloat(),
                        topPaddingPx = 16.dp.toPx(),
                        rowStridePx = (TILE_HEIGHT + VERTICAL_GRID_SPACING).toPx(),
                        emotionSections = uiState.emotionSections,
                        collapsedCategories = uiState.collapsedCategories
                    )
                }
            }
        }
    }

    LaunchedEffect(swirlPauseController, scrollState, uiState.sortMode) {
        if (swirlPauseController != null) {
            snapshotFlow { !entranceFinished || scrollState.isScrollInProgress }
                .distinctUntilChanged()
                .collect { paused ->
                    swirlPauseController.setPaused(paused)
                }
        }
    }

    DisposableEffect(swirlPauseController) {
        onDispose {
            swirlPauseController?.setPaused(false)
        }
    }

    if (!LocalInspectionMode.current) {
        LaunchedEffect(uiState.sortMode) {
            entranceProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = ENTRANCE_DURATION_MS,
                    easing = LinearEasing
                )
            )
            entranceFinished = true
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

                val headerStaggerIndex = categoryStartIndex - firstAnimatedIndex
                val headerEntranceModifier =
                    if (!entranceFinished && headerStaggerIndex in 0..MAX_STAGGER_INDEX) {
                        Modifier.staggeredRiseEntrance(
                            progressProvider = { entranceProgress.value },
                            index = headerStaggerIndex
                        )
                    } else {
                        Modifier
                    }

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
                        groupEndIndices = groupEndIndices,
                        onColumnsResolved = { viewportMetrics.columns = it },
                        modifier = Modifier.fillMaxWidth(),
                        separator = { afterTileIndex ->
                            val staggerIndex =
                                categoryStartIndex + 1 + afterTileIndex - firstAnimatedIndex
                            Box(
                                modifier = (if (!entranceFinished && staggerIndex in 0..MAX_STAGGER_INDEX) {
                                    Modifier.staggeredRiseEntrance(
                                        progressProvider = { entranceProgress.value },
                                        index = staggerIndex
                                    )
                                } else {
                                    Modifier
                                })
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
                                onClick = onChipClick,
                                modifier = if (!entranceFinished && staggerIndex in 0..MAX_STAGGER_INDEX) {
                                    Modifier.staggeredRiseEntrance(
                                        progressProvider = { entranceProgress.value },
                                        index = staggerIndex
                                    )
                                } else {
                                    Modifier
                                }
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

private fun Modifier.staggeredRiseEntrance(
    progressProvider: () -> Float,
    index: Int
): Modifier = graphicsLayer {
    val progress = progressProvider()
    if (progress >= 1f) return@graphicsLayer

    val clampedIndex = index.coerceAtMost(MAX_STAGGER_INDEX)
    val start = (clampedIndex.toFloat() / MAX_STAGGER_INDEX) * STAGGER_SPAN_FRACTION
    val rawT = ((progress - start) / ITEM_DURATION_FRACTION).coerceIn(0f, 1f)

    val overshoot = 1.15f
    val shifted = rawT - 1f
    val eased = 1f + (overshoot + 1f) * shifted * shifted * shifted + overshoot * shifted * shifted

    translationY = RISE_DISTANCE.toPx() * (1f - eased)
    alpha = (rawT * 1.8f).coerceIn(0f, 1f)
    val scale = 0.9f + 0.1f * eased
    scaleX = scale
    scaleY = scale
}

@Composable
private fun EmotionCategoryGrid(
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
        val minCellWidthPx = MIN_TILE_WIDTH.roundToPx()
        val cellHeightPx = TILE_HEIGHT.roundToPx()
        val separatorWidthPx = GROUP_SEPARATOR_WIDTH.roundToPx()
        val separatorHeightPx =
            (cellHeightPx - GROUP_SEPARATOR_VERTICAL_INSET.roundToPx() * 2).coerceAtLeast(1)

        val columns = ((contentWidth + hSpacingPx) / (minCellWidthPx + hSpacingPx)).coerceAtLeast(1)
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
            measurable.measure(Constraints.fixed(width = columnWidths[col], height = cellHeightPx))
        }

        val separatorPlaceables = separatorMeasurables.map { measurable ->
            measurable.measure(
                Constraints.fixed(width = separatorWidthPx, height = separatorHeightPx)
            )
        }

        val rows = (tileMeasurables.size + columns - 1) / columns
        val totalHeight = rows * cellHeightPx + (rows - 1).coerceAtLeast(0) * vSpacingPx

        layout(width = maxWidth, height = totalHeight) {
            tilePlaceables.forEachIndexed { index, placeable ->
                val row = index / columns
                val col = index % columns
                placeable.placeRelative(
                    x = columnX[col],
                    y = row * (cellHeightPx + vSpacingPx)
                )
            }

            separatorPlaceables.forEachIndexed { sepIndex, placeable ->
                val tileIndex = orderedGroupEnds.getOrNull(sepIndex) ?: return@forEachIndexed
                if (tileIndex !in tilePlaceables.indices) return@forEachIndexed

                val row = tileIndex / columns
                val col = tileIndex % columns
                val centerX = columnX[col] + columnWidths[col] + hSpacingPx / 2
                val sepX = centerX - separatorWidthPx / 2
                val sepY = row * (cellHeightPx + vSpacingPx) + (cellHeightPx - separatorHeightPx) / 2
                placeable.placeRelative(x = sepX, y = sepY)
            }
        }
    }
}

@Composable
private fun EmotionChip(
    emotion: Emotion,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val borderModifier = if (isSelected) {
        Modifier.border(SELECTED_BORDER_WIDTH, MaterialTheme.colorScheme.primary, TILE_SHAPE)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .clip(TILE_SHAPE)
            .background(containerColor)
            .then(borderModifier)
            .clickable(onClick = onClick)
            .padding(start = 4.dp, end = 4.dp, top = 15.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Image(
            painter = painterResource(id = emotion.iconRes),
            contentDescription = null,
            modifier = Modifier.size(36.dp)
        )
        Text(
            text = emotion.label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp)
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