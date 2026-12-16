package com.habittracker.app.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.habittracker.app.util.Prefs
import com.habittracker.app.util.ReminderScheduler
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        for (item in Prefs.allReminders(context)) {
            ReminderScheduler.scheduleSaved(context, item.id, item.name, item.time)
        }
    }
}