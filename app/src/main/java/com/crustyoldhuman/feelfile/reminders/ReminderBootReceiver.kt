// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.reminders

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.crustyoldhuman.feelfile.data.FeelLogRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val isSupportedAction = action == Intent.ACTION_BOOT_COMPLETED ||
                action == Intent.ACTION_TIME_CHANGED ||
                action == Intent.ACTION_TIMEZONE_CHANGED ||
                action == Intent.ACTION_MY_PACKAGE_REPLACED ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)

        if (!isSupportedAction) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = FeelLogRepository.getInstance(appContext)
                val reminders = repository.getAllRemindersSync()
                ReminderScheduler(appContext).rescheduleAll(reminders)
            } finally {
                pendingResult.finish()
            }
        }
    }
}