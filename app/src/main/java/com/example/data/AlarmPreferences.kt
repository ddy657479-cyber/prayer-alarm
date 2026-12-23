package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.prayer.CalculationMethod
import com.example.prayer.PrayerType
import com.example.ui.theme.ThemePalette
import org.json.JSONArray
import org.json.JSONObject

class AlarmPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadAlarms(): List<PrayerAlarm> {
        val raw = prefs.getString(KEY_ALARMS_JSON, null)
        if (raw == null) {
            return emptyList()
        }
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val daysArray = obj.optJSONArray("daysOfWeek") ?: JSONArray()
                    val days = buildSet {
                        for (j in 0 until daysArray.length()) {
                            add(daysArray.getInt(j))
                        }
                    }
                    add(
                        PrayerAlarm(
                            id = obj.getInt("id"),
                            label = obj.optString("label", "منبه الصلاة"),
                            hour = obj.getInt("hour").coerceIn(0, 23),
                            minute = obj.getInt("minute").coerceIn(0, 59),
                            isEnabled = obj.optBoolean("isEnabled", false),
                            repeatMode = runCatching {
                                RepeatMode.valueOf(obj.optString("repeatMode", RepeatMode.DAILY.name))
                            }.getOrDefault(RepeatMode.DAILY),
                            daysOfWeek = days,
                            soundType = runCatching {
                                SoundType.valueOf(obj.optString("soundType", SoundType.DEFAULT.name))
                            }.getOrDefault(SoundType.DEFAULT),
                            soundUri = obj.optString("soundUri", "").ifBlank { null },
                            soundTitle = obj.optString("soundTitle", "نغمة التنبيه الافتراضية"),
                            vibrate = obj.optBoolean("vibrate", true)
                        )
                    )
                }
            }.sortedWith(compareBy<PrayerAlarm> { it.hour }.thenBy { it.minute }.thenBy { it.id })
        }.getOrDefault(emptyList())
    }

    fun saveAlarms(alarms: List<PrayerAlarm>) {
        val array = JSONArray()
        alarms.forEach { alarm ->
            val daysArray = JSONArray()
            alarm.daysOfWeek.sorted().forEach { daysArray.put(it) }
            val obj = JSONObject().apply {
                put("id", alarm.id)
                put("label", alarm.label)
                put("hour", alarm.hour)
                put("minute", alarm.minute)
                put("isEnabled", alarm.isEnabled)
                put("repeatMode", alarm.repeatMode.name)
                put("daysOfWeek", daysArray)
                put("soundType", alarm.soundType.name)
                put("soundUri", alarm.soundUri.orEmpty())
                put("soundTitle", alarm.soundTitle)
                put("vibrate", alarm.vibrate)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_ALARMS_JSON, array.toString()).apply()
    }

    fun getAlarmById(id: Int): PrayerAlarm? = loadAlarms().firstOrNull { it.id == id }

    fun nextAlarmId(): Int {
        val next = prefs.getInt(KEY_NEXT_ID, INITIAL_NEXT_ID)
        prefs.edit().putInt(KEY_NEXT_ID, next + 1).apply()
        return next
    }

    fun saveLastCustomSound(uri: String, title: String) {
        prefs.edit()
            .putString(KEY_LAST_CUSTOM_SOUND_URI, uri)
            .putString(KEY_LAST_CUSTOM_SOUND_TITLE, title)
            .apply()
    }

    fun getLastCustomSoundUri(): String? =
        prefs.getString(KEY_LAST_CUSTOM_SOUND_URI, null)?.takeIf { it.isNotBlank() }

    fun getLastCustomSoundTitle(): String =
        prefs.getString(KEY_LAST_CUSTOM_SOUND_TITLE, "ملف صوتي مخصص") ?: "ملف صوتي مخصص"

    fun getAdhanSoundUri(): String? =
        prefs.getString(KEY_ADHAN_SOUND_URI, null)?.takeIf { it.isNotBlank() }

    fun getAdhanSoundTitle(): String =
        prefs.getString(KEY_ADHAN_SOUND_TITLE, "نغمة الأذان الافتراضية") ?: "نغمة الأذان الافتراضية"

    fun saveAdhanSound(uri: String?, title: String) {
        prefs.edit()
            .putString(KEY_ADHAN_SOUND_URI, uri.orEmpty())
            .putString(KEY_ADHAN_SOUND_TITLE, title)
            .apply()
    }

    fun getThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name)
        return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.DARK.name) }
            .getOrDefault(ThemeMode.DARK)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun getThemePalette(): ThemePalette {
        val raw = prefs.getString(KEY_THEME_PALETTE, ThemePalette.VIOLET.name)
        return runCatching { ThemePalette.valueOf(raw ?: ThemePalette.VIOLET.name) }
            .getOrDefault(ThemePalette.VIOLET)
    }

    fun setThemePalette(palette: ThemePalette) {
        prefs.edit().putString(KEY_THEME_PALETTE, palette.name).apply()
    }

    // Location & Prayer Calculation preferences (Default: Makkah)
    fun getLatitude(): Double =
        java.lang.Double.longBitsToDouble(
            prefs.getLong(KEY_LATITUDE, java.lang.Double.doubleToRawLongBits(21.4225))
        )

    fun getLongitude(): Double =
        java.lang.Double.longBitsToDouble(
            prefs.getLong(KEY_LONGITUDE, java.lang.Double.doubleToRawLongBits(39.8262))
        )

    fun getCityName(): String =
        prefs.getString(KEY_CITY_NAME, "مكة المكرمة") ?: "مكة المكرمة"

    fun getCountryName(): String =
        prefs.getString(KEY_COUNTRY_NAME, "السعودية") ?: "السعودية"

    fun saveLocation(
        latitude: Double,
        longitude: Double,
        cityName: String,
        countryName: String = ""
    ) {
        prefs.edit()
            .putLong(KEY_LATITUDE, java.lang.Double.doubleToRawLongBits(latitude))
            .putLong(KEY_LONGITUDE, java.lang.Double.doubleToRawLongBits(longitude))
            .putString(KEY_CITY_NAME, cityName)
            .putString(KEY_COUNTRY_NAME, countryName)
            .apply()
    }

    fun getCalculationMethod(): CalculationMethod {
        val raw = prefs.getString(KEY_CALC_METHOD, CalculationMethod.UMM_AL_QURA.name)
        return runCatching { CalculationMethod.valueOf(raw ?: CalculationMethod.UMM_AL_QURA.name) }
            .getOrDefault(CalculationMethod.UMM_AL_QURA)
    }

    fun setCalculationMethod(method: CalculationMethod) {
        prefs.edit().putString(KEY_CALC_METHOD, method.name).apply()
    }

    // Automatic Adhan settings
    fun isAutoAdhanEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_ADHAN_ENABLED, true)

    fun setAutoAdhanEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_ADHAN_ENABLED, enabled).apply()
    }

    fun isPrayerAdhanEnabled(type: PrayerType): Boolean =
        prefs.getBoolean("adhan_enabled_${type.name}", true)

    fun setPrayerAdhanEnabled(type: PrayerType, enabled: Boolean) {
        prefs.edit().putBoolean("adhan_enabled_${type.name}", enabled).apply()
    }

    // Pre-prayer alert: 0 = off, 5, 10, 15 minutes
    fun getPrePrayerReminderMinutes(): Int = prefs.getInt(KEY_PRE_PRAYER_MINUTES, 10)

    fun setPrePrayerReminderMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_PRE_PRAYER_MINUTES, minutes).apply()
    }

    // Auto silent mode during adhan
    fun isAutoSilentEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_SILENT_ENABLED, false)

    fun setAutoSilentEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SILENT_ENABLED, enabled).apply()
    }

    // Post-prayer Adhkar reminder
    fun isAdhkarReminderEnabled(): Boolean = prefs.getBoolean(KEY_ADHKAR_REMINDER_ENABLED, true)

    fun setAdhkarReminderEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ADHKAR_REMINDER_ENABLED, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "prayer_alarm_prefs"
        private const val KEY_ALARMS_JSON = "alarms_json"
        private const val KEY_NEXT_ID = "next_alarm_id"
        private const val KEY_LAST_CUSTOM_SOUND_URI = "last_custom_sound_uri"
        private const val KEY_LAST_CUSTOM_SOUND_TITLE = "last_custom_sound_title"
        private const val KEY_ADHAN_SOUND_URI = "adhan_sound_uri"
        private const val KEY_ADHAN_SOUND_TITLE = "adhan_sound_title"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_THEME_PALETTE = "theme_palette"
        private const val KEY_LATITUDE = "location_lat"
        private const val KEY_LONGITUDE = "location_lon"
        private const val KEY_CITY_NAME = "location_city_name"
        private const val KEY_COUNTRY_NAME = "location_country_name"
        private const val KEY_CALC_METHOD = "calc_method"
        private const val KEY_AUTO_ADHAN_ENABLED = "auto_adhan_enabled"
        private const val KEY_PRE_PRAYER_MINUTES = "pre_prayer_minutes"
        private const val KEY_AUTO_SILENT_ENABLED = "auto_silent_enabled"
        private const val KEY_ADHKAR_REMINDER_ENABLED = "adhkar_reminder_enabled"
        private const val INITIAL_NEXT_ID = 100
    }
}
