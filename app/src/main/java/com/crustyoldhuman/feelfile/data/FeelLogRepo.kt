package com.crustyoldhuman.feelfile.data

import android.content.Context
import androidx.core.content.edit
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.model.EmotionSortMode
import com.crustyoldhuman.feelfile.model.FeelEntry
import com.crustyoldhuman.feelfile.model.FeelReminder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.DayOfWeek

class FeelLogRepository private constructor(
    private val dbHelper: FeelLogDatabaseHelper,
    appContext: Context
) {

    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _entries = MutableStateFlow<List<FeelEntry>>(emptyList())
    val entries: StateFlow<List<FeelEntry>> = _entries.asStateFlow()

    private val _reminders = MutableStateFlow<List<FeelReminder>>(emptyList())
    val reminders: StateFlow<List<FeelReminder>> = _reminders.asStateFlow()

    suspend fun loadEntries() {
        val loaded = withContext(Dispatchers.IO) {
            dbHelper.getAllEntries()
        }
        _entries.value = loaded
    }

    suspend fun saveEntry(emotionIds: List<String>) {
        val updated = withContext(Dispatchers.IO) {
            dbHelper.insertEntry(System.currentTimeMillis(), emotionIds)
            dbHelper.getAllEntries()
        }
        _entries.value = updated
    }

    suspend fun deleteEntry(id: Long) {
        val updated = withContext(Dispatchers.IO) {
            dbHelper.deleteEntry(id)
            dbHelper.getAllEntries()
        }
        _entries.value = updated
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