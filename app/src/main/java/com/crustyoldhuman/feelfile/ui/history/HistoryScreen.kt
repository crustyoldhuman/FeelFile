// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.crustyoldhuman.feelfile.export.ExportFileFormat
import com.crustyoldhuman.feelfile.export.ExportRangeUnit
import com.crustyoldhuman.feelfile.model.Emotion
import com.crustyoldhuman.feelfile.model.EmotionCatalog
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.ui.common.StaggeredRiseEntranceState
import com.crustyoldhuman.feelfile.ui.common.rememberStaggeredRiseEntrance
import com.crustyoldhuman.feelfile.ui.common.staggeredRiseEntrance
import com.crustyoldhuman.feelfile.ui.filefeels.PencilPaperIcon
import com.crustyoldhuman.feelfile.ui.home.LocalSwirlPauseController
import com.crustyoldhuman.feelfile.ui.theme.FeelFileCardDefaults
import com.crustyoldhuman.feelfile.ui.theme.FeelFileTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val UNFELT_GRID_COLUMNS = 4
private const val MONTH_EXPAND_MAX_STAGGER_INDEX = 7
private const val MONTH_EXPAND_STAGGER_STEP_MS = 25f
private const val MONTH_EXPAND_ITEM_DURATION_MS = 230f
private const val MONTH_COLLAPSE_DURATION_MS = 180

private data class ActiveMonthCollapse(
    val monthKey: String,
    val useOffscreenAnchor: Boolean
)

private class PendingMonthCollapseAnchor(
    val nonce: Long,
    val collapsedMonthKey: String,
    val collapsedGroupIndex: Int,
    val anchorItemKey: String,
    val desiredOffsetPx: Int,
    val targetIndex: Int,
    val targetScrollOffsetPx: Int,
    val topClampShiftPx: Int
)

private fun computeMonthCollapseAnchor(
    entriesListState: LazyListState,
    monthGroups: List<HistoryMonthGroup>,
    expandedMonthKeys: Set<String>,
    groupIndex: Int,
    topGapPx: Int,
    expandedHeaderBottomGapPx: Int,
    fallbackHeaderBaseHeightPx: Int,
    fallbackEntryHeightPx: Int,
    fallbackCollapseHeightPx: Int,
    nonce: Long
): PendingMonthCollapseAnchor {
    val group = monthGroups[groupIndex]
    val visibleItems = entriesListState.layoutInfo.visibleItemsInfo
    val nextGroup = monthGroups.getOrNull(groupIndex + 1)
    val collapseBtnKey = "month_collapse_${group.yearMonthKey}"
    val collapseBtnInfo = visibleItems.firstOrNull { it.key == collapseBtnKey }
    val nextHeaderKey = nextGroup?.let { "month_header_${it.yearMonthKey}" }
    val nextHeaderInfo = nextHeaderKey?.let { key -> visibleItems.firstOrNull { it.key == key } }

    val anchorItemKey: String
    val desiredOffsetPx: Int
    if (nextGroup != null && nextHeaderKey != null) {
        anchorItemKey = nextHeaderKey
        desiredOffsetPx = nextHeaderInfo?.offset
            ?: collapseBtnInfo?.let { it.offset + it.size }
                    ?: 0
    } else {
        anchorItemKey = "month_header_${group.yearMonthKey}"
        desiredOffsetPx = collapseBtnInfo?.offset ?: 0
    }

    val measuredHeaderBaseHeightPx = when {
        nextGroup != null && nextHeaderInfo != null -> {
            val nextBottomPad = if (nextGroup.yearMonthKey in expandedMonthKeys) {
                expandedHeaderBottomGapPx
            } else {
                0
            }
            (nextHeaderInfo.size - topGapPx - nextBottomPad).coerceAtLeast(1)
        }
        else -> {
            val sampleHeader = visibleItems.firstOrNull { item ->
                val key = item.key as? String ?: return@firstOrNull false
                key.startsWith("month_header_")
            }
            if (sampleHeader != null) {
                val sampleMonthKey = (sampleHeader.key as String).removePrefix("month_header_")
                val sampleIdx = monthGroups.indexOfFirst { it.yearMonthKey == sampleMonthKey }
                val sampleTopPad = if (sampleIdx > 0) topGapPx else 0
                val sampleBottomPad = if (sampleMonthKey in expandedMonthKeys) {
                    expandedHeaderBottomGapPx
                } else {
                    0
                }
                (sampleHeader.size - sampleTopPad - sampleBottomPad).coerceAtLeast(1)
            } else {
                fallbackHeaderBaseHeightPx
            }
        }
    }

    val measuredEntryHeightPx = visibleItems
        .firstOrNull { it.key is Long }
        ?.size
        ?.coerceAtLeast(1)
        ?: fallbackEntryHeightPx
    val measuredCollapseHeightPx = collapseBtnInfo?.size?.coerceAtLeast(1) ?: fallbackCollapseHeightPx

    val nextExpandedMonths = expandedMonthKeys - group.yearMonthKey
    val postCollapseHeights = ArrayList<Int>(monthGroups.size)
    var anchorNewIndex = 0
    for (i in monthGroups.indices) {
        val g = monthGroups[i]
        val headerKey = "month_header_${g.yearMonthKey}"
        if (headerKey == anchorItemKey) {
            anchorNewIndex = postCollapseHeights.size
            break
        }
        val gExpanded = g.yearMonthKey in nextExpandedMonths
        val headerTopPad = if (i == 0) 0 else topGapPx
        val headerBottomPad = if (gExpanded) expandedHeaderBottomGapPx else 0
        postCollapseHeights.add(measuredHeaderBaseHeightPx + headerTopPad + headerBottomPad)

        if (gExpanded) {
            repeat(g.entries.size) {
                postCollapseHeights.add(measuredEntryHeightPx)
            }
            postCollapseHeights.add(measuredCollapseHeightPx)
        }
    }

    var targetIndex = anchorNewIndex
    var targetScrollOffsetPx = 0
    var topClampShiftPx = 0
    if (desiredOffsetPx <= 0) {
        targetScrollOffsetPx = (-desiredOffsetPx).coerceAtLeast(0)
    } else {
        var remaining = desiredOffsetPx
        var idx = anchorNewIndex - 1
        while (idx >= 0 && remaining > 0) {
            val itemHeight = postCollapseHeights[idx]
            if (itemHeight >= remaining) {
                targetIndex = idx
                targetScrollOffsetPx = itemHeight - remaining
                remaining = 0
            } else {
                remaining -= itemHeight
                targetIndex = idx
                targetScrollOffsetPx = 0
                idx--
            }
        }
        if (nextGroup != null && remaining > 0) {
            topClampShiftPx = remaining
        }
    }

    return PendingMonthCollapseAnchor(
        nonce = nonce,
        collapsedMonthKey = group.yearMonthKey,
        collapsedGroupIndex = groupIndex,
        anchorItemKey = anchorItemKey,
        desiredOffsetPx = desiredOffsetPx,
        targetIndex = targetIndex,
        targetScrollOffsetPx = targetScrollOffsetPx,
        topClampShiftPx = topClampShiftPx
    )
}

@Composable
fun HistoryScreen(
    uiState: HistoryUiState,
    onTabSelect: (HistoryTab) -> Unit,
    onToggleMonthExpand: (String) -> Unit,
    onToggleExpand: (Long) -> Unit,
    onMenuExpandedChange: (Boolean) -> Unit,
    onEnterEditMode: () -> Unit,
    onFinishEditing: () -> Unit,
    onRequestDeleteEntry: (Long) -> Unit,
    onDontAskDeleteAgainChange: (Boolean) -> Unit,
    onConfirmDeleteEntry: () -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onRequestDeleteMonth: (String) -> Unit,
    onConfirmDeleteMonth: () -> Unit,
    onDismissDeleteMonthDialog: () -> Unit,
    onTrendsRangeModeSelect: (TrendsRangeMode) -> Unit,
    onTrendsAmountTextChange: (String) -> Unit,
    onTrendsAmountStep: (Int) -> Unit,
    onOpenTrendsDatePicker: (TrendsDatePickerTarget) -> Unit,
    onTrendsDateSelected: (TrendsDatePickerTarget, LocalDate) -> Unit,
    onDismissTrendsDatePicker: () -> Unit,
    onToggleTrendsRangeExpand: () -> Unit,
    onToggleTrendsActivityExpand: () -> Unit,
    onToggleTrendsEmotionFrequencyExpand: () -> Unit,
    onToggleTrendsUnfeltEmotionsExpand: () -> Unit,
    onOpenExportDialog: () -> Unit,
    onDismissExportDialog: () -> Unit,
    onExportFormatSelect: (ExportFileFormat) -> Unit,
    onExportUnitSelect: (ExportRangeUnit) -> Unit,
    onExportAmountTextChange: (String) -> Unit,
    onExportAmountStep: (Int) -> Unit,
    onExportFileNameChange: (String) -> Unit,
    onConfirmExport: () -> Unit,
    onRequestImport: () -> Unit,
    onConfirmImport: () -> Unit,
    onDismissImportDialog: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = HistoryTab.entries
    val selectedTabIndex = tabs.indexOf(uiState.selectedTab).coerceAtLeast(0)
    val pagerState = rememberPagerState(
        initialPage = selectedTabIndex,
        pageCount = { tabs.size }
    )
    val entriesListState = rememberLazyListState()
    val trendsListState = rememberLazyListState()
    val swirlPauseController = LocalSwirlPauseController.current
    val scrollPauseToken = remember { Any() }
    val currentSelectedTab by rememberUpdatedState(uiState.selectedTab)
    val currentOnTabSelect by rememberUpdatedState(onTabSelect)
    var hasEntriesOpened by remember {
        mutableStateOf(selectedTabIndex == HistoryTab.ENTRIES.ordinal)
    }
    var hasTrendsOpened by remember {
        mutableStateOf(selectedTabIndex == HistoryTab.TRENDS.ordinal)
    }
    val entriesEntranceState = rememberStaggeredRiseEntrance(
        maxStaggerIndex = 10,
        staggerStepMs = 35f,
        itemDurationMs = 330f,
        shouldStart = hasEntriesOpened
    )
    val trendsEntranceState = rememberStaggeredRiseEntrance(
        maxStaggerIndex = 6,
        staggerStepMs = 55f,
        itemDurationMs = 330f,
        shouldStart = hasTrendsOpened
    )

    LaunchedEffect(swirlPauseController, pagerState, entriesListState, trendsListState) {
        if (swirlPauseController != null) {
            snapshotFlow {
                pagerState.isScrollInProgress ||
                        entriesListState.isScrollInProgress ||
                        trendsListState.isScrollInProgress
            }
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

    LaunchedEffect(pagerState) {
        snapshotFlow {
            val visiblePages = pagerState.layoutInfo.visiblePagesInfo
            val entriesVisible = visiblePages.any { it.index == HistoryTab.ENTRIES.ordinal }
            val trendsVisible = visiblePages.any { it.index == HistoryTab.TRENDS.ordinal }
            entriesVisible to trendsVisible
        }
            .distinctUntilChanged()
            .collect { (entriesVisible, trendsVisible) ->
                if (entriesVisible && !hasEntriesOpened) {
                    hasEntriesOpened = true
                }
                if (trendsVisible && !hasTrendsOpened) {
                    hasTrendsOpened = true
                }
            }
    }

    LaunchedEffect(selectedTabIndex) {
        if (pagerState.currentPage != selectedTabIndex || pagerState.currentPageOffsetFraction != 0f) {
            pagerState.animateScrollToPage(selectedTabIndex)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow {
            if (pagerState.isScrollInProgress) null else pagerState.settledPage
        }
            .distinctUntilChanged()
            .filterNotNull()
            .collect { page ->
                val targetTab = tabs[page]
                if (targetTab != currentSelectedTab) {
                    currentOnTabSelect(targetTab)
                }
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
                text = "Your FeelFile",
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
                    DropdownMenuItem(
                        text = { Text(text = "Export History") },
                        onClick = onOpenExportDialog
                    )
                    DropdownMenuItem(
                        text = { Text(text = "Import History") },
                        onClick = onRequestImport
                    )
                    DropdownMenuItem(
                        text = { Text(text = "Edit History") },
                        onClick = onEnterEditMode
                    )
                }
            }
        }

        HorizontalDivider()

        HistoryTabBar(
            selectedTab = uiState.selectedTab,
            onTabSelect = onTabSelect
        )

        HorizontalDivider()

        HorizontalPager(
            state = pagerState,
            key = { page -> tabs[page].name },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            when (tabs[page]) {
                HistoryTab.ENTRIES -> {
                    val weekStartColor = Color(0xFFB8BCC2)
                    val weekEndColor = Color(0xFF0C0C0C)
                    val density = LocalDensity.current
                    val topGapPx = with(density) { 12.dp.toPx().roundToInt() }
                    val expandedHeaderBottomGapPx = with(density) { 10.dp.toPx().roundToInt() }
                    val fallbackHeaderBaseHeightPx = with(density) { 52.dp.toPx().roundToInt() }
                    val fallbackEntryHeightPx = with(density) { 100.dp.toPx().roundToInt() }
                    val fallbackCollapseHeightPx = with(density) { 48.dp.toPx().roundToInt() }
                    val expandSlidePx = with(density) { 22.dp.toPx() }
                    val collapseTuckPx = with(density) { 22.dp.toPx() }
                    val revealSlidePx = with(density) { 20.dp.toPx() }

                    var expandingMonthKey by remember { mutableStateOf<String?>(null) }
                    var expandingMonthItemCount by remember { mutableIntStateOf(0) }
                    var activeExpandNonce by remember { mutableLongStateOf(0L) }
                    var startedExpandNonce by remember { mutableLongStateOf(0L) }
                    var nextExpandNonce by remember { mutableLongStateOf(0L) }
                    val expandProgressMs = remember { Animatable(0f) }

                    var activeCollapse by remember { mutableStateOf<ActiveMonthCollapse?>(null) }
                    val collapseProgress = remember { Animatable(1f) }
                    val revealProgress = remember { Animatable(1f) }
                    val anchorClampOffsetY = remember { Animatable(0f) }

                    var pendingCollapseAnchor by remember { mutableStateOf<PendingMonthCollapseAnchor?>(null) }
                    var appliedAnchorNonce by remember { mutableLongStateOf(-1L) }
                    var nextAnchorNonce by remember { mutableLongStateOf(0L) }

                    val currentMonthGroups by rememberUpdatedState(uiState.monthGroups)
                    val currentExpandedMonthKeys by rememberUpdatedState(uiState.expandedMonthKeys)
                    val currentOnToggleMonthExpand by rememberUpdatedState(onToggleMonthExpand)

                    val activeAnchor = pendingCollapseAnchor
                    val isAnchoredMonthCollapsed = activeAnchor != null &&
                            activeAnchor.collapsedMonthKey !in uiState.expandedMonthKeys
                    val revealAnchor = activeAnchor?.takeIf { isAnchoredMonthCollapsed }

                    val monthAnimPauseToken = remember { Any() }
                    LaunchedEffect(swirlPauseController) {
                        if (swirlPauseController != null) {
                            snapshotFlow {
                                activeCollapse != null ||
                                        expandingMonthKey != null ||
                                        pendingCollapseAnchor != null
                            }
                                .distinctUntilChanged()
                                .collect { paused ->
                                    swirlPauseController.setPaused(monthAnimPauseToken, paused)
                                }
                        }
                    }

                    DisposableEffect(swirlPauseController) {
                        onDispose {
                            swirlPauseController?.setPaused(monthAnimPauseToken, false)
                        }
                    }

                    LaunchedEffect(activeExpandNonce, expandingMonthKey) {
                        val nonce = activeExpandNonce
                        val targetMonthKey = expandingMonthKey
                        if (nonce == 0L || targetMonthKey == null) return@LaunchedEffect
                        try {
                            val maxStaggerIndex = (expandingMonthItemCount - 1)
                                .coerceIn(0, MONTH_EXPAND_MAX_STAGGER_INDEX)
                            val totalDurationMs =
                                maxStaggerIndex * MONTH_EXPAND_STAGGER_STEP_MS + MONTH_EXPAND_ITEM_DURATION_MS
                            expandProgressMs.snapTo(0f)
                            startedExpandNonce = nonce
                            expandProgressMs.animateTo(
                                targetValue = totalDurationMs,
                                animationSpec = tween(
                                    durationMillis = totalDurationMs.roundToInt(),
                                    easing = LinearEasing
                                )
                            )
                        } finally {
                            if (activeExpandNonce == nonce && expandingMonthKey == targetMonthKey) {
                                expandingMonthKey = null
                            }
                        }
                    }

                    LaunchedEffect(activeCollapse) {
                        val collapse = activeCollapse ?: return@LaunchedEffect
                        var handedOffToAnchor = false
                        try {
                            collapseProgress.snapTo(1f)
                            collapseProgress.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(
                                    durationMillis = MONTH_COLLAPSE_DURATION_MS,
                                    easing = FastOutSlowInEasing
                                )
                            )
                            val groups = currentMonthGroups
                            val expanded = currentExpandedMonthKeys
                            val targetGroupIndex = groups.indexOfFirst { it.yearMonthKey == collapse.monthKey }
                            if (targetGroupIndex >= 0 && collapse.monthKey in expanded) {
                                if (collapse.useOffscreenAnchor) {
                                    nextAnchorNonce += 1L
                                    val anchor = computeMonthCollapseAnchor(
                                        entriesListState = entriesListState,
                                        monthGroups = groups,
                                        expandedMonthKeys = expanded,
                                        groupIndex = targetGroupIndex,
                                        topGapPx = topGapPx,
                                        expandedHeaderBottomGapPx = expandedHeaderBottomGapPx,
                                        fallbackHeaderBaseHeightPx = fallbackHeaderBaseHeightPx,
                                        fallbackEntryHeightPx = fallbackEntryHeightPx,
                                        fallbackCollapseHeightPx = fallbackCollapseHeightPx,
                                        nonce = nextAnchorNonce
                                    )
                                    revealProgress.snapTo(0f)
                                    anchorClampOffsetY.snapTo(anchor.topClampShiftPx.toFloat())
                                    pendingCollapseAnchor = anchor
                                    handedOffToAnchor = true
                                    currentOnToggleMonthExpand(collapse.monthKey)
                                } else {
                                    currentOnToggleMonthExpand(collapse.monthKey)
                                    snapshotFlow {
                                        collapse.monthKey !in currentExpandedMonthKeys ||
                                                currentMonthGroups.none { it.yearMonthKey == collapse.monthKey }
                                    }.first { it }
                                }
                            }
                        } finally {
                            if (!handedOffToAnchor) {
                                if (activeCollapse == collapse) {
                                    activeCollapse = null
                                }
                                withContext(NonCancellable) {
                                    collapseProgress.snapTo(1f)
                                }
                            }
                        }
                    }

                    SideEffect {
                        if (activeAnchor != null &&
                            isAnchoredMonthCollapsed &&
                            appliedAnchorNonce != activeAnchor.nonce
                        ) {
                            appliedAnchorNonce = activeAnchor.nonce
                            entriesListState.requestScrollToItem(
                                index = activeAnchor.targetIndex,
                                scrollOffset = activeAnchor.targetScrollOffsetPx
                            )
                        }
                    }

                    LaunchedEffect(activeAnchor?.nonce, isAnchoredMonthCollapsed) {
                        val anchor = activeAnchor ?: return@LaunchedEffect
                        if (!isAnchoredMonthCollapsed) return@LaunchedEffect

                        try {
                            val actualInfo = entriesListState.layoutInfo.visibleItemsInfo
                                .firstOrNull { it.key == anchor.anchorItemKey }
                            if (actualInfo != null && !entriesListState.isScrollInProgress) {
                                val delta = actualInfo.offset - anchor.desiredOffsetPx
                                val clampedAtTop = entriesListState.firstVisibleItemIndex == 0 &&
                                        entriesListState.firstVisibleItemScrollOffset == 0 &&
                                        delta < 0
                                val clampedAtBottom = !entriesListState.canScrollForward && delta > 0
                                if (abs(delta) > 1 && !clampedAtTop && !clampedAtBottom) {
                                    entriesListState.scrollBy(delta.toFloat())
                                }
                            }

                            coroutineScope {
                                launch {
                                    revealProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(durationMillis = 220)
                                    )
                                }
                                if (anchorClampOffsetY.value != 0f) {
                                    launch {
                                        anchorClampOffsetY.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                        )
                                    }
                                }
                            }
                        } finally {
                            if (pendingCollapseAnchor?.nonce == anchor.nonce) {
                                pendingCollapseAnchor = null
                            }
                            if (activeCollapse?.monthKey == anchor.collapsedMonthKey) {
                                activeCollapse = null
                            }
                            withContext(NonCancellable) {
                                collapseProgress.snapTo(1f)
                                revealProgress.snapTo(1f)
                                anchorClampOffsetY.snapTo(0f)
                            }
                        }
                    }

                    val entriesFirstAnimatedIndex = remember {
                        entriesListState.firstVisibleItemIndex
                    }

                    val itemFadeInSpec = remember { tween<Float>(durationMillis = 220) }
                    val itemFadeOutSpec = remember { tween<Float>(durationMillis = 160) }
                    val itemPlacementSpec = remember {
                        spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow,
                            visibilityThreshold = IntOffset.VisibilityThreshold
                        )
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (uiState.monthGroups.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No feels filed yet.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                state = entriesListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    top = 16.dp,
                                    end = 16.dp,
                                    bottom = if (uiState.isEditMode) 88.dp else 16.dp
                                )
                            ) {
                                var flatItemIndex = 0
                                uiState.monthGroups.forEachIndexed { groupIndex, group ->
                                    val isMonthExpanded = group.yearMonthKey in uiState.expandedMonthKeys
                                    val isMonthExpanding = expandingMonthKey == group.yearMonthKey
                                    val isMonthCollapsing = activeCollapse?.monthKey == group.yearMonthKey
                                    val revealModifier = when {
                                        revealAnchor == null -> Modifier
                                        groupIndex <= revealAnchor.collapsedGroupIndex -> Modifier.graphicsLayer {
                                            val p = revealProgress.value
                                            alpha = p
                                            translationY = -(1f - p) * revealSlidePx
                                        }
                                        revealAnchor.topClampShiftPx > 0 -> Modifier.graphicsLayer {
                                            translationY = anchorClampOffsetY.value
                                        }
                                        else -> Modifier
                                    }
                                    val collapsingItemModifier = Modifier.graphicsLayer {
                                        val p = collapseProgress.value
                                        alpha = p
                                        translationY = -(1f - p) * collapseTuckPx
                                        scaleY = 0.92f + 0.08f * p
                                        transformOrigin = TransformOrigin(0.5f, 0f)
                                    }
                                    fun monthItemTransitionModifier(itemIndexInMonth: Int): Modifier = when {
                                        isMonthCollapsing -> collapsingItemModifier
                                        isMonthExpanding -> {
                                            val delayMs = itemIndexInMonth
                                                .coerceAtMost(MONTH_EXPAND_MAX_STAGGER_INDEX) *
                                                    MONTH_EXPAND_STAGGER_STEP_MS
                                            Modifier.graphicsLayer {
                                                val elapsedMs = if (startedExpandNonce == activeExpandNonce) {
                                                    expandProgressMs.value
                                                } else {
                                                    0f
                                                }
                                                val raw = ((elapsedMs - delayMs) / MONTH_EXPAND_ITEM_DURATION_MS)
                                                    .coerceIn(0f, 1f)
                                                val eased = FastOutSlowInEasing.transform(raw)
                                                alpha = eased
                                                translationY = -(1f - eased) * expandSlidePx
                                                scaleY = 0.92f + 0.08f * eased
                                                transformOrigin = TransformOrigin(0.5f, 0f)
                                            }
                                        }
                                        else -> revealModifier
                                    }

                                    val headerFlatIndex = flatItemIndex++
                                    item(
                                        key = "month_header_${group.yearMonthKey}",
                                        contentType = "history_month_header"
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .zIndex(1f)
                                                .animateItem(
                                                    fadeInSpec = itemFadeInSpec,
                                                    placementSpec = itemPlacementSpec,
                                                    fadeOutSpec = itemFadeOutSpec
                                                )
                                                .then(revealModifier)
                                                .staggeredRiseEntrance(
                                                    state = entriesEntranceState,
                                                    staggerIndex = headerFlatIndex - entriesFirstAnimatedIndex
                                                )
                                                .fillMaxWidth()
                                                .padding(
                                                    top = if (groupIndex == 0) 0.dp else 12.dp,
                                                    bottom = if (isMonthExpanded) 10.dp else 0.dp
                                                ),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            HistoryMonthHeaderCard(
                                                headerLabel = group.headerLabel,
                                                entryCount = group.entries.size,
                                                isExpanded = isMonthExpanded && !isMonthCollapsing,
                                                onClick = {
                                                    if (activeCollapse != null || pendingCollapseAnchor != null) {
                                                        return@HistoryMonthHeaderCard
                                                    }
                                                    if (isMonthExpanded) {
                                                        if (expandingMonthKey == group.yearMonthKey) {
                                                            expandingMonthKey = null
                                                        }
                                                        activeCollapse = ActiveMonthCollapse(
                                                            monthKey = group.yearMonthKey,
                                                            useOffscreenAnchor = false
                                                        )
                                                    } else {
                                                        nextExpandNonce += 1L
                                                        expandingMonthKey = group.yearMonthKey
                                                        expandingMonthItemCount = group.entries.size + 1
                                                        activeExpandNonce = nextExpandNonce
                                                        onToggleMonthExpand(group.yearMonthKey)
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )

                                            AnimatedVisibility(
                                                visible = uiState.isEditMode,
                                                enter = expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
                                                exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut()
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    FilledIconButton(
                                                        onClick = { onRequestDeleteMonth(group.yearMonthKey) },
                                                        colors = IconButtonDefaults.filledIconButtonColors(
                                                            containerColor = Color(0xFFD32F2F),
                                                            contentColor = Color.White
                                                        ),
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .semantics {
                                                                contentDescription = "Delete all entries in ${group.headerLabel}"
                                                            }
                                                    ) {
                                                        Text(
                                                            text = "✕",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (isMonthExpanded) {
                                        val entriesStartFlatIndex = flatItemIndex
                                        flatItemIndex += group.entries.size
                                        val lastEntryIndex = group.entries.lastIndex
                                        itemsIndexed(
                                            items = group.entries,
                                            key = { _, entry -> entry.id },
                                            contentType = { _, _ -> "history_entry" }
                                        ) { entryIndex, entry ->
                                            val isExpanded = entry.id in uiState.expandedEntryIds
                                            val connectsToNext =
                                                entry.weekConnector == WeekConnectorPosition.START ||
                                                        entry.weekConnector == WeekConnectorPosition.MIDDLE
                                            val isLastInMonth = entryIndex == lastEntryIndex
                                            val bottomPadding = when {
                                                isLastInMonth -> 8.dp
                                                connectsToNext -> 8.dp
                                                else -> 14.dp
                                            }
                                            val headerHeightPx = remember(entry.id) { mutableIntStateOf(0) }
                                            val onHeaderHeightMeasured = remember(entry.id) {
                                                { measuredHeight: Int ->
                                                    headerHeightPx.intValue = measuredHeight
                                                }
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .animateItem(
                                                        fadeInSpec = if (isMonthExpanding) null else itemFadeInSpec,
                                                        placementSpec = itemPlacementSpec,
                                                        fadeOutSpec = if (isMonthCollapsing) null else itemFadeOutSpec
                                                    )
                                                    .then(monthItemTransitionModifier(entryIndex))
                                                    .staggeredRiseEntrance(
                                                        state = entriesEntranceState,
                                                        staggerIndex = entriesStartFlatIndex + entryIndex - entriesFirstAnimatedIndex
                                                    )
                                                    .fillMaxWidth()
                                                    .drawBehind {
                                                        val railX = 7.dp.toPx()
                                                        val strokeWidth = 2.dp.toPx()
                                                        val dotRadius = 3.5.dp.toPx()
                                                        val bottomPadPx = bottomPadding.toPx()
                                                        val cardContentHeight =
                                                            (size.height - bottomPadPx).coerceAtLeast(dotRadius * 2f)
                                                        val measuredHeaderHeight = headerHeightPx.intValue
                                                        val anchorY = if (measuredHeaderHeight > 0) {
                                                            (measuredHeaderHeight / 2f).coerceIn(
                                                                dotRadius,
                                                                cardContentHeight - dotRadius
                                                            )
                                                        } else {
                                                            (cardContentHeight / 2f).coerceAtLeast(dotRadius)
                                                        }
                                                        val entryWeekLineColor = lerp(
                                                            weekStartColor,
                                                            weekEndColor,
                                                            entry.weekProgress
                                                        )
                                                        val entryWeekDotColor = lerp(
                                                            entryWeekLineColor,
                                                            Color.Black,
                                                            0.12f
                                                        )

                                                        when (entry.weekConnector) {
                                                            WeekConnectorPosition.START -> {
                                                                drawLine(
                                                                    color = entryWeekLineColor,
                                                                    start = Offset(railX, anchorY),
                                                                    end = Offset(railX, size.height),
                                                                    strokeWidth = strokeWidth,
                                                                    cap = StrokeCap.Butt
                                                                )
                                                            }
                                                            WeekConnectorPosition.MIDDLE -> {
                                                                drawLine(
                                                                    color = entryWeekLineColor,
                                                                    start = Offset(railX, 0f),
                                                                    end = Offset(railX, size.height),
                                                                    strokeWidth = strokeWidth,
                                                                    cap = StrokeCap.Butt
                                                                )
                                                            }
                                                            WeekConnectorPosition.END -> {
                                                                drawLine(
                                                                    color = entryWeekLineColor,
                                                                    start = Offset(railX, 0f),
                                                                    end = Offset(railX, anchorY),
                                                                    strokeWidth = strokeWidth,
                                                                    cap = StrokeCap.Butt
                                                                )
                                                            }
                                                            WeekConnectorPosition.STANDALONE -> Unit
                                                        }

                                                        drawCircle(
                                                            color = entryWeekDotColor,
                                                            radius = dotRadius,
                                                            center = Offset(railX, anchorY)
                                                        )
                                                    }
                                                    .padding(start = 18.dp, bottom = bottomPadding),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                HistoryEntryCard(
                                                    entry = entry,
                                                    isExpanded = isExpanded,
                                                    onToggleExpand = onToggleExpand,
                                                    onHeaderHeightMeasured = onHeaderHeightMeasured,
                                                    modifier = Modifier.weight(1f)
                                                )

                                                AnimatedVisibility(
                                                    visible = uiState.isEditMode,
                                                    enter = expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
                                                    exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut()
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        FilledIconButton(
                                                            onClick = { onRequestDeleteEntry(entry.id) },
                                                            colors = IconButtonDefaults.filledIconButtonColors(
                                                                containerColor = Color(0xFFD32F2F),
                                                                contentColor = Color.White
                                                            ),
                                                            modifier = Modifier
                                                                .size(36.dp)
                                                                .semantics {
                                                                    contentDescription = "Delete entry ${entry.formattedDateTime}"
                                                                }
                                                        ) {
                                                            Text(
                                                                text = "✕",
                                                                style = MaterialTheme.typography.labelLarge,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        val collapseFlatIndex = flatItemIndex++
                                        item(
                                            key = "month_collapse_${group.yearMonthKey}",
                                            contentType = "history_month_collapse"
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .animateItem(
                                                        fadeInSpec = if (isMonthExpanding) null else itemFadeInSpec,
                                                        placementSpec = itemPlacementSpec,
                                                        fadeOutSpec = if (isMonthCollapsing) null else itemFadeOutSpec
                                                    )
                                                    .then(monthItemTransitionModifier(group.entries.size))
                                                    .staggeredRiseEntrance(
                                                        state = entriesEntranceState,
                                                        staggerIndex = collapseFlatIndex - entriesFirstAnimatedIndex
                                                    )
                                                    .fillMaxWidth()
                                                    .padding(bottom = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                HistoryMonthCollapseButton(
                                                    headerLabel = group.headerLabel,
                                                    onClick = {
                                                        if (activeCollapse != null || pendingCollapseAnchor != null) {
                                                            return@HistoryMonthCollapseButton
                                                        }
                                                        if (expandingMonthKey == group.yearMonthKey) {
                                                            expandingMonthKey = null
                                                        }
                                                        val headerKey = "month_header_${group.yearMonthKey}"
                                                        val headerInfo = entriesListState.layoutInfo.visibleItemsInfo
                                                            .firstOrNull { it.key == headerKey }
                                                        val isHeaderAnchored = headerInfo != null &&
                                                                headerInfo.index >= entriesListState.firstVisibleItemIndex

                                                        activeCollapse = ActiveMonthCollapse(
                                                            monthKey = group.yearMonthKey,
                                                            useOffscreenAnchor = !isHeaderAnchored
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.isEditMode,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 20.dp)
                        ) {
                            ExtendedFloatingActionButton(
                                onClick = onFinishEditing
                            ) {
                                Text(text = "Finished Editing")
                            }
                        }

                        ScrollToTopButton(
                            listState = entriesListState,
                            minItemIndex = 3,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(
                                    end = 16.dp,
                                    bottom = if (uiState.isEditMode) 84.dp else 20.dp
                                )
                        )
                    }
                }

                HistoryTab.TRENDS -> {
                    HistoryTrendsContent(
                        entranceState = trendsEntranceState,
                        listState = trendsListState,
                        rangeMode = uiState.trendsRangeMode,
                        amountText = uiState.trendsAmountText,
                        startDate = uiState.trendsStartDate,
                        endDate = uiState.trendsEndDate,
                        errorMessage = uiState.trendsErrorMessage,
                        trendsData = uiState.trendsData,
                        isRangeExpanded = uiState.isTrendsRangeExpanded,
                        isActivityExpanded = uiState.isTrendsActivityExpanded,
                        isEmotionFrequencyExpanded = uiState.isTrendsEmotionFrequencyExpanded,
                        isUnfeltEmotionsExpanded = uiState.isTrendsUnfeltEmotionsExpanded,
                        onRangeModeSelect = onTrendsRangeModeSelect,
                        onAmountTextChange = onTrendsAmountTextChange,
                        onAmountStep = onTrendsAmountStep,
                        onOpenDatePicker = onOpenTrendsDatePicker,
                        onToggleRangeExpand = onToggleTrendsRangeExpand,
                        onToggleActivityExpand = onToggleTrendsActivityExpand,
                        onToggleEmotionFrequencyExpand = onToggleTrendsEmotionFrequencyExpand,
                        onToggleUnfeltEmotionsExpand = onToggleTrendsUnfeltEmotionsExpand
                    )
                }
            }
        }
    }

    uiState.activeTrendsDatePicker?.let { pickerTarget ->
        val initialDate = when (pickerTarget) {
            TrendsDatePickerTarget.START -> uiState.trendsStartDate
            TrendsDatePickerTarget.END -> uiState.trendsEndDate
        }
        TrendsDatePickerDialog(
            target = pickerTarget,
            initialDate = initialDate,
            onDateSelected = { selectedDate ->
                onTrendsDateSelected(pickerTarget, selectedDate)
            },
            onDismiss = onDismissTrendsDatePicker
        )
    }

    if (uiState.isExportDialogVisible) {
        ExportHistoryDialog(
            format = uiState.exportFormat,
            unit = uiState.exportUnit,
            amountText = uiState.exportAmountText,
            fileName = uiState.exportFileName,
            errorMessage = uiState.exportErrorMessage,
            isExporting = uiState.isExporting,
            onFormatSelect = onExportFormatSelect,
            onUnitSelect = onExportUnitSelect,
            onAmountTextChange = onExportAmountTextChange,
            onAmountStep = onExportAmountStep,
            onFileNameChange = onExportFileNameChange,
            onConfirmExport = onConfirmExport,
            onDismiss = onDismissExportDialog
        )
    }

    uiState.pendingImportPreview?.let { importPreview ->
        ImportHistoryConfirmationDialog(
            preview = importPreview,
            isImporting = uiState.isImporting,
            onConfirmImport = onConfirmImport,
            onDismiss = onDismissImportDialog
        )
    }

    uiState.pendingDeleteEntry?.let { entryToDelete ->
        DeleteEntryConfirmationDialog(
            entryDateTime = entryToDelete.formattedDateTime,
            dontAskAgainChecked = uiState.dontAskDeleteAgainChecked,
            onDontAskAgainChange = onDontAskDeleteAgainChange,
            onConfirmDelete = onConfirmDeleteEntry,
            onDismiss = onDismissDeleteDialog
        )
    }

    uiState.pendingDeleteMonth?.let { monthToDelete ->
        DeleteMonthConfirmationDialog(
            monthLabel = monthToDelete.headerLabel,
            entryCount = monthToDelete.entries.size,
            onConfirmDelete = onConfirmDeleteMonth,
            onDismiss = onDismissDeleteMonthDialog
        )
    }
}

@Composable
fun HistoryStatusDialog(
    status: HistoryStatusDialogState,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = status.title)
        },
        text = {
            Text(
                text = status.message,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Dismiss")
            }
        }
    )
}

@Composable
private fun ImportHistoryConfirmationDialog(
    preview: HistoryImportPreview,
    isImporting: Boolean,
    onConfirmImport: () -> Unit,
    onDismiss: () -> Unit
) {
    val foundWord = if (preview.totalFound == 1) "entry" else "entries"
    val newWord = if (preview.newEntriesCount == 1) "new entry" else "new entries"
    val dupWord = if (preview.duplicateCount == 1) "duplicate" else "duplicates"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Import History")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Found ${preview.totalFound} $foundWord (${preview.dateSpan}).",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )

                if (preview.newEntriesCount > 0) {
                    val summary = if (preview.duplicateCount > 0) {
                        "${preview.newEntriesCount} $newWord will be added and ${preview.duplicateCount} $dupWord will be skipped."
                    } else {
                        "${preview.newEntriesCount} $newWord will be added to your FeelFile."
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Text(
                        text = "All entries in this file are already in your FeelFile.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (preview.newCustomEmotionsCount > 0) {
                    val customWord = if (preview.newCustomEmotionsCount == 1) {
                        "custom feeling"
                    } else {
                        "custom feelings"
                    }
                    Text(
                        text = "${preview.newCustomEmotionsCount} new $customWord will also be restored.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (preview.skippedEntryCount > 0) {
                    val skippedWord = if (preview.skippedEntryCount == 1) "entry" else "entries"
                    Text(
                        text = "${preview.skippedEntryCount} unreadable $skippedWord will be ignored.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (preview.isLegacyFormat) {
                    Text(
                        text = "Legacy HTML export detected. Timestamps will be imported to the nearest minute.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "Existing entries will not be overwritten or deleted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            val hasAnythingToImport = preview.newEntriesCount > 0 || preview.newCustomEmotionsCount > 0
            if (hasAnythingToImport) {
                Button(
                    onClick = onConfirmImport,
                    enabled = !isImporting
                ) {
                    Text(
                        text = when {
                            isImporting -> "Importing..."
                            preview.newEntriesCount > 0 -> "Import ${preview.newEntriesCount}"
                            else -> "Import"
                        }
                    )
                }
            }
        },
        dismissButton = {
            val hasAnythingToImport = preview.newEntriesCount > 0 || preview.newCustomEmotionsCount > 0
            TextButton(
                onClick = onDismiss,
                enabled = !isImporting
            ) {
                Text(text = if (hasAnythingToImport) "Cancel" else "Close")
            }
        }
    )
}

@Composable
private fun DeleteMonthConfirmationDialog(
    monthLabel: String,
    entryCount: Int,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val countPhrase = if (entryCount == 1) {
        "the 1 entry"
    } else {
        "all $entryCount entries"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Delete Entire Month?")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "You are about to permanently delete $countPhrase from $monthLabel.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "This will erase the entire month from your FeelFile history and cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD32F2F),
                    contentColor = Color.White
                )
            ) {
                Text(text = "Delete Month")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        }
    )
}

@Composable
private fun DeleteEntryConfirmationDialog(
    entryDateTime: String,
    dontAskAgainChecked: Boolean,
    onDontAskAgainChange: (Boolean) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Delete Entry")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Are you sure you want to delete the entry from $entryDateTime?",
                    style = MaterialTheme.typography.bodyMedium
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDontAskAgainChange(!dontAskAgainChecked) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = dontAskAgainChecked,
                        onCheckedChange = onDontAskAgainChange
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Don't ask again",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD32F2F),
                    contentColor = Color.White
                )
            ) {
                Text(text = "Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        }
    )
}

@Composable
private fun HistoryTabBar(
    selectedTab: HistoryTab,
    onTabSelect: (HistoryTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxWidth()) {
        HistoryTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clickable(role = Role.Tab) { onTabSelect(tab) }
                    .semantics {
                        selected = isSelected
                        role = Role.Tab
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(0.55f)
                            .height(3.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                            )
                    )
                }
            }
        }
    }
}

private data class CategoryVisualColors(
    val badgeBackground: Color,
    val badgeContent: Color,
    val barFill: Color
)

@Composable
private fun categoryVisualColors(category: EmotionCategory): CategoryVisualColors {
    val darkTheme = isSystemInDarkTheme()
    return when (category) {
        EmotionCategory.POSITIVE -> if (darkTheme) {
            CategoryVisualColors(
                badgeBackground = Color(0xFF1A3B28),
                badgeContent = Color(0xFF7AD99E),
                barFill = Color(0xFF4FBF7E)
            )
        } else {
            CategoryVisualColors(
                badgeBackground = Color(0xFFE7F6EC),
                badgeContent = Color(0xFF1B6B3A),
                barFill = Color(0xFF1B6B3A)
            )
        }
        EmotionCategory.NEUTRAL -> if (darkTheme) {
            CategoryVisualColors(
                badgeBackground = Color(0xFF1F2F42),
                badgeContent = Color(0xFF8CB4E0),
                barFill = Color(0xFF6395CC)
            )
        } else {
            CategoryVisualColors(
                badgeBackground = Color(0xFFEBF1F8),
                badgeContent = Color(0xFF345275),
                barFill = Color(0xFF345275)
            )
        }
        EmotionCategory.NEGATIVE -> if (darkTheme) {
            CategoryVisualColors(
                badgeBackground = Color(0xFF421F23),
                badgeContent = Color(0xFFF08E92),
                barFill = Color(0xFFD96B70)
            )
        } else {
            CategoryVisualColors(
                badgeBackground = Color(0xFFFDECEC),
                badgeContent = Color(0xFF9C2B2B),
                barFill = Color(0xFF9C2B2B)
            )
        }
    }
}

private enum class LazyCardSlicePosition {
    SINGLE,
    TOP,
    MIDDLE,
    BOTTOM
}

@Composable
private fun LazyCardSlice(
    position: LazyCardSlicePosition,
    cardColors: androidx.compose.material3.CardColors,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val cornerRadius = 12.dp
    val shape = when (position) {
        LazyCardSlicePosition.SINGLE -> RoundedCornerShape(cornerRadius)
        LazyCardSlicePosition.TOP -> RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)
        LazyCardSlicePosition.MIDDLE -> RectangleShape
        LazyCardSlicePosition.BOTTOM -> RoundedCornerShape(bottomStart = cornerRadius, bottomEnd = cornerRadius)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardColors.containerColor)
            .drawWithContent {
                drawContent()
                val strokeWidth = 1.dp.toPx()
                val halfStroke = strokeWidth / 2f
                val cornerPx = cornerRadius.toPx()
                val arcR = (cornerPx - halfStroke).coerceAtLeast(0f)
                val r = halfStroke + arcR

                when (position) {
                    LazyCardSlicePosition.SINGLE -> {
                        drawRoundRect(
                            color = borderColor,
                            topLeft = Offset(halfStroke, halfStroke),
                            size = Size(
                                width = (size.width - strokeWidth).coerceAtLeast(0f),
                                height = (size.height - strokeWidth).coerceAtLeast(0f)
                            ),
                            cornerRadius = CornerRadius(arcR, arcR),
                            style = Stroke(width = strokeWidth)
                        )
                    }

                    LazyCardSlicePosition.TOP -> {
                        val path = Path().apply {
                            moveTo(halfStroke, size.height)
                            lineTo(halfStroke, r)
                            arcTo(
                                rect = Rect(
                                    left = halfStroke,
                                    top = halfStroke,
                                    right = halfStroke + 2f * arcR,
                                    bottom = halfStroke + 2f * arcR
                                ),
                                startAngleDegrees = 180f,
                                sweepAngleDegrees = 90f,
                                forceMoveTo = false
                            )
                            lineTo(size.width - r, halfStroke)
                            arcTo(
                                rect = Rect(
                                    left = size.width - halfStroke - 2f * arcR,
                                    top = halfStroke,
                                    right = size.width - halfStroke,
                                    bottom = halfStroke + 2f * arcR
                                ),
                                startAngleDegrees = 270f,
                                sweepAngleDegrees = 90f,
                                forceMoveTo = false
                            )
                            lineTo(size.width - halfStroke, size.height)
                        }
                        drawPath(path = path, color = borderColor, style = Stroke(width = strokeWidth))
                    }

                    LazyCardSlicePosition.MIDDLE -> {
                        drawLine(
                            color = borderColor,
                            start = Offset(halfStroke, 0f),
                            end = Offset(halfStroke, size.height),
                            strokeWidth = strokeWidth
                        )
                        drawLine(
                            color = borderColor,
                            start = Offset(size.width - halfStroke, 0f),
                            end = Offset(size.width - halfStroke, size.height),
                            strokeWidth = strokeWidth
                        )
                    }

                    LazyCardSlicePosition.BOTTOM -> {
                        val path = Path().apply {
                            moveTo(halfStroke, 0f)
                            lineTo(halfStroke, size.height - r)
                            arcTo(
                                rect = Rect(
                                    left = halfStroke,
                                    top = size.height - halfStroke - 2f * arcR,
                                    right = halfStroke + 2f * arcR,
                                    bottom = size.height - halfStroke
                                ),
                                startAngleDegrees = 180f,
                                sweepAngleDegrees = -90f,
                                forceMoveTo = false
                            )
                            lineTo(size.width - r, size.height - halfStroke)
                            arcTo(
                                rect = Rect(
                                    left = size.width - halfStroke - 2f * arcR,
                                    top = size.height - halfStroke - 2f * arcR,
                                    right = size.width - halfStroke,
                                    bottom = size.height - halfStroke
                                ),
                                startAngleDegrees = 90f,
                                sweepAngleDegrees = -90f,
                                forceMoveTo = false
                            )
                            lineTo(size.width - halfStroke, 0f)
                        }
                        drawPath(path = path, color = borderColor, style = Stroke(width = strokeWidth))
                    }
                }
            }
    ) {
        CompositionLocalProvider(LocalContentColor provides cardColors.contentColor) {
            content()
        }
    }
}

@Composable
private fun HistoryTrendsContent(
    entranceState: StaggeredRiseEntranceState,
    listState: LazyListState,
    rangeMode: TrendsRangeMode,
    amountText: String,
    startDate: LocalDate,
    endDate: LocalDate,
    errorMessage: String?,
    trendsData: HistoryTrendsData?,
    isRangeExpanded: Boolean,
    isActivityExpanded: Boolean,
    isEmotionFrequencyExpanded: Boolean,
    isUnfeltEmotionsExpanded: Boolean,
    onRangeModeSelect: (TrendsRangeMode) -> Unit,
    onAmountTextChange: (String) -> Unit,
    onAmountStep: (Int) -> Unit,
    onOpenDatePicker: (TrendsDatePickerTarget) -> Unit,
    onToggleRangeExpand: () -> Unit,
    onToggleActivityExpand: () -> Unit,
    onToggleEmotionFrequencyExpand: () -> Unit,
    onToggleUnfeltEmotionsExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardColors = FeelFileCardDefaults.outlinedCardColors()
    val itemFadeInSpec = remember { tween<Float>(durationMillis = 220) }
    val itemFadeOutSpec = remember { tween<Float>(durationMillis = 160) }
    val itemPlacementSpec = remember {
        spring(
            stiffness = Spring.StiffnessMediumLow,
            visibilityThreshold = IntOffset.VisibilityThreshold
        )
    }
    val activityCount = trendsData?.activityBreakdown?.size ?: 0
    val activityVisibleItemCount = if (activityCount > 0) {
        1 + if (isActivityExpanded) activityCount else 0
    } else {
        0
    }
    val freqCount = trendsData?.emotionFrequencies?.size ?: 0
    val freqVisibleItemCount = if (freqCount > 0) {
        1 + if (isEmotionFrequencyExpanded) freqCount else 0
    } else {
        0
    }
    val unfeltRows = remember(trendsData?.unfeltEmotions) {
        trendsData?.unfeltEmotions?.chunked(UNFELT_GRID_COLUMNS).orEmpty()
    }
    val hasMoodChanges = trendsData?.moodChangesTimeline?.isNotEmpty() == true
    val moodChangesItemCount = if (hasMoodChanges) 1 else 0
    val activityGroupIndex = 3 + moodChangesItemCount
    val freqGroupIndex = activityGroupIndex + if (activityCount > 0) 1 else 0
    val unfeltGroupIndex = freqGroupIndex + if (freqCount > 0) 1 else 0
    val firstAnimatedGroupIndex = remember {
        val firstVisibleItem = listState.firstVisibleItemIndex
        val activityStartItem = 3 + moodChangesItemCount
        val freqStartItem = activityStartItem + activityVisibleItemCount
        when {
            firstVisibleItem < activityStartItem -> firstVisibleItem
            activityVisibleItemCount > 0 && firstVisibleItem < freqStartItem -> activityGroupIndex
            freqVisibleItemCount > 0 && firstVisibleItem < freqStartItem + freqVisibleItemCount -> freqGroupIndex
            else -> unfeltGroupIndex
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp)
        ) {
            item(key = "trends_range_selector", contentType = "trends_range") {
            TrendsRangeSelectorCard(
                rangeMode = rangeMode,
                amountText = amountText,
                startDate = startDate,
                endDate = endDate,
                errorMessage = errorMessage,
                isExpanded = isRangeExpanded,
                onToggleExpand = onToggleRangeExpand,
                onRangeModeSelect = onRangeModeSelect,
                onAmountTextChange = onAmountTextChange,
                onAmountStep = onAmountStep,
                onOpenDatePicker = onOpenDatePicker,
                cardColors = FeelFileCardDefaults.accentOutlinedCardColors(),
                modifier = Modifier.staggeredRiseEntrance(entranceState, -firstAnimatedGroupIndex)
            )
        }

        if (trendsData != null) {
            if (trendsData.totalEntries == 0) {
                val emptyText = if (rangeMode == TrendsRangeMode.RANGE) {
                    "No entries found for ${trendsData.rangeLabel}."
                } else {
                    "No entries found in the ${trendsData.rangeLabel.lowercase(Locale.US)}."
                }
                item(key = "trends_empty", contentType = "trends_empty") {
                    OutlinedCard(
                        colors = cardColors,
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = itemFadeInSpec,
                                placementSpec = itemPlacementSpec,
                                fadeOutSpec = itemFadeOutSpec
                            )
                            .staggeredRiseEntrance(entranceState, 1 - firstAnimatedGroupIndex)
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Text(
                            text = emptyText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                item(key = "trends_overview", contentType = "trends_overview") {
                    TrendsOverviewCard(
                        trendsData = trendsData,
                        cardColors = cardColors,
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = itemFadeInSpec,
                                placementSpec = itemPlacementSpec,
                                fadeOutSpec = itemFadeOutSpec
                            )
                            .staggeredRiseEntrance(entranceState, 1 - firstAnimatedGroupIndex)
                            .padding(top = 12.dp)
                    )
                }

                item(key = "trends_mood_balance", contentType = "trends_mood_balance") {
                    TrendsMoodBalanceCard(
                        trendsData = trendsData,
                        cardColors = cardColors,
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = itemFadeInSpec,
                                placementSpec = itemPlacementSpec,
                                fadeOutSpec = itemFadeOutSpec
                            )
                            .staggeredRiseEntrance(entranceState, 2 - firstAnimatedGroupIndex)
                            .padding(top = 12.dp)
                    )
                }

                if (trendsData.moodChangesTimeline.isNotEmpty()) {
                    item(key = "trends_mood_changes", contentType = "trends_mood_changes") {
                        TrendsMoodChangesCard(
                            timeline = trendsData.moodChangesTimeline,
                            cardColors = cardColors,
                            modifier = Modifier
                                .animateItem(
                                    fadeInSpec = itemFadeInSpec,
                                    placementSpec = itemPlacementSpec,
                                    fadeOutSpec = itemFadeOutSpec
                                )
                                .staggeredRiseEntrance(entranceState, 3 - firstAnimatedGroupIndex)
                                .padding(top = 12.dp)
                        )
                    }
                }

                if (trendsData.activityBreakdown.isNotEmpty()) {
                    val activitySliceEntrance = Modifier.staggeredRiseEntrance(
                        state = entranceState,
                        staggerIndex = activityGroupIndex - firstAnimatedGroupIndex,
                        animateVerticalScale = false
                    )
                    val activityUnitCount = trendsData.activityBreakdown.size
                    val activityCountLabel = when (trendsData.activityGranularity) {
                        TrendsActivityGranularity.WEEKLY -> {
                            if (activityUnitCount == 1) "1 week" else "$activityUnitCount weeks"
                        }
                        TrendsActivityGranularity.MONTHLY -> {
                            if (activityUnitCount == 1) "1 month" else "$activityUnitCount months"
                        }
                    }
                    item(
                        key = "trends_activity_breakdown_header",
                        contentType = "trends_section_header"
                    ) {
                        LazyCardSlice(
                            position = if (isActivityExpanded) {
                                LazyCardSlicePosition.TOP
                            } else {
                                LazyCardSlicePosition.SINGLE
                            },
                            cardColors = cardColors,
                            modifier = Modifier
                                .animateItem(
                                    fadeInSpec = itemFadeInSpec,
                                    placementSpec = itemPlacementSpec,
                                    fadeOutSpec = itemFadeOutSpec
                                )
                                .then(activitySliceEntrance)
                                .padding(top = 12.dp)
                        ) {
                            TrendsCollapsibleSectionHeader(
                                title = trendsData.activityGranularity.sectionTitle,
                                countLabel = activityCountLabel,
                                isExpanded = isActivityExpanded,
                                onClick = onToggleActivityExpand
                            )
                        }
                    }

                    if (isActivityExpanded) {
                        val lastActivityIndex = trendsData.activityBreakdown.lastIndex
                        itemsIndexed(
                            items = trendsData.activityBreakdown,
                            key = { _, item -> "activity_${trendsData.activityGranularity.name}_${item.periodKey}" },
                            contentType = { _, _ -> "trends_activity_row" }
                        ) { index, period ->
                            val isLast = index == lastActivityIndex
                            LazyCardSlice(
                                position = if (isLast) {
                                    LazyCardSlicePosition.BOTTOM
                                } else {
                                    LazyCardSlicePosition.MIDDLE
                                },
                                cardColors = cardColors,
                                modifier = Modifier
                                    .animateItem(
                                        fadeInSpec = itemFadeInSpec,
                                        placementSpec = itemPlacementSpec,
                                        fadeOutSpec = itemFadeOutSpec
                                    )
                                    .then(activitySliceEntrance)
                            ) {
                                TrendsActivityBreakdownRow(
                                    period = period,
                                    isLast = isLast
                                )
                            }
                        }
                    }
                }

                if (trendsData.emotionFrequencies.isNotEmpty()) {
                    val freqSliceEntrance = Modifier.staggeredRiseEntrance(
                        state = entranceState,
                        staggerIndex = freqGroupIndex - firstAnimatedGroupIndex,
                        animateVerticalScale = false
                    )
                    val emotionCount = trendsData.emotionFrequencies.size
                    val emotionCountLabel = if (emotionCount == 1) {
                        "1 emotion"
                    } else {
                        "$emotionCount emotions"
                    }
                    item(
                        key = "trends_emotion_frequencies_header",
                        contentType = "trends_section_header"
                    ) {
                        LazyCardSlice(
                            position = if (isEmotionFrequencyExpanded) {
                                LazyCardSlicePosition.TOP
                            } else {
                                LazyCardSlicePosition.SINGLE
                            },
                            cardColors = cardColors,
                            modifier = Modifier
                                .animateItem(
                                    fadeInSpec = itemFadeInSpec,
                                    placementSpec = itemPlacementSpec,
                                    fadeOutSpec = itemFadeOutSpec
                                )
                                .then(freqSliceEntrance)
                                .padding(top = 12.dp)
                        ) {
                            TrendsCollapsibleSectionHeader(
                                title = "Emotion Frequency",
                                countLabel = emotionCountLabel,
                                isExpanded = isEmotionFrequencyExpanded,
                                onClick = onToggleEmotionFrequencyExpand
                            )
                        }
                    }

                    if (isEmotionFrequencyExpanded) {
                        val lastFreqIndex = trendsData.emotionFrequencies.lastIndex
                        itemsIndexed(
                            items = trendsData.emotionFrequencies,
                            key = { _, item -> "freq_${item.emotion.id}" },
                            contentType = { _, _ -> "trends_emotion_frequency_row" }
                        ) { index, item ->
                            val isLast = index == lastFreqIndex
                            LazyCardSlice(
                                position = if (isLast) {
                                    LazyCardSlicePosition.BOTTOM
                                } else {
                                    LazyCardSlicePosition.MIDDLE
                                },
                                cardColors = cardColors,
                                modifier = Modifier
                                    .animateItem(
                                        fadeInSpec = itemFadeInSpec,
                                        placementSpec = itemPlacementSpec,
                                        fadeOutSpec = itemFadeOutSpec
                                    )
                                    .then(freqSliceEntrance)
                            ) {
                                TrendsEmotionFrequencyRow(
                                    item = item,
                                    isLast = isLast
                                )
                            }
                        }
                    }
                }

                val unfeltSliceEntrance = Modifier.staggeredRiseEntrance(
                    state = entranceState,
                    staggerIndex = unfeltGroupIndex - firstAnimatedGroupIndex,
                    animateVerticalScale = false
                )
                val meetsUnfeltMinimum = trendsData.totalFeelsLogged >= HistoryViewModel.MIN_FEELS_FOR_UNFELT
                val unfeltCountLabel = if (!meetsUnfeltMinimum) {
                    "${trendsData.totalFeelsLogged}/${HistoryViewModel.MIN_FEELS_FOR_UNFELT} feels"
                } else {
                    val unfeltCount = trendsData.unfeltEmotions.size
                    if (unfeltCount == 1) "1 emotion" else "$unfeltCount emotions"
                }

                item(
                    key = "trends_unfelt_emotions_header",
                    contentType = "trends_section_header"
                ) {
                    LazyCardSlice(
                        position = if (isUnfeltEmotionsExpanded) {
                            LazyCardSlicePosition.TOP
                        } else {
                            LazyCardSlicePosition.SINGLE
                        },
                        cardColors = cardColors,
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = itemFadeInSpec,
                                placementSpec = itemPlacementSpec,
                                fadeOutSpec = itemFadeOutSpec
                            )
                            .then(unfeltSliceEntrance)
                            .padding(top = 12.dp)
                    ) {
                        TrendsCollapsibleSectionHeader(
                            title = "Feelings Not Felt",
                            countLabel = unfeltCountLabel,
                            isExpanded = isUnfeltEmotionsExpanded,
                            onClick = onToggleUnfeltEmotionsExpand
                        )
                    }
                }

                if (isUnfeltEmotionsExpanded) {
                    when {
                        !meetsUnfeltMinimum -> {
                            item(
                                key = "trends_unfelt_emotions_insufficient",
                                contentType = "trends_unfelt_message"
                            ) {
                                LazyCardSlice(
                                    position = LazyCardSlicePosition.BOTTOM,
                                    cardColors = cardColors,
                                    modifier = Modifier
                                        .animateItem(
                                            fadeInSpec = itemFadeInSpec,
                                            placementSpec = itemPlacementSpec,
                                            fadeOutSpec = itemFadeOutSpec
                                        )
                                        .then(unfeltSliceEntrance)
                                ) {
                                    Text(
                                        text = "This data trend requires a minimum of ${HistoryViewModel.MIN_FEELS_FOR_UNFELT} feels logged to calculate (${trendsData.totalFeelsLogged}/${HistoryViewModel.MIN_FEELS_FOR_UNFELT}). Widen your time range above, or come back after making more entries.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(
                                            start = 16.dp,
                                            end = 16.dp,
                                            bottom = 16.dp
                                        )
                                    )
                                }
                            }
                        }

                        unfeltRows.isEmpty() -> {
                            item(
                                key = "trends_unfelt_emotions_none",
                                contentType = "trends_unfelt_message"
                            ) {
                                LazyCardSlice(
                                    position = LazyCardSlicePosition.BOTTOM,
                                    cardColors = cardColors,
                                    modifier = Modifier
                                        .animateItem(
                                            fadeInSpec = itemFadeInSpec,
                                            placementSpec = itemPlacementSpec,
                                            fadeOutSpec = itemFadeOutSpec
                                        )
                                        .then(unfeltSliceEntrance)
                                ) {
                                    Text(
                                        text = "You've felt every emotion in this time frame!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(
                                            start = 16.dp,
                                            end = 16.dp,
                                            bottom = 16.dp
                                        )
                                    )
                                }
                            }
                        }

                        else -> {
                            val lastUnfeltRowIndex = unfeltRows.lastIndex
                            itemsIndexed(
                                items = unfeltRows,
                                key = { _, row -> "unfelt_row_${row.first().id}" },
                                contentType = { _, _ -> "trends_unfelt_emotion_row" }
                            ) { index, rowEmotions ->
                                val isLast = index == lastUnfeltRowIndex
                                LazyCardSlice(
                                    position = if (isLast) {
                                        LazyCardSlicePosition.BOTTOM
                                    } else {
                                        LazyCardSlicePosition.MIDDLE
                                    },
                                    cardColors = cardColors,
                                    modifier = Modifier
                                        .animateItem(
                                            fadeInSpec = itemFadeInSpec,
                                            placementSpec = itemPlacementSpec,
                                            fadeOutSpec = itemFadeOutSpec
                                        )
                                        .then(unfeltSliceEntrance)
                                ) {
                                    TrendsUnfeltEmotionRow(
                                        emotions = rowEmotions,
                                        isLast = isLast
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        ScrollToTopButton(
            listState = listState,
            minItemIndex = 2,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 20.dp)
        )
    }
}

@Composable
private fun TrendsRangeSelectorCard(
    rangeMode: TrendsRangeMode,
    amountText: String,
    startDate: LocalDate,
    endDate: LocalDate,
    errorMessage: String?,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onRangeModeSelect: (TrendsRangeMode) -> Unit,
    onAmountTextChange: (String) -> Unit,
    onAmountStep: (Int) -> Unit,
    onOpenDatePicker: (TrendsDatePickerTarget) -> Unit,
    cardColors: androidx.compose.material3.CardColors,
    modifier: Modifier = Modifier
) {
    val parsedAmount = amountText.toIntOrNull()
    val maxAllowed = if (rangeMode == TrendsRangeMode.WEEKS) {
        HistoryViewModel.MAX_EXPORT_WEEKS
    } else {
        HistoryViewModel.MAX_EXPORT_MONTHS
    }
    val canDecrement = (parsedAmount ?: 1) > 1
    val canIncrement = (parsedAmount ?: 0) < maxAllowed
    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()) }
    val startDateText = remember(startDate) { dateFormatter.format(startDate) }
    val endDateText = remember(endDate) { dateFormatter.format(endDate) }
    val fieldColor = MaterialTheme.colorScheme.onSurface
    val controlContainerColor = FeelFileCardDefaults.accentControlContainerColor()
    val controlBorderColor = FeelFileCardDefaults.accentControlBorderColor()
    val stepButtonColors = ButtonDefaults.outlinedButtonColors(
        containerColor = controlContainerColor,
        contentColor = fieldColor,
        disabledContainerColor = controlContainerColor.copy(alpha = 0.45f),
        disabledContentColor = fieldColor.copy(alpha = 0.38f)
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "trends_range_chevron_rotation"
    )
    val collapsedRangeSummary = when (rangeMode) {
        TrendsRangeMode.RANGE -> {
            if (startDate == endDate) startDateText else "$startDateText – $endDateText"
        }
        TrendsRangeMode.WEEKS -> {
            val amount = parsedAmount ?: 1
            if (amount == 1) "Last 1 week" else "Last $amount weeks"
        }
        TrendsRangeMode.MONTHS -> {
            val amount = parsedAmount ?: 1
            if (amount == 1) "Last 1 month" else "Last $amount months"
        }
    }

    OutlinedCard(
        colors = cardColors,
        border = FeelFileCardDefaults.accentCardBorder(),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onToggleExpand)
                    .padding(
                        start = 16.dp,
                        top = 14.dp,
                        end = 16.dp,
                        bottom = if (isExpanded) 10.dp else 14.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Time Range",
                    style = MaterialTheme.typography.titleSmall
                )

                Spacer(modifier = Modifier.width(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isExpanded) {
                        Text(
                            text = collapsedRangeSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = "▼",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TrendsRangeMode.entries.forEach { option ->
                            val isSelected = rangeMode == option
                            FilterChip(
                                selected = isSelected,
                                onClick = { onRangeModeSelect(option) },
                                shape = RoundedCornerShape(8.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = controlContainerColor,
                                    labelColor = fieldColor.copy(alpha = 0.78f),
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = controlBorderColor.copy(alpha = 0.55f),
                                    borderWidth = 1.dp,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary,
                                    selectedBorderWidth = 1.5.dp
                                ),
                                label = {
                                    Text(
                                        text = option.label,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (rangeMode == TrendsRangeMode.RANGE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TrendsDateField(
                                label = "Start Date",
                                formattedDate = startDateText,
                                onClick = { onOpenDatePicker(TrendsDatePickerTarget.START) },
                                modifier = Modifier.weight(1f)
                            )
                            TrendsDateField(
                                label = "End Date",
                                formattedDate = endDateText,
                                onClick = { onOpenDatePicker(TrendsDatePickerTarget.END) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onAmountStep(-1) },
                                enabled = canDecrement,
                                colors = stepButtonColors,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (canDecrement) {
                                        controlBorderColor
                                    } else {
                                        controlBorderColor.copy(alpha = 0.38f)
                                    }
                                ),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Text(text = "−")
                            }

                            OutlinedTextField(
                                value = amountText,
                                onValueChange = onAmountTextChange,
                                singleLine = true,
                                isError = errorMessage != null,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = controlContainerColor,
                                    unfocusedContainerColor = controlContainerColor,
                                    errorContainerColor = controlContainerColor,
                                    focusedTextColor = fieldColor,
                                    unfocusedTextColor = fieldColor,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = controlBorderColor,
                                    focusedLabelColor = fieldColor,
                                    unfocusedLabelColor = fieldColor,
                                    cursorColor = fieldColor
                                ),
                                label = {
                                    Text(
                                        text = if (rangeMode == TrendsRangeMode.WEEKS) {
                                            "Weeks (1–${HistoryViewModel.MAX_EXPORT_WEEKS})"
                                        } else {
                                            "Months"
                                        }
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )

                            OutlinedButton(
                                onClick = { onAmountStep(1) },
                                enabled = canIncrement,
                                colors = stepButtonColors,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (canIncrement) {
                                        controlBorderColor
                                    } else {
                                        controlBorderColor.copy(alpha = 0.38f)
                                    }
                                ),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Text(text = "+")
                            }
                        }

                        if (errorMessage != null) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendsDateField(
    label: String,
    formattedDate: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fieldColor = MaterialTheme.colorScheme.onSurface
    val controlBorderColor = FeelFileCardDefaults.accentControlBorderColor()

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = FeelFileCardDefaults.accentControlContainerColor(),
        contentColor = fieldColor,
        border = BorderStroke(1.dp, controlBorderColor),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "$label: $formattedDate"
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fieldColor
            )
            Text(
                text = formattedDate,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TrendsDatePickerDialog(
    target: TrendsDatePickerTarget,
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val initialUtcMillis = remember(initialDate) {
        initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialUtcMillis
    )
    val selectedDate = datePickerState.selectedDateMillis?.let { millis ->
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
    }

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    selectedDate?.let(onDateSelected)
                },
                enabled = selectedDate != null
            ) {
                Text(text = "OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        }
    ) {
        DatePicker(
            state = datePickerState,
            title = {
                Text(
                    text = when (target) {
                        TrendsDatePickerTarget.START -> "Select start date"
                        TrendsDatePickerTarget.END -> "Select end date"
                    },
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            }
        )
    }
}

@Composable
private fun TrendsOverviewCard(
    trendsData: HistoryTrendsData,
    cardColors: androidx.compose.material3.CardColors,
    modifier: Modifier = Modifier
) {
    val locale = Locale.getDefault()
    val avgFormatted = String.format(locale, "%.1f", trendsData.averageFeelsPerEntry)
    val topEmotions = remember(trendsData.emotionFrequencies) {
        trendsData.emotionFrequencies.take(3)
    }
    val kpiDividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)

    OutlinedCard(
        colors = cardColors,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Overview",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = trendsData.rangeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = trendsData.includedDateSpan,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OverviewKpiColumn(
                    value = trendsData.totalEntries.toString(),
                    label = "Entries",
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(kpiDividerColor)
                )
                OverviewKpiColumn(
                    value = trendsData.totalFeelsLogged.toString(),
                    label = "Total Feels",
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(kpiDividerColor)
                )
                OverviewKpiColumn(
                    value = avgFormatted,
                    label = "Avg / Entry",
                    modifier = Modifier.weight(1f)
                )
            }

            if (topEmotions.isNotEmpty()) {
                HorizontalDivider()

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Top Feels",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OverviewTopEmotionsRow(topEmotions = topEmotions)
                }
            }

            trendsData.previousTopFeelsComparison?.let { comparison ->
                HorizontalDivider()

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = comparison.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        comparison.includedDateSpan?.let { dateSpan ->
                            Text(
                                text = dateSpan,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (comparison.topEmotions.isNotEmpty()) {
                        OverviewTopEmotionsRow(topEmotions = comparison.topEmotions)
                    } else {
                        Text(
                            text = comparison.emptyMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewTopEmotionsRow(
    topEmotions: List<EmotionTrendItem>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (index in 0 until 3) {
            val item = topEmotions.getOrNull(index)
            if (item != null) {
                OverviewTopEmotionChip(
                    item = item,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun OverviewKpiColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun OverviewTopEmotionChip(
    item: EmotionTrendItem,
    modifier: Modifier = Modifier
) {
    val visual = categoryVisualColors(item.emotion.category)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = visual.badgeBackground,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, visual.barFill.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                EmotionIconImage(
                    iconRes = item.emotion.iconRes,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${item.count}×",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = visual.badgeContent,
                    maxLines = 1
                )
            }

            Text(
                text = item.emotion.label,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TrendsMoodBalanceCard(
    trendsData: HistoryTrendsData,
    cardColors: androidx.compose.material3.CardColors,
    modifier: Modifier = Modifier
) {
    val locale = Locale.getDefault()
    val positiveCount = trendsData.categoryStats
        .firstOrNull { it.category == EmotionCategory.POSITIVE }?.count ?: 0
    val neutralCount = trendsData.categoryStats
        .firstOrNull { it.category == EmotionCategory.NEUTRAL }?.count ?: 0
    val negativeCount = trendsData.categoryStats
        .firstOrNull { it.category == EmotionCategory.NEGATIVE }?.count ?: 0

    val positiveColor = categoryVisualColors(EmotionCategory.POSITIVE).barFill
    val neutralColor = categoryVisualColors(EmotionCategory.NEUTRAL).barFill
    val negativeColor = categoryVisualColors(EmotionCategory.NEGATIVE).barFill

    OutlinedCard(
        colors = cardColors,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Mood Balance & Ratios",
                style = MaterialTheme.typography.titleMedium
            )

            StackedCategoryBar(
                positiveCount = positiveCount,
                neutralCount = neutralCount,
                negativeCount = negativeCount,
                height = 12.dp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                trendsData.categoryStats.forEach { stat ->
                    val visual = categoryVisualColors(stat.category)
                    val pctText = String.format(locale, "%.1f%%", stat.percentage)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = visual.badgeBackground,
                            contentColor = visual.badgeContent
                        ) {
                            Text(
                                text = stat.category.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Text(
                            text = "${stat.count} ($pctText)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }

            HorizontalDivider()

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RatioSplitBarRow(
                    label = "Positive : Negative",
                    ratioValue = trendsData.positiveToNegativeRatio,
                    segments = listOf(
                        positiveCount to positiveColor,
                        negativeCount to negativeColor
                    )
                )

                RatioSplitBarRow(
                    label = "Positive : Neutral",
                    ratioValue = trendsData.positiveToNeutralRatio,
                    segments = listOf(
                        positiveCount to positiveColor,
                        neutralCount to neutralColor
                    )
                )
            }
        }
    }
}

@Composable
private fun RatioSplitBarRow(
    label: String,
    ratioValue: String,
    segments: List<Pair<Int, Color>>,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.first }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = ratioValue,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (total > 0) {
                    segments.forEach { (count, color) ->
                        if (count > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(count.toFloat())
                                    .fillMaxSize()
                                    .background(color)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(1.dp)
                    .height(10.dp)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
            )
        }
    }
}

@Composable
private fun TrendsMoodChangesCard(
    timeline: List<MoodTimelinePoint>,
    cardColors: androidx.compose.material3.CardColors,
    modifier: Modifier = Modifier
) {
    val positiveColor = categoryVisualColors(EmotionCategory.POSITIVE).barFill
    val neutralColor = categoryVisualColors(EmotionCategory.NEUTRAL).barFill
    val negativeColor = categoryVisualColors(EmotionCategory.NEGATIVE).barFill

    OutlinedCard(
        colors = cardColors,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Mood Changes Over Time",
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MoodGraphLegendItem(
                    label = EmotionCategory.POSITIVE.displayName,
                    color = positiveColor
                )
                MoodGraphLegendItem(
                    label = EmotionCategory.NEUTRAL.displayName,
                    color = neutralColor
                )
                MoodGraphLegendItem(
                    label = EmotionCategory.NEGATIVE.displayName,
                    color = negativeColor
                )
            }

            TrendsMoodChangesGraph(
                timeline = timeline,
                positiveColor = positiveColor,
                neutralColor = neutralColor,
                negativeColor = negativeColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            )
        }
    }
}

@Composable
private fun MoodGraphLegendItem(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color = color, shape = CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun TrendsMoodChangesGraph(
    timeline: List<MoodTimelinePoint>,
    positiveColor: Color,
    neutralColor: Color,
    negativeColor: Color,
    modifier: Modifier = Modifier
) {
    if (timeline.isEmpty()) return

    val textMeasurer = rememberTextMeasurer()
    val axisTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val axisLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f)
    val baseLabelStyle = MaterialTheme.typography.labelSmall
    val axisTextStyle = remember(baseLabelStyle, axisTextColor) {
        baseLabelStyle.copy(
            fontSize = 10.sp,
            color = axisTextColor
        )
    }

    val yTickValues = remember { listOf(100, 75, 50, 25, 0) }
    val yLabelLayouts = remember(axisTextStyle, textMeasurer) {
        yTickValues.map { pct ->
            textMeasurer.measure(
                text = "$pct%",
                style = axisTextStyle,
                maxLines = 1,
                softWrap = false
            )
        }
    }
    val xLabelLayouts = remember(timeline, axisTextStyle, textMeasurer) {
        timeline.map { point ->
            textMeasurer.measure(
                text = point.axisLabel,
                style = axisTextStyle,
                maxLines = 1,
                softWrap = false
            )
        }
    }

    Canvas(
        modifier = modifier.semantics {
            contentDescription = "Mood changes over time line chart"
        }
    ) {
        val yAxisLabelWidth = yLabelLayouts.maxOf { it.size.width }.toFloat()
        val yLabelHalfHeight = yLabelLayouts.first().size.height / 2f
        val xLabelHeight = xLabelLayouts.maxOf { it.size.height }.toFloat()
        val dotRadius = if (timeline.size > 14) 3.dp.toPx() else 3.75.dp.toPx()
        val lineStrokeWidth = 2.2.dp.toPx()
        val axisStrokeWidth = 1.dp.toPx()
        val tickLength = 3.dp.toPx()
        val dashEffect = PathEffect.dashPathEffect(
            intervals = floatArrayOf(4.dp.toPx(), 4.dp.toPx()),
            phase = 0f
        )

        val plotTop = maxOf(yLabelHalfHeight, dotRadius + 2.dp.toPx())
        val plotBottom = (size.height - xLabelHeight - 8.dp.toPx()).coerceAtLeast(plotTop + 1f)
        val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)
        val plotLeft = yAxisLabelWidth + 8.dp.toPx()
        val rightEdgeReserve = maxOf(xLabelLayouts.last().size.width / 2f, dotRadius + 2.dp.toPx())
        val plotRight = (size.width - rightEdgeReserve).coerceAtLeast(plotLeft + 1f)
        val plotWidth = (plotRight - plotLeft).coerceAtLeast(1f)
        val xInset = if (timeline.size == 1) {
            0f
        } else {
            (dotRadius + 4.dp.toPx()).coerceAtMost(plotWidth / 4f)
        }
        val plotContentLeft = plotLeft + xInset
        val plotContentRight = (plotRight - xInset).coerceAtLeast(plotContentLeft)
        val plotContentWidth = (plotContentRight - plotContentLeft).coerceAtLeast(1f)

        fun yForPercent(percent: Float): Float {
            val clamped = percent.coerceIn(0f, 100f)
            return plotBottom - (clamped / 100f) * plotHeight
        }

        fun xForIndex(index: Int): Float {
            return if (timeline.size == 1) {
                plotLeft + plotWidth / 2f
            } else {
                plotContentLeft + (index.toFloat() / (timeline.size - 1).toFloat()) * plotContentWidth
            }
        }

        // Y-axis ticks, percentage labels, and horizontal reference gridlines
        yTickValues.forEachIndexed { index, pct ->
            val y = yForPercent(pct.toFloat())
            val layout = yLabelLayouts[index]
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(
                    x = (yAxisLabelWidth - layout.size.width).coerceAtLeast(0f),
                    y = y - layout.size.height / 2f
                )
            )
            drawLine(
                color = if (pct == 0) axisLineColor else gridLineColor,
                start = Offset(plotLeft, y),
                end = Offset(plotRight, y),
                strokeWidth = axisStrokeWidth,
                pathEffect = if (pct == 0) null else dashEffect
            )
        }

        // Vertical Y-axis line
        drawLine(
            color = axisLineColor,
            start = Offset(plotLeft, plotTop),
            end = Offset(plotLeft, plotBottom),
            strokeWidth = axisStrokeWidth
        )

        // X-axis date labels (auto-thinned only when needed to fit container width without overlap)
        val minLabelGapPx = 5.dp.toPx()
        val maxXLabelWidth = xLabelLayouts.maxOf { it.size.width }.toFloat()
        val maxLabelsFit = (plotContentWidth / (maxXLabelWidth + minLabelGapPx))
            .toInt()
            .plus(1)
            .coerceAtLeast(2)

        val visibleLabelIndices = buildList {
            if (timeline.size == 1) {
                add(0)
            } else {
                val step = if (timeline.size <= maxLabelsFit) {
                    1
                } else {
                    ceil((timeline.size - 1).toDouble() / (maxLabelsFit - 1).toDouble())
                        .toInt()
                        .coerceAtLeast(1)
                }
                var index = 0
                while (index < timeline.lastIndex) {
                    add(index)
                    index += step
                }
                if (size > 1) {
                    val prevIndex = last()
                    val prevHalfWidth = xLabelLayouts[prevIndex].size.width / 2f
                    val lastHalfWidth = xLabelLayouts[timeline.lastIndex].size.width / 2f
                    if (xForIndex(timeline.lastIndex) - xForIndex(prevIndex) < prevHalfWidth + lastHalfWidth + minLabelGapPx) {
                        removeAt(size - 1)
                    }
                }
                add(timeline.lastIndex)
            }
        }

        val labelTopY = plotBottom + 6.dp.toPx()
        visibleLabelIndices.forEach { index ->
            val x = xForIndex(index)
            drawLine(
                color = axisLineColor,
                start = Offset(x, plotBottom),
                end = Offset(x, plotBottom + tickLength),
                strokeWidth = axisStrokeWidth
            )
            val layout = xLabelLayouts[index]
            val clampedX = (x - layout.size.width / 2f)
                .coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f))
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(clampedX, labelTopY)
            )
        }

        // Plot series (Negative -> Neutral -> Positive so Positive renders cleanly on top at overlaps)
        val seriesSpecs = listOf(
            negativeColor to { point: MoodTimelinePoint -> point.negativePercentage },
            neutralColor to { point: MoodTimelinePoint -> point.neutralPercentage },
            positiveColor to { point: MoodTimelinePoint -> point.positivePercentage }
        )

        seriesSpecs.forEach { (seriesColor, valueSelector) ->
            val plottedOffsets = ArrayList<Offset>(timeline.size)
            timeline.forEachIndexed { index, point ->
                if (point.hasData) {
                    plottedOffsets.add(Offset(xForIndex(index), yForPercent(valueSelector(point))))
                }
            }

            if (plottedOffsets.size >= 2) {
                val linePath = Path().apply {
                    moveTo(plottedOffsets[0].x, plottedOffsets[0].y)
                    for (i in 1 until plottedOffsets.size) {
                        lineTo(plottedOffsets[i].x, plottedOffsets[i].y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = seriesColor,
                    style = Stroke(
                        width = lineStrokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            plottedOffsets.forEach { center ->
                drawCircle(
                    color = seriesColor,
                    radius = dotRadius,
                    center = center
                )
            }
        }
    }
}

@Composable
private fun StackedCategoryBar(
    positiveCount: Int,
    neutralCount: Int,
    negativeCount: Int,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val positiveVisual = categoryVisualColors(EmotionCategory.POSITIVE)
    val neutralVisual = categoryVisualColors(EmotionCategory.NEUTRAL)
    val negativeVisual = categoryVisualColors(EmotionCategory.NEGATIVE)
    val total = positiveCount + neutralCount + negativeCount

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (total > 0) {
            if (positiveCount > 0) {
                Box(
                    modifier = Modifier
                        .weight(positiveCount.toFloat())
                        .fillMaxSize()
                        .background(positiveVisual.barFill)
                )
            }
            if (neutralCount > 0) {
                Box(
                    modifier = Modifier
                        .weight(neutralCount.toFloat())
                        .fillMaxSize()
                        .background(neutralVisual.barFill)
                )
            }
            if (negativeCount > 0) {
                Box(
                    modifier = Modifier
                        .weight(negativeCount.toFloat())
                        .fillMaxSize()
                        .background(negativeVisual.barFill)
                )
            }
        }
    }
}

@Composable
private fun TrendsCollapsibleSectionHeader(
    title: String,
    countLabel: String,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "trends_section_chevron_rotation"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(
                start = 16.dp,
                top = 16.dp,
                end = 16.dp,
                bottom = if (isExpanded) 12.dp else 16.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = countLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "▼",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
            )
        }
    }
}

@Composable
private fun TrendsEmotionFrequencyRow(
    item: EmotionTrendItem,
    isLast: Boolean
) {
    val locale = Locale.getDefault()
    val visual = categoryVisualColors(item.emotion.category)
    val entryPct = String.format(locale, "%.1f%%", item.entryPercentage)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    EmotionIconImage(
                        iconRes = item.emotion.iconRes,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.emotion.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "${item.count} ($entryPct)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(item.relativeBarFraction.coerceIn(0f, 1f))
                        .fillMaxSize()
                        .background(visual.barFill)
                )
            }
        }

        if (isLast) {
            Spacer(modifier = Modifier.height(16.dp))
        } else {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun TrendsUnfeltEmotionRow(
    emotions: List<Emotion>,
    isLast: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 12.dp,
                end = 12.dp,
                bottom = if (isLast) 16.dp else 6.dp
            ),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (slotIndex in 0 until UNFELT_GRID_COLUMNS) {
            val emotion = emotions.getOrNull(slotIndex)
            if (emotion != null) {
                TrendsUnfeltEmotionTile(
                    emotion = emotion,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TrendsUnfeltEmotionTile(
    emotion: Emotion,
    modifier: Modifier = Modifier
) {
    val visual = categoryVisualColors(emotion.category)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = visual.badgeBackground,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, visual.barFill.copy(alpha = 0.35f)),
        modifier = modifier.aspectRatio(1f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            EmotionIconImage(
                iconRes = emotion.iconRes,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = emotion.label,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TrendsActivityBreakdownRow(
    period: ActivityTrendItem,
    isLast: Boolean
) {
    val entryLabel = if (period.entryCount == 1) "1 entry" else "${period.entryCount} entries"
    val feelLabel = if (period.totalFeels == 1) "1 feel" else "${period.totalFeels} feels"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = period.periodLabel,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier
                        .weight(1f)
                        .alignByBaseline()
                )
                Text(
                    text = "$entryLabel • $feelLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline()
                )
            }

            StackedCategoryBar(
                positiveCount = period.positiveCount,
                neutralCount = period.neutralCount,
                negativeCount = period.negativeCount,
                height = 8.dp
            )
        }

        if (isLast) {
            Spacer(modifier = Modifier.height(16.dp))
        } else {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
    }
}

    @Composable
    private fun ScrollToTopButton(
        listState: LazyListState,
        minItemIndex: Int,
        modifier: Modifier = Modifier
    ) {
        val coroutineScope = rememberCoroutineScope()
        val minScrollOffsetPx = with(LocalDensity.current) { 160.dp.roundToPx() }
        val isVisible by remember(listState, minItemIndex, minScrollOffsetPx) {
            derivedStateOf {
                listState.firstVisibleItemIndex >= minItemIndex ||
                        (listState.firstVisibleItemIndex > 0 &&
                                listState.firstVisibleItemScrollOffset >= minScrollOffsetPx)
            }
        }

        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = modifier
        ) {
            SmallFloatingActionButton(
                onClick = {
                    coroutineScope.launch {
                        listState.smoothScrollToTop()
                    }
                },
                shape = CircleShape
            ) {
                ScrollToTopArrowIcon()
            }
        }
    }

private suspend fun LazyListState.smoothScrollToTop() {
    if (firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0) return
    if (firstVisibleItemIndex > 15) {
        scrollToItem(15)
    }
    scroll {
        var lastFrameNanos = 0L
        while (firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0) {
            val consumed = withFrameNanos { frameNanos ->
                val dt = if (lastFrameNanos == 0L) {
                    1f / 60f
                } else {
                    ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastFrameNanos = frameNanos

                val visibleItems = layoutInfo.visibleItemsInfo
                val avgItemHeight = if (visibleItems.isNotEmpty()) {
                    visibleItems.sumOf { it.size }.toFloat() / visibleItems.size
                } else {
                    200f
                }
                val estimatedRemainingPx =
                    firstVisibleItemIndex * avgItemHeight + firstVisibleItemScrollOffset
                if (estimatedRemainingPx <= 0f) return@withFrameNanos 0f
                val stepPx = (estimatedRemainingPx * 10f * dt)
                    .coerceAtLeast(24f)
                    .coerceAtMost(estimatedRemainingPx)
                scrollBy(-stepPx)
            }
            if (consumed == 0f) break
        }
    }
}

    @Composable
    private fun ScrollToTopArrowIcon(modifier: Modifier = Modifier) {
        val iconColor = LocalContentColor.current
        Canvas(
            modifier = modifier
                .size(22.dp)
                .semantics { contentDescription = "Scroll to top" }
        ) {
            val strokeWidth = 2.4.dp.toPx()
            val cx = size.width / 2f
            val topY = size.height * 0.18f
            val bottomY = size.height * 0.82f
            val wingY = size.height * 0.44f
            val leftX = size.width * 0.24f
            val rightX = size.width * 0.76f

            val path = Path().apply {
                moveTo(cx, bottomY)
                lineTo(cx, topY)
                moveTo(leftX, wingY)
                lineTo(cx, topY)
                lineTo(rightX, wingY)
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
private fun ExportHistoryDialog(
    format: ExportFileFormat,
    unit: ExportRangeUnit,
    amountText: String,
    fileName: String,
    errorMessage: String?,
    isExporting: Boolean,
    onFormatSelect: (ExportFileFormat) -> Unit,
    onUnitSelect: (ExportRangeUnit) -> Unit,
    onAmountTextChange: (String) -> Unit,
    onAmountStep: (Int) -> Unit,
    onFileNameChange: (String) -> Unit,
    onConfirmExport: () -> Unit,
    onDismiss: () -> Unit
) {
    val parsedAmount = amountText.toIntOrNull()
    val maxAllowed = if (unit == ExportRangeUnit.WEEKS) {
        HistoryViewModel.MAX_EXPORT_WEEKS
    } else {
        HistoryViewModel.MAX_EXPORT_MONTHS
    }
    val canDecrement = !isExporting && (parsedAmount ?: 1) > 1
    val canIncrement = !isExporting && (parsedAmount ?: 0) < maxAllowed
    val isInputValid = parsedAmount != null && parsedAmount in 1..maxAllowed

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Export History")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Choose a file format and how far back to export.",
                    style = MaterialTheme.typography.bodyMedium
                )

                val indianRed = Color(0xFFCD5C5C)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExportFormatOptionCard(
                        title = "HTML",
                        subtitle = "Export & Import",
                        isSelected = format == ExportFileFormat.HTML,
                        enabled = !isExporting,
                        onClick = { onFormatSelect(ExportFileFormat.HTML) },
                        modifier = Modifier.weight(1f)
                    )
                    ExportFormatOptionCard(
                        title = "PDF",
                        subtitle = "Export Only",
                        isSelected = format == ExportFileFormat.PDF,
                        enabled = !isExporting,
                        onClick = { onFormatSelect(ExportFileFormat.PDF) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (format == ExportFileFormat.PDF) {
                            Text(
                                text = buildAnnotatedString {
                                    append("EXPORT ")
                                    withStyle(SpanStyle(color = indianRed, fontWeight = FontWeight.Bold)) {
                                        append("ONLY")
                                    }
                                    append(" — Cannot Be Imported")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "For sharing, viewing, or printing only. Do not use PDF to back up your entries — choose HTML instead.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            Text(
                                text = "Recommended for Backups",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Contains your complete database, and is the only way to import entries back into FeelFile. Supports sharing, viewing, & printing from any device with an internet browser.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExportRangeUnit.entries.forEach { option ->
                        FilterChip(
                            selected = unit == option,
                            onClick = { onUnitSelect(option) },
                            enabled = !isExporting,
                            label = {
                                Text(
                                    text = option.pluralLabel,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onAmountStep(-1) },
                        enabled = canDecrement,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Text(text = "−")
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = onAmountTextChange,
                        enabled = !isExporting,
                        singleLine = true,
                        isError = errorMessage != null,
                        label = {
                            Text(
                                text = if (unit == ExportRangeUnit.WEEKS) {
                                    "Weeks (1–${HistoryViewModel.MAX_EXPORT_WEEKS})"
                                } else {
                                    "Months"
                                }
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedButton(
                        onClick = { onAmountStep(1) },
                        enabled = canIncrement,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Text(text = "+")
                    }
                }

                OutlinedTextField(
                    value = fileName,
                    onValueChange = onFileNameChange,
                    enabled = !isExporting,
                    singleLine = true,
                    label = { Text(text = "File name") },
                    placeholder = { Text(text = "Leave blank for default") },
                    suffix = { Text(text = format.extension) },
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmExport,
                enabled = isInputValid && !isExporting
            ) {
                Text(text = if (isExporting) "Preparing..." else "Export ${format.label}")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isExporting
            ) {
                Text(text = "Cancel")
            }
        }
    )
}

@Composable
private fun ExportFormatOptionCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick
            )
            .semantics {
                selected = isSelected
                role = Role.RadioButton
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private object HistoryEmotionIconCache {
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
private fun EmotionIconImage(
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
    var bitmap by remember(iconRes) { mutableStateOf(HistoryEmotionIconCache.get(iconRes)) }
    var fallbackToPainter by remember(iconRes) { mutableStateOf(false) }

    LaunchedEffect(iconRes) {
        if (bitmap == null) {
            val loaded = HistoryEmotionIconCache.load(resources, iconRes)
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

@Composable
private fun historyMonthContainerColor(): Color {
    val baseSurface = MaterialTheme.colorScheme.surface
    val adjusted = if (isSystemInDarkTheme()) {
        lerp(baseSurface, Color.White, 0.18f)
    } else {
        lerp(baseSurface, Color.Black, 0.06f)
    }
    return adjusted.copy(alpha = FeelFileCardDefaults.CONTAINER_ALPHA)
}

@Composable
private fun historyMonthBorderColor(): Color {
    return if (isSystemInDarkTheme()) {
        lerp(MaterialTheme.colorScheme.outlineVariant, Color.Black, 0.285f)
    } else {
        lerp(MaterialTheme.colorScheme.outlineVariant, Color.Black, 0.14f)
    }
}

@Composable
private fun HistoryMonthHeaderCard(
    headerLabel: String,
    entryCount: Int,
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val countLabel = if (entryCount == 1) "1 entry" else "$entryCount entries"
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "month_header_chevron_rotation"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = historyMonthContainerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, historyMonthBorderColor()),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = headerLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "▼",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                )
            }
        }
    }
}

@Composable
private fun HistoryMonthCollapseButton(
    headerLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = historyMonthContainerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, historyMonthBorderColor()),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "▲",
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Collapse $headerLabel",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "▲",
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun HistoryEntryCard(
    entry: HistoryEntryItem,
    isExpanded: Boolean,
    onToggleExpand: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onHeaderHeightMeasured: (Int) -> Unit = {}
) {
    val feelCountText = if (entry.emotions.size == 1) {
        "1 feel"
    } else {
        "${entry.emotions.size} feels"
    }
    val onHeaderClick = remember(entry.id, onToggleExpand) {
        { onToggleExpand(entry.id) }
    }

    OutlinedCard(
        colors = FeelFileCardDefaults.outlinedCardColors(),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { size -> onHeaderHeightMeasured(size.height) }
                    .clickable(onClick = onHeaderClick)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.formattedDateTime,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    StackedCategoryBar(
                        positiveCount = entry.positiveCount,
                        neutralCount = entry.neutralCount,
                        negativeCount = entry.negativeCount,
                        height = 12.dp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = feelCountText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = if (isExpanded) "▲" else "▼",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider()
                    if (!entry.note.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            PencilPaperIcon(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = entry.note,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        entry.emotions.forEach { emotion ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EmotionIconImage(
                                        iconRes = emotion.iconRes,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = emotion.label,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }

                                Text(
                                    text = emotion.category.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = categoryVisualColors(emotion.category).barFill
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HistoryScreenPreview() {
    FeelFileTheme {
        HistoryScreen(
            uiState = HistoryUiState(
                monthGroups = listOf(
                    HistoryMonthGroup(
                        yearMonthKey = "2026-12",
                        headerLabel = "December - 2026",
                        entries = listOf(
                            HistoryEntryItem(
                                id = 1L,
                                formattedDateTime = "Wednesday, Dec 2, 2026 • 11:20 AM",
                                emotions = listOfNotNull(
                                    EmotionCatalog.byId("happy"),
                                    EmotionCatalog.byId("calm"),
                                    EmotionCatalog.byId("anxious")
                                ),
                                positiveCount = 1,
                                neutralCount = 1,
                                negativeCount = 1,
                                weekConnector = WeekConnectorPosition.START
                            ),
                            HistoryEntryItem(
                                id = 2L,
                                formattedDateTime = "Tuesday, Dec 1, 2026 • 8:15 PM",
                                emotions = listOfNotNull(
                                    EmotionCatalog.byId("cozy"),
                                    EmotionCatalog.byId("relieved")
                                ),
                                positiveCount = 2,
                                weekConnector = WeekConnectorPosition.END
                            )
                        )
                    )
                ),
                expandedMonthKeys = setOf("2026-12"),
                expandedEntryIds = setOf(1L)
            ),
            onTabSelect = {},
            onToggleMonthExpand = {},
            onToggleExpand = {},
            onMenuExpandedChange = {},
            onEnterEditMode = {},
            onFinishEditing = {},
            onRequestDeleteEntry = {},
            onDontAskDeleteAgainChange = {},
            onConfirmDeleteEntry = {},
            onDismissDeleteDialog = {},
            onRequestDeleteMonth = {},
            onConfirmDeleteMonth = {},
            onDismissDeleteMonthDialog = {},
            onTrendsRangeModeSelect = {},
            onTrendsAmountTextChange = {},
            onTrendsAmountStep = {},
            onOpenTrendsDatePicker = {},
            onTrendsDateSelected = { _, _ -> },
            onDismissTrendsDatePicker = {},
            onToggleTrendsRangeExpand = {},
            onToggleTrendsActivityExpand = {},
            onToggleTrendsEmotionFrequencyExpand = {},
            onToggleTrendsUnfeltEmotionsExpand = {},
            onOpenExportDialog = {},
            onDismissExportDialog = {},
            onExportFormatSelect = {},
            onExportUnitSelect = {},
            onExportAmountTextChange = {},
            onExportAmountStep = {},
            onExportFileNameChange = {},
            onConfirmExport = {},
            onRequestImport = {},
            onConfirmImport = {},
            onDismissImportDialog = {},
            onBackClick = {}
        )
    }
}