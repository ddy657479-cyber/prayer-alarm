package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.AlarmPreferences
import com.example.prayer.PrayerTimesCalculator
import com.example.prayer.PrayerType
import java.util.Calendar
import java.util.concurrent.TimeUnit

object PrayerAutoScheduler {

    private const val REMINDER_ID_OFFSET = 200

    fun rescheduleAutoPrayers(context: Context) {
        val prefs = AlarmPreferences(context)
        val autoEnabled = prefs.isAutoAdhanEnabled()
        val preMinutes = prefs.getPrePrayerReminderMinutes()
        val adhanUri = prefs.getAdhanSoundUri() ?: prefs.getLastCustomSoundUri()

        cancelAllAutoPrayers(context)
        if (!autoEnabled && preMinutes <= 0) return

        val lat = prefs.getLatitude()
        val lon = prefs.getLongitude()
        val method = prefs.getCalculationMethod()
        val now = System.currentTimeMillis()
        val today = Calendar.getInstance().apply { timeInMillis = now }
        val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }

        val todaySchedule = PrayerTimesCalculator.calculate(lat, lon, today, method)
        val tomorrowSchedule = PrayerTimesCalculator.calculate(lat, lon, tomorrow, method)

        PrayerType.entries.forEach { type ->
            val prayerToday = todaySchedule.timeFor(type) ?: return@forEach
            val prayerTomorrow = tomorrowSchedule.timeFor(type) ?: return@forEach

            var targetCal = today
            var targetTime = prayerToday
            var triggerMillis = targetTime.triggerMillisForDate(targetCal)
            if (triggerMillis <= now) {
                targetCal = tomorrow
                targetTime = prayerTomorrow
                triggerMillis = targetTime.triggerMillisForDate(targetCal)
            }

            if (autoEnabled && prefs.isPrayerAdhanEnabled(type)) {
                val intent = Intent(context, AlarmReceiver::class.java).apply {
                    action = AlarmScheduler.ACTION_ALARM_TRIGGER
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, type.id)
                    putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, "أذان ${type.arabicName}")
                    putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, targetTime.hour)
                    putExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, targetTime.minute)
                    putExtra(AlarmScheduler.EXTRA_SOUND_URI, adhanUri)
                    putExtra(AlarmScheduler.EXTRA_VIBRATE, true)
                    putExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)
                }
                val pending = PendingIntent.getBroadcast(
                    context,
                    type.id,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                scheduleTime(context, triggerMillis, pending)
            }

            if (preMinutes > 0 && prefs.isPrayerAdhanEnabled(type)) {
                var reminderMillis = triggerMillis - TimeUnit.MINUTES.toMillis(preMinutes.toLong())
                if (reminderMillis <= now) {
                    val nextTrigger = prayerTomorrow.triggerMillisForDate(tomorrow)
                    reminderMillis = nextTrigger - TimeUnit.MINUTES.toMillis(preMinutes.toLong())
                }
                if (reminderMillis > now) {
                    val reminderIntent = Intent(context, PrayerReminderReceiver::class.java).apply {
                        putExtra(PrayerReminderReceiver.EXTRA_PRAYER_NAME, type.arabicName)
                        putExtra(PrayerReminderReceiver.EXTRA_MINUTES_BEFORE, preMinutes)
                        putExtra(PrayerReminderReceiver.EXTRA_IS_ADHKAR, false)
                    }
                    val reminderPending = PendingIntent.getBroadcast(
                        context,
                        type.id + REMINDER_ID_OFFSET,
                        reminderIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    scheduleTime(context, reminderMillis, reminderPending)
                }
            }
        }
    }

    fun schedulePostPrayerAdhkarNotification(context: Context, prayerLabel: String) {
        val prefs = AlarmPreferences(context)
        if (!prefs.isAdhkarReminderEnabled()) return

        val cleanedName = prayerLabel.removePrefix("أذان ").trim().ifBlank { "الصلاة" }
        val triggerAt = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(45)
        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra(PrayerReminderReceiver.EXTRA_PRAYER_NAME, cleanedName)
            putExtra(PrayerReminderReceiver.EXTRA_IS_ADHKAR, true)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            9500,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleTime(context, triggerAt, pending)
    }

    fun cancelAllAutoPrayers(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        PrayerType.entries.forEach { type ->
            val adhanIntent = Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmScheduler.ACTION_ALARM_TRIGGER
            }
            PendingIntent.getBroadcast(
                context,
                type.id,
                adhanIntent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )?.let {
                alarmManager.cancel(it)
                it.cancel()
            }

            val reminderIntent = Intent(context, PrayerReminderReceiver::class.java)
            PendingIntent.getBroadcast(
                context,
                type.id + REMINDER_ID_OFFSET,
                reminderIntent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )?.let {
                alarmManager.cancel(it)
                it.cancel()
            }
        }
    }

    private fun scheduleTime(context: Context, triggerAtMillis: Long, pending: PendingIntent) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (AlarmScheduler.canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pending
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pending
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pending
            )
        }
    }
}
