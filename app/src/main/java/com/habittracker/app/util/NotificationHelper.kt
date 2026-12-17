package com.habittracker.app.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.habittracker.app.MainActivity
import com.habittracker.app.R

object NotificationHelper {
    const val CHANNEL_REMINDERS = "reminders_custom_sound"

    fun createChannel(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        // Xoá kênh cũ (nếu có) để Android nhận âm thanh chuông mới
        nm.deleteNotificationChannel("reminders")
        nm.deleteNotificationChannel("reminders_high")

        val soundUri = Uri.parse("android.resource://${c.packageName}/${R.raw.sound_notify}")
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val ch = NotificationChannel(
            CHANNEL_REMINDERS,
            "Nhắc nhở thói quen",
            NotificationManager.IMPORTANCE_HIGH
        )
        ch.description = "Thông báo nhắc nhở thực hiện thói quen đúng giờ"
        ch.enableVibration(true)
        ch.setSound(soundUri, audioAttrs)
        nm.createNotificationChannel(ch)
    }

    fun show(c: Context, id: Int, title: String, text: String) {
        createChannel(c)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val soundUri = Uri.parse("android.resource://${c.packageName}/${R.raw.sound_notify}")
        val openIntent = Intent(c, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            c,
            id,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(c, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setSound(soundUri)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pi)
            .setAutoCancel(true)

        NotificationManagerCompat.from(c).notify(id, builder.build())
    }
}