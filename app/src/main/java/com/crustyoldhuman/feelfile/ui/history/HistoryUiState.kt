package com.crustyoldhuman.feelfile.ui.history

import com.crustyoldhuman.feelfile.export.ExportRangeUnit
import com.crustyoldhuman.feelfile.model.Emotion
import com.crustyoldhuman.feelfile.model.EmotionCategory

enum class HistoryTab(val label: String) {
    ENTRIES("Entries"),
    TRENDS("Trends")
}

data class HistoryEntryItem(
    val id: Long,
    val formattedDateTime: String,
    val emotions: List<Emotion>,
    val isExpanded: Boolean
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

data class MonthlyTrendItem(
    val monthLabel: String,
    val entryCount: Int,
    val totalFeels: Int,
    val positiveCount: Int,
    val neutralCount: Int,
    val negativeCount: Int
)

data class HistoryTrendsData(
    val rangeLabel: String,
    val includedDateSpan: String,
    val totalEntries: Int,
    val totalFeelsLogged: Int,
    val averageFeelsPerEntry: Double,
    val categoryStats: List<CategoryTrendStat>,
    val dominantCategory: CategoryTrendStat?,
    val positiveToNegativeRatio: String,
    val positiveToNeutralRatio: String,
    val emotionFrequencies: List<EmotionTrendItem>,
    val monthlyBreakdown: List<MonthlyTrendItem>
)

data class HistoryUiState(
    val selectedTab: HistoryTab = HistoryTab.ENTRIES,
    val entries: List<HistoryEntryItem> = emptyList(),
    val isMenuExpanded: Boolean = false,
    val isEditMode: Boolean = false,
    val pendingDeleteEntry: HistoryEntryItem? = null,
    val dontAskDeleteAgainChecked: Boolean = false,
    val trendsUnit: ExportRangeUnit = ExportRangeUnit.WEEKS,
    val trendsAmountText: String = "1",
    val trendsErrorMessage: String? = null,
    val trendsData: HistoryTrendsData? = null,
    val isExportDialogVisible: Boolean = false,
    val exportUnit: ExportRangeUnit = ExportRangeUnit.WEEKS,
    val exportAmountText: String = "1",
    val exportFileName: String = "",
    val exportErrorMessage: String? = null,
    val isExporting: Boolean = false,
    val pendingExportFileName: String? = null,
    val exportStatusMessage: String? = null
)