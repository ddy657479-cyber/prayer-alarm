package com.example.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

class PrayerReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
        val minutesBefore = intent.getIntExtra(EXTRA_MINUTES_BEFORE, 10)
        val isAdhkar = intent.getBooleanExtra(EXTRA_IS_ADHKAR, false)

        ensureChannel(context)
        val manager = context.getSystemService(NotificationManager::class.java)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (isAdhkar) putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_ADHKAR)
        }
        val openPending = PendingIntent.getActivity(
            context,
            if (isAdhkar) 7702 else 7701,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isAdhkar) "أذكار ما بعد الصلاة" else "اقترب موعد $prayerName"
        val body = if (isAdhkar) {
            "لا تنس قراءة أذكار ما بعد صلاة $prayerName"
        } else {
            "متبقي $minutesBefore دقائق على أذان $prayerName"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        manager.notify(if (isAdhkar) 7702 else 7701 + prayerName.hashCode(), notification)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "تذكيرات الصلاة والأذكار",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "تنبيهات قبل الصلاة وتذكير بأذكار ما بعد الصلاة"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "prayer_reminders_channel"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_MINUTES_BEFORE = "extra_minutes_before"
        const val EXTRA_IS_ADHKAR = "extra_is_adhkar"
    }
}
