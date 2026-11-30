package com.crustyoldhuman.feelfile.ui.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.crustyoldhuman.feelfile.export.ExportRangeUnit
import com.crustyoldhuman.feelfile.model.EmotionCatalog
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.ui.theme.FeelFileCardDefaults
import com.crustyoldhuman.feelfile.ui.theme.FeelFileTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import java.util.Locale

@Composable
fun HistoryScreen(
    uiState: HistoryUiState,
    onTabSelect: (HistoryTab) -> Unit,
    onToggleExpand: (Long) -> Unit,
    onMenuExpandedChange: (Boolean) -> Unit,
    onEnterEditMode: () -> Unit,
    onFinishEditing: () -> Unit,
    onRequestDeleteEntry: (Long) -> Unit,
    onDontAskDeleteAgainChange: (Boolean) -> Unit,
    onConfirmDeleteEntry: () -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onTrendsUnitSelect: (ExportRangeUnit) -> Unit,
    onTrendsAmountTextChange: (String) -> Unit,
    onTrendsAmountStep: (Int) -> Unit,
    onOpenExportDialog: () -> Unit,
    onDismissExportDialog: () -> Unit,
    onExportUnitSelect: (ExportRangeUnit) -> Unit,
    onExportAmountTextChange: (String) -> Unit,
    onExportAmountStep: (Int) -> Unit,
    onExportFileNameChange: (String) -> Unit,
    onConfirmExport: () -> Unit,
    onDismissExportStatus: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = HistoryTab.entries
    val selectedTabIndex = tabs.indexOf(uiState.selectedTab).coerceAtLeast(0)
    val pagerState = rememberPagerState(
        initialPage = selectedTabIndex,
        pageCount = { tabs.size }
    )
    val currentSelectedTab by rememberUpdatedState(uiState.selectedTab)
    val currentOnTabSelect by rememberUpdatedState(onTabSelect)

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
                text = "View History",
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

        uiState.exportStatusMessage?.let { statusMessage ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismissExportStatus) {
                        Text(text = "Dismiss")
                    }
                }
            }
            HorizontalDivider()
        }

        HorizontalPager(
            state = pagerState,
            key = { page -> tabs[page].name },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            when (tabs[page]) {
                HistoryTab.ENTRIES -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (uiState.entries.isEmpty()) {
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
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    top = 16.dp,
                                    end = 16.dp,
                                    bottom = if (uiState.isEditMode) 88.dp else 16.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    items = uiState.entries,
                                    key = { it.id }
                                ) { entry ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        HistoryEntryCard(
                                            entry = entry,
                                            onToggleExpand = { onToggleExpand(entry.id) },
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
                    }
                }

                HistoryTab.TRENDS -> {
                    HistoryTrendsContent(
                        unit = uiState.trendsUnit,
                        amountText = uiState.trendsAmountText,
                        errorMessage = uiState.trendsErrorMessage,
                        trendsData = uiState.trendsData,
                        onUnitSelect = onTrendsUnitSelect,
                        onAmountTextChange = onTrendsAmountTextChange,
                        onAmountStep = onTrendsAmountStep
                    )
                }
            }
        }
    }

    if (uiState.isExportDialogVisible) {
        ExportHistoryDialog(
            unit = uiState.exportUnit,
            amountText = uiState.exportAmountText,
            fileName = uiState.exportFileName,
            errorMessage = uiState.exportErrorMessage,
            isExporting = uiState.isExporting,
            onUnitSelect = onExportUnitSelect,
            onAmountTextChange = onExportAmountTextChange,
            onAmountStep = onExportAmountStep,
            onFileNameChange = onExportFileNameChange,
            onConfirmExport = onConfirmExport,
            onDismiss = onDismissExportDialog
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

@Composable
private fun HistoryTrendsContent(
    unit: ExportRangeUnit,
    amountText: String,
    errorMessage: String?,
    trendsData: HistoryTrendsData?,
    onUnitSelect: (ExportRangeUnit) -> Unit,
    onAmountTextChange: (String) -> Unit,
    onAmountStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val cardColors = FeelFileCardDefaults.outlinedCardColors()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "trends_range_selector") {
            TrendsRangeSelectorCard(
                unit = unit,
                amountText = amountText,
                errorMessage = errorMessage,
                onUnitSelect = onUnitSelect,
                onAmountTextChange = onAmountTextChange,
                onAmountStep = onAmountStep,
                cardColors = cardColors
            )
        }

        if (trendsData != null) {
            if (trendsData.totalEntries == 0) {
                item(key = "trends_empty") {
                    OutlinedCard(
                        colors = cardColors,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No entries found in the ${trendsData.rangeLabel.lowercase(Locale.US)}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                item(key = "trends_overview") {
                    TrendsOverviewCard(
                        trendsData = trendsData,
                        cardColors = cardColors
                    )
                }

                item(key = "trends_mood_balance") {
                    TrendsMoodBalanceCard(
                        trendsData = trendsData,
                        cardColors = cardColors
                    )
                }

                if (trendsData.emotionFrequencies.isNotEmpty()) {
                    item(key = "trends_emotion_frequencies") {
                        TrendsEmotionFrequencyCard(
                            frequencies = trendsData.emotionFrequencies,
                            cardColors = cardColors
                        )
                    }
                }

                if (trendsData.monthlyBreakdown.isNotEmpty()) {
                    item(key = "trends_monthly_breakdown") {
                        TrendsMonthlyBreakdownCard(
                            monthlyBreakdown = trendsData.monthlyBreakdown,
                            cardColors = cardColors
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendsRangeSelectorCard(
    unit: ExportRangeUnit,
    amountText: String,
    errorMessage: String?,
    onUnitSelect: (ExportRangeUnit) -> Unit,
    onAmountTextChange: (String) -> Unit,
    onAmountStep: (Int) -> Unit,
    cardColors: androidx.compose.material3.CardColors
) {
    val parsedAmount = amountText.toIntOrNull()
    val maxAllowed = if (unit == ExportRangeUnit.WEEKS) {
        HistoryViewModel.MAX_EXPORT_WEEKS
    } else {
        HistoryViewModel.MAX_EXPORT_MONTHS
    }
    val canDecrement = (parsedAmount ?: 1) > 1
    val canIncrement = (parsedAmount ?: 0) < maxAllowed

    OutlinedCard(
        colors = cardColors,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Time Range",
                style = MaterialTheme.typography.titleSmall
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExportRangeUnit.entries.forEach { option ->
                    FilterChip(
                        selected = unit == option,
                        onClick = { onUnitSelect(option) },
                        label = { Text(text = option.pluralLabel) },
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

@Composable
private fun TrendsOverviewCard(
    trendsData: HistoryTrendsData,
    cardColors: androidx.compose.material3.CardColors
) {
    val locale = Locale.getDefault()
    val avgFormatted = String.format(locale, "%.1f", trendsData.averageFeelsPerEntry)

    OutlinedCard(
        colors = cardColors,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TrendStatTile(
                    label = "Entries",
                    value = trendsData.totalEntries.toString(),
                    modifier = Modifier.weight(1f)
                )
                TrendStatTile(
                    label = "Total Feels",
                    value = trendsData.totalFeelsLogged.toString(),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TrendStatTile(
                    label = "Avg / Entry",
                    value = avgFormatted,
                    modifier = Modifier.weight(1f)
                )
                TrendStatTile(
                    label = "Included Dates",
                    value = trendsData.includedDateSpan,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TrendStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun TrendsMoodBalanceCard(
    trendsData: HistoryTrendsData,
    cardColors: androidx.compose.material3.CardColors
) {
    val locale = Locale.getDefault()
    val positiveCount = trendsData.categoryStats
        .firstOrNull { it.category == EmotionCategory.POSITIVE }?.count ?: 0
    val neutralCount = trendsData.categoryStats
        .firstOrNull { it.category == EmotionCategory.NEUTRAL }?.count ?: 0
    val negativeCount = trendsData.categoryStats
        .firstOrNull { it.category == EmotionCategory.NEGATIVE }?.count ?: 0

    OutlinedCard(
        colors = cardColors,
        modifier = Modifier.fillMaxWidth()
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

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                trendsData.categoryStats.forEach { stat ->
                    val visual = categoryVisualColors(stat.category)
                    val pctText = String.format(locale, "%.1f%%", stat.percentage)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Text(
                            text = "${stat.count} ($pctText)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TrendStatTile(
                    label = "Positive : Negative",
                    value = trendsData.positiveToNegativeRatio,
                    modifier = Modifier.weight(1f)
                )
                TrendStatTile(
                    label = "Positive : Neutral",
                    value = trendsData.positiveToNeutralRatio,
                    modifier = Modifier.weight(1f)
                )
            }

            trendsData.dominantCategory?.let { dominant ->
                val pctText = String.format(locale, "%.1f%%", dominant.percentage)
                Text(
                    text = "Most frequent category: ${dominant.category.displayName} ($pctText of logged feels)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun TrendsEmotionFrequencyCard(
    frequencies: List<EmotionTrendItem>,
    cardColors: androidx.compose.material3.CardColors
) {
    val locale = Locale.getDefault()

    OutlinedCard(
        colors = cardColors,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Emotion Frequency",
                style = MaterialTheme.typography.titleMedium
            )

            frequencies.forEachIndexed { index, item ->
                val visual = categoryVisualColors(item.emotion.category)
                val entryPct = String.format(locale, "%.1f%%", item.entryPercentage)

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
                            Image(
                                painter = painterResource(id = item.emotion.iconRes),
                                contentDescription = null,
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

                if (index < frequencies.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun TrendsMonthlyBreakdownCard(
    monthlyBreakdown: List<MonthlyTrendItem>,
    cardColors: androidx.compose.material3.CardColors
) {
    OutlinedCard(
        colors = cardColors,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Monthly Activity",
                style = MaterialTheme.typography.titleMedium
            )

            monthlyBreakdown.forEachIndexed { index, month ->
                val entryLabel = if (month.entryCount == 1) "1 entry" else "${month.entryCount} entries"
                val feelLabel = if (month.totalFeels == 1) "1 feel" else "${month.totalFeels} feels"

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = month.monthLabel,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.alignByBaseline()
                        )
                        Text(
                            text = "$entryLabel • $feelLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.alignByBaseline()
                        )
                    }

                    StackedCategoryBar(
                        positiveCount = month.positiveCount,
                        neutralCount = month.neutralCount,
                        negativeCount = month.negativeCount,
                        height = 8.dp
                    )
                }

                if (index < monthlyBreakdown.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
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
private fun ExportHistoryDialog(
    unit: ExportRangeUnit,
    amountText: String,
    fileName: String,
    errorMessage: String?,
    isExporting: Boolean,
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
                    text = "Select how far back to export as an HTML file.",
                    style = MaterialTheme.typography.bodyMedium
                )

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
                    suffix = { Text(text = ".html") },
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
                Text(text = if (isExporting) "Preparing..." else "Export")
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
private fun HistoryEntryCard(
    entry: HistoryEntryItem,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feelCountText = if (entry.emotions.size == 1) {
        "1 feel"
    } else {
        "${entry.emotions.size} feels"
    }

    OutlinedCard(
        colors = FeelFileCardDefaults.outlinedCardColors(),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.formattedDateTime,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = feelCountText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = if (entry.isExpanded) "▲" else "▼",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = entry.isExpanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider()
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
                                    Image(
                                        painter = painterResource(id = emotion.iconRes),
                                        contentDescription = null,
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                entries = listOf(
                    HistoryEntryItem(
                        id = 1L,
                        formattedDateTime = "Nov 29, 2026 • 11:20 AM",
                        emotions = listOfNotNull(
                            EmotionCatalog.byId("happy"),
                            EmotionCatalog.byId("calm"),
                            EmotionCatalog.byId("anxious")
                        ),
                        isExpanded = true
                    )
                )
            ),
            onTabSelect = {},
            onToggleExpand = {},
            onMenuExpandedChange = {},
            onEnterEditMode = {},
            onFinishEditing = {},
            onRequestDeleteEntry = {},
            onDontAskDeleteAgainChange = {},
            onConfirmDeleteEntry = {},
            onDismissDeleteDialog = {},
            onTrendsUnitSelect = {},
            onTrendsAmountTextChange = {},
            onTrendsAmountStep = {},
            onOpenExportDialog = {},
            onDismissExportDialog = {},
            onExportUnitSelect = {},
            onExportAmountTextChange = {},
            onExportAmountStep = {},
            onExportFileNameChange = {},
            onConfirmExport = {},
            onDismissExportStatus = {},
            onBackClick = {}
        )
    }
}