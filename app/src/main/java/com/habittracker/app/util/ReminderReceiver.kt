package com.habittracker.app.util
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!Prefs.remindersOn(context)) return

        val habitId = intent.getStringExtra(ReminderScheduler.EXTRA_HABIT_ID) ?: ""
        val habitName = intent.getStringExtra(ReminderScheduler.EXTRA_HABIT_NAME) ?: "Thói quen"
        val notiId = if (habitId.isNotEmpty()) habitId.hashCode() else 1001

        NotificationHelper.show(
            c = context,
            id = notiId,
            title = "Đến giờ $habitName rồi!",
            text = "Giữ chuỗi của bạn nhé. Chạm để mở ứng dụng."
        )

        val saved = Prefs.allReminders(context).find { it.id == habitId }
        if (saved != null) {
            ReminderScheduler.scheduleSaved(context, saved.id, saved.name, saved.time, true)
        }
    }
}