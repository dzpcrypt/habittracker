package com.example.habbittracker.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        for (item in Prefs.allReminders(context)) {
            ReminderScheduler.scheduleSaved(context, item.id, item.name, item.time)
        }
    }
}