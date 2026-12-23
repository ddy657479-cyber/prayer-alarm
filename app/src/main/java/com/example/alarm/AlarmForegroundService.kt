package com.example.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.data.AlarmPreferences
import com.example.data.PrayerAlarm
import com.example.data.RepeatMode
import com.example.data.SoundType
import java.util.Locale

class AlarmForegroundService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var savedRingerMode: Int? = null
    private var savedRingVolume: Int? = null
    private var activeAlarmId: Int = -1
    private var activeLabel: String = "منبه الصلاة"
    private var activeHour: Int = 0
    private var activeMinute: Int = 0
    private var activeSoundUri: String? = null
    private var activeSoundType: String? = null
    private var activeVibrate: Boolean = true
    private var activeIsSnooze: Boolean = false
    private var activeIsTest: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                handleStop()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE -> {
                handleSnooze()
                return START_NOT_STICKY
            }
            ACTION_START_ALARM, ACTION_START_TEST -> {
                activeIsTest = intent.action == ACTION_START_TEST
                activeAlarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
                activeLabel = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "منبه الصلاة"
                activeHour = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_HOUR, 0)
                activeMinute = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, 0)
                activeSoundUri = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_URI)
                activeSoundType = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_TYPE)
                activeVibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true)
                activeIsSnooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)

                ensureNotificationChannel()
                val notification = buildAlarmNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                maybeEnableSilentModeDuringAdhan()
                startAudioPlayback(activeSoundUri)
                if (activeVibrate) {
                    startVibration()
                }
                launchRingingScreen()
            }
        }
        return START_STICKY
    }

    private fun handleStop() {
        stopAudioAndVibration()
        restoreRingerModeIfChanged()

        if (!activeIsTest) {
            val prefs = AlarmPreferences(this)
            val isAutoPrayer = activeAlarmId in 9001..9005
            if (isAutoPrayer) {
                PrayerAutoScheduler.rescheduleAutoPrayers(this)
                PrayerAutoScheduler.schedulePostPrayerAdhkarNotification(this, activeLabel)
            } else if (activeAlarmId > 0) {
                val alarms = prefs.loadAlarms().toMutableList()
                val idx = alarms.indexOfFirst { it.id == activeAlarmId }
                if (idx >= 0) {
                    val alarm = alarms[idx]
                    if (alarm.repeatMode == RepeatMode.ONCE) {
                        alarms[idx] = alarm.copy(isEnabled = false)
                        prefs.saveAlarms(alarms)
                        AlarmScheduler.cancelAlarm(this, alarm.id)
                    } else if (!activeIsSnooze) {
                        AlarmScheduler.scheduleAlarm(this, alarm)
                    }
                }
                PrayerAutoScheduler.schedulePostPrayerAdhkarNotification(this, activeLabel)
            }
        }

        sendBroadcast(Intent(ACTION_DISMISS_UI).setPackage(packageName))
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun handleSnooze() {
        stopAudioAndVibration()
        restoreRingerModeIfChanged()
        if (!activeIsTest) {
            val prefs = AlarmPreferences(this)
            val stored = prefs.getAlarmById(activeAlarmId)
            val targetAlarm = stored ?: PrayerAlarm(
                id = if (activeAlarmId > 0) activeAlarmId else 9999,
                label = activeLabel,
                hour = activeHour,
                minute = activeMinute,
                isEnabled = true,
                repeatMode = RepeatMode.ONCE,
                soundType = runCatching {
                    SoundType.valueOf(activeSoundType ?: SoundType.DEFAULT.name)
                }.getOrDefault(SoundType.DEFAULT),
                soundUri = activeSoundUri,
                vibrate = activeVibrate
            )
            AlarmScheduler.scheduleSnooze(this, targetAlarm)
        }
        sendBroadcast(Intent(ACTION_DISMISS_UI).setPackage(packageName))
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun maybeEnableSilentModeDuringAdhan() {
        if (!AlarmPreferences(this).isAutoSilentEnabled()) return
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val notifManager = getSystemService(NotificationManager::class.java)
        runCatching {
            if (savedRingerMode == null) {
                savedRingerMode = audioManager.ringerMode
            }
            if (savedRingVolume == null) {
                savedRingVolume = audioManager.getStreamVolume(AudioManager.STREAM_RING)
            }
            val hasPolicyAccess = notifManager?.isNotificationPolicyAccessGranted == true
            if (hasPolicyAccess) {
                audioManager.ringerMode = AudioManager.RINGER_MODE_SILENT
            } else {
                audioManager.setStreamVolume(AudioManager.STREAM_RING, 0, 0)
            }
        }
    }

    private fun restoreRingerModeIfChanged() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val notifManager = getSystemService(NotificationManager::class.java)
        runCatching {
            val hasPolicyAccess = notifManager?.isNotificationPolicyAccessGranted == true
            savedRingerMode?.let { prevMode ->
                if (hasPolicyAccess) {
                    audioManager.ringerMode = prevMode
                }
            }
            savedRingVolume?.let { prevVol ->
                audioManager.setStreamVolume(AudioManager.STREAM_RING, prevVol, 0)
            }
        }
        savedRingerMode = null
        savedRingVolume = null
    }

    private fun startAudioPlayback(uriString: String?) {
        stopAudioPlaybackOnly()
        val primaryUri = uriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
        val fallbackUri = AlarmSoundManager.resolveDefaultAlarmUri()

        val played = playUri(primaryUri ?: fallbackUri)
        if (!played && primaryUri != null) {
            playUri(fallbackUri)
        }
    }

    private fun playUri(uri: Uri): Boolean {
        var player: MediaPlayer? = null
        return runCatching {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                AlarmSoundManager.setMediaPlayerDataSource(applicationContext, this, uri)
                setOnErrorListener { _, _, _ -> true }
                prepare()
                start()
            }
            mediaPlayer = player
            true
        }.getOrElse {
            runCatching { player?.release() }
            mediaPlayer = null
            false
        }
    }

    private fun startVibration() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        val pattern = longArrayOf(0L, 800L, 500L, 800L, 900L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }
    }

    private fun stopAudioPlaybackOnly() {
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        mediaPlayer = null
    }

    private fun stopAudioAndVibration() {
        stopAudioPlaybackOnly()
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    private fun launchRingingScreen() {
        val fullScreenIntent = Intent(this, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, activeAlarmId)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, activeLabel)
            putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, activeHour)
            putExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, activeMinute)
            putExtra(EXTRA_IS_TEST, activeIsTest)
        }
        runCatching { startActivity(fullScreenIntent) }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = getString(R.string.notification_channel_desc)
                    enableVibration(true)
                    setSound(null, null)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setBypassDnd(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildAlarmNotification(): Notification {
        val fullScreenIntent = Intent(this, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, activeAlarmId)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, activeLabel)
            putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, activeHour)
            putExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, activeMinute)
            putExtra(EXTRA_IS_TEST, activeIsTest)
        }
        val fullScreenPending = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPending = PendingIntent.getService(
            this,
            10,
            Intent(this, AlarmForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snoozePending = PendingIntent.getService(
            this,
            11,
            Intent(this, AlarmForegroundService::class.java).apply { action = ACTION_SNOOZE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val hour12 = when {
            activeHour == 0 -> 12
            activeHour > 12 -> activeHour - 12
            else -> activeHour
        }
        val period = if (activeHour < 12) "ص" else "م"
        val timeText = String.format(Locale.US, "%02d:%02d %s", hour12, activeMinute, period)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(activeLabel)
            .setContentText("${getString(R.string.alarm_ringing_subtitle)} • $timeText")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPending, true)
            .setContentIntent(fullScreenPending)
            .addAction(0, getString(R.string.action_stop), stopPending)
            .addAction(0, getString(R.string.action_snooze), snoozePending)
            .build()
    }

    override fun onDestroy() {
        stopAudioAndVibration()
        restoreRingerModeIfChanged()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "prayer_alarm_ringing_channel"
        const val NOTIFICATION_ID = 4041
        const val ACTION_START_ALARM = "com.example.alarm.ACTION_START_ALARM"
        const val ACTION_START_TEST = "com.example.alarm.ACTION_START_TEST"
        const val ACTION_STOP = "com.example.alarm.ACTION_STOP"
        const val ACTION_SNOOZE = "com.example.alarm.ACTION_SNOOZE"
        const val ACTION_DISMISS_UI = "com.example.alarm.ACTION_DISMISS_UI"
        const val EXTRA_IS_TEST = "extra_is_test"
    }
}
