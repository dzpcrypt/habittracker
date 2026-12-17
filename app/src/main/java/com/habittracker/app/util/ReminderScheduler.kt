package com.habittracker.app.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.habittracker.app.data.model.Habit
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderScheduler {
    const val EXTRA_HABIT_ID = "extra_habit_id"
    const val EXTRA_HABIT_NAME = "extra_habit_name"

    fun schedule(c: Context, h: Habit) {
        if (h.reminderTime.isBlank() || !Prefs.remindersOn(c)) {
            cancel(c, h.id)
            return
        }
        val parts = h.reminderTime.split(":")
        if (parts.size != 2) return
        val hh = parts[0].toIntOrNull() ?: return
        val mm = parts[1].toIntOrNull() ?: return
        if (hh !in 0..23 || mm !in 0..59) return

        Prefs.saveReminder(c, h.id, h.name, h.reminderTime)
        scheduleAt(c, h.id, h.name, hh, mm)
    }

    fun scheduleSaved(c: Context, id: String, name: String, time: String, nextDay: Boolean = false) {
        if (!Prefs.remindersOn(c)) return
        val parts = time.split(":")
        if (parts.size != 2) return
        val hh = parts[0].toIntOrNull() ?: return
        val mm = parts[1].toIntOrNull() ?: return
        if (hh !in 0..23 || mm !in 0..59) return

        scheduleAt(c, id, name, hh, mm, nextDay)
    }

    private fun scheduleAt(c: Context, id: String, name: String, hh: Int, mm: Int, nextDay: Boolean = false) {
        var target: LocalDateTime = LocalDate.now().atTime(hh, mm)
        if (nextDay || !target.isAfter(LocalDateTime.now())) {
            target = target.plusDays(1)
        }
        val triggerMs = target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        val pi = buildPendingIntent(c, id, name)

        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        }
    }

    fun cancel(c: Context, habitId: String) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(buildPendingIntent(c, habitId, ""))
        Prefs.removeReminder(c, habitId)
    }

    private fun buildPendingIntent(c: Context, id: String, name: String): PendingIntent {
        val intent = Intent(c, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_HABIT_ID, id)
            putExtra(EXTRA_HABIT_NAME, name)
        }
        return PendingIntent.getBroadcast(
            c,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}