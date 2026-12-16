package com.example.habbittracker.util

import android.content.Context

data class SavedReminder(val id: String, val name: String, val time: String)

object Prefs {
    private const val KEY_REMINDERS = "saved_reminders"
    private fun sp(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun remindersOn(c: Context): Boolean = sp(c).getBoolean("reminders_on", true)
    fun setRemindersOn(c: Context, v: Boolean) = sp(c).edit().putBoolean("reminders_on", v).apply()

    fun defaultTime(c: Context): String = sp(c).getString("default_time", "20:00") ?: "20:00"
    fun setDefaultTime(c: Context, v: String) = sp(c).edit().putString("default_time", v).apply()

    fun themeIndex(c: Context): Int = sp(c).getInt("theme", 0)
    fun setThemeIndex(c: Context, v: Int) = sp(c).edit().putInt("theme", v).apply()

    fun fontScale(c: Context): Int = sp(c).getInt("font_scale", 1)
    fun setFontScale(c: Context, v: Int) = sp(c).edit().putInt("font_scale", v).apply()

    fun weekStartsMonday(c: Context): Boolean = sp(c).getBoolean("week_monday", true)
    fun setWeekStartsMonday(c: Context, v: Boolean) = sp(c).edit().putBoolean("week_monday", v).apply()

    fun saveReminder(c: Context, id: String, name: String, time: String) {
        val current = (sp(c).getStringSet(KEY_REMINDERS, emptySet()) ?: emptySet())
            .filterNot { it.startsWith("$id|") }
            .toMutableSet()
        current.add("$id|$name|$time")
        sp(c).edit().putStringSet(KEY_REMINDERS, current).apply()
    }

    fun removeReminder(c: Context, id: String) {
        val updated = (sp(c).getStringSet(KEY_REMINDERS, emptySet()) ?: emptySet())
            .filterNot { it.startsWith("$id|") }
            .toSet()
        sp(c).edit().putStringSet(KEY_REMINDERS, updated).apply()
    }

    fun allReminders(c: Context): List<SavedReminder> {
        val raw = sp(c).getStringSet(KEY_REMINDERS, emptySet()) ?: emptySet()
        return raw.mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size >= 3) SavedReminder(parts[0], parts[1], parts[2]) else null
        }
    }
}