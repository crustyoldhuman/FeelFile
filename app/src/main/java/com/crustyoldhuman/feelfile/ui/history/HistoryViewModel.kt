// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crustyoldhuman.feelfile.data.FeelLogRepository
import com.crustyoldhuman.feelfile.export.ExportFileFormat
import com.crustyoldhuman.feelfile.export.ExportRangeUnit
import com.crustyoldhuman.feelfile.export.HistoryHtmlExporter
import com.crustyoldhuman.feelfile.export.HistoryHtmlImporter
import com.crustyoldhuman.feelfile.export.HistoryPdfExporter
import com.crustyoldhuman.feelfile.export.HtmlImportFormat
import com.crustyoldhuman.feelfile.export.HtmlImportParseResult
import com.crustyoldhuman.feelfile.model.CustomEmotion
import com.crustyoldhuman.feelfile.model.Emotion
import com.crustyoldhuman.feelfile.model.EmotionCatalog
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.model.FeelEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.round

class HistoryViewModel(
    private val repository: FeelLogRepository
) : ViewModel() {

    sealed class StagedExportPayload(val format: ExportFileFormat) {
        class Html(val content: String) : StagedExportPayload(ExportFileFormat.HTML)
        class Pdf(val bytes: ByteArray) : StagedExportPayload(ExportFileFormat.PDF)
    }

    private data class HistoryUiControls(
        val selectedTab: HistoryTab = HistoryTab.TRENDS,
        val isMenuExpanded: Boolean = false,
        val isEditMode: Boolean = false,
        val pendingDeleteEntryId: Long? = null,
        val pendingDeleteMonthKey: String? = null,
        val dontAskDeleteAgainChecked: Boolean = false,
        val trendsRangeMode: TrendsRangeMode = TrendsRangeMode.WEEKS,
        val trendsAmountText: String = "1",
        val trendsStartDate: LocalDate = LocalDate.now().minusWeeks(1),
        val trendsEndDate: LocalDate = LocalDate.now(),
        val activeTrendsDatePicker: TrendsDatePickerTarget? = null,
        val trendsErrorMessage: String? = null,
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

    private data class TrendsQuery(
        val rangeMode: TrendsRangeMode,
        val amountText: String,
        val startDate: LocalDate,
        val endDate: LocalDate
    )

    private val initialControls = createInitialControls()
    private val expandedMonthKeys = MutableStateFlow(setOf(YearMonth.now().toString()))
    private val expandedEntryIds = MutableStateFlow<Set<Long>>(emptySet())
    private val uiControls = MutableStateFlow(initialControls)
    private var stagedExportPayload: StagedExportPayload? = null
    private var stagedImportResult: HtmlImportParseResult.Success? = null
    private var skipDeleteConfirmation: Boolean = repository.shouldSkipDeleteConfirmation()

    private val monthGroupsFlow: Flow<List<HistoryMonthGroup>> = combine(
        repository.entries,
        repository.customEmotions
    ) { entries, customEmotions ->
        entries to customEmotions
    }
        .map { (entries, customEmotions) ->
            if (entries.isEmpty()) return@map emptyList()
            val customById = customEmotions
                .map(CustomEmotion::toEmotion)
                .associateBy { it.id }
            val zoneId = ZoneId.systemDefault()
            val locale = Locale.getDefault()
            val entryFormatter = DateTimeFormatter.ofPattern(DATE_TIME_PATTERN, locale)
            val monthHeaderFormatter = DateTimeFormatter.ofPattern(MONTH_GROUP_HEADER_PATTERN, locale)
            val weekFields = WeekFields.of(locale)

            val grouped = linkedMapOf<YearMonth, MutableList<Pair<FeelEntry, ZonedDateTime>>>()
            entries.forEach { entry ->
                val zonedTime = Instant.ofEpochMilli(entry.timestampMillis).atZone(zoneId)
                val yearMonth = YearMonth.from(zonedTime)
                grouped.getOrPut(yearMonth) { mutableListOf() }.add(entry to zonedTime)
            }

            grouped.map { (yearMonth, monthEntries) ->
                val minWeekOfMonth = yearMonth.atDay(1).get(weekFields.weekOfMonth())
                val maxWeekOfMonth = yearMonth.atEndOfMonth().get(weekFields.weekOfMonth())
                val weekSpan = (maxWeekOfMonth - minWeekOfMonth).coerceAtLeast(1)

                val weekKeys = IntArray(monthEntries.size) { index ->
                    val zonedTime = monthEntries[index].second
                    zonedTime.get(weekFields.weekBasedYear()) * 100 +
                            zonedTime.get(weekFields.weekOfWeekBasedYear())
                }
                val items = monthEntries.mapIndexed { index, (entry, zonedTime) ->
                    val prevSameWeek = index > 0 && weekKeys[index - 1] == weekKeys[index]
                    val nextSameWeek = index < monthEntries.lastIndex && weekKeys[index + 1] == weekKeys[index]
                    val connector = when {
                        prevSameWeek && nextSameWeek -> WeekConnectorPosition.MIDDLE
                        !prevSameWeek && nextSameWeek -> WeekConnectorPosition.START
                        prevSameWeek && !nextSameWeek -> WeekConnectorPosition.END
                        else -> WeekConnectorPosition.STANDALONE
                    }
                    val weekOfMonth = zonedTime.get(weekFields.weekOfMonth())
                    val weekProgress = ((weekOfMonth - minWeekOfMonth).toFloat() / weekSpan.toFloat())
                        .coerceIn(0f, 1f)
                    val resolvedEmotions = entry.emotionIds.mapNotNull { id ->
                        EmotionCatalog.resolveById(id, customById)
                    }
                    var positiveCount = 0
                    var neutralCount = 0
                    var negativeCount = 0
                    resolvedEmotions.forEach { emotion ->
                        when (emotion.category) {
                            EmotionCategory.POSITIVE -> positiveCount++
                            EmotionCategory.NEUTRAL -> neutralCount++
                            EmotionCategory.NEGATIVE -> negativeCount++
                        }
                    }
                    HistoryEntryItem(
                        id = entry.id,
                        formattedDateTime = entryFormatter.format(zonedTime),
                        emotions = resolvedEmotions,
                        note = entry.note?.trim()?.takeIf { it.isNotEmpty() },
                        positiveCount = positiveCount,
                        neutralCount = neutralCount,
                        negativeCount = negativeCount,
                        weekConnector = connector,
                        weekProgress = weekProgress
                    )
                }
                HistoryMonthGroup(
                    yearMonthKey = yearMonth.toString(),
                    headerLabel = monthHeaderFormatter.format(yearMonth.atDay(1)),
                    entries = items
                )
            }
        }
        .flowOn(Dispatchers.Default)

    private val trendsQuery: Flow<TrendsQuery> = uiControls
        .map { controls ->
            TrendsQuery(
                rangeMode = controls.trendsRangeMode,
                amountText = controls.trendsAmountText,
                startDate = controls.trendsStartDate,
                endDate = controls.trendsEndDate
            )
        }
        .distinctUntilChanged()

    private val trendsDataFlow: Flow<HistoryTrendsData?> = combine(
        repository.entries,
        repository.customEmotions,
        trendsQuery
    ) { entries, customEmotions, query ->
        Triple(entries, customEmotions, query)
    }
        .conflate()
        .map { (entries, customEmotions, query) ->
            when (query.rangeMode) {
                TrendsRangeMode.WEEKS, TrendsRangeMode.MONTHS -> {
                    val unit = if (query.rangeMode == TrendsRangeMode.WEEKS) {
                        ExportRangeUnit.WEEKS
                    } else {
                        ExportRangeUnit.MONTHS
                    }
                    val validationError = validateAmountText(query.amountText, unit)
                    val parsedAmount = query.amountText.toIntOrNull()
                    if (validationError == null && parsedAmount != null) {
                        buildTrendsDataForRelativeRange(
                            allEntries = entries,
                            customEmotions = customEmotions,
                            amount = parsedAmount,
                            unit = unit
                        )
                    } else {
                        null
                    }
                }
                TrendsRangeMode.RANGE -> {
                    buildTrendsDataForDateRange(
                        allEntries = entries,
                        customEmotions = customEmotions,
                        startDate = query.startDate,
                        endDate = query.endDate
                    )
                }
            }
        }
        .flowOn(Dispatchers.Default)

    val uiState: StateFlow<HistoryUiState> = combine(
        monthGroupsFlow,
        expandedMonthKeys,
        expandedEntryIds,
        trendsDataFlow,
        uiControls
    ) { monthGroups, expandedMonths, expandedIds, trendsData, controls ->
        val pendingDeleteEntry = controls.pendingDeleteEntryId?.let { targetId ->
            monthGroups.firstNotNullOfOrNull { group ->
                group.entries.firstOrNull { it.id == targetId }
            }
        }
        val pendingDeleteMonth = controls.pendingDeleteMonthKey?.let { targetMonthKey ->
            monthGroups.firstOrNull { it.yearMonthKey == targetMonthKey }
        }
        HistoryUiState(
            selectedTab = controls.selectedTab,
            monthGroups = monthGroups,
            expandedMonthKeys = expandedMonths,
            expandedEntryIds = expandedIds,
            isMenuExpanded = controls.isMenuExpanded,
            isEditMode = controls.isEditMode,
            pendingDeleteEntry = pendingDeleteEntry,
            pendingDeleteMonth = pendingDeleteMonth,
            dontAskDeleteAgainChecked = controls.dontAskDeleteAgainChecked,
            trendsRangeMode = controls.trendsRangeMode,
            trendsAmountText = controls.trendsAmountText,
            trendsStartDate = controls.trendsStartDate,
            trendsEndDate = controls.trendsEndDate,
            activeTrendsDatePicker = controls.activeTrendsDatePicker,
            trendsErrorMessage = controls.trendsErrorMessage,
            trendsData = trendsData,
            isTrendsRangeExpanded = controls.isTrendsRangeExpanded,
            isTrendsActivityExpanded = controls.isTrendsActivityExpanded,
            isTrendsEmotionFrequencyExpanded = controls.isTrendsEmotionFrequencyExpanded,
            isTrendsUnfeltEmotionsExpanded = controls.isTrendsUnfeltEmotionsExpanded,
            isExportDialogVisible = controls.isExportDialogVisible,
            exportFormat = controls.exportFormat,
            exportUnit = controls.exportUnit,
            exportAmountText = controls.exportAmountText,
            exportFileName = controls.exportFileName,
            exportErrorMessage = controls.exportErrorMessage,
            isExporting = controls.isExporting,
            pendingExport = controls.pendingExport,
            pendingImportPicker = controls.pendingImportPicker,
            isImporting = controls.isImporting,
            pendingImportPreview = controls.pendingImportPreview,
            statusDialog = controls.statusDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(
            trendsRangeMode = initialControls.trendsRangeMode,
            trendsAmountText = initialControls.trendsAmountText,
            trendsStartDate = initialControls.trendsStartDate,
            trendsEndDate = initialControls.trendsEndDate,
            isTrendsRangeExpanded = initialControls.isTrendsRangeExpanded,
            isTrendsEmotionFrequencyExpanded = initialControls.isTrendsEmotionFrequencyExpanded,
            isTrendsUnfeltEmotionsExpanded = initialControls.isTrendsUnfeltEmotionsExpanded
        )
    )

    init {
        viewModelScope.launch {
            repository.ensureCustomEmotionsLoaded()
            repository.loadEntries()
        }
    }

    fun resetExpandedState() {
        expandedMonthKeys.value = setOf(YearMonth.now().toString())
        expandedEntryIds.value = emptySet()
        var sanitizedToPersist: HistoryUiControls? = null
        uiControls.update { current ->
            val sanitizedAmountText = when (current.trendsRangeMode) {
                TrendsRangeMode.WEEKS -> {
                    (current.trendsAmountText.toIntOrNull() ?: 1)
                        .coerceIn(1, MAX_EXPORT_WEEKS)
                        .toString()
                }
                TrendsRangeMode.MONTHS -> {
                    (current.trendsAmountText.toIntOrNull() ?: 1)
                        .coerceIn(1, MAX_EXPORT_MONTHS)
                        .toString()
                }
                TrendsRangeMode.RANGE -> current.trendsAmountText
            }
            current.copy(
                selectedTab = HistoryTab.TRENDS,
                activeTrendsDatePicker = null,
                trendsAmountText = sanitizedAmountText,
                trendsErrorMessage = null,
                isTrendsActivityExpanded = true
            ).also { updated ->
                if (sanitizedAmountText != current.trendsAmountText) {
                    sanitizedToPersist = updated
                }
            }
        }
        sanitizedToPersist?.let(::persistTrendsRange)
    }

    fun onToggleMonthExpand(yearMonthKey: String) {
        expandedMonthKeys.update { current ->
            if (yearMonthKey in current) current - yearMonthKey else current + yearMonthKey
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
        var sanitizedToPersist: HistoryUiControls? = null
        uiControls.update { current ->
            if (tab == HistoryTab.TRENDS) {
                val sanitizedAmountText = when (current.trendsRangeMode) {
                    TrendsRangeMode.WEEKS -> {
                        (current.trendsAmountText.toIntOrNull() ?: 1)
                            .coerceIn(1, MAX_EXPORT_WEEKS)
                            .toString()
                    }
                    TrendsRangeMode.MONTHS -> {
                        (current.trendsAmountText.toIntOrNull() ?: 1)
                            .coerceIn(1, MAX_EXPORT_MONTHS)
                            .toString()
                    }
                    TrendsRangeMode.RANGE -> current.trendsAmountText
                }
                current.copy(
                    selectedTab = tab,
                    isEditMode = false,
                    pendingDeleteEntryId = null,
                    pendingDeleteMonthKey = null,
                    dontAskDeleteAgainChecked = false,
                    trendsAmountText = sanitizedAmountText,
                    trendsErrorMessage = null
                ).also { updated ->
                    if (sanitizedAmountText != current.trendsAmountText) {
                        sanitizedToPersist = updated
                    }
                }
            } else {
                current.copy(
                    selectedTab = tab,
                    activeTrendsDatePicker = null
                )
            }
        }
        sanitizedToPersist?.let(::persistTrendsRange)
    }

    fun onTrendsRangeModeSelected(mode: TrendsRangeMode) {
        var updatedControls: HistoryUiControls? = null
        uiControls.update { current ->
            val next = when (mode) {
                TrendsRangeMode.WEEKS -> {
                    val parsed = current.trendsAmountText.toIntOrNull()
                    val adjusted = (parsed ?: 1).coerceIn(1, MAX_EXPORT_WEEKS)
                    current.copy(
                        trendsRangeMode = mode,
                        trendsAmountText = adjusted.toString(),
                        trendsErrorMessage = null,
                        activeTrendsDatePicker = null
                    )
                }
                TrendsRangeMode.MONTHS -> {
                    val parsed = current.trendsAmountText.toIntOrNull()
                    val adjusted = (parsed ?: 1).coerceIn(1, MAX_EXPORT_MONTHS)
                    current.copy(
                        trendsRangeMode = mode,
                        trendsAmountText = adjusted.toString(),
                        trendsErrorMessage = null,
                        activeTrendsDatePicker = null
                    )
                }
                TrendsRangeMode.RANGE -> {
                    current.copy(
                        trendsRangeMode = mode,
                        trendsErrorMessage = null
                    )
                }
            }
            updatedControls = next
            next
        }
        updatedControls?.let(::persistTrendsRange)
    }

    fun onTrendsAmountTextChanged(rawText: String) {
        val digitsOnly = rawText.filter { it.isDigit() }.take(MAX_MONTH_DIGITS)
        var updatedControls: HistoryUiControls? = null
        uiControls.update { current ->
            val unit = when (current.trendsRangeMode) {
                TrendsRangeMode.WEEKS -> ExportRangeUnit.WEEKS
                TrendsRangeMode.MONTHS -> ExportRangeUnit.MONTHS
                TrendsRangeMode.RANGE -> return@update current
            }
            val error = validateAmountText(digitsOnly, unit)
            current.copy(
                trendsAmountText = digitsOnly,
                trendsErrorMessage = error
            ).also { updatedControls = it }
        }
        updatedControls?.let(::persistTrendsRange)
    }

    fun onTrendsAmountStepped(delta: Int) {
        var updatedControls: HistoryUiControls? = null
        uiControls.update { current ->
            val max = when (current.trendsRangeMode) {
                TrendsRangeMode.WEEKS -> MAX_EXPORT_WEEKS
                TrendsRangeMode.MONTHS -> MAX_EXPORT_MONTHS
                TrendsRangeMode.RANGE -> return@update current
            }
            val currentVal = current.trendsAmountText.toIntOrNull() ?: 1
            val nextVal = (currentVal + delta).coerceIn(1, max)
            current.copy(
                trendsAmountText = nextVal.toString(),
                trendsErrorMessage = null
            ).also { updatedControls = it }
        }
        updatedControls?.let(::persistTrendsRange)
    }

    fun onOpenTrendsDatePicker(target: TrendsDatePickerTarget) {
        uiControls.update { it.copy(activeTrendsDatePicker = target) }
    }

    fun onDismissTrendsDatePicker() {
        uiControls.update { it.copy(activeTrendsDatePicker = null) }
    }

    fun onTrendsDateSelected(target: TrendsDatePickerTarget, selectedDate: LocalDate) {
        var updatedControls: HistoryUiControls? = null
        uiControls.update { current ->
            val next = when (target) {
                TrendsDatePickerTarget.START -> {
                    val adjustedEnd = if (selectedDate.isAfter(current.trendsEndDate)) {
                        selectedDate
                    } else {
                        current.trendsEndDate
                    }
                    current.copy(
                        trendsStartDate = selectedDate,
                        trendsEndDate = adjustedEnd,
                        activeTrendsDatePicker = null
                    )
                }
                TrendsDatePickerTarget.END -> {
                    val adjustedStart = if (selectedDate.isBefore(current.trendsStartDate)) {
                        selectedDate
                    } else {
                        current.trendsStartDate
                    }
                    current.copy(
                        trendsStartDate = adjustedStart,
                        trendsEndDate = selectedDate,
                        activeTrendsDatePicker = null
                    )
                }
            }
            updatedControls = next
            next
        }
        updatedControls?.let(::persistTrendsRange)
    }

    fun onToggleTrendsRangeExpand() {
        var nextExpanded = true
        uiControls.update { current ->
            nextExpanded = !current.isTrendsRangeExpanded
            current.copy(
                isTrendsRangeExpanded = nextExpanded,
                activeTrendsDatePicker = if (nextExpanded) current.activeTrendsDatePicker else null
            )
        }
        repository.setTrendsRangeExpanded(nextExpanded)
    }

    fun onToggleTrendsActivityExpand() {
        uiControls.update { it.copy(isTrendsActivityExpanded = !it.isTrendsActivityExpanded) }
    }

    fun onToggleTrendsEmotionFrequencyExpand() {
        var nextExpanded = true
        uiControls.update { current ->
            nextExpanded = !current.isTrendsEmotionFrequencyExpanded
            current.copy(isTrendsEmotionFrequencyExpanded = nextExpanded)
        }
        repository.setTrendsEmotionFrequencyExpanded(nextExpanded)
    }

    fun onToggleTrendsUnfeltEmotionsExpand() {
        var nextExpanded = false
        uiControls.update { current ->
            nextExpanded = !current.isTrendsUnfeltEmotionsExpanded
            current.copy(isTrendsUnfeltEmotionsExpanded = nextExpanded)
        }
        repository.setTrendsUnfeltEmotionsExpanded(nextExpanded)
    }

    fun onEnterEditMode() {
        uiControls.update {
            it.copy(
                selectedTab = HistoryTab.ENTRIES,
                isMenuExpanded = false,
                isEditMode = true,
                activeTrendsDatePicker = null
            )
        }
    }

    fun onFinishEditing() {
        uiControls.update {
            it.copy(
                isEditMode = false,
                pendingDeleteEntryId = null,
                pendingDeleteMonthKey = null,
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
                    pendingDeleteMonthKey = null,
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

    fun onRequestDeleteMonth(yearMonthKey: String) {
        uiControls.update {
            it.copy(
                pendingDeleteEntryId = null,
                pendingDeleteMonthKey = yearMonthKey,
                dontAskDeleteAgainChecked = false
            )
        }
    }

    fun onDismissDeleteMonthDialog() {
        uiControls.update { it.copy(pendingDeleteMonthKey = null) }
    }

    fun onConfirmDeleteMonth() {
        val targetMonthKey = uiControls.value.pendingDeleteMonthKey ?: return
        uiControls.update { it.copy(pendingDeleteMonthKey = null) }

        val targetYearMonth = runCatching { YearMonth.parse(targetMonthKey) }.getOrNull() ?: return
        val zoneId = ZoneId.systemDefault()
        val idsToDelete = repository.entries.value
            .filter { entry ->
                YearMonth.from(Instant.ofEpochMilli(entry.timestampMillis).atZone(zoneId)) == targetYearMonth
            }
            .mapTo(HashSet()) { it.id }

        expandedMonthKeys.update { it - targetMonthKey }
        if (idsToDelete.isNotEmpty()) {
            expandedEntryIds.update { it - idsToDelete }
            viewModelScope.launch {
                repository.deleteEntries(idsToDelete)
            }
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
                exportFormat = ExportFileFormat.HTML,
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

    fun onExportFormatSelected(format: ExportFileFormat) {
        uiControls.update { current ->
            current.copy(
                exportFormat = format,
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

        val format = current.exportFormat
        val unit = current.exportUnit
        val requestedFileName = current.exportFileName
        uiControls.update {
            it.copy(
                isExporting = true,
                exportErrorMessage = null,
                statusDialog = null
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

            val customEmotions = repository.ensureCustomEmotionsLoaded()
            val payloadResult = withContext(Dispatchers.Default) {
                runCatching {
                    when (format) {
                        ExportFileFormat.HTML -> StagedExportPayload.Html(
                            HistoryHtmlExporter.buildHtml(
                                entries = filtered,
                                amount = amount,
                                unit = unit,
                                customEmotions = customEmotions,
                                now = now
                            )
                        )
                        ExportFileFormat.PDF -> StagedExportPayload.Pdf(
                            HistoryPdfExporter.buildPdfBytes(
                                entries = filtered,
                                amount = amount,
                                unit = unit,
                                customEmotions = customEmotions,
                                now = now
                            )
                        )
                    }
                }
            }
            val payload = payloadResult.getOrNull()
            if (payload == null) {
                uiControls.update {
                    it.copy(
                        isExporting = false,
                        exportErrorMessage = "Failed to prepare ${format.label} export."
                    )
                }
                return@launch
            }

            val fileName = HistoryHtmlExporter.resolveFileName(
                rawBaseName = requestedFileName,
                format = format,
                now = now
            )

            stagedExportPayload = payload
            uiControls.update {
                it.copy(
                    isExporting = false,
                    isExportDialogVisible = false,
                    pendingExport = PendingHistoryExport(
                        fileName = fileName,
                        format = format
                    )
                )
            }
        }
    }

    fun onExportPickerLaunched() {
        uiControls.update { it.copy(pendingExport = null) }
    }

    fun consumeStagedExportPayload(): StagedExportPayload? {
        val payload = stagedExportPayload
        stagedExportPayload = null
        return payload
    }

    fun onExportCancelled() {
        stagedExportPayload = null
    }

    fun onExportCompleted(success: Boolean, format: ExportFileFormat?) {
        val message = when {
            success && format == ExportFileFormat.PDF -> {
                "Your FeelFile PDF report was exported successfully. Remember: PDF files are export-only and cannot be imported back into FeelFile."
            }
            success -> {
                "Your FeelFile.html was exported successfully."
            }
            format == ExportFileFormat.PDF -> {
                "Failed to save exported PDF file."
            }
            else -> {
                "Failed to save exported HTML file."
            }
        }
        uiControls.update {
            it.copy(
                statusDialog = HistoryStatusDialogState(
                    title = if (success) "Export complete!" else "Export failed",
                    message = message
                )
            )
        }
    }

    fun onDismissStatusDialog() {
        uiControls.update { it.copy(statusDialog = null) }
    }

    fun onRequestImport() {
        if (uiControls.value.isImporting) return
        uiControls.update {
            it.copy(
                isMenuExpanded = false,
                isEditMode = false,
                pendingDeleteEntryId = null,
                pendingDeleteMonthKey = null,
                dontAskDeleteAgainChecked = false,
                statusDialog = null,
                pendingImportPicker = true
            )
        }
    }

    fun onImportPickerLaunched() {
        uiControls.update { it.copy(pendingImportPicker = false) }
    }

    fun onImportCancelled() {
        uiControls.update { it.copy(isImporting = false) }
    }

    fun onImportReadFailed(message: String = "Unable to read the selected HTML file.") {
        stagedImportResult = null
        uiControls.update {
            it.copy(
                isImporting = false,
                pendingImportPreview = null,
                statusDialog = HistoryStatusDialogState(
                    title = "Import failed",
                    message = message
                )
            )
        }
    }

    fun onImportHtmlLoaded(html: String) {
        if (uiControls.value.isImporting) return
        uiControls.update {
            it.copy(
                isImporting = true,
                statusDialog = null
            )
        }

        viewModelScope.launch {
            val existingCustomEmotions = repository.ensureCustomEmotionsLoaded()
            val parseResult = withContext(Dispatchers.Default) {
                HistoryHtmlImporter.parse(
                    html = html,
                    existingCustomEmotions = existingCustomEmotions
                )
            }
            when (parseResult) {
                is HtmlImportParseResult.Error -> {
                    stagedImportResult = null
                    uiControls.update {
                        it.copy(
                            isImporting = false,
                            pendingImportPreview = null,
                            statusDialog = HistoryStatusDialogState(
                                title = "Import failed",
                                message = parseResult.message
                            )
                        )
                    }
                }
                is HtmlImportParseResult.Success -> {
                    val existingEntries = repository.ensureEntriesLoaded()
                    val preview = withContext(Dispatchers.Default) {
                        val isLegacy = parseResult.format == HtmlImportFormat.LEGACY_HTML
                        val (newEntries, duplicateCount) = FeelLogRepository.partitionNewEntries(
                            existingEntries = existingEntries,
                            incomingEntries = parseResult.entries,
                            isLegacyMinutePrecision = isLegacy
                        )
                        val zoneId = ZoneId.systemDefault()
                        val spanFormatter = DateTimeFormatter.ofPattern(SPAN_DATE_PATTERN, Locale.getDefault())
                        val oldestMillis = parseResult.entries.minOf { it.timestampMillis }
                        val newestMillis = parseResult.entries.maxOf { it.timestampMillis }
                        val oldestText = spanFormatter.format(Instant.ofEpochMilli(oldestMillis).atZone(zoneId))
                        val newestText = spanFormatter.format(Instant.ofEpochMilli(newestMillis).atZone(zoneId))
                        val dateSpan = if (oldestText == newestText) oldestText else "$oldestText – $newestText"

                        HistoryImportPreview(
                            totalFound = parseResult.entries.size,
                            newEntriesCount = newEntries.size,
                            duplicateCount = duplicateCount,
                            skippedEntryCount = parseResult.skippedEntryCount,
                            dateSpan = dateSpan,
                            isLegacyFormat = isLegacy,
                            newCustomEmotionsCount = parseResult.customEmotions.size
                        )
                    }
                    stagedImportResult = parseResult
                    uiControls.update {
                        it.copy(
                            isImporting = false,
                            pendingImportPreview = preview
                        )
                    }
                }
            }
        }
    }

    fun onDismissImportDialog() {
        if (uiControls.value.isImporting) return
        stagedImportResult = null
        uiControls.update { it.copy(pendingImportPreview = null) }
    }

    fun onConfirmImport() {
        if (uiControls.value.isImporting) return
        val staged = stagedImportResult ?: return

        uiControls.update { it.copy(isImporting = true) }

        viewModelScope.launch {
            val addedCustomCount = repository.importCustomEmotions(staged.customEmotions)
            val result = repository.importEntries(
                entries = staged.entries,
                isLegacyMinutePrecision = staged.format == HtmlImportFormat.LEGACY_HTML
            )
            stagedImportResult = null

            if (result.importedCount > 0) {
                val newestTimestamp = staged.entries.maxOfOrNull { it.timestampMillis }
                if (newestTimestamp != null) {
                    val newestMonthKey = YearMonth.from(
                        Instant.ofEpochMilli(newestTimestamp).atZone(ZoneId.systemDefault())
                    ).toString()
                    expandedMonthKeys.update { it + newestMonthKey }
                }
            }

            val statusTitle = if (result.importedCount > 0 || addedCustomCount > 0) {
                "Import complete!"
            } else {
                "Import complete"
            }
            val customSuffix = if (addedCustomCount > 0) {
                val customWord = if (addedCustomCount == 1) "custom feeling" else "custom feelings"
                " Added $addedCustomCount $customWord."
            } else {
                ""
            }
            val statusMessage = when {
                result.importedCount > 0 && result.duplicateCount > 0 -> {
                    val importedWord = if (result.importedCount == 1) "entry" else "entries"
                    val duplicateWord = if (result.duplicateCount == 1) "duplicate" else "duplicates"
                    "Imported ${result.importedCount} $importedWord (${result.duplicateCount} $duplicateWord skipped).$customSuffix"
                }
                result.importedCount > 0 -> {
                    val importedWord = if (result.importedCount == 1) "entry" else "entries"
                    "Imported ${result.importedCount} $importedWord.$customSuffix"
                }
                addedCustomCount > 0 -> {
                    val customWord = if (addedCustomCount == 1) "custom feeling" else "custom feelings"
                    "Restored $addedCustomCount $customWord."
                }
                result.duplicateCount > 0 -> {
                    val entryVerb = if (result.duplicateCount == 1) "entry is" else "entries are"
                    "All ${result.duplicateCount} $entryVerb already in your FeelFile."
                }
                else -> "No entries were imported."
            }

            uiControls.update {
                it.copy(
                    isImporting = false,
                    pendingImportPreview = null,
                    statusDialog = HistoryStatusDialogState(
                        title = statusTitle,
                        message = statusMessage
                    )
                )
            }
        }
    }

    private fun createInitialControls(): HistoryUiControls {
        val savedRange = repository.getTrendsRangeSelection()
        val initialMode = savedRange.modeName
            ?.let { name -> runCatching { TrendsRangeMode.valueOf(name) }.getOrNull() }
            ?: TrendsRangeMode.WEEKS
        val maxAmount = if (initialMode == TrendsRangeMode.WEEKS) {
            MAX_EXPORT_WEEKS
        } else {
            MAX_EXPORT_MONTHS
        }
        val initialAmount = (savedRange.amount ?: 1).coerceIn(1, maxAmount)
        val initialEndDate = savedRange.endDate ?: LocalDate.now()
        val rawStartDate = savedRange.startDate ?: initialEndDate.minusWeeks(1)
        val initialStartDate = if (rawStartDate.isAfter(initialEndDate)) {
            initialEndDate
        } else {
            rawStartDate
        }
        return HistoryUiControls(
            trendsRangeMode = initialMode,
            trendsAmountText = initialAmount.toString(),
            trendsStartDate = initialStartDate,
            trendsEndDate = initialEndDate,
            isTrendsRangeExpanded = repository.isTrendsRangeExpanded(),
            isTrendsEmotionFrequencyExpanded = repository.isTrendsEmotionFrequencyExpanded(),
            isTrendsUnfeltEmotionsExpanded = repository.isTrendsUnfeltEmotionsExpanded()
        )
    }

    private fun persistTrendsRange(controls: HistoryUiControls) {
        when (controls.trendsRangeMode) {
            TrendsRangeMode.WEEKS -> {
                val amount = controls.trendsAmountText.toIntOrNull()
                if (amount != null && amount in 1..MAX_EXPORT_WEEKS) {
                    repository.saveTrendsRangeSelection(
                        modeName = controls.trendsRangeMode.name,
                        amount = amount
                    )
                }
            }
            TrendsRangeMode.MONTHS -> {
                val amount = controls.trendsAmountText.toIntOrNull()
                if (amount != null && amount in 1..MAX_EXPORT_MONTHS) {
                    repository.saveTrendsRangeSelection(
                        modeName = controls.trendsRangeMode.name,
                        amount = amount
                    )
                }
            }
            TrendsRangeMode.RANGE -> {
                repository.saveTrendsRangeSelection(
                    modeName = controls.trendsRangeMode.name,
                    startDate = controls.trendsStartDate,
                    endDate = controls.trendsEndDate
                )
            }
        }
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

    private fun buildTrendsDataForRelativeRange(
        allEntries: List<FeelEntry>,
        customEmotions: List<CustomEmotion>,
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
        val activityGranularity = if (unit == ExportRangeUnit.WEEKS) {
            TrendsActivityGranularity.WEEKLY
        } else {
            TrendsActivityGranularity.MONTHLY
        }

        val previousTopFeelsComparison = if (filtered.isNotEmpty()) {
            buildPreviousRelativeTopFeelsComparison(
                allEntries = allEntries,
                customEmotions = customEmotions,
                amount = amount,
                unit = unit,
                now = now,
                zoneId = zoneId,
                locale = locale
            )
        } else {
            null
        }

        val rangeEndDate = now.toLocalDate()
        val rangeStartDate = when (unit) {
            ExportRangeUnit.WEEKS -> rangeEndDate.minusDays(amount.toLong() * 7L - 1L)
            ExportRangeUnit.MONTHS -> rangeEndDate.minusMonths(amount.toLong())
        }

        return buildTrendsData(
            filtered = filtered,
            customEmotions = customEmotions,
            rangeLabel = rangeLabel,
            rangeStartDate = rangeStartDate,
            rangeEndDate = rangeEndDate,
            activityGranularity = activityGranularity,
            includeActivityBreakdown = amount > 1,
            zoneId = zoneId,
            locale = locale,
            previousTopFeelsComparison = previousTopFeelsComparison
        )
    }

    private fun buildPreviousRelativeTopFeelsComparison(
        allEntries: List<FeelEntry>,
        customEmotions: List<CustomEmotion>,
        amount: Int,
        unit: ExportRangeUnit,
        now: ZonedDateTime,
        zoneId: ZoneId,
        locale: Locale
    ): PreviousTopFeelsComparison {
        val safeAmount = amount.coerceAtLeast(1).toLong()
        val currentStartMillis = when (unit) {
            ExportRangeUnit.WEEKS -> now.minusWeeks(safeAmount)
            ExportRangeUnit.MONTHS -> now.minusMonths(safeAmount)
        }.toInstant().toEpochMilli()
        val previousStartMillis = when (unit) {
            ExportRangeUnit.WEEKS -> now.minusWeeks(safeAmount * 2L)
            ExportRangeUnit.MONTHS -> now.minusMonths(safeAmount * 2L)
        }.toInstant().toEpochMilli()

        val previousEntries = allEntries.filter { entry ->
            entry.timestampMillis in previousStartMillis until currentStartMillis
        }

        val titleUnitWord = when (unit) {
            ExportRangeUnit.WEEKS -> if (amount == 1) "Week" else "Weeks"
            ExportRangeUnit.MONTHS -> if (amount == 1) "Month" else "Months"
        }
        val label = "Previous $amount $titleUnitWord Top Feels Comparison"
        val hasOlderEntries = allEntries.any { it.timestampMillis < previousStartMillis }
        val emptyMessage = if (hasOlderEntries) {
            "No entries logged during that earlier period."
        } else {
            "Entries don't go back far enough for this comparison."
        }

        if (previousEntries.isEmpty()) {
            return PreviousTopFeelsComparison(
                label = label,
                includedDateSpan = null,
                emptyMessage = emptyMessage,
                topEmotions = emptyList()
            )
        }

        val spanFormatter = DateTimeFormatter.ofPattern(SPAN_DATE_PATTERN, locale)
        val oldestTime = Instant.ofEpochMilli(previousEntries.minOf { it.timestampMillis }).atZone(zoneId)
        val newestTime = Instant.ofEpochMilli(previousEntries.maxOf { it.timestampMillis }).atZone(zoneId)
        val oldestText = spanFormatter.format(oldestTime)
        val newestText = spanFormatter.format(newestTime)
        val includedDateSpan = if (oldestText == newestText) oldestText else "$oldestText – $newestText"

        val customEmotionModels = customEmotions.map(CustomEmotion::toEmotion)
        val customById = customEmotionModels.associateBy { it.id }
        val catalogOrder = EmotionCatalog.allEmotionsWith(customEmotionModels)
            .mapIndexed { index, emotion -> emotion.id to index }
            .toMap()

        val emotionCounts = mutableMapOf<Emotion, Int>()
        previousEntries.forEach { entry ->
            entry.emotionIds.forEach { id ->
                val emotion = EmotionCatalog.resolveById(id, customById) ?: return@forEach
                emotionCounts[emotion] = (emotionCounts[emotion] ?: 0) + 1
            }
        }

        val sortedTop = emotionCounts.entries
            .sortedWith(
                compareBy(
                    { -it.value },
                    { catalogOrder[it.key.id] ?: Int.MAX_VALUE }
                )
            )
            .take(3)

        val maxFrequency = sortedTop.firstOrNull()?.value?.coerceAtLeast(1) ?: 1
        val totalPreviousEntries = previousEntries.size
        val topEmotions = sortedTop.map { (emotion, count) ->
            EmotionTrendItem(
                emotion = emotion,
                count = count,
                entryPercentage = (count * 100.0) / totalPreviousEntries,
                relativeBarFraction = count.toFloat() / maxFrequency.toFloat()
            )
        }

        return PreviousTopFeelsComparison(
            label = label,
            includedDateSpan = includedDateSpan.takeIf { topEmotions.isNotEmpty() },
            emptyMessage = emptyMessage,
            topEmotions = topEmotions
        )
    }

    private fun buildTrendsDataForDateRange(
        allEntries: List<FeelEntry>,
        customEmotions: List<CustomEmotion>,
        startDate: LocalDate,
        endDate: LocalDate
    ): HistoryTrendsData {
        val zoneId = ZoneId.systemDefault()
        val locale = Locale.getDefault()
        val effectiveStart = if (startDate.isAfter(endDate)) endDate else startDate
        val effectiveEnd = if (endDate.isBefore(startDate)) startDate else endDate
        val startMillis = effectiveStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endExclusiveMillis = effectiveEnd.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()

        val filtered = allEntries
            .filter { it.timestampMillis in startMillis until endExclusiveMillis }
            .sortedWith(
                compareByDescending<FeelEntry> { it.timestampMillis }
                    .thenByDescending { it.id }
            )

        val spanFormatter = DateTimeFormatter.ofPattern(SPAN_DATE_PATTERN, locale)
        val startText = spanFormatter.format(effectiveStart)
        val endText = spanFormatter.format(effectiveEnd)
        val rangeLabel = if (effectiveStart == effectiveEnd) {
            startText
        } else {
            "$startText – $endText"
        }

        return buildTrendsData(
            filtered = filtered,
            customEmotions = customEmotions,
            rangeLabel = rangeLabel,
            rangeStartDate = effectiveStart,
            rangeEndDate = effectiveEnd,
            activityGranularity = TrendsActivityGranularity.MONTHLY,
            includeActivityBreakdown = effectiveEnd.isAfter(effectiveStart.plusMonths(1)),
            zoneId = zoneId,
            locale = locale
        )
    }

    private fun buildTrendsData(
        filtered: List<FeelEntry>,
        customEmotions: List<CustomEmotion>,
        rangeLabel: String,
        rangeStartDate: LocalDate,
        rangeEndDate: LocalDate,
        activityGranularity: TrendsActivityGranularity,
        includeActivityBreakdown: Boolean,
        zoneId: ZoneId,
        locale: Locale,
        previousTopFeelsComparison: PreviousTopFeelsComparison? = null
    ): HistoryTrendsData {
        if (filtered.isEmpty()) {
            return HistoryTrendsData(
                rangeLabel = rangeLabel,
                includedDateSpan = "None",
                totalEntries = 0,
                totalFeelsLogged = 0,
                averageFeelsPerEntry = 0.0,
                categoryStats = EmotionCategory.entries.map { CategoryTrendStat(it, 0, 0.0) },
                positiveToNegativeRatio = "—",
                positiveToNeutralRatio = "—",
                emotionFrequencies = emptyList(),
                unfeltEmotions = emptyList(),
                activityGranularity = activityGranularity,
                activityBreakdown = emptyList()
            )
        }

        val customEmotionModels = customEmotions.map(CustomEmotion::toEmotion)
        val customById = customEmotionModels.associateBy { it.id }
        val allCatalogEmotions = EmotionCatalog.allEmotionsWith(customEmotionModels)
        val catalogOrder = allCatalogEmotions
            .mapIndexed { index, emotion -> emotion.id to index }
            .toMap()

        val spanFormatter = DateTimeFormatter.ofPattern(SPAN_DATE_PATTERN, locale)

        val resolvedEntries = filtered.map { entry ->
            val zonedTime = Instant.ofEpochMilli(entry.timestampMillis).atZone(zoneId)
            val emotions = entry.emotionIds.mapNotNull { id ->
                EmotionCatalog.resolveById(id, customById)
            }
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

        val unfeltEmotions = if (totalFeelsLogged >= MIN_FEELS_FOR_UNFELT) {
            allCatalogEmotions.filter { it !in emotionCounts }
        } else {
            emptyList()
        }

        val activityBreakdown = if (!includeActivityBreakdown) {
            emptyList()
        } else {
            when (activityGranularity) {
                TrendsActivityGranularity.WEEKLY -> {
                    val firstDayOfWeek = WeekFields.of(locale).firstDayOfWeek
                    val weekDateFormatter = DateTimeFormatter.ofPattern(WEEK_DATE_PATTERN, locale)
                    val entriesByWeek = linkedMapOf<LocalDate, MutableList<List<Emotion>>>()
                    resolvedEntries.forEach { (_, zonedTime, emotions) ->
                        val weekStart = zonedTime.toLocalDate()
                            .with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
                        entriesByWeek.getOrPut(weekStart) { mutableListOf() }.add(emotions)
                    }
                    entriesByWeek.map { (weekStart, weekEmotionLists) ->
                        val weekEnd = weekStart.plusDays(6)
                        buildActivityTrendItem(
                            periodKey = weekStart.toString(),
                            periodLabel = "${weekDateFormatter.format(weekStart)} – ${weekDateFormatter.format(weekEnd)}",
                            emotionLists = weekEmotionLists
                        )
                    }
                }

                TrendsActivityGranularity.MONTHLY -> {
                    val monthFormatter = DateTimeFormatter.ofPattern(MONTH_HEADER_PATTERN, locale)
                    val entriesByMonth = linkedMapOf<YearMonth, MutableList<List<Emotion>>>()
                    resolvedEntries.forEach { (_, zonedTime, emotions) ->
                        val yearMonth = YearMonth.from(zonedTime)
                        entriesByMonth.getOrPut(yearMonth) { mutableListOf() }.add(emotions)
                    }
                    entriesByMonth.map { (yearMonth, monthEmotionLists) ->
                        buildActivityTrendItem(
                            periodKey = yearMonth.toString(),
                            periodLabel = monthFormatter.format(yearMonth.atDay(1)),
                            emotionLists = monthEmotionLists
                        )
                    }
                }
            }
        }

        val moodChangesTimeline = buildMoodChangesTimeline(
            resolvedEntries = resolvedEntries,
            rangeStartDate = rangeStartDate,
            rangeEndDate = rangeEndDate,
            locale = locale
        )

        return HistoryTrendsData(
            rangeLabel = rangeLabel,
            includedDateSpan = includedDateSpan,
            totalEntries = totalEntries,
            totalFeelsLogged = totalFeelsLogged,
            averageFeelsPerEntry = totalFeelsLogged.toDouble() / totalEntries.toDouble(),
            categoryStats = categoryStats,
            positiveToNegativeRatio = formatRatio(positiveCount, negativeCount, locale),
            positiveToNeutralRatio = formatRatio(positiveCount, neutralCount, locale),
            moodChangesTimeline = moodChangesTimeline,
            emotionFrequencies = emotionFrequencies,
            unfeltEmotions = unfeltEmotions,
            activityGranularity = activityGranularity,
            activityBreakdown = activityBreakdown,
            previousTopFeelsComparison = previousTopFeelsComparison
        )
    }

    private fun buildMoodChangesTimeline(
        resolvedEntries: List<Triple<FeelEntry, ZonedDateTime, List<Emotion>>>,
        rangeStartDate: LocalDate,
        rangeEndDate: LocalDate,
        locale: Locale
    ): List<MoodTimelinePoint> {
        if (resolvedEntries.isEmpty()) return emptyList()

        val earliestEntryDate = resolvedEntries.last().second.toLocalDate()
        val latestEntryDate = resolvedEntries.first().second.toLocalDate()
        val effectiveEnd = if (latestEntryDate.isAfter(rangeEndDate)) latestEntryDate else rangeEndDate
        val nominalSpanDays = ChronoUnit.DAYS.between(rangeStartDate, effectiveEnd)
        val effectiveStart = when {
            nominalSpanDays > MAX_UNCLAMPED_TIMELINE_DAYS && earliestEntryDate.isAfter(rangeStartDate) -> {
                earliestEntryDate
            }
            earliestEntryDate.isBefore(rangeStartDate) -> earliestEntryDate
            else -> rangeStartDate
        }

        val countsByDate = HashMap<LocalDate, IntArray>()
        resolvedEntries.forEach { (_, zonedTime, emotions) ->
            val date = zonedTime.toLocalDate()
            val counts = countsByDate.getOrPut(date) { IntArray(3) }
            emotions.forEach { emotion ->
                when (emotion.category) {
                    EmotionCategory.POSITIVE -> counts[0]++
                    EmotionCategory.NEUTRAL -> counts[1]++
                    EmotionCategory.NEGATIVE -> counts[2]++
                }
            }
        }

        val totalDays = (ChronoUnit.DAYS.between(effectiveStart, effectiveEnd) + 1L).coerceAtLeast(1L)
        val shortDateFormatter = DateTimeFormatter.ofPattern(TIMELINE_SHORT_DATE_PATTERN, locale)

        if (totalDays <= MAX_DAILY_TIMELINE_DAYS) {
            return List(totalDays.toInt()) { offset ->
                val date = effectiveStart.plusDays(offset.toLong())
                val counts = countsByDate[date]
                createMoodTimelinePoint(
                    periodKey = date.toString(),
                    axisLabel = shortDateFormatter.format(date),
                    positiveCount = counts?.get(0) ?: 0,
                    neutralCount = counts?.get(1) ?: 0,
                    negativeCount = counts?.get(2) ?: 0
                )
            }
        }

        if (totalDays <= MAX_WEEKLY_TIMELINE_DAYS) {
            val points = mutableListOf<MoodTimelinePoint>()
            var bucketStart = effectiveStart
            while (!bucketStart.isAfter(effectiveEnd)) {
                val candidateEnd = bucketStart.plusDays(6)
                val bucketEnd = if (candidateEnd.isAfter(effectiveEnd)) effectiveEnd else candidateEnd
                var positive = 0
                var neutral = 0
                var negative = 0
                var cursor = bucketStart
                while (!cursor.isAfter(bucketEnd)) {
                    countsByDate[cursor]?.let { counts ->
                        positive += counts[0]
                        neutral += counts[1]
                        negative += counts[2]
                    }
                    cursor = cursor.plusDays(1)
                }
                val labelDate = if (bucketEnd == effectiveEnd) bucketEnd else bucketStart
                points.add(
                    createMoodTimelinePoint(
                        periodKey = "${bucketStart}_$bucketEnd",
                        axisLabel = shortDateFormatter.format(labelDate),
                        positiveCount = positive,
                        neutralCount = neutral,
                        negativeCount = negative
                    )
                )
                bucketStart = bucketEnd.plusDays(1)
            }
            return points
        }

        val startMonth = YearMonth.from(effectiveStart)
        val endMonth = YearMonth.from(effectiveEnd)
        val totalMonths = ChronoUnit.MONTHS.between(startMonth, endMonth) + 1L

        if (totalMonths <= MAX_MONTHLY_TIMELINE_BUCKETS) {
            val countsByMonth = HashMap<YearMonth, IntArray>()
            countsByDate.forEach { (date, counts) ->
                val ym = YearMonth.from(date)
                val target = countsByMonth.getOrPut(ym) { IntArray(3) }
                target[0] += counts[0]
                target[1] += counts[1]
                target[2] += counts[2]
            }
            val monthPattern = if (startMonth.year != endMonth.year) {
                TIMELINE_MONTH_YEAR_PATTERN
            } else {
                TIMELINE_MONTH_ONLY_PATTERN
            }
            val monthFormatter = DateTimeFormatter.ofPattern(monthPattern, locale)
            return List(totalMonths.toInt()) { offset ->
                val ym = startMonth.plusMonths(offset.toLong())
                val counts = countsByMonth[ym]
                createMoodTimelinePoint(
                    periodKey = ym.toString(),
                    axisLabel = monthFormatter.format(ym.atDay(1)),
                    positiveCount = counts?.get(0) ?: 0,
                    neutralCount = counts?.get(1) ?: 0,
                    negativeCount = counts?.get(2) ?: 0
                )
            }
        }

        val bucketCount = MAX_LONG_TIMELINE_BUCKETS
        val bucketCounts = Array(bucketCount) { IntArray(3) }
        val maxSpanDays = (totalDays - 1L).coerceAtLeast(1L)
        countsByDate.forEach { (date, counts) ->
            val dayOffset = ChronoUnit.DAYS.between(effectiveStart, date).coerceIn(0L, maxSpanDays)
            val bucketIndex = ((dayOffset * bucketCount) / totalDays).toInt().coerceIn(0, bucketCount - 1)
            bucketCounts[bucketIndex][0] += counts[0]
            bucketCounts[bucketIndex][1] += counts[1]
            bucketCounts[bucketIndex][2] += counts[2]
        }
        val longFormatter = DateTimeFormatter.ofPattern(
            if (totalMonths > 120L) TIMELINE_YEAR_ONLY_PATTERN else TIMELINE_MONTH_YEAR_PATTERN,
            locale
        )
        return List(bucketCount) { index ->
            val labelOffset = if (index == bucketCount - 1) {
                maxSpanDays
            } else {
                (index.toLong() * maxSpanDays) / (bucketCount - 1).toLong()
            }
            val labelDate = effectiveStart.plusDays(labelOffset)
            val counts = bucketCounts[index]
            createMoodTimelinePoint(
                periodKey = "bucket_${index}_$labelDate",
                axisLabel = longFormatter.format(labelDate),
                positiveCount = counts[0],
                neutralCount = counts[1],
                negativeCount = counts[2]
            )
        }
    }

    private fun createMoodTimelinePoint(
        periodKey: String,
        axisLabel: String,
        positiveCount: Int,
        neutralCount: Int,
        negativeCount: Int
    ): MoodTimelinePoint {
        val total = positiveCount + neutralCount + negativeCount
        if (total <= 0) {
            return MoodTimelinePoint(
                periodKey = periodKey,
                axisLabel = axisLabel,
                hasData = false
            )
        }
        return MoodTimelinePoint(
            periodKey = periodKey,
            axisLabel = axisLabel,
            hasData = true,
            positivePercentage = (positiveCount * 100f) / total.toFloat(),
            neutralPercentage = (neutralCount * 100f) / total.toFloat(),
            negativePercentage = (negativeCount * 100f) / total.toFloat()
        )
    }

    private fun buildActivityTrendItem(
        periodKey: String,
        periodLabel: String,
        emotionLists: List<List<Emotion>>
    ): ActivityTrendItem {
        var positiveCount = 0
        var neutralCount = 0
        var negativeCount = 0
        emotionLists.forEach { emotions ->
            emotions.forEach { emotion ->
                when (emotion.category) {
                    EmotionCategory.POSITIVE -> positiveCount++
                    EmotionCategory.NEUTRAL -> neutralCount++
                    EmotionCategory.NEGATIVE -> negativeCount++
                }
            }
        }
        return ActivityTrendItem(
            periodKey = periodKey,
            periodLabel = periodLabel,
            entryCount = emotionLists.size,
            totalFeels = positiveCount + neutralCount + negativeCount,
            positiveCount = positiveCount,
            neutralCount = neutralCount,
            negativeCount = negativeCount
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

    companion object {
        private const val DATE_TIME_PATTERN = "EEEE, MMM d, yyyy • h:mm a"
        private const val SPAN_DATE_PATTERN = "MMM d, yyyy"
        private const val WEEK_DATE_PATTERN = "dd/MM/yyyy"
        private const val MONTH_HEADER_PATTERN = "MMMM yyyy"
        private const val MONTH_GROUP_HEADER_PATTERN = "MMMM - yyyy"
        private const val TIMELINE_SHORT_DATE_PATTERN = "M/d"
        private const val TIMELINE_MONTH_ONLY_PATTERN = "MMM"
        private const val TIMELINE_MONTH_YEAR_PATTERN = "M/yy"
        private const val TIMELINE_YEAR_ONLY_PATTERN = "yyyy"
        private const val MAX_DAILY_TIMELINE_DAYS = 35L
        private const val MAX_WEEKLY_TIMELINE_DAYS = 185L
        private const val MAX_UNCLAMPED_TIMELINE_DAYS = 731L
        private const val MAX_MONTHLY_TIMELINE_BUCKETS = 36L
        private const val MAX_LONG_TIMELINE_BUCKETS = 24
        const val MAX_EXPORT_WEEKS = 4
        const val MAX_EXPORT_MONTHS = 9999
        const val MIN_FEELS_FOR_UNFELT = 60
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