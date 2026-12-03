// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.crustyoldhuman.feelfile.data.FeelLogRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ReminderScheduler.ACTION_TRIGGER_REMINDER) return
        val reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0L) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = FeelLogRepository.getInstance(appContext)
                val reminder = repository.getReminderByIdSync(reminderId)
                if (reminder != null && reminder.isEnabled) {
                    ReminderNotificationHelper.showReminderNotification(appContext, reminder.id)
                    ReminderScheduler(appContext).scheduleReminder(
                        reminder = reminder,
                        fromTime = ZonedDateTime.now().plusMinutes(1)
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}