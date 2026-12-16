package com.habittracker.app

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.habittracker.app.util.Prefs
import com.habittracker.app.util.ReminderScheduler
import java.util.Locale

class SettingsActivity : AppCompatActivity() {

    private lateinit var switchAllowNotification: SwitchCompat
    private lateinit var tvDefaultReminderTime: TextView
    private lateinit var tvPreviewNotifTime: TextView
    private lateinit var cardNotifPreview: LinearLayout
    private lateinit var spinnerWeekStart: Spinner

    private var allowNotification = true
    private var reminderHour = 20
    private var reminderMinute = 0
    private var weekStartDay = "monday"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val prefs = getSharedPreferences("habit_prefs", Context.MODE_PRIVATE)
        allowNotification = prefs.getBoolean("allow_notification", true)
        reminderHour = prefs.getInt("reminder_hour", 20)
        reminderMinute = prefs.getInt("reminder_minute", 0)
        weekStartDay = prefs.getString("week_start_day", "monday") ?: "monday"

        findViewById<ImageButton>(R.id.btnBackSettings).setOnClickListener {
            finish()
        }

        cardNotifPreview = findViewById(R.id.cardNotifPreview)
        tvPreviewNotifTime = findViewById(R.id.tvPreviewNotifTime)
        switchAllowNotification = findViewById(R.id.switchAllowNotification)
        tvDefaultReminderTime = findViewById(R.id.tvDefaultReminderTime)
        spinnerWeekStart = findViewById(R.id.spinnerWeekStart)

        switchAllowNotification.isChecked = allowNotification
        switchAllowNotification.setOnCheckedChangeListener { _, isChecked ->
            allowNotification = isChecked
            prefs.edit().putBoolean("allow_notification", isChecked).apply()
            Prefs.setRemindersOn(this, isChecked)
            if (isChecked) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    ActivityCompat.requestPermissions(
                        this,
                        arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                        1002
                    )
                }
                for (item in Prefs.allReminders(this)) {
                    ReminderScheduler.scheduleSaved(this, item.id, item.name, item.time)
                }
            }
            updateNotificationPreviewState()
        }

        findViewById<LinearLayout>(R.id.btnPickDefaultTime).setOnClickListener {
            TimePickerDialog(
                this,
                { _, hourOfDay, minute ->
                    reminderHour = hourOfDay
                    reminderMinute = minute
                    prefs.edit()
                        .putInt("reminder_hour", hourOfDay)
                        .putInt("reminder_minute", minute)
                        .apply()
                    updateTimeLabels()
                },
                reminderHour,
                reminderMinute,
                false
            ).show()
        }

        val weekOptions = listOf(
            getString(R.string.settings_week_monday),
            getString(R.string.settings_week_sunday)
        )
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, weekOptions)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerWeekStart.adapter = adapter
        spinnerWeekStart.setSelection(if (weekStartDay == "sunday") 1 else 0)

        spinnerWeekStart.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                val selected = if (position == 1) "sunday" else "monday"
                if (selected != weekStartDay) {
                    weekStartDay = selected
                    prefs.edit().putString("week_start_day", selected).apply()
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        findViewById<TextView>(R.id.btnClearAllData).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.settings_clear_dialog_title)
                .setMessage(R.string.settings_clear_dialog_msg)
                .setPositiveButton(R.string.settings_clear_confirm) { _, _ ->
                    prefs.edit().clear().apply()
                    allowNotification = true
                    reminderHour = 20
                    reminderMinute = 0
                    weekStartDay = "monday"
                    switchAllowNotification.isChecked = true
                    spinnerWeekStart.setSelection(0)
                    updateTimeLabels()
                    updateNotificationPreviewState()
                    Toast.makeText(
                        this,
                        getString(R.string.settings_cleared_toast),
                        Toast.LENGTH_SHORT
                    ).show()
                }
                .setNegativeButton(R.string.settings_clear_cancel, null)
                .show()
        }

        updateTimeLabels()
        updateNotificationPreviewState()
    }

    private fun updateTimeLabels() {
        tvPreviewNotifTime.text = String.format(
            Locale.getDefault(),
            "%02d:%02d",
            reminderHour,
            reminderMinute
        )

        val period = if (reminderHour >= 12) "PM" else "AM"
        val hour12 = when {
            reminderHour == 0 -> 12
            reminderHour > 12 -> reminderHour - 12
            else -> reminderHour
        }
        tvDefaultReminderTime.text = String.format(
            Locale.getDefault(),
            "%02d:%02d %s",
            hour12,
            reminderMinute,
            period
        )
    }

    private fun updateNotificationPreviewState() {
        cardNotifPreview.alpha = if (allowNotification) 1.0f else 0.45f
    }
}