package com.example.viewmodel

import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.AlarmForegroundService
import com.example.alarm.AlarmScheduler
import com.example.alarm.AlarmSoundManager
import com.example.alarm.PrayerAutoScheduler
import com.example.data.AlarmPreferences
import com.example.data.PrayerAlarm
import com.example.data.PrayerPreset
import com.example.data.RepeatMode
import com.example.data.SoundType
import com.example.data.ThemeMode
import com.example.prayer.CalculationMethod
import com.example.prayer.CityOption
import com.example.prayer.DailyPrayerSchedule
import com.example.prayer.LocationHelper
import com.example.prayer.PrayerTimesCalculator
import com.example.prayer.PrayerType
import com.example.ui.theme.ThemePalette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AlarmEditorDraft(
    val existingId: Int? = null,
    val label: String = "الفجر",
    val hour: Int = 5,
    val minute: Int = 0,
    val repeatMode: RepeatMode = RepeatMode.DAILY,
    val daysOfWeek: Set<Int> = emptySet(),
    val soundType: SoundType = SoundType.DEFAULT,
    val soundUri: String? = null,
    val soundTitle: String = "نغمة التنبيه الافتراضية",
    val vibrate: Boolean = true,
    val isEnabled: Boolean = true
)

data class PrayerAlarmUiState(
    val alarms: List<PrayerAlarm> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.DARK,
    val themePalette: ThemePalette = ThemePalette.VIOLET,
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val cityName: String = "مكة المكرمة",
    val countryName: String = "السعودية",
    val calculationMethod: CalculationMethod = CalculationMethod.UMM_AL_QURA,
    val todaySchedule: DailyPrayerSchedule = PrayerTimesCalculator.calculate(21.4225, 39.8262),
    val autoAdhanEnabled: Boolean = true,
    val prayerAdhanEnabledMap: Map<PrayerType, Boolean> = PrayerType.entries.associateWith { true },
    val prePrayerReminderMinutes: Int = 10,
    val autoSilentEnabled: Boolean = false,
    val hasDndPolicyAccess: Boolean = false,
    val adhkarReminderEnabled: Boolean = true,
    val adhanSoundUri: String? = null,
    val adhanSoundTitle: String = "نغمة الأذان الافتراضية",
    val canScheduleExactAlarms: Boolean = true,
    val editingDraft: AlarmEditorDraft? = null,
    val isPreviewPlaying: Boolean = false,
    val isSavingAudio: Boolean = false,
    val statusMessage: String? = null
)

class PrayerAlarmViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefs = AlarmPreferences(appContext)

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<PrayerAlarmUiState> = _uiState.asStateFlow()

    init {
        PrayerAutoScheduler.rescheduleAutoPrayers(appContext)
    }

    private fun buildInitialState(): PrayerAlarmUiState {
        val lat = prefs.getLatitude()
        val lon = prefs.getLongitude()
        val method = prefs.getCalculationMethod()
        val notifManager = appContext.getSystemService(NotificationManager::class.java)
        return PrayerAlarmUiState(
            alarms = prefs.loadAlarms(),
            themeMode = prefs.getThemeMode(),
            themePalette = prefs.getThemePalette(),
            latitude = lat,
            longitude = lon,
            cityName = prefs.getCityName(),
            countryName = prefs.getCountryName(),
            calculationMethod = method,
            todaySchedule = PrayerTimesCalculator.calculate(lat, lon, method = method),
            autoAdhanEnabled = prefs.isAutoAdhanEnabled(),
            prayerAdhanEnabledMap = PrayerType.entries.associateWith { prefs.isPrayerAdhanEnabled(it) },
            prePrayerReminderMinutes = prefs.getPrePrayerReminderMinutes(),
            autoSilentEnabled = prefs.isAutoSilentEnabled(),
            hasDndPolicyAccess = notifManager?.isNotificationPolicyAccessGranted == true,
            adhkarReminderEnabled = prefs.isAdhkarReminderEnabled(),
            adhanSoundUri = prefs.getAdhanSoundUri() ?: prefs.getLastCustomSoundUri(),
            adhanSoundTitle = if (prefs.getAdhanSoundUri() != null) {
                prefs.getAdhanSoundTitle()
            } else if (prefs.getLastCustomSoundUri() != null) {
                prefs.getLastCustomSoundTitle()
            } else {
                prefs.getAdhanSoundTitle()
            },
            canScheduleExactAlarms = AlarmScheduler.canScheduleExactAlarms(appContext)
        )
    }

    fun refreshPermissionsAndData() {
        val lat = prefs.getLatitude()
        val lon = prefs.getLongitude()
        val method = prefs.getCalculationMethod()
        val notifManager = appContext.getSystemService(NotificationManager::class.java)
        _uiState.update {
            it.copy(
                alarms = prefs.loadAlarms(),
                canScheduleExactAlarms = AlarmScheduler.canScheduleExactAlarms(appContext),
                hasDndPolicyAccess = notifManager?.isNotificationPolicyAccessGranted == true,
                todaySchedule = PrayerTimesCalculator.calculate(lat, lon, method = method)
            )
        }
    }

    fun setThemePalette(palette: ThemePalette) {
        prefs.setThemePalette(palette)
        _uiState.update { it.copy(themePalette = palette) }
    }

    fun setDarkTheme(dark: Boolean) {
        val mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        prefs.setThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun cycleThemeMode() {
        val next = if (_uiState.value.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
        prefs.setThemeMode(next)
        _uiState.update { it.copy(themeMode = next) }
    }

    fun selectCity(city: CityOption) {
        prefs.saveLocation(city.latitude, city.longitude, city.nameArabic, city.countryArabic)
        prefs.setCalculationMethod(city.suggestedMethod)
        val schedule = PrayerTimesCalculator.calculate(
            latitude = city.latitude,
            longitude = city.longitude,
            method = city.suggestedMethod
        )
        _uiState.update {
            it.copy(
                latitude = city.latitude,
                longitude = city.longitude,
                cityName = city.nameArabic,
                countryName = city.countryArabic,
                calculationMethod = city.suggestedMethod,
                todaySchedule = schedule,
                statusMessage = "تم اختيار: ${city.nameArabic}، ${city.countryArabic} (${city.suggestedMethod.arabicName})"
            )
        }
        PrayerAutoScheduler.rescheduleAutoPrayers(appContext)
    }

    fun detectGpsLocation() {
        val resolved = LocationHelper.getLastKnownLocation(appContext)
        if (resolved == null) {
            _uiState.update {
                it.copy(statusMessage = "تعذر جلب موقع GPS، اختر المدينة يدوياً")
            }
            return
        }
        prefs.saveLocation(
            resolved.latitude,
            resolved.longitude,
            resolved.nearestCityName,
            resolved.countryName
        )
        prefs.setCalculationMethod(resolved.suggestedMethod)
        val schedule = PrayerTimesCalculator.calculate(
            resolved.latitude,
            resolved.longitude,
            method = resolved.suggestedMethod
        )
        _uiState.update {
            it.copy(
                latitude = resolved.latitude,
                longitude = resolved.longitude,
                cityName = resolved.nearestCityName,
                countryName = resolved.countryName,
                calculationMethod = resolved.suggestedMethod,
                todaySchedule = schedule,
                statusMessage = "تم تحديث الموقع: ${resolved.nearestCityName}"
            )
        }
        PrayerAutoScheduler.rescheduleAutoPrayers(appContext)
    }

    fun setCalculationMethod(method: CalculationMethod) {
        prefs.setCalculationMethod(method)
        val state = _uiState.value
        val schedule = PrayerTimesCalculator.calculate(state.latitude, state.longitude, method = method)
        _uiState.update {
            it.copy(
                calculationMethod = method,
                todaySchedule = schedule,
                statusMessage = "طريقة الحساب: ${method.arabicName}"
            )
        }
        PrayerAutoScheduler.rescheduleAutoPrayers(appContext)
    }

    fun setAutoAdhanEnabled(enabled: Boolean) {
        prefs.setAutoAdhanEnabled(enabled)
        _uiState.update {
            it.copy(
                autoAdhanEnabled = enabled,
                statusMessage = if (enabled) "تم تفعيل الأذان التلقائي" else "تم إيقاف الأذان التلقائي"
            )
        }
        PrayerAutoScheduler.rescheduleAutoPrayers(appContext)
    }

    fun togglePrayerAdhan(type: PrayerType, enabled: Boolean) {
        prefs.setPrayerAdhanEnabled(type, enabled)
        _uiState.update { state ->
            state.copy(
                prayerAdhanEnabledMap = state.prayerAdhanEnabledMap + (type to enabled)
            )
        }
        PrayerAutoScheduler.rescheduleAutoPrayers(appContext)
    }

    fun setPrePrayerReminderMinutes(minutes: Int) {
        prefs.setPrePrayerReminderMinutes(minutes)
        _uiState.update {
            it.copy(
                prePrayerReminderMinutes = minutes,
                statusMessage = if (minutes == 0) "تم إيقاف التنبيه قبل الصلاة" else "تنبيه قبل الصلاة بـ $minutes دقيقة"
            )
        }
        PrayerAutoScheduler.rescheduleAutoPrayers(appContext)
    }

    fun setAutoSilentEnabled(enabled: Boolean) {
        prefs.setAutoSilentEnabled(enabled)
        _uiState.update {
            it.copy(
                autoSilentEnabled = enabled,
                statusMessage = if (enabled) "تم تفعيل الصامت التلقائي أثناء الأذان" else "تم إيقاف الصامت التلقائي"
            )
        }
    }

    fun setAdhkarReminderEnabled(enabled: Boolean) {
        prefs.setAdhkarReminderEnabled(enabled)
        _uiState.update { it.copy(adhkarReminderEnabled = enabled) }
    }

    fun selectGlobalAdhanAudio(uri: Uri) {
        stopSoundPreview()
        _uiState.update { it.copy(isSavingAudio = true) }
        viewModelScope.launch {
            AlarmSoundManager.persistPickedAudio(appContext, uri)
                .onSuccess { picked ->
                    prefs.saveAdhanSound(picked.uriString, picked.title)
                    _uiState.update {
                        it.copy(
                            isSavingAudio = false,
                            adhanSoundUri = picked.uriString,
                            adhanSoundTitle = picked.title,
                            statusMessage = "تم ضبط صوت الأذان: ${picked.title}"
                        )
                    }
                    PrayerAutoScheduler.rescheduleAutoPrayers(appContext)
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isSavingAudio = false,
                            statusMessage = AlarmSoundManager.READ_ERROR_MESSAGE
                        )
                    }
                }
        }
    }

    fun selectGlobalAdhanRingtone(uri: Uri?) {
        stopSoundPreview()
        if (uri == null) {
            prefs.saveAdhanSound(null, "نغمة الأذان الافتراضية")
            _uiState.update {
                it.copy(adhanSoundUri = null, adhanSoundTitle = "نغمة الأذان الافتراضية")
            }
        } else {
            val title = runCatching {
                android.media.RingtoneManager.getRingtone(appContext, uri)?.getTitle(appContext)
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: "نغمة الهاتف"
            prefs.saveAdhanSound(uri.toString(), title)
            _uiState.update {
                it.copy(
                    adhanSoundUri = uri.toString(),
                    adhanSoundTitle = title,
                    statusMessage = "تم ضبط صوت الأذان: $title"
                )
            }
        }
        PrayerAutoScheduler.rescheduleAutoPrayers(appContext)
    }

    // Custom Alarms CRUD
    fun toggleAlarm(alarmId: Int, enabled: Boolean) {
        val updated = _uiState.value.alarms.map { alarm ->
            if (alarm.id == alarmId) {
                val toggled = alarm.copy(isEnabled = enabled)
                if (enabled) AlarmScheduler.scheduleAlarm(appContext, toggled)
                else AlarmScheduler.cancelAlarm(appContext, toggled.id)
                toggled
            } else alarm
        }
        prefs.saveAlarms(updated)
        _uiState.update {
            it.copy(
                alarms = updated,
                statusMessage = if (enabled) "تم تفعيل المنبه" else "تم تعطيل المنبه"
            )
        }
    }

    fun deleteAlarm(alarmId: Int) {
        AlarmScheduler.cancelAlarm(appContext, alarmId)
        val updated = _uiState.value.alarms.filterNot { it.id == alarmId }
        prefs.saveAlarms(updated)
        stopSoundPreview()
        _uiState.update { it.copy(alarms = updated, editingDraft = null, statusMessage = "تم حذف المنبه") }
    }

    fun openNewAlarmEditor(preset: PrayerPreset? = null) {
        stopSoundPreview()
        val matchCalc = preset?.let { p ->
            _uiState.value.todaySchedule.prayers.firstOrNull { it.type.arabicName == p.name }
        }
        val draft = AlarmEditorDraft(
            existingId = null,
            label = preset?.name ?: "الفجر",
            hour = matchCalc?.hour ?: preset?.defaultHour ?: 4,
            minute = matchCalc?.minute ?: preset?.defaultMinute ?: 45,
            repeatMode = RepeatMode.DAILY,
            soundType = if (_uiState.value.adhanSoundUri != null) SoundType.CUSTOM_FILE else SoundType.DEFAULT,
            soundUri = _uiState.value.adhanSoundUri,
            soundTitle = _uiState.value.adhanSoundTitle,
            vibrate = true,
            isEnabled = true
        )
        _uiState.update { it.copy(editingDraft = draft) }
    }

    fun openEditAlarmEditor(alarm: PrayerAlarm) {
        stopSoundPreview()
        _uiState.update {
            it.copy(
                editingDraft = AlarmEditorDraft(
                    existingId = alarm.id,
                    label = alarm.label,
                    hour = alarm.hour,
                    minute = alarm.minute,
                    repeatMode = alarm.repeatMode,
                    daysOfWeek = alarm.daysOfWeek,
                    soundType = alarm.soundType,
                    soundUri = alarm.soundUri,
                    soundTitle = alarm.soundTitle,
                    vibrate = alarm.vibrate,
                    isEnabled = alarm.isEnabled
                )
            )
        }
    }

    fun closeEditor() {
        stopSoundPreview()
        _uiState.update { it.copy(editingDraft = null) }
    }

    fun updateDraft(transform: (AlarmEditorDraft) -> AlarmEditorDraft) {
        _uiState.update { state ->
            val current = state.editingDraft ?: return@update state
            state.copy(editingDraft = transform(current))
        }
    }

    fun selectCustomAudioFile(uri: Uri) {
        stopSoundPreview()
        _uiState.update { it.copy(isSavingAudio = true) }
        viewModelScope.launch {
            AlarmSoundManager.persistPickedAudio(appContext, uri)
                .onSuccess { picked ->
                    _uiState.update { state ->
                        state.copy(
                            isSavingAudio = false,
                            editingDraft = state.editingDraft?.copy(
                                soundType = SoundType.CUSTOM_FILE,
                                soundUri = picked.uriString,
                                soundTitle = picked.title
                            ),
                            statusMessage = "تم اختيار الصوت: ${picked.title}"
                        )
                    }
                }
                .onFailure {
                    _uiState.update { state ->
                        state.copy(
                            isSavingAudio = false,
                            statusMessage = AlarmSoundManager.READ_ERROR_MESSAGE
                        )
                    }
                }
        }
    }

    fun selectSystemRingtone(uri: Uri?) {
        stopSoundPreview()
        if (uri == null) {
            updateDraft {
                it.copy(
                    soundType = SoundType.DEFAULT,
                    soundUri = null,
                    soundTitle = "نغمة التنبيه الافتراضية"
                )
            }
            return
        }
        val title = runCatching {
            android.media.RingtoneManager.getRingtone(appContext, uri)?.getTitle(appContext)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "نغمة الهاتف"
        updateDraft {
            it.copy(soundType = SoundType.RINGTONE, soundUri = uri.toString(), soundTitle = title)
        }
    }

    fun toggleSoundPreview(uriString: String?) {
        if (_uiState.value.isPreviewPlaying) {
            stopSoundPreview()
            return
        }
        _uiState.update { it.copy(isPreviewPlaying = true) }
        AlarmSoundManager.startPreview(
            context = appContext,
            uriString = uriString,
            onCompleted = { _uiState.update { it.copy(isPreviewPlaying = false) } },
            onError = {
                _uiState.update {
                    it.copy(isPreviewPlaying = false, statusMessage = "تعذر تشغيل معاينة الصوت")
                }
            }
        )
    }

    fun stopSoundPreview() {
        AlarmSoundManager.stopPreview()
        if (_uiState.value.isPreviewPlaying) {
            _uiState.update { it.copy(isPreviewPlaying = false) }
        }
    }

    fun saveDraft() {
        val draft = _uiState.value.editingDraft ?: return
        stopSoundPreview()
        val id = draft.existingId ?: prefs.nextAlarmId()
        val effectiveRepeat = if (draft.repeatMode == RepeatMode.CUSTOM && draft.daysOfWeek.isEmpty()) {
            RepeatMode.ONCE
        } else draft.repeatMode

        val savedAlarm = PrayerAlarm(
            id = id,
            label = draft.label.trim().ifBlank { "منبه الصلاة" },
            hour = draft.hour.coerceIn(0, 23),
            minute = draft.minute.coerceIn(0, 59),
            isEnabled = draft.isEnabled,
            repeatMode = effectiveRepeat,
            daysOfWeek = if (effectiveRepeat == RepeatMode.CUSTOM) draft.daysOfWeek else emptySet(),
            soundType = draft.soundType,
            soundUri = draft.soundUri,
            soundTitle = draft.soundTitle,
            vibrate = draft.vibrate
        )

        val updatedList = if (draft.existingId == null) {
            _uiState.value.alarms + savedAlarm
        } else {
            _uiState.value.alarms.map { if (it.id == savedAlarm.id) savedAlarm else it }
        }.sortedWith(compareBy<PrayerAlarm> { it.hour }.thenBy { it.minute }.thenBy { it.id })

        prefs.saveAlarms(updatedList)
        if (savedAlarm.isEnabled) AlarmScheduler.scheduleAlarm(appContext, savedAlarm)
        else AlarmScheduler.cancelAlarm(appContext, savedAlarm.id)

        _uiState.update {
            it.copy(
                alarms = updatedList,
                editingDraft = null,
                statusMessage = if (draft.existingId == null) "تم إضافة المنبه" else "تم حفظ التعديلات"
            )
        }
    }

    fun triggerTestRing(alarm: PrayerAlarm? = null) {
        stopSoundPreview()
        val state = _uiState.value
        val nextPrayer = state.todaySchedule.prayers.firstOrNull()
        val target = alarm ?: PrayerAlarm(
            id = -1,
            label = nextPrayer?.let { "أذان ${it.type.arabicName}" } ?: "أذان الفجر",
            hour = nextPrayer?.hour ?: 4,
            minute = nextPrayer?.minute ?: 45,
            soundType = if (state.adhanSoundUri != null) SoundType.CUSTOM_FILE else SoundType.DEFAULT,
            soundUri = state.adhanSoundUri,
            soundTitle = state.adhanSoundTitle,
            vibrate = true
        )
        val serviceIntent = Intent(appContext, AlarmForegroundService::class.java).apply {
            action = AlarmForegroundService.ACTION_START_TEST
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, target.id)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, target.label)
            putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, target.hour)
            putExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, target.minute)
            putExtra(AlarmScheduler.EXTRA_SOUND_URI, target.soundUri)
            putExtra(AlarmScheduler.EXTRA_SOUND_TYPE, target.soundType.name)
            putExtra(AlarmScheduler.EXTRA_VIBRATE, target.vibrate)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.startForegroundService(serviceIntent)
        } else {
            appContext.startService(serviceIntent)
        }
    }

    fun triggerDraftTestRing() {
        val draft = _uiState.value.editingDraft ?: return
        triggerTestRing(
            PrayerAlarm(
                id = draft.existingId ?: -1,
                label = draft.label.trim().ifBlank { "منبه الصلاة" },
                hour = draft.hour,
                minute = draft.minute,
                soundType = draft.soundType,
                soundUri = draft.soundUri,
                soundTitle = draft.soundTitle,
                vibrate = draft.vibrate
            )
        )
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    override fun onCleared() {
        AlarmSoundManager.stopPreview()
        super.onCleared()
    }
}
