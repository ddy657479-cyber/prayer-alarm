package com.example

import com.example.alarm.AlarmScheduler
import com.example.data.PrayerAlarm
import com.example.data.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class PrayerAlarmSchedulerTest {

    @Test
    fun dailyAlarmSchedulesNextDayWhenTimePassed() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 23, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val fajr = PrayerAlarm(
            id = 1,
            label = "الفجر",
            hour = 5,
            minute = 15,
            isEnabled = true,
            repeatMode = RepeatMode.DAILY
        )

        val trigger = AlarmScheduler.computeNextTriggerMillis(fajr, now)
        assertNotNull(trigger)
        val cal = Calendar.getInstance().apply { timeInMillis = trigger!! }
        assertEquals(24, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(5, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(15, cal.get(Calendar.MINUTE))
    }

    @Test
    fun customDaysAlarmPicksNearestMatchingWeekday() {
        // 2026-12-23 is Wednesday
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 23, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val fridayAlarm = PrayerAlarm(
            id = 2,
            label = "الظهر",
            hour = 12,
            minute = 0,
            isEnabled = true,
            repeatMode = RepeatMode.CUSTOM,
            daysOfWeek = setOf(Calendar.FRIDAY)
        )

        val trigger = AlarmScheduler.computeNextTriggerMillis(fridayAlarm, now)
        assertNotNull(trigger)
        val cal = Calendar.getInstance().apply { timeInMillis = trigger!! }
        assertEquals(Calendar.FRIDAY, cal.get(Calendar.DAY_OF_WEEK))
        assertEquals(25, cal.get(Calendar.DAY_OF_MONTH))
        assertTrue(requireNotNull(trigger) > now)
    }

    @Test
    fun arabicTimeFormattingWorksForMorningAndEvening() {
        val morning = PrayerAlarm(id = 1, label = "الفجر", hour = 4, minute = 45)
        val evening = PrayerAlarm(id = 2, label = "العشاء", hour = 19, minute = 5)
        val midnight = PrayerAlarm(id = 3, label = "قيام", hour = 0, minute = 30)

        assertEquals("04:45 ص", morning.formattedFullTime())
        assertEquals("07:05 م", evening.formattedFullTime())
        assertEquals("12:30 ص", midnight.formattedFullTime())
    }
}
