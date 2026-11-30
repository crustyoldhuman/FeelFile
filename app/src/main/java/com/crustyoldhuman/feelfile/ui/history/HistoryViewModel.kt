package com.crustyoldhuman.feelfile.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crustyoldhuman.feelfile.data.FeelLogRepository
import com.crustyoldhuman.feelfile.export.ExportRangeUnit
import com.crustyoldhuman.feelfile.export.HistoryHtmlExporter
import com.crustyoldhuman.feelfile.model.Emotion
import com.crustyoldhuman.feelfile.model.EmotionCatalog
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.model.FeelEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.round

class HistoryViewModel(
    private val repository: FeelLogRepository
) : ViewModel() {

    private data class HistoryUiControls(
        val selectedTab: HistoryTab = HistoryTab.ENTRIES,
        val isMenuExpanded: Boolean = false,
        val isEditMode: Boolean = false,
        val pendingDeleteEntryId: Long? = null,
        val dontAskDeleteAgainChecked: Boolean = false,
        val trendsUnit: ExportRangeUnit = ExportRangeUnit.WEEKS,
        val trendsAmountText: String = "1",
        val trendsErrorMessage: String? = null,
        val isExportDialogVisible: Boolean = false,
        val exportUnit: ExportRangeUnit = ExportRangeUnit.WEEKS,
        val exportAmountText: String = "1",
        val exportFileName: String = "",
        val exportErrorMessage: String? = null,
        val isExporting: Boolean = false,
        val pendingExportFileName: String? = null,
        val exportStatusMessage: String? = null
    )

    private val expandedEntryIds = MutableStateFlow<Set<Long>>(emptySet())
    private val uiControls = MutableStateFlow(HistoryUiControls())
    private var stagedExportHtml: String? = null
    private var skipDeleteConfirmation: Boolean = repository.shouldSkipDeleteConfirmation()

    val uiState: StateFlow<HistoryUiState> = combine(
        repository.entries,
        expandedEntryIds,
        uiControls
    ) { entries, expandedIds, controls ->
        val items = entries.map { entry ->
            HistoryEntryItem(
                id = entry.id,
                formattedDateTime = formatTimestamp(entry.timestampMillis),
                emotions = entry.emotionIds.mapNotNull(EmotionCatalog::byId),
                isExpanded = entry.id in expandedIds
            )
        }
        val pendingDeleteEntry = controls.pendingDeleteEntryId?.let { targetId ->
            items.firstOrNull { it.id == targetId }
        }
        val trendsData = if (controls.selectedTab == HistoryTab.TRENDS) {
            val validationError = validateAmountText(controls.trendsAmountText, controls.trendsUnit)
            val parsedAmount = controls.trendsAmountText.toIntOrNull()
            if (validationError == null && parsedAmount != null) {
                buildTrendsData(
                    allEntries = entries,
                    amount = parsedAmount,
                    unit = controls.trendsUnit
                )
            } else {
                null
            }
        } else {
            null
        }
        HistoryUiState(
            selectedTab = controls.selectedTab,
            entries = items,
            isMenuExpanded = controls.isMenuExpanded,
            isEditMode = controls.isEditMode,
            pendingDeleteEntry = pendingDeleteEntry,
            dontAskDeleteAgainChecked = controls.dontAskDeleteAgainChecked,
            trendsUnit = controls.trendsUnit,
            trendsAmountText = controls.trendsAmountText,
            trendsErrorMessage = controls.trendsErrorMessage,
            trendsData = trendsData,
            isExportDialogVisible = controls.isExportDialogVisible,
            exportUnit = controls.exportUnit,
            exportAmountText = controls.exportAmountText,
            exportFileName = controls.exportFileName,
            exportErrorMessage = controls.exportErrorMessage,
            isExporting = controls.isExporting,
            pendingExportFileName = controls.pendingExportFileName,
            exportStatusMessage = controls.exportStatusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    init {
        viewModelScope.launch {
            repository.loadEntries()
        }
    }

    fun onToggleExpand(entryId: Long) {
        expandedEntryIds.update { current ->
            if (entryId in current) current - entryId else current + entryId
        }
    }

    fun onMenuExpandedChanged(expanded: Boolean) {
        uiControls.update { it.copy(isMenuExpanded = expanded) }
    }

    fun onTabSelected(tab: HistoryTab) {
        uiControls.update { current ->
            if (tab == HistoryTab.TRENDS) {
                val sanitizedAmount = current.trendsAmountText.toIntOrNull()?.let { value ->
                    val max = if (current.trendsUnit == ExportRangeUnit.WEEKS) {
                        MAX_EXPORT_WEEKS
                    } else {
                        MAX_EXPORT_MONTHS
                    }
                    value.coerceIn(1, max)
                } ?: 1
                current.copy(
                    selectedTab = tab,
                    isEditMode = false,
                    pendingDeleteEntryId = null,
                    dontAskDeleteAgainChecked = false,
                    trendsAmountText = sanitizedAmount.toString(),
                    trendsErrorMessage = null
                )
            } else {
                current.copy(selectedTab = tab)
            }
        }
    }

    fun onTrendsUnitSelected(unit: ExportRangeUnit) {
        uiControls.update { current ->
            val parsed = current.trendsAmountText.toIntOrNull()
            val adjusted = when (unit) {
                ExportRangeUnit.WEEKS -> (parsed ?: 1).coerceIn(1, MAX_EXPORT_WEEKS)
                ExportRangeUnit.MONTHS -> (parsed ?: 1).coerceIn(1, MAX_EXPORT_MONTHS)
            }
            current.copy(
                trendsUnit = unit,
                trendsAmountText = adjusted.toString(),
                trendsErrorMessage = null
            )
        }
    }

    fun onTrendsAmountTextChanged(rawText: String) {
        val digitsOnly = rawText.filter { it.isDigit() }.take(MAX_MONTH_DIGITS)
        uiControls.update { current ->
            val error = validateAmountText(digitsOnly, current.trendsUnit)
            current.copy(
                trendsAmountText = digitsOnly,
                trendsErrorMessage = error
            )
        }
    }

    fun onTrendsAmountStepped(delta: Int) {
        uiControls.update { current ->
            val max = if (current.trendsUnit == ExportRangeUnit.WEEKS) {
                MAX_EXPORT_WEEKS
            } else {
                MAX_EXPORT_MONTHS
            }
            val currentVal = current.trendsAmountText.toIntOrNull() ?: 1
            val nextVal = (currentVal + delta).coerceIn(1, max)
            current.copy(
                trendsAmountText = nextVal.toString(),
                trendsErrorMessage = null
            )
        }
    }

    fun onEnterEditMode() {
        uiControls.update {
            it.copy(
                selectedTab = HistoryTab.ENTRIES,
                isMenuExpanded = false,
                isEditMode = true
            )
        }
    }

    fun onFinishEditing() {
        uiControls.update {
            it.copy(
                isEditMode = false,
                pendingDeleteEntryId = null,
                dontAskDeleteAgainChecked = false
            )
        }
    }

    fun onRequestDeleteEntry(entryId: Long) {
        if (skipDeleteConfirmation) {
            deleteEntryById(entryId)
        } else {
            uiControls.update {
                it.copy(
                    pendingDeleteEntryId = entryId,
                    dontAskDeleteAgainChecked = false
                )
            }
        }
    }

    fun onDontAskDeleteAgainChanged(checked: Boolean) {
        uiControls.update { it.copy(dontAskDeleteAgainChecked = checked) }
    }

    fun onDismissDeleteDialog() {
        uiControls.update {
            it.copy(
                pendingDeleteEntryId = null,
                dontAskDeleteAgainChecked = false
            )
        }
    }

    fun onConfirmDeleteEntry() {
        val current = uiControls.value
        val targetId = current.pendingDeleteEntryId ?: return
        if (current.dontAskDeleteAgainChecked) {
            skipDeleteConfirmation = true
            repository.setSkipDeleteConfirmation(true)
        }
        uiControls.update {
            it.copy(
                pendingDeleteEntryId = null,
                dontAskDeleteAgainChecked = false
            )
        }
        deleteEntryById(targetId)
    }

    private fun deleteEntryById(entryId: Long) {
        expandedEntryIds.update { it - entryId }
        viewModelScope.launch {
            repository.deleteEntry(entryId)
        }
    }

    fun onOpenExportDialog() {
        uiControls.update { current ->
            val sanitizedAmount = current.exportAmountText.toIntOrNull()?.let { value ->
                if (current.exportUnit == ExportRangeUnit.WEEKS) {
                    value.coerceIn(1, MAX_EXPORT_WEEKS)
                } else {
                    value.coerceIn(1, MAX_EXPORT_MONTHS)
                }
            } ?: 1
            current.copy(
                isMenuExpanded = false,
                isExportDialogVisible = true,
                exportAmountText = sanitizedAmount.toString(),
                exportFileName = HistoryHtmlExporter.suggestedBaseFileName(),
                exportErrorMessage = null
            )
        }
    }

    fun onDismissExportDialog() {
        if (uiControls.value.isExporting) return
        uiControls.update {
            it.copy(
                isExportDialogVisible = false,
                exportErrorMessage = null
            )
        }
    }

    fun onExportUnitSelected(unit: ExportRangeUnit) {
        uiControls.update { current ->
            val parsed = current.exportAmountText.toIntOrNull()
            val adjusted = when (unit) {
                ExportRangeUnit.WEEKS -> (parsed ?: 1).coerceIn(1, MAX_EXPORT_WEEKS)
                ExportRangeUnit.MONTHS -> (parsed ?: 1).coerceIn(1, MAX_EXPORT_MONTHS)
            }
            current.copy(
                exportUnit = unit,
                exportAmountText = adjusted.toString(),
                exportErrorMessage = null
            )
        }
    }

    fun onExportAmountTextChanged(rawText: String) {
        val digitsOnly = rawText.filter { it.isDigit() }.take(MAX_MONTH_DIGITS)
        uiControls.update { current ->
            val error = validateAmountText(digitsOnly, current.exportUnit)
            current.copy(
                exportAmountText = digitsOnly,
                exportErrorMessage = error
            )
        }
    }

    fun onExportAmountStepped(delta: Int) {
        uiControls.update { current ->
            val max = if (current.exportUnit == ExportRangeUnit.WEEKS) {
                MAX_EXPORT_WEEKS
            } else {
                MAX_EXPORT_MONTHS
            }
            val currentVal = current.exportAmountText.toIntOrNull() ?: 1
            val nextVal = (currentVal + delta).coerceIn(1, max)
            current.copy(
                exportAmountText = nextVal.toString(),
                exportErrorMessage = null
            )
        }
    }

    fun onExportFileNameChanged(rawName: String) {
        val sanitized = HistoryHtmlExporter.sanitizeFileNameInput(rawName)
        uiControls.update { it.copy(exportFileName = sanitized) }
    }

    fun onConfirmExport() {
        val current = uiControls.value
        if (current.isExporting) return

        val validationError = validateAmountText(current.exportAmountText, current.exportUnit)
        val amount = current.exportAmountText.toIntOrNull()
        if (validationError != null || amount == null) {
            uiControls.update {
                it.copy(
                    exportErrorMessage = validationError ?: "Enter a valid number."
                )
            }
            return
        }

        val unit = current.exportUnit
        val requestedFileName = current.exportFileName
        uiControls.update {
            it.copy(
                isExporting = true,
                exportErrorMessage = null,
                exportStatusMessage = null
            )
        }

        viewModelScope.launch {
            val allEntries = repository.entries.value
            val now = ZonedDateTime.now()
            val filtered = withContext(Dispatchers.Default) {
                HistoryHtmlExporter.filterEntries(
                    entries = allEntries,
                    amount = amount,
                    unit = unit,
                    now = now
                )
            }

            if (filtered.isEmpty()) {
                val unitWord = if (amount == 1) {
                    unit.singularLabel
                } else {
                    unit.pluralLabel.lowercase(Locale.US)
                }
                uiControls.update {
                    it.copy(
                        isExporting = false,
                        exportErrorMessage = "No entries found in the last $amount $unitWord."
                    )
                }
                return@launch
            }

            val html = withContext(Dispatchers.Default) {
                HistoryHtmlExporter.buildHtml(
                    entries = filtered,
                    amount = amount,
                    unit = unit,
                    now = now
                )
            }
            val fileName = HistoryHtmlExporter.resolveFileName(
                rawBaseName = requestedFileName,
                now = now
            )

            stagedExportHtml = html
            uiControls.update {
                it.copy(
                    isExporting = false,
                    isExportDialogVisible = false,
                    pendingExportFileName = fileName
                )
            }
        }
    }

    fun onExportPickerLaunched() {
        uiControls.update { it.copy(pendingExportFileName = null) }
    }

    fun consumeStagedExportHtml(): String? {
        val html = stagedExportHtml
        stagedExportHtml = null
        return html
    }

    fun onExportCancelled() {
        stagedExportHtml = null
    }

    fun onExportCompleted(success: Boolean) {
        uiControls.update {
            it.copy(
                exportStatusMessage = if (success) {
                    "History exported as HTML."
                } else {
                    "Failed to save exported HTML file."
                }
            )
        }
    }

    fun onDismissExportStatus() {
        uiControls.update { it.copy(exportStatusMessage = null) }
    }

    private fun validateAmountText(text: String, unit: ExportRangeUnit): String? {
        if (text.isBlank()) return "Enter a number."
        val parsed = text.toIntOrNull() ?: return "Enter a valid number."
        if (parsed < 1) return "Enter at least 1."
        if (unit == ExportRangeUnit.WEEKS && parsed > MAX_EXPORT_WEEKS) {
            return "Weeks must be between 1 and $MAX_EXPORT_WEEKS."
        }
        return null
    }

    private fun buildTrendsData(
        allEntries: List<FeelEntry>,
        amount: Int,
        unit: ExportRangeUnit
    ): HistoryTrendsData {
        val now = ZonedDateTime.now()
        val zoneId = ZoneId.systemDefault()
        val locale = Locale.getDefault()
        val filtered = HistoryHtmlExporter.filterEntries(
            entries = allEntries,
            amount = amount,
            unit = unit,
            now = now
        )

        val unitWord = if (amount == 1) {
            unit.singularLabel
        } else {
            unit.pluralLabel.lowercase(Locale.US)
        }
        val rangeLabel = "Last $amount $unitWord"

        if (filtered.isEmpty()) {
            return HistoryTrendsData(
                rangeLabel = rangeLabel,
                includedDateSpan = "None",
                totalEntries = 0,
                totalFeelsLogged = 0,
                averageFeelsPerEntry = 0.0,
                categoryStats = EmotionCategory.entries.map { CategoryTrendStat(it, 0, 0.0) },
                dominantCategory = null,
                positiveToNegativeRatio = "—",
                positiveToNeutralRatio = "—",
                emotionFrequencies = emptyList(),
                monthlyBreakdown = emptyList()
            )
        }

        val spanFormatter = DateTimeFormatter.ofPattern(SPAN_DATE_PATTERN, locale)
        val monthFormatter = DateTimeFormatter.ofPattern(MONTH_HEADER_PATTERN, locale)
        val catalogOrder = EmotionCatalog.allEmotions
            .mapIndexed { index, emotion -> emotion.id to index }
            .toMap()

        val resolvedEntries = filtered.map { entry ->
            val zonedTime = Instant.ofEpochMilli(entry.timestampMillis).atZone(zoneId)
            val emotions = entry.emotionIds.mapNotNull(EmotionCatalog::byId)
            Triple(entry, zonedTime, emotions)
        }

        val totalEntries = resolvedEntries.size
        val emotionCounts = mutableMapOf<Emotion, Int>()
        val categoryCounts = EmotionCategory.entries.associateWith { 0 }.toMutableMap()
        var totalFeelsLogged = 0

        resolvedEntries.forEach { (_, _, emotions) ->
            emotions.forEach { emotion ->
                emotionCounts[emotion] = (emotionCounts[emotion] ?: 0) + 1
                categoryCounts[emotion.category] = (categoryCounts[emotion.category] ?: 0) + 1
                totalFeelsLogged++
            }
        }

        val oldest = spanFormatter.format(resolvedEntries.last().second)
        val newest = spanFormatter.format(resolvedEntries.first().second)
        val includedDateSpan = if (oldest == newest) oldest else "$oldest – $newest"

        val categoryStats = EmotionCategory.entries.map { category ->
            val count = categoryCounts[category] ?: 0
            val pct = if (totalFeelsLogged > 0) (count * 100.0) / totalFeelsLogged else 0.0
            CategoryTrendStat(
                category = category,
                count = count,
                percentage = pct
            )
        }

        val dominantCategory = categoryStats
            .maxByOrNull { it.count }
            ?.takeIf { it.count > 0 }

        val positiveCount = categoryCounts[EmotionCategory.POSITIVE] ?: 0
        val neutralCount = categoryCounts[EmotionCategory.NEUTRAL] ?: 0
        val negativeCount = categoryCounts[EmotionCategory.NEGATIVE] ?: 0

        val sortedEmotionEntries = emotionCounts.entries.sortedWith(
            compareBy(
                { -it.value },
                { catalogOrder[it.key.id] ?: Int.MAX_VALUE }
            )
        )
        val maxFrequency = sortedEmotionEntries.firstOrNull()?.value?.coerceAtLeast(1) ?: 1

        val emotionFrequencies = sortedEmotionEntries.map { (emotion, count) ->
            EmotionTrendItem(
                emotion = emotion,
                count = count,
                entryPercentage = (count * 100.0) / totalEntries,
                relativeBarFraction = count.toFloat() / maxFrequency.toFloat()
            )
        }

        val entriesByMonth = linkedMapOf<YearMonth, MutableList<List<Emotion>>>()
        resolvedEntries.forEach { (_, zonedTime, emotions) ->
            val yearMonth = YearMonth.from(zonedTime)
            entriesByMonth.getOrPut(yearMonth) { mutableListOf() }.add(emotions)
        }

        val monthlyBreakdown = entriesByMonth.map { (yearMonth, monthEmotionLists) ->
            var monthPositive = 0
            var monthNeutral = 0
            var monthNegative = 0
            monthEmotionLists.forEach { emotions ->
                emotions.forEach { emotion ->
                    when (emotion.category) {
                        EmotionCategory.POSITIVE -> monthPositive++
                        EmotionCategory.NEUTRAL -> monthNeutral++
                        EmotionCategory.NEGATIVE -> monthNegative++
                    }
                }
            }
            MonthlyTrendItem(
                monthLabel = monthFormatter.format(yearMonth.atDay(1)),
                entryCount = monthEmotionLists.size,
                totalFeels = monthPositive + monthNeutral + monthNegative,
                positiveCount = monthPositive,
                neutralCount = monthNeutral,
                negativeCount = monthNegative
            )
        }

        return HistoryTrendsData(
            rangeLabel = rangeLabel,
            includedDateSpan = includedDateSpan,
            totalEntries = totalEntries,
            totalFeelsLogged = totalFeelsLogged,
            averageFeelsPerEntry = totalFeelsLogged.toDouble() / totalEntries.toDouble(),
            categoryStats = categoryStats,
            dominantCategory = dominantCategory,
            positiveToNegativeRatio = formatRatio(positiveCount, negativeCount, locale),
            positiveToNeutralRatio = formatRatio(positiveCount, neutralCount, locale),
            emotionFrequencies = emotionFrequencies,
            monthlyBreakdown = monthlyBreakdown
        )
    }

    private fun formatRatio(first: Int, second: Int, locale: Locale): String {
        if (first == 0 && second == 0) return "—"
        if (second == 0) return "$first : 0"
        if (first == 0) return "0 : $second"
        return if (first >= second) {
            "${formatCompactDecimal(first.toDouble() / second.toDouble(), locale)} : 1"
        } else {
            "1 : ${formatCompactDecimal(second.toDouble() / first.toDouble(), locale)}"
        }
    }

    private fun formatCompactDecimal(value: Double, locale: Locale): String {
        val rounded = round(value * 10.0) / 10.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toInt().toString()
        } else {
            String.format(locale, "%.1f", rounded)
        }
    }

    private fun formatTimestamp(timestampMillis: Long): String {
        val localDateTime = Instant.ofEpochMilli(timestampMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
        val formatter = DateTimeFormatter.ofPattern(DATE_TIME_PATTERN, Locale.getDefault())
        return formatter.format(localDateTime)
    }

    companion object {
        private const val DATE_TIME_PATTERN = "MMM d, yyyy • h:mm a"
        private const val SPAN_DATE_PATTERN = "MMM d, yyyy"
        private const val MONTH_HEADER_PATTERN = "MMMM yyyy"
        const val MAX_EXPORT_WEEKS = 4
        const val MAX_EXPORT_MONTHS = 9999
        private const val MAX_MONTH_DIGITS = 4

        fun factory(repository: FeelLogRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(HistoryViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    return requireNotNull(modelClass.cast(HistoryViewModel(repository)))
                }
            }
        }
    }
}