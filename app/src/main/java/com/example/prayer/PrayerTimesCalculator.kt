package com.example.prayer

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

enum class CalculationMethod(
    val arabicName: String,
    val fajrAngle: Double,
    val ishaAngle: Double? = null,
    val ishaIntervalMinutes: Int? = null
) {
    UMM_AL_QURA("أم القرى", fajrAngle = 18.5, ishaIntervalMinutes = 90),
    MWL("رابطة العالم الإسلامي", fajrAngle = 18.0, ishaAngle = 17.0),
    EGYPT("الهيئة المصرية", fajrAngle = 19.5, ishaAngle = 17.5),
    ISNA("أمريكا الشمالية (ISNA)", fajrAngle = 15.0, ishaAngle = 15.0),
    KARACHI("كراتشي", fajrAngle = 18.0, ishaAngle = 18.0)
}

enum class PrayerType(val id: Int, val arabicName: String) {
    FAJR(9001, "الفجر"),
    DHUHR(9002, "الظهر"),
    ASR(9003, "العصر"),
    MAGHRIB(9004, "المغرب"),
    ISHA(9005, "العشاء")
}

data class DailyPrayerTime(
    val type: PrayerType,
    val hour: Int,
    val minute: Int
) {
    fun formattedHourMinute(): String {
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%02d:%02d", h12, minute)
    }

    fun periodArabic(): String = if (hour < 12) "ص" else "م"

    fun formattedFull(): String = "${formattedHourMinute()} ${periodArabic()}"

    fun triggerMillisForDate(baseCalendar: Calendar): Long {
        return (baseCalendar.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}

data class DailyPrayerSchedule(
    val dateMillis: Long,
    val prayers: List<DailyPrayerTime>
) {
    fun timeFor(type: PrayerType): DailyPrayerTime? = prayers.firstOrNull { it.type == type }
}

/**
 * Pure Kotlin local astronomical prayer-times calculator (no internet required).
 * Based on USNO low-precision solar coordinates & standard Islamic prayer angles.
 */
object PrayerTimesCalculator {

    fun calculate(
        latitude: Double,
        longitude: Double,
        date: Calendar = Calendar.getInstance(),
        method: CalculationMethod = CalculationMethod.UMM_AL_QURA,
        hanafiAsr: Boolean = false,
        timeZoneOffsetHours: Double = TimeZone.getDefault().getOffset(date.timeInMillis) / 3_600_000.0
    ): DailyPrayerSchedule {
        val year = date.get(Calendar.YEAR)
        val month = date.get(Calendar.MONTH) + 1
        val day = date.get(Calendar.DAY_OF_MONTH)

        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)
        val d = jd - 2451545.0

        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))

        val e = 23.439 - 0.00000036 * d
        val ra = fixHour(atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0)
        val decl = asinDeg(sinDeg(e) * sinDeg(l))
        val eqT = q / 15.0 - ra

        val dhuhr = fixHour(12.0 + timeZoneOffsetHours - longitude / 15.0 - eqT)

        val fajrOffset = hourAngleHours(latitude, decl, -method.fajrAngle)
        val sunsetOffset = hourAngleHours(latitude, decl, -0.833)
        val asrShadow = if (hanafiAsr) 2.0 else 1.0
        val asrAlt = atanDeg(1.0 / (asrShadow + tanDeg(abs(latitude - decl))))
        val asrOffset = hourAngleHours(latitude, decl, asrAlt)

        val fajr = dhuhr - fajrOffset
        val asr = dhuhr + asrOffset
        val maghrib = dhuhr + sunsetOffset
        val isha = if (method.ishaIntervalMinutes != null) {
            maghrib + method.ishaIntervalMinutes / 60.0
        } else {
            dhuhr + hourAngleHours(latitude, decl, -(method.ishaAngle ?: 17.0))
        }

        val prayers = listOf(
            toDailyPrayerTime(PrayerType.FAJR, fajr),
            toDailyPrayerTime(PrayerType.DHUHR, dhuhr),
            toDailyPrayerTime(PrayerType.ASR, asr),
            toDailyPrayerTime(PrayerType.MAGHRIB, maghrib),
            toDailyPrayerTime(PrayerType.ISHA, isha)
        )
        return DailyPrayerSchedule(dateMillis = date.timeInMillis, prayers = prayers)
    }

    fun findNextPrayer(
        latitude: Double,
        longitude: Double,
        method: CalculationMethod,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<DailyPrayerTime, Long> {
        val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val todaySchedule = calculate(latitude, longitude, todayCal, method)
        for (prayer in todaySchedule.prayers) {
            val trigger = prayer.triggerMillisForDate(todayCal)
            if (trigger > nowMillis) {
                return prayer to trigger
            }
        }
        val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrowSchedule = calculate(latitude, longitude, tomorrowCal, method)
        val nextFajr = tomorrowSchedule.prayers.first()
        return nextFajr to nextFajr.triggerMillisForDate(tomorrowCal)
    }

    private fun toDailyPrayerTime(type: PrayerType, hours: Double): DailyPrayerTime {
        val normalized = fixHour(hours)
        val totalMinutes = (normalized * 60.0).roundToInt() % (24 * 60)
        return DailyPrayerTime(
            type = type,
            hour = totalMinutes / 60,
            minute = totalMinutes % 60
        )
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun hourAngleHours(lat: Double, decl: Double, altitudeDeg: Double): Double {
        val cosH = (sinDeg(altitudeDeg) - sinDeg(lat) * sinDeg(decl)) /
            (cosDeg(lat) * cosDeg(decl))
        val clamped = cosH.coerceIn(-1.0, 1.0)
        return acosDeg(clamped) / 15.0
    }

    private fun fixAngle(angle: Double): Double {
        val a = angle % 360.0
        return if (a < 0) a + 360.0 else a
    }

    private fun fixHour(hour: Double): Double {
        val h = hour % 24.0
        return if (h < 0) h + 24.0 else h
    }

    private fun sinDeg(deg: Double) = sin(Math.toRadians(deg))
    private fun cosDeg(deg: Double) = cos(Math.toRadians(deg))
    private fun tanDeg(deg: Double) = tan(Math.toRadians(deg))
    private fun asinDeg(x: Double) = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun acosDeg(x: Double) = Math.toDegrees(acos(x.coerceIn(-1.0, 1.0)))
    private fun atanDeg(x: Double) = Math.toDegrees(atan(x))
    private fun atan2Deg(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
}
