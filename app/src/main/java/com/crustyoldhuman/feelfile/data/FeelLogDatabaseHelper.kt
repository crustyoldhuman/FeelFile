// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction
import com.crustyoldhuman.feelfile.model.CustomEmotion
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.model.FeelEntry
import com.crustyoldhuman.feelfile.model.FeelReminder
import java.time.DayOfWeek

class FeelLogDatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_ENTRIES (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_TIMESTAMP_MILLIS INTEGER NOT NULL,
                $COL_EMOTION_IDS TEXT NOT NULL,
                $COL_NOTE TEXT
            )
            """.trimIndent()
        )
        createEntriesTimestampIndex(db)
        createRemindersTable(db)
        createCustomEmotionsTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createRemindersTable(db)
        }
        if (oldVersion < 3) {
            createEntriesTimestampIndex(db)
        }
        if (oldVersion < 4) {
            createCustomEmotionsTable(db)
        }
        if (oldVersion < 5) {
            db.execSQL("ALTER TABLE $TABLE_ENTRIES ADD COLUMN $COL_NOTE TEXT")
        }
    }

    private fun createEntriesTimestampIndex(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS $IDX_ENTRIES_TIMESTAMP_ID
            ON $TABLE_ENTRIES ($COL_TIMESTAMP_MILLIS DESC, $COL_ID DESC)
            """.trimIndent()
        )
    }

    private fun createRemindersTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_REMINDERS (
                $COL_REMINDER_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_DAYS_OF_WEEK TEXT NOT NULL,
                $COL_HOUR INTEGER NOT NULL,
                $COL_MINUTE INTEGER NOT NULL,
                $COL_IS_ENABLED INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
    }

    private fun createCustomEmotionsTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_CUSTOM_EMOTIONS (
                $COL_CUSTOM_ID TEXT PRIMARY KEY,
                $COL_CUSTOM_LABEL TEXT NOT NULL,
                $COL_CUSTOM_ICON_DRAWABLE TEXT NOT NULL,
                $COL_CUSTOM_CATEGORY TEXT NOT NULL,
                $COL_CUSTOM_CREATED_AT INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    fun insertEntry(timestampMillis: Long, emotionIds: List<String>, note: String? = null): Long {
        val values = ContentValues().apply {
            put(COL_TIMESTAMP_MILLIS, timestampMillis)
            put(COL_EMOTION_IDS, emotionIds.joinToString(","))
            if (note != null) {
                put(COL_NOTE, note)
            } else {
                putNull(COL_NOTE)
            }
        }
        return writableDatabase.insert(TABLE_ENTRIES, null, values)
    }

    fun insertEntries(entries: List<Triple<Long, List<String>, String?>>): Int {
        if (entries.isEmpty()) return 0
        return writableDatabase.transaction {
            var insertedCount = 0
            val values = ContentValues()
            entries.forEach { (timestampMillis, emotionIds, note) ->
                values.clear()
                values.put(COL_TIMESTAMP_MILLIS, timestampMillis)
                values.put(COL_EMOTION_IDS, emotionIds.joinToString(","))
                if (note != null) {
                    values.put(COL_NOTE, note)
                } else {
                    values.putNull(COL_NOTE)
                }
                if (insert(TABLE_ENTRIES, null, values) != -1L) {
                    insertedCount++
                }
            }
            insertedCount
        }
    }

    fun getAllEntries(): List<FeelEntry> {
        val entries = mutableListOf<FeelEntry>()
        val cursor = readableDatabase.query(
            TABLE_ENTRIES,
            arrayOf(COL_ID, COL_TIMESTAMP_MILLIS, COL_EMOTION_IDS, COL_NOTE),
            null,
            null,
            null,
            null,
            "$COL_TIMESTAMP_MILLIS DESC, $COL_ID DESC"
        )
        cursor.use {
            val idIndex = it.getColumnIndexOrThrow(COL_ID)
            val timestampIndex = it.getColumnIndexOrThrow(COL_TIMESTAMP_MILLIS)
            val emotionIdsIndex = it.getColumnIndexOrThrow(COL_EMOTION_IDS)
            val noteIndex = it.getColumnIndexOrThrow(COL_NOTE)
            while (it.moveToNext()) {
                val rawIds = it.getString(emotionIdsIndex)
                val ids = if (rawIds.isBlank()) emptyList() else rawIds.split(",")
                val note = if (it.isNull(noteIndex)) null else it.getString(noteIndex)
                entries.add(
                    FeelEntry(
                        id = it.getLong(idIndex),
                        timestampMillis = it.getLong(timestampIndex),
                        emotionIds = ids,
                        note = note
                    )
                )
            }
        }
        return entries
    }

    fun deleteEntry(id: Long) {
        writableDatabase.delete(
            TABLE_ENTRIES,
            "$COL_ID = ?",
            arrayOf(id.toString())
        )
    }

    fun deleteEntries(ids: Collection<Long>): Int {
        if (ids.isEmpty()) return 0
        return writableDatabase.transaction {
            var deletedCount = 0
            ids.forEach { id ->
                deletedCount += delete(
                    TABLE_ENTRIES,
                    "$COL_ID = ?",
                    arrayOf(id.toString())
                )
            }
            deletedCount
        }
    }

    fun insertReminder(
        daysOfWeek: Set<DayOfWeek>,
        hour: Int,
        minute: Int,
        isEnabled: Boolean = true
    ): Long {
        val values = ContentValues().apply {
            put(COL_DAYS_OF_WEEK, daysOfWeek.joinToString(",") { it.name })
            put(COL_HOUR, hour)
            put(COL_MINUTE, minute)
            put(COL_IS_ENABLED, if (isEnabled) 1 else 0)
        }
        return writableDatabase.insert(TABLE_REMINDERS, null, values)
    }

    fun getAllReminders(): List<FeelReminder> {
        val reminders = mutableListOf<FeelReminder>()
        val cursor = readableDatabase.query(
            TABLE_REMINDERS,
            arrayOf(COL_REMINDER_ID, COL_DAYS_OF_WEEK, COL_HOUR, COL_MINUTE, COL_IS_ENABLED),
            null,
            null,
            null,
            null,
            "$COL_HOUR ASC, $COL_MINUTE ASC, $COL_REMINDER_ID ASC"
        )
        cursor.use {
            val idIndex = it.getColumnIndexOrThrow(COL_REMINDER_ID)
            val daysIndex = it.getColumnIndexOrThrow(COL_DAYS_OF_WEEK)
            val hourIndex = it.getColumnIndexOrThrow(COL_HOUR)
            val minuteIndex = it.getColumnIndexOrThrow(COL_MINUTE)
            val enabledIndex = it.getColumnIndexOrThrow(COL_IS_ENABLED)
            while (it.moveToNext()) {
                reminders.add(
                    FeelReminder(
                        id = it.getLong(idIndex),
                        daysOfWeek = parseDays(it.getString(daysIndex)),
                        hour = it.getInt(hourIndex),
                        minute = it.getInt(minuteIndex),
                        isEnabled = it.getInt(enabledIndex) != 0
                    )
                )
            }
        }
        return reminders
    }

    fun getReminderById(id: Long): FeelReminder? {
        val cursor = readableDatabase.query(
            TABLE_REMINDERS,
            arrayOf(COL_REMINDER_ID, COL_DAYS_OF_WEEK, COL_HOUR, COL_MINUTE, COL_IS_ENABLED),
            "$COL_REMINDER_ID = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        )
        cursor.use {
            if (!it.moveToFirst()) return null
            val idIndex = it.getColumnIndexOrThrow(COL_REMINDER_ID)
            val daysIndex = it.getColumnIndexOrThrow(COL_DAYS_OF_WEEK)
            val hourIndex = it.getColumnIndexOrThrow(COL_HOUR)
            val minuteIndex = it.getColumnIndexOrThrow(COL_MINUTE)
            val enabledIndex = it.getColumnIndexOrThrow(COL_IS_ENABLED)
            return FeelReminder(
                id = it.getLong(idIndex),
                daysOfWeek = parseDays(it.getString(daysIndex)),
                hour = it.getInt(hourIndex),
                minute = it.getInt(minuteIndex),
                isEnabled = it.getInt(enabledIndex) != 0
            )
        }
    }

    fun updateReminderEnabled(id: Long, isEnabled: Boolean) {
        val values = ContentValues().apply {
            put(COL_IS_ENABLED, if (isEnabled) 1 else 0)
        }
        writableDatabase.update(
            TABLE_REMINDERS,
            values,
            "$COL_REMINDER_ID = ?",
            arrayOf(id.toString())
        )
    }

    fun deleteReminder(id: Long) {
        writableDatabase.delete(
            TABLE_REMINDERS,
            "$COL_REMINDER_ID = ?",
            arrayOf(id.toString())
        )
    }

    fun insertCustomEmotion(emotion: CustomEmotion): Boolean {
        val values = ContentValues().apply {
            put(COL_CUSTOM_ID, emotion.id)
            put(COL_CUSTOM_LABEL, emotion.label)
            put(COL_CUSTOM_ICON_DRAWABLE, emotion.iconDrawableName)
            put(COL_CUSTOM_CATEGORY, emotion.category.name)
            put(COL_CUSTOM_CREATED_AT, emotion.createdAtMillis)
        }
        return writableDatabase.insertWithOnConflict(
            TABLE_CUSTOM_EMOTIONS,
            null,
            values,
            SQLiteDatabase.CONFLICT_IGNORE
        ) != -1L
    }

    fun insertCustomEmotions(emotions: List<CustomEmotion>): Int {
        if (emotions.isEmpty()) return 0
        return writableDatabase.transaction {
            var insertedCount = 0
            val values = ContentValues()
            emotions.forEach { emotion ->
                values.clear()
                values.put(COL_CUSTOM_ID, emotion.id)
                values.put(COL_CUSTOM_LABEL, emotion.label)
                values.put(COL_CUSTOM_ICON_DRAWABLE, emotion.iconDrawableName)
                values.put(COL_CUSTOM_CATEGORY, emotion.category.name)
                values.put(COL_CUSTOM_CREATED_AT, emotion.createdAtMillis)
                if (insertWithOnConflict(
                        TABLE_CUSTOM_EMOTIONS,
                        null,
                        values,
                        SQLiteDatabase.CONFLICT_IGNORE
                    ) != -1L
                ) {
                    insertedCount++
                }
            }
            insertedCount
        }
    }

    fun updateCustomEmotion(emotion: CustomEmotion): Boolean {
        val values = ContentValues().apply {
            put(COL_CUSTOM_LABEL, emotion.label)
            put(COL_CUSTOM_ICON_DRAWABLE, emotion.iconDrawableName)
            put(COL_CUSTOM_CATEGORY, emotion.category.name)
        }
        return writableDatabase.update(
            TABLE_CUSTOM_EMOTIONS,
            values,
            "$COL_CUSTOM_ID = ?",
            arrayOf(emotion.id)
        ) > 0
    }

    fun deleteCustomEmotion(id: String): Boolean {
        return writableDatabase.delete(
            TABLE_CUSTOM_EMOTIONS,
            "$COL_CUSTOM_ID = ?",
            arrayOf(id)
        ) > 0
    }

    fun reconcileCustomEmotionsWithOfficial(idReplacements: Map<String, String>) {
        if (idReplacements.isEmpty()) return
        writableDatabase.transaction {
            val updates = mutableListOf<Pair<Long, String>>()
            val cursor = query(
                TABLE_ENTRIES,
                arrayOf(COL_ID, COL_EMOTION_IDS),
                null,
                null,
                null,
                null,
                null
            )
            cursor.use {
                val idIndex = it.getColumnIndexOrThrow(COL_ID)
                val emotionIdsIndex = it.getColumnIndexOrThrow(COL_EMOTION_IDS)
                while (it.moveToNext()) {
                    val rawIds = it.getString(emotionIdsIndex)
                    if (rawIds.isBlank()) continue
                    val ids = rawIds.split(",")
                    if (ids.any { token -> token in idReplacements }) {
                        val remapped = ids.map { token -> idReplacements[token] ?: token }.distinct()
                        updates.add(it.getLong(idIndex) to remapped.joinToString(","))
                    }
                }
            }

            val values = ContentValues()
            updates.forEach { (entryId, updatedIds) ->
                values.clear()
                values.put(COL_EMOTION_IDS, updatedIds)
                update(
                    TABLE_ENTRIES,
                    values,
                    "$COL_ID = ?",
                    arrayOf(entryId.toString())
                )
            }

            idReplacements.keys.forEach { customId ->
                delete(
                    TABLE_CUSTOM_EMOTIONS,
                    "$COL_CUSTOM_ID = ?",
                    arrayOf(customId)
                )
            }
        }
    }

    fun getAllCustomEmotions(): List<CustomEmotion> {
        val result = mutableListOf<CustomEmotion>()
        val cursor = readableDatabase.query(
            TABLE_CUSTOM_EMOTIONS,
            arrayOf(
                COL_CUSTOM_ID,
                COL_CUSTOM_LABEL,
                COL_CUSTOM_ICON_DRAWABLE,
                COL_CUSTOM_CATEGORY,
                COL_CUSTOM_CREATED_AT
            ),
            null,
            null,
            null,
            null,
            "$COL_CUSTOM_CREATED_AT ASC, $COL_CUSTOM_ID ASC"
        )
        cursor.use {
            val idIndex = it.getColumnIndexOrThrow(COL_CUSTOM_ID)
            val labelIndex = it.getColumnIndexOrThrow(COL_CUSTOM_LABEL)
            val iconIndex = it.getColumnIndexOrThrow(COL_CUSTOM_ICON_DRAWABLE)
            val categoryIndex = it.getColumnIndexOrThrow(COL_CUSTOM_CATEGORY)
            val createdAtIndex = it.getColumnIndexOrThrow(COL_CUSTOM_CREATED_AT)
            while (it.moveToNext()) {
                val category = runCatching {
                    EmotionCategory.valueOf(it.getString(categoryIndex))
                }.getOrNull() ?: continue
                result.add(
                    CustomEmotion(
                        id = it.getString(idIndex),
                        label = it.getString(labelIndex),
                        iconDrawableName = it.getString(iconIndex),
                        category = category,
                        createdAtMillis = it.getLong(createdAtIndex)
                    )
                )
            }
        }
        return result
    }

    private fun parseDays(rawDays: String): Set<DayOfWeek> {
        if (rawDays.isBlank()) return emptySet()
        return rawDays.split(",")
            .mapNotNull { token -> runCatching { DayOfWeek.valueOf(token) }.getOrNull() }
            .toSet()
    }

    companion object {
        private const val DATABASE_NAME = "feelfile.db"
        private const val DATABASE_VERSION = 5
        private const val TABLE_ENTRIES = "feel_entries"
        private const val IDX_ENTRIES_TIMESTAMP_ID = "idx_feel_entries_timestamp_id"
        private const val COL_ID = "id"
        private const val COL_TIMESTAMP_MILLIS = "timestamp_millis"
        private const val COL_EMOTION_IDS = "emotion_ids"
        private const val COL_NOTE = "note"

        private const val TABLE_REMINDERS = "feel_reminders"
        private const val COL_REMINDER_ID = "id"
        private const val COL_DAYS_OF_WEEK = "days_of_week"
        private const val COL_HOUR = "hour"
        private const val COL_MINUTE = "minute"
        private const val COL_IS_ENABLED = "is_enabled"

        private const val TABLE_CUSTOM_EMOTIONS = "custom_emotions"
        private const val COL_CUSTOM_ID = "id"
        private const val COL_CUSTOM_LABEL = "label"
        private const val COL_CUSTOM_ICON_DRAWABLE = "icon_drawable_name"
        private const val COL_CUSTOM_CATEGORY = "category"
        private const val COL_CUSTOM_CREATED_AT = "created_at_millis"
    }
}