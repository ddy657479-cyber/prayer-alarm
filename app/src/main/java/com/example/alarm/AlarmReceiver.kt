package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmScheduler.ACTION_ALARM_TRIGGER) return

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "PrayerAlarm:TriggerWakeLock"
        )
        wakeLock.acquire(10_000L)

        val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
            action = AlarmForegroundService.ACTION_START_ALARM
            putExtra(
                AlarmScheduler.EXTRA_ALARM_ID,
                intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
            )
            putExtra(
                AlarmScheduler.EXTRA_ALARM_LABEL,
                intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "منبه الصلاة"
            )
            putExtra(
                AlarmScheduler.EXTRA_ALARM_HOUR,
                intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_HOUR, 0)
            )
            putExtra(
                AlarmScheduler.EXTRA_ALARM_MINUTE,
                intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, 0)
            )
            putExtra(
                AlarmScheduler.EXTRA_SOUND_URI,
                intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_URI)
            )
            putExtra(
                AlarmScheduler.EXTRA_SOUND_TYPE,
                intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_TYPE)
            )
            putExtra(
                AlarmScheduler.EXTRA_VIBRATE,
                intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true)
            )
            putExtra(
                AlarmScheduler.EXTRA_IS_SNOOZE,
                intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }
}
