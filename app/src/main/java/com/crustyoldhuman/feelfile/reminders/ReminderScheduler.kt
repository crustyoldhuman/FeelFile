// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.crustyoldhuman.feelfile.model.FeelReminder
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

class ReminderScheduler(context: Context) {

    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    fun canScheduleExactAlarms(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager?.canScheduleExactAlarms() == true
    }

    fun scheduleReminder(
        reminder: FeelReminder,
        fromTime: ZonedDateTime = ZonedDateTime.now()
    ) {
        if (!reminder.isEnabled || reminder.daysOfWeek.isEmpty()) {
            cancelReminder(reminder.id)
            return
        }

        val triggerAtMillis = computeNextTriggerMillis(
            daysOfWeek = reminder.daysOfWeek,
            hour = reminder.hour,
            minute = reminder.minute,
            fromTime = fromTime
        ) ?: return

        val manager = alarmManager ?: return
        val pendingIntent = buildPendingIntent(reminder.id)

        if (canScheduleExactAlarms()) {
            manager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelReminder(reminderId: Long) {
        val manager = alarmManager ?: return
        val pendingIntent = buildPendingIntent(reminderId)
        manager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun rescheduleAll(reminders: List<FeelReminder>) {
        reminders.forEach { reminder ->
            if (reminder.isEnabled) {
                scheduleReminder(reminder)
            } else {
                cancelReminder(reminder.id)
            }
        }
    }

    private fun buildPendingIntent(reminderId: Long): PendingIntent {
        val intent = Intent(appContext, ReminderReceiver::class.java).apply {
            action = ACTION_TRIGGER_REMINDER
            putExtra(EXTRA_REMINDER_ID, reminderId)
        }
        return PendingIntent.getBroadcast(
            appContext,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_TRIGGER_REMINDER = "com.crustyoldhuman.feelfile.ACTION_TRIGGER_REMINDER"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"

        fun computeNextTriggerMillis(
            daysOfWeek: Set<DayOfWeek>,
            hour: Int,
            minute: Int,
            fromTime: ZonedDateTime = ZonedDateTime.now()
        ): Long? {
            if (daysOfWeek.isEmpty()) return null
            var earliest: ZonedDateTime? = null
            for (day in daysOfWeek) {
                var candidate = fromTime
                    .with(TemporalAdjusters.nextOrSame(day))
                    .withHour(hour)
                    .withMinute(minute)
                    .withSecond(0)
                    .withNano(0)
                if (!candidate.isAfter(fromTime)) {
                    candidate = candidate.plusWeeks(1)
                }
                if (earliest == null || candidate.isBefore(earliest)) {
                    earliest = candidate
                }
            }
            return earliest?.toInstant()?.toEpochMilli()
        }
    }
}