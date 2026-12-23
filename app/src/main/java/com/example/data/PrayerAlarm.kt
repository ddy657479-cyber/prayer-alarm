package com.example.data

import java.util.Calendar
import java.util.Locale

enum class RepeatMode {
    ONCE,
    DAILY,
    CUSTOM
}

enum class SoundType {
    DEFAULT,
    RINGTONE,
    CUSTOM_FILE
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class PrayerPreset(
    val name: String,
    val defaultHour: Int,
    val defaultMinute: Int
)

val DEFAULT_PRAYER_PRESETS = listOf(
    PrayerPreset("الفجر", 4, 45),
    PrayerPreset("الظهر", 12, 15),
    PrayerPreset("العصر", 15, 30),
    PrayerPreset("المغرب", 18, 5),
    PrayerPreset("العشاء", 19, 35)
)

data class DayOption(
    val calendarDay: Int,
    val shortLabel: String,
    val fullLabel: String
)

val ARABIC_DAYS_ORDERED = listOf(
    DayOption(Calendar.SATURDAY, "س", "السبت"),
    DayOption(Calendar.SUNDAY, "ح", "الأحد"),
    DayOption(Calendar.MONDAY, "ن", "الاثنين"),
    DayOption(Calendar.TUESDAY, "ث", "الثلاثاء"),
    DayOption(Calendar.WEDNESDAY, "ر", "الأربعاء"),
    DayOption(Calendar.THURSDAY, "خ", "الخميس"),
    DayOption(Calendar.FRIDAY, "ج", "الجمعة")
)

data class PrayerAlarm(
    val id: Int,
    val label: String,
    val hour: Int,
    val minute: Int,
    val isEnabled: Boolean = true,
    val repeatMode: RepeatMode = RepeatMode.DAILY,
    val daysOfWeek: Set<Int> = emptySet(),
    val soundType: SoundType = SoundType.DEFAULT,
    val soundUri: String? = null,
    val soundTitle: String = "نغمة التنبيه الافتراضية",
    val vibrate: Boolean = true
) {
    fun formattedHourMinute(): String {
        val hour12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%02d:%02d", hour12, minute)
    }

    fun periodArabic(): String = if (hour < 12) "ص" else "م"

    fun formattedFullTime(): String = "${formattedHourMinute()} ${periodArabic()}"

    fun repeatSummary(): String = when (repeatMode) {
        RepeatMode.ONCE -> "مرة واحدة"
        RepeatMode.DAILY -> "كل يوم"
        RepeatMode.CUSTOM -> {
            if (daysOfWeek.isEmpty()) {
                "مرة واحدة"
            } else if (daysOfWeek.size == 7) {
                "كل يوم"
            } else {
                ARABIC_DAYS_ORDERED
                    .filter { it.calendarDay in daysOfWeek }
                    .joinToString("، ") { it.fullLabel }
            }
        }
    }
}
