package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.AlarmPreferences
import com.example.data.PrayerAlarm
import com.example.data.RepeatMode
import java.util.Calendar
import java.util.concurrent.TimeUnit

object AlarmScheduler {

    const val ACTION_ALARM_TRIGGER = "com.example.alarm.ACTION_ALARM_TRIGGER"
    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    const val EXTRA_ALARM_HOUR = "extra_alarm_hour"
    const val EXTRA_ALARM_MINUTE = "extra_alarm_minute"
    const val EXTRA_SOUND_URI = "extra_sound_uri"
    const val EXTRA_SOUND_TYPE = "extra_sound_type"
    const val EXTRA_VIBRATE = "extra_vibrate"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    const val SNOOZE_REQUEST_OFFSET = 50_000
    const val SNOOZE_MINUTES = 5

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAlarm(context: Context, alarm: PrayerAlarm): Long? {
        if (!alarm.isEnabled) {
            cancelAlarm(context, alarm.id)
            return null
        }

        val triggerAtMillis = computeNextTriggerMillis(alarm) ?: return null
        val intent = buildAlarmIntent(context, alarm, isSnooze = false)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleExactOrFallback(context, triggerAtMillis, pendingIntent)
        return triggerAtMillis
    }

    fun scheduleSnooze(context: Context, alarm: PrayerAlarm): Long {
        val triggerAtMillis = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(SNOOZE_MINUTES.toLong())
        val intent = buildAlarmIntent(context, alarm, isSnooze = true)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.id + SNOOZE_REQUEST_OFFSET,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrFallback(context, triggerAtMillis, pendingIntent)
        return triggerAtMillis
    }

    fun cancelAlarm(context: Context, alarmId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGER
        }
        val mainPending = PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (mainPending != null) {
            alarmManager.cancel(mainPending)
            mainPending.cancel()
        }

        val snoozePending = PendingIntent.getBroadcast(
            context,
            alarmId + SNOOZE_REQUEST_OFFSET,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (snoozePending != null) {
            alarmManager.cancel(snoozePending)
            snoozePending.cancel()
        }
    }

    fun rescheduleAll(context: Context) {
        val prefs = AlarmPreferences(context)
        prefs.loadAlarms().forEach { alarm ->
            if (alarm.isEnabled) {
                scheduleAlarm(context, alarm)
            } else {
                cancelAlarm(context, alarm.id)
            }
        }
    }

    fun computeNextTriggerMillis(
        alarm: PrayerAlarm,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        return when (alarm.repeatMode) {
            RepeatMode.ONCE, RepeatMode.DAILY -> {
                if (candidate.timeInMillis <= nowMillis) {
                    candidate.add(Calendar.DAY_OF_YEAR, 1)
                }
                candidate.timeInMillis
            }
            RepeatMode.CUSTOM -> {
                if (alarm.daysOfWeek.isEmpty()) {
                    if (candidate.timeInMillis <= nowMillis) {
                        candidate.add(Calendar.DAY_OF_YEAR, 1)
                    }
                    candidate.timeInMillis
                } else {
                    for (offset in 0..7) {
                        val dayCal = Calendar.getInstance().apply {
                            timeInMillis = candidate.timeInMillis
                            add(Calendar.DAY_OF_YEAR, offset)
                        }
                        val dow = dayCal.get(Calendar.DAY_OF_WEEK)
                        if (dow in alarm.daysOfWeek && dayCal.timeInMillis > nowMillis) {
                            return dayCal.timeInMillis
                        }
                    }
                    null
                }
            }
        }
    }

    fun findNextUpcomingAlarm(
        alarms: List<PrayerAlarm>,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<PrayerAlarm, Long>? {
        return alarms
            .asSequence()
            .filter { it.isEnabled }
            .mapNotNull { alarm ->
                computeNextTriggerMillis(alarm, nowMillis)?.let { alarm to it }
            }
            .minByOrNull { it.second }
    }

    fun formatCountdownArabic(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMillis = (targetMillis - nowMillis).coerceAtLeast(0L)
        val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(diffMillis)
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val minutes = totalMinutes % 60

        return when {
            totalMinutes == 0L -> "أقل من دقيقة"
            days > 0 -> {
                val dayPart = when (days) {
                    1L -> "يوم"
                    2L -> "يومين"
                    else -> "$days أيام"
                }
                if (hours > 0) "بعد $dayPart و $hours س" else "بعد $dayPart"
            }
            hours > 0 && minutes > 0 -> "بعد $hours س و $minutes د"
            hours > 0 -> "بعد $hours ساعة"
            else -> "بعد $minutes دقيقة"
        }
    }

    private fun buildAlarmIntent(context: Context, alarm: PrayerAlarm, isSnooze: Boolean): Intent {
        return Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGER
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_ALARM_LABEL, alarm.label)
            putExtra(EXTRA_ALARM_HOUR, alarm.hour)
            putExtra(EXTRA_ALARM_MINUTE, alarm.minute)
            putExtra(EXTRA_SOUND_URI, alarm.soundUri)
            putExtra(EXTRA_SOUND_TYPE, alarm.soundType.name)
            putExtra(EXTRA_VIBRATE, alarm.vibrate)
            putExtra(EXTRA_IS_SNOOZE, isSnooze)
        }
    }

    private fun scheduleExactOrFallback(
        context: Context,
        triggerAtMillis: Long,
        operation: PendingIntent
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPending = PendingIntent.getActivity(
            context,
            0,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = canScheduleExactAlarms(context)
        try {
            if (canExact) {
                val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showPending)
                alarmManager.setAlarmClock(info, operation)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        }
    }
}
