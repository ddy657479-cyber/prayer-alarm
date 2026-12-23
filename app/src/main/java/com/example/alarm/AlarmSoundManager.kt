package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.AlarmPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class PickedAudio(
    val uriString: String,
    val title: String
)

object AlarmSoundManager {

    private var previewPlayer: MediaPlayer? = null

    fun resolveDefaultAlarmUri(): Uri {
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    fun queryDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
            ?.substringBeforeLast('.')
            ?.takeIf { it.isNotBlank() }
            ?: "ملف صوتي مخصص"
    }

    /**
     * Copies the picked audio file (MP3/WAV/etc.) into app-private storage so MediaPlayer
     * can play it reliably offline during background alarms and after device restarts.
     * Falls back to returning the original content URI if copying fails.
     */
    suspend fun persistPickedAudio(context: Context, sourceUri: Uri): PickedAudio =
        withContext(Dispatchers.IO) {
            val title = queryDisplayName(context, sourceUri)
            val extension = resolveExtension(context, sourceUri)
            val savedDir = File(context.filesDir, "custom_sounds").apply { mkdirs() }
            val destFile = File(savedDir, "adhan_${System.currentTimeMillis()}.$extension")

            val copiedUri = runCatching {
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
                if (destFile.exists() && destFile.length() > 0L) {
                    Uri.fromFile(destFile).toString()
                } else {
                    sourceUri.toString()
                }
            }.getOrElse {
                sourceUri.toString()
            }

            AlarmPreferences(context).saveLastCustomSound(copiedUri, title)
            PickedAudio(uriString = copiedUri, title = title)
        }

    private fun resolveExtension(context: Context, uri: Uri): String {
        val mime = context.contentResolver.getType(uri).orEmpty()
        return when {
            mime.contains("wav", ignoreCase = true) -> "wav"
            mime.contains("ogg", ignoreCase = true) -> "ogg"
            mime.contains("m4a", ignoreCase = true) || mime.contains("mp4", ignoreCase = true) -> "m4a"
            else -> "mp3"
        }
    }

    fun startPreview(
        context: Context,
        uriString: String?,
        onCompleted: () -> Unit,
        onError: () -> Unit
    ) {
        stopPreview()
        val uri = uriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
            ?: resolveDefaultAlarmUri()

        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                setOnCompletionListener {
                    stopPreview()
                    onCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    stopPreview()
                    onError()
                    true
                }
                prepareAsync()
                setOnPreparedListener { mp -> mp.start() }
            }
            previewPlayer = player
        }.onFailure {
            stopPreview()
            onError()
        }
    }

    fun stopPreview() {
        runCatching {
            previewPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        previewPlayer = null
    }
}
