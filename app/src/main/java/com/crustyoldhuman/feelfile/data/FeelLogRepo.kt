// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.data

import android.content.Context
import androidx.core.content.edit
import com.crustyoldhuman.feelfile.export.ImportedFeelEntry
import com.crustyoldhuman.feelfile.model.CustomEmotion
import com.crustyoldhuman.feelfile.model.EmotionCatalog
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.model.EmotionSortMode
import com.crustyoldhuman.feelfile.model.FeelEntry
import com.crustyoldhuman.feelfile.model.FeelReminder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate

data class ImportEntriesResult(
    val importedCount: Int,
    val duplicateCount: Int
)

data class SavedTrendsRange(
    val modeName: String?,
    val amount: Int?,
    val startDate: LocalDate?,
    val endDate: LocalDate?
)

class FeelLogRepository private constructor(
    private val dbHelper: FeelLogDatabaseHelper,
    appContext: Context
) {

    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val entriesMutex = Mutex()
    private var entriesLoaded = false

    private val customEmotionsMutex = Mutex()
    @Volatile
    private var customEmotionsLoaded = false

    private val _entries = MutableStateFlow<List<FeelEntry>>(emptyList())
    val entries: StateFlow<List<FeelEntry>> = _entries.asStateFlow()

    private val _customEmotions = MutableStateFlow<List<CustomEmotion>>(emptyList())
    val customEmotions: StateFlow<List<CustomEmotion>> = _customEmotions.asStateFlow()

    private val _reminders = MutableStateFlow<List<FeelReminder>>(emptyList())
    val reminders: StateFlow<List<FeelReminder>> = _reminders.asStateFlow()

    suspend fun loadEntries() {
        entriesMutex.withLock {
            val loaded = withContext(Dispatchers.IO) {
                dbHelper.getAllEntries()
            }
            _entries.value = loaded
            entriesLoaded = true
        }
    }

    suspend fun saveEntry(emotionIds: List<String>, note: String? = null) {
        entriesMutex.withLock {
            val timestampMillis = System.currentTimeMillis()
            val savedIds = emotionIds.toList()
            val normalizedNote = note?.trim()?.takeIf { it.isNotEmpty() }
            val insertedId = withContext(Dispatchers.IO) {
                dbHelper.insertEntry(timestampMillis, savedIds, normalizedNote)
            }
            if (insertedId == -1L) return@withLock

            if (!entriesLoaded) {
                _entries.value = withContext(Dispatchers.IO) {
                    dbHelper.getAllEntries()
                }
                entriesLoaded = true
            } else {
                val newEntry = FeelEntry(
                    id = insertedId,
                    timestampMillis = timestampMillis,
                    emotionIds = savedIds,
                    note = normalizedNote
                )
                val current = _entries.value
                val insertAt = current.indexOfFirst { existing ->
                    existing.timestampMillis < newEntry.timestampMillis ||
                            (existing.timestampMillis == newEntry.timestampMillis && existing.id < newEntry.id)
                }
                _entries.value = when (insertAt) {
                    0 -> buildList(current.size + 1) {
                        add(newEntry)
                        addAll(current)
                    }
                    -1 -> current + newEntry
                    else -> buildList(current.size + 1) {
                        addAll(current.subList(0, insertAt))
                        add(newEntry)
                        addAll(current.subList(insertAt, current.size))
                    }
                }
            }
        }
    }

    suspend fun deleteEntry(id: Long) {
        entriesMutex.withLock {
            withContext(Dispatchers.IO) {
                dbHelper.deleteEntry(id)
            }
            if (entriesLoaded) {
                _entries.value = _entries.value.filterNot { it.id == id }
            }
        }
    }

    suspend fun deleteEntries(ids: Collection<Long>) {
        if (ids.isEmpty()) return
        val idSet = ids.toSet()
        entriesMutex.withLock {
            withContext(Dispatchers.IO) {
                dbHelper.deleteEntries(idSet)
            }
            if (entriesLoaded) {
                _entries.value = _entries.value.filterNot { it.id in idSet }
            }
        }
    }

    suspend fun ensureEntriesLoaded(): List<FeelEntry> {
        return entriesMutex.withLock {
            if (!entriesLoaded) {
                _entries.value = withContext(Dispatchers.IO) {
                    dbHelper.getAllEntries()
                }
                entriesLoaded = true
            }
            _entries.value
        }
    }

    suspend fun ensureCustomEmotionsLoaded(): List<CustomEmotion> {
        if (customEmotionsLoaded) {
            return customEmotionsMutex.withLock { _customEmotions.value }
        }
        return entriesMutex.withLock {
            customEmotionsMutex.withLock {
                if (!customEmotionsLoaded) {
                    val loaded = withContext(Dispatchers.IO) {
                        dbHelper.getAllCustomEmotions()
                    }
                    val officialReplacements = linkedMapOf<String, String>()
                    loaded.forEach { custom ->
                        val official = EmotionCatalog.byId(custom.id)
                            ?: EmotionCatalog.byLabel(custom.label)
                        if (official != null) {
                            officialReplacements[custom.id] = official.id
                        }
                    }
                    val activeCustom = if (officialReplacements.isNotEmpty()) {
                        val (remaining, reloadedEntries) = withContext(Dispatchers.IO) {
                            dbHelper.reconcileCustomEmotionsWithOfficial(officialReplacements)
                            val updatedCustom = dbHelper.getAllCustomEmotions()
                            val updatedEntries = if (entriesLoaded) {
                                dbHelper.getAllEntries()
                            } else {
                                null
                            }
                            updatedCustom to updatedEntries
                        }
                        if (reloadedEntries != null) {
                            _entries.value = reloadedEntries
                        }
                        remaining
                    } else {
                        loaded
                    }
                    _customEmotions.value = activeCustom
                    customEmotionsLoaded = true
                }
                _customEmotions.value
            }
        }
    }

    suspend fun addCustomEmotion(
        label: String,
        category: EmotionCategory,
        iconDrawableName: String
    ): CustomEmotion? {
        val trimmedLabel = label.trim().take(EmotionCatalog.MAX_CUSTOM_FEELING_NAME_LENGTH).trim()
        if (trimmedLabel.isEmpty()) return null
        ensureCustomEmotionsLoaded()

        return customEmotionsMutex.withLock {
            val existing = _customEmotions.value
            val normalizedNew = EmotionCatalog.normalizeLabel(trimmedLabel)
            if (EmotionCatalog.byLabel(trimmedLabel) != null ||
                existing.any { EmotionCatalog.normalizeLabel(it.label) == normalizedNew }
            ) {
                return@withLock null
            }

            val existingIds = existing.mapTo(HashSet()) { it.id }
            val created = CustomEmotion(
                id = EmotionCatalog.generateCustomEmotionId(trimmedLabel, existingIds),
                label = trimmedLabel,
                iconDrawableName = iconDrawableName,
                category = category,
                createdAtMillis = System.currentTimeMillis()
            )
            val inserted = withContext(Dispatchers.IO) {
                dbHelper.insertCustomEmotion(created)
            }
            if (!inserted) return@withLock null

            _customEmotions.value = existing + created
            created
        }
    }

    suspend fun updateCustomEmotion(
        id: String,
        label: String,
        category: EmotionCategory,
        iconDrawableName: String
    ): CustomEmotion? {
        val trimmedLabel = label.trim().take(EmotionCatalog.MAX_CUSTOM_FEELING_NAME_LENGTH).trim()
        if (trimmedLabel.isEmpty()) return null
        ensureCustomEmotionsLoaded()

        return customEmotionsMutex.withLock {
            val existing = _customEmotions.value
            val currentTarget = existing.firstOrNull { it.id == id } ?: return@withLock null
            val normalizedNew = EmotionCatalog.normalizeLabel(trimmedLabel)
            if (EmotionCatalog.byLabel(trimmedLabel) != null ||
                existing.any { it.id != id && EmotionCatalog.normalizeLabel(it.label) == normalizedNew }
            ) {
                return@withLock null
            }

            val updated = currentTarget.copy(
                label = trimmedLabel,
                category = category,
                iconDrawableName = iconDrawableName
            )
            val saved = withContext(Dispatchers.IO) {
                dbHelper.updateCustomEmotion(updated)
            }
            if (!saved) return@withLock null

            _customEmotions.value = existing.map { if (it.id == id) updated else it }
            updated
        }
    }

    suspend fun deleteCustomEmotion(id: String): Boolean {
        ensureCustomEmotionsLoaded()
        return customEmotionsMutex.withLock {
            val deleted = withContext(Dispatchers.IO) {
                dbHelper.deleteCustomEmotion(id)
            }
            if (deleted) {
                _customEmotions.value = _customEmotions.value.filterNot { it.id == id }
            }
            deleted
        }
    }

    suspend fun importCustomEmotions(incoming: List<CustomEmotion>): Int {
        if (incoming.isEmpty()) return 0
        ensureCustomEmotionsLoaded()
        return customEmotionsMutex.withLock {
            val existing = _customEmotions.value
            val existingIds = existing.mapTo(HashSet()) { it.id }
            val existingLabels = existing.mapTo(HashSet()) { EmotionCatalog.normalizeLabel(it.label) }

            val toInsert = incoming.filter { candidate ->
                val normalizedLabel = EmotionCatalog.normalizeLabel(candidate.label)
                candidate.id !in existingIds &&
                        EmotionCatalog.byId(candidate.id) == null &&
                        EmotionCatalog.byLabel(candidate.label) == null &&
                        normalizedLabel !in existingLabels
            }
            if (toInsert.isEmpty()) return@withLock 0

            val (insertedCount, reloaded) = withContext(Dispatchers.IO) {
                val count = dbHelper.insertCustomEmotions(toInsert)
                count to dbHelper.getAllCustomEmotions()
            }
            _customEmotions.value = reloaded
            customEmotionsLoaded = true
            insertedCount
        }
    }

    suspend fun importEntries(
        entries: List<ImportedFeelEntry>,
        isLegacyMinutePrecision: Boolean
    ): ImportEntriesResult {
        if (entries.isEmpty()) {
            return ImportEntriesResult(importedCount = 0, duplicateCount = 0)
        }
        return entriesMutex.withLock {
            val existingEntries = if (entriesLoaded) {
                _entries.value
            } else {
                withContext(Dispatchers.IO) {
                    dbHelper.getAllEntries()
                }.also { loaded ->
                    _entries.value = loaded
                    entriesLoaded = true
                }
            }

            val (newEntries, duplicateCount) = withContext(Dispatchers.Default) {
                partitionNewEntries(
                    existingEntries = existingEntries,
                    incomingEntries = entries,
                    isLegacyMinutePrecision = isLegacyMinutePrecision
                )
            }

            if (newEntries.isEmpty()) {
                return@withLock ImportEntriesResult(
                    importedCount = 0,
                    duplicateCount = duplicateCount
                )
            }

            val rowsToInsert = newEntries.map {
                Triple(
                    it.timestampMillis,
                    it.emotionIds,
                    it.note?.trim()?.takeIf { text -> text.isNotEmpty() }
                )
            }
            val (insertedCount, reloadedEntries) = withContext(Dispatchers.IO) {
                val inserted = dbHelper.insertEntries(rowsToInsert)
                inserted to dbHelper.getAllEntries()
            }
            _entries.value = reloadedEntries
            entriesLoaded = true

            ImportEntriesResult(
                importedCount = insertedCount,
                duplicateCount = duplicateCount
            )
        }
    }

    fun shouldSkipDeleteConfirmation(): Boolean {
        return prefs.getBoolean(KEY_SKIP_DELETE_CONFIRM, false)
    }

    fun setSkipDeleteConfirmation(skip: Boolean) {
        prefs.edit {
            putBoolean(KEY_SKIP_DELETE_CONFIRM, skip)
        }
    }

    fun getCollapsedEmotionCategories(): Set<EmotionCategory> {
        val stored = prefs.getStringSet(KEY_COLLAPSED_EMOTION_CATEGORIES, null) ?: return emptySet()
        return stored.mapNotNull { name ->
            runCatching { EmotionCategory.valueOf(name) }.getOrNull()
        }.toSet()
    }

    fun setCollapsedEmotionCategories(categories: Set<EmotionCategory>) {
        prefs.edit {
            putStringSet(
                KEY_COLLAPSED_EMOTION_CATEGORIES,
                categories.mapTo(HashSet()) { it.name }
            )
        }
    }

    fun getEmotionSortMode(): EmotionSortMode {
        val stored = prefs.getString(KEY_EMOTION_SORT_MODE, null) ?: return EmotionSortMode.GROUPED
        return runCatching { EmotionSortMode.valueOf(stored) }.getOrDefault(EmotionSortMode.GROUPED)
    }

    fun setEmotionSortMode(sortMode: EmotionSortMode) {
        prefs.edit {
            putString(KEY_EMOTION_SORT_MODE, sortMode.name)
        }
    }

    fun getSelectedReminderDays(): Set<DayOfWeek> {
        val stored = prefs.getStringSet(KEY_SELECTED_REMINDER_DAYS, null)
            ?: return DayOfWeek.entries.toSet()
        return stored.mapNotNull { name ->
            runCatching { DayOfWeek.valueOf(name) }.getOrNull()
        }.toSet()
    }

    fun setSelectedReminderDays(days: Set<DayOfWeek>) {
        prefs.edit {
            putStringSet(
                KEY_SELECTED_REMINDER_DAYS,
                days.mapTo(HashSet()) { it.name }
            )
        }
    }

    fun getDismissedUpdateVersion(): String? {
        return prefs.getString(KEY_DISMISSED_UPDATE_VERSION, null)
    }

    fun setDismissedUpdateVersion(version: String) {
        prefs.edit {
            putString(KEY_DISMISSED_UPDATE_VERSION, version)
        }
    }

    fun getLastUpdateCheckTimeMillis(): Long {
        return prefs.getLong(KEY_LAST_UPDATE_CHECK_MILLIS, 0L)
    }

    fun setLastUpdateCheckTimeMillis(timestampMillis: Long) {
        prefs.edit {
            putLong(KEY_LAST_UPDATE_CHECK_MILLIS, timestampMillis)
        }
    }

    fun isTrendsRangeExpanded(): Boolean {
        return prefs.getBoolean(KEY_TRENDS_RANGE_EXPANDED, true)
    }

    fun setTrendsRangeExpanded(expanded: Boolean) {
        prefs.edit {
            putBoolean(KEY_TRENDS_RANGE_EXPANDED, expanded)
        }
    }

    fun isTrendsEmotionFrequencyExpanded(): Boolean {
        return prefs.getBoolean(KEY_TRENDS_EMOTION_FREQUENCY_EXPANDED, true)
    }

    fun setTrendsEmotionFrequencyExpanded(expanded: Boolean) {
        prefs.edit {
            putBoolean(KEY_TRENDS_EMOTION_FREQUENCY_EXPANDED, expanded)
        }
    }

    fun isTrendsUnfeltEmotionsExpanded(): Boolean {
        return prefs.getBoolean(KEY_TRENDS_UNFELT_EMOTIONS_EXPANDED, false)
    }

    fun setTrendsUnfeltEmotionsExpanded(expanded: Boolean) {
        prefs.edit {
            putBoolean(KEY_TRENDS_UNFELT_EMOTIONS_EXPANDED, expanded)
        }
    }

    fun getTrendsRangeSelection(): SavedTrendsRange {
        val modeName = prefs.getString(KEY_TRENDS_RANGE_MODE, null)
        val amount = if (prefs.contains(KEY_TRENDS_RANGE_AMOUNT)) {
            prefs.getInt(KEY_TRENDS_RANGE_AMOUNT, 1)
        } else {
            null
        }
        val startDate = prefs.getString(KEY_TRENDS_RANGE_START_DATE, null)?.let { raw ->
            runCatching { LocalDate.parse(raw) }.getOrNull()
        }
        val endDate = prefs.getString(KEY_TRENDS_RANGE_END_DATE, null)?.let { raw ->
            runCatching { LocalDate.parse(raw) }.getOrNull()
        }
        return SavedTrendsRange(
            modeName = modeName,
            amount = amount,
            startDate = startDate,
            endDate = endDate
        )
    }

    fun saveTrendsRangeSelection(
        modeName: String,
        amount: Int? = null,
        startDate: LocalDate? = null,
        endDate: LocalDate? = null
    ) {
        prefs.edit {
            putString(KEY_TRENDS_RANGE_MODE, modeName)
            if (amount != null) {
                putInt(KEY_TRENDS_RANGE_AMOUNT, amount)
            }
            if (startDate != null && endDate != null) {
                putString(KEY_TRENDS_RANGE_START_DATE, startDate.toString())
                putString(KEY_TRENDS_RANGE_END_DATE, endDate.toString())
            }
        }
    }

    suspend fun loadReminders() {
        val loaded = withContext(Dispatchers.IO) {
            dbHelper.getAllReminders()
        }
        _reminders.value = loaded
    }

    suspend fun addReminder(
        daysOfWeek: Set<DayOfWeek>,
        hour: Int,
        minute: Int
    ): FeelReminder {
        val (created, updated) = withContext(Dispatchers.IO) {
            val id = dbHelper.insertReminder(daysOfWeek, hour, minute, isEnabled = true)
            val item = FeelReminder(
                id = id,
                daysOfWeek = daysOfWeek,
                hour = hour,
                minute = minute,
                isEnabled = true
            )
            item to dbHelper.getAllReminders()
        }
        _reminders.value = updated
        return created
    }

    suspend fun setReminderEnabled(id: Long, isEnabled: Boolean): FeelReminder? {
        val (target, updated) = withContext(Dispatchers.IO) {
            dbHelper.updateReminderEnabled(id, isEnabled)
            dbHelper.getReminderById(id) to dbHelper.getAllReminders()
        }
        _reminders.value = updated
        return target
    }

    suspend fun deleteReminder(id: Long) {
        val updated = withContext(Dispatchers.IO) {
            dbHelper.deleteReminder(id)
            dbHelper.getAllReminders()
        }
        _reminders.value = updated
    }

    fun getAllRemindersSync(): List<FeelReminder> = dbHelper.getAllReminders()

    fun getReminderByIdSync(id: Long): FeelReminder? = dbHelper.getReminderById(id)

    companion object {
        private const val PREFS_NAME = "feelfile_prefs"
        private const val KEY_SKIP_DELETE_CONFIRM = "skip_delete_entry_confirm"
        private const val KEY_COLLAPSED_EMOTION_CATEGORIES = "collapsed_emotion_categories"
        private const val KEY_EMOTION_SORT_MODE = "emotion_sort_mode"
        private const val KEY_SELECTED_REMINDER_DAYS = "selected_reminder_days"
        private const val KEY_DISMISSED_UPDATE_VERSION = "dismissed_update_version"
        private const val KEY_LAST_UPDATE_CHECK_MILLIS = "last_update_check_millis"
        private const val KEY_TRENDS_RANGE_EXPANDED = "trends_range_expanded"
        private const val KEY_TRENDS_EMOTION_FREQUENCY_EXPANDED = "trends_emotion_frequency_expanded"
        private const val KEY_TRENDS_UNFELT_EMOTIONS_EXPANDED = "trends_unfelt_emotions_expanded"
        private const val KEY_TRENDS_RANGE_MODE = "trends_range_mode"
        private const val KEY_TRENDS_RANGE_AMOUNT = "trends_range_amount"
        private const val KEY_TRENDS_RANGE_START_DATE = "trends_range_start_date"
        private const val KEY_TRENDS_RANGE_END_DATE = "trends_range_end_date"
        private const val MILLIS_PER_MINUTE = 60_000L

        internal fun partitionNewEntries(
            existingEntries: List<FeelEntry>,
            incomingEntries: List<ImportedFeelEntry>,
            isLegacyMinutePrecision: Boolean
        ): Pair<List<ImportedFeelEntry>, Int> {
            val existingExactKeys = HashSet<Pair<Long, List<String>>>(existingEntries.size * 2)
            val existingMinuteKeys = HashSet<Pair<Long, List<String>>>(existingEntries.size * 2)

            existingEntries.forEach { entry ->
                val canonicalIds = entry.emotionIds.sorted()
                existingExactKeys.add(entry.timestampMillis to canonicalIds)
                existingMinuteKeys.add((entry.timestampMillis / MILLIS_PER_MINUTE) to canonicalIds)
            }

            val accepted = ArrayList<ImportedFeelEntry>()
            var duplicates = 0

            incomingEntries.forEach { candidate ->
                val canonicalIds = candidate.emotionIds.sorted()
                val minuteBucket = candidate.timestampMillis / MILLIS_PER_MINUTE
                val minuteFlooredMillis = minuteBucket * MILLIS_PER_MINUTE

                val isDuplicate = if (isLegacyMinutePrecision) {
                    (minuteBucket to canonicalIds) in existingMinuteKeys
                } else {
                    (candidate.timestampMillis to canonicalIds) in existingExactKeys ||
                            (minuteFlooredMillis to canonicalIds) in existingExactKeys
                }

                if (isDuplicate) {
                    duplicates++
                } else {
                    existingExactKeys.add(candidate.timestampMillis to canonicalIds)
                    existingMinuteKeys.add(minuteBucket to canonicalIds)
                    accepted.add(candidate)
                }
            }
            return accepted to duplicates
        }

        @Volatile
        private var instance: FeelLogRepository? = null

        fun getInstance(context: Context): FeelLogRepository {
            return instance ?: synchronized(this) {
                val appContext = context.applicationContext
                instance ?: FeelLogRepository(
                    dbHelper = FeelLogDatabaseHelper(appContext),
                    appContext = appContext
                ).also { instance = it }
            }
        }
    }
}