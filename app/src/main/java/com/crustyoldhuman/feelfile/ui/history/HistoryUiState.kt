// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.history

import com.crustyoldhuman.feelfile.export.ExportFileFormat
import com.crustyoldhuman.feelfile.export.ExportRangeUnit
import com.crustyoldhuman.feelfile.model.Emotion
import com.crustyoldhuman.feelfile.model.EmotionCategory
import java.time.LocalDate

enum class HistoryTab(val label: String) {
    TRENDS("Trends"),
    ENTRIES("Entries")
}

enum class TrendsRangeMode(val label: String) {
    WEEKS("Weeks"),
    MONTHS("Months"),
    RANGE("Range")
}

enum class TrendsDatePickerTarget {
    START,
    END
}

enum class WeekConnectorPosition {
    STANDALONE,
    START,
    MIDDLE,
    END
}

data class HistoryEntryItem(
    val id: Long,
    val formattedDateTime: String,
    val emotions: List<Emotion>,
    val note: String? = null,
    val positiveCount: Int = 0,
    val neutralCount: Int = 0,
    val negativeCount: Int = 0,
    val weekConnector: WeekConnectorPosition = WeekConnectorPosition.STANDALONE,
    val weekProgress: Float = 0f
)

data class HistoryMonthGroup(
    val yearMonthKey: String,
    val headerLabel: String,
    val entries: List<HistoryEntryItem>
)

data class CategoryTrendStat(
    val category: EmotionCategory,
    val count: Int,
    val percentage: Double
)

data class EmotionTrendItem(
    val emotion: Emotion,
    val count: Int,
    val entryPercentage: Double,
    val relativeBarFraction: Float
)

enum class TrendsActivityGranularity(val sectionTitle: String) {
    WEEKLY("Weekly Trends"),
    MONTHLY("Monthly Trends")
}

data class ActivityTrendItem(
    val periodKey: String,
    val periodLabel: String,
    val entryCount: Int,
    val totalFeels: Int,
    val positiveCount: Int,
    val neutralCount: Int,
    val negativeCount: Int
)

data class MoodTimelinePoint(
    val periodKey: String,
    val axisLabel: String,
    val hasData: Boolean,
    val positivePercentage: Float = 0f,
    val neutralPercentage: Float = 0f,
    val negativePercentage: Float = 0f
)

data class PreviousTopFeelsComparison(
    val label: String,
    val includedDateSpan: String?,
    val emptyMessage: String,
    val topEmotions: List<EmotionTrendItem>
)

data class HistoryTrendsData(
    val rangeLabel: String,
    val includedDateSpan: String,
    val totalEntries: Int,
    val totalFeelsLogged: Int,
    val averageFeelsPerEntry: Double,
    val categoryStats: List<CategoryTrendStat>,
    val positiveToNegativeRatio: String,
    val positiveToNeutralRatio: String,
    val moodChangesTimeline: List<MoodTimelinePoint> = emptyList(),
    val emotionFrequencies: List<EmotionTrendItem>,
    val unfeltEmotions: List<Emotion>,
    val activityGranularity: TrendsActivityGranularity,
    val activityBreakdown: List<ActivityTrendItem>,
    val previousTopFeelsComparison: PreviousTopFeelsComparison? = null
)

data class HistoryImportPreview(
    val totalFound: Int,
    val newEntriesCount: Int,
    val duplicateCount: Int,
    val skippedEntryCount: Int,
    val dateSpan: String,
    val isLegacyFormat: Boolean,
    val newCustomEmotionsCount: Int = 0
)

data class PendingHistoryExport(
    val fileName: String,
    val format: ExportFileFormat
)

data class HistoryStatusDialogState(
    val title: String,
    val message: String
)

data class HistoryUiState(
    val selectedTab: HistoryTab = HistoryTab.TRENDS,
    val monthGroups: List<HistoryMonthGroup> = emptyList(),
    val expandedMonthKeys: Set<String> = emptySet(),
    val expandedEntryIds: Set<Long> = emptySet(),
    val isMenuExpanded: Boolean = false,
    val isEditMode: Boolean = false,
    val pendingDeleteEntry: HistoryEntryItem? = null,
    val pendingDeleteMonth: HistoryMonthGroup? = null,
    val dontAskDeleteAgainChecked: Boolean = false,
    val trendsRangeMode: TrendsRangeMode = TrendsRangeMode.WEEKS,
    val trendsAmountText: String = "1",
    val trendsStartDate: LocalDate = LocalDate.now().minusWeeks(1),
    val trendsEndDate: LocalDate = LocalDate.now(),
    val activeTrendsDatePicker: TrendsDatePickerTarget? = null,
    val trendsErrorMessage: String? = null,
    val trendsData: HistoryTrendsData? = null,
    val isTrendsRangeExpanded: Boolean = true,
    val isTrendsActivityExpanded: Boolean = true,
    val isTrendsEmotionFrequencyExpanded: Boolean = true,
    val isTrendsUnfeltEmotionsExpanded: Boolean = false,
    val isExportDialogVisible: Boolean = false,
    val exportFormat: ExportFileFormat = ExportFileFormat.HTML,
    val exportUnit: ExportRangeUnit = ExportRangeUnit.WEEKS,
    val exportAmountText: String = "1",
    val exportFileName: String = "",
    val exportErrorMessage: String? = null,
    val isExporting: Boolean = false,
    val pendingExport: PendingHistoryExport? = null,
    val pendingImportPicker: Boolean = false,
    val isImporting: Boolean = false,
    val pendingImportPreview: HistoryImportPreview? = null,
    val statusDialog: HistoryStatusDialogState? = null
)