package com.example.alarm

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.AlarmPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

data class PickedAudio(
    val uriString: String,
    val title: String
)

object AlarmSoundManager {

    const val READ_ERROR_MESSAGE = "تعذر قراءة الملف — تأكد من الصلاحيات"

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
     * Copies the picked audio file (MP3/WAV/etc.) into app-private storage via ContentResolver
     * so MediaPlayer can play it reliably during background alarms and after device restarts.
     * Returns Result.failure with an Arabic error message if reading fails.
     */
    suspend fun persistPickedAudio(context: Context, sourceUri: Uri): Result<PickedAudio> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    sourceUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            val savedDir = File(context.filesDir, "custom_sounds").apply { mkdirs() }
            val extension = runCatching { resolveExtension(context, sourceUri) }.getOrDefault("mp3")
            val destFile = File(savedDir, "adhan_${System.currentTimeMillis()}.$extension")

            try {
                val inputStream = context.contentResolver.openInputStream(sourceUri)
                    ?: throw IOException(READ_ERROR_MESSAGE)

                val bytesCopied = inputStream.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }

                if (bytesCopied <= 0L || !destFile.exists() || destFile.length() <= 0L) {
                    destFile.delete()
                    throw IOException(READ_ERROR_MESSAGE)
                }

                val title = queryDisplayName(context, sourceUri)
                val savedUri = Uri.fromFile(destFile).toString()
                AlarmPreferences(context).saveLastCustomSound(savedUri, title)
                Result.success(PickedAudio(uriString = savedUri, title = title))
            } catch (_: Throwable) {
                runCatching { if (destFile.exists()) destFile.delete() }
                Result.failure(IOException(READ_ERROR_MESSAGE))
            }
        }

    fun setMediaPlayerDataSource(context: Context, player: MediaPlayer, uri: Uri) {
        if (uri.scheme.equals("file", ignoreCase = true)) {
            val path = uri.path ?: throw IOException(READ_ERROR_MESSAGE)
            val file = File(path)
            if (!file.exists() || !file.canRead() || file.length() <= 0L) {
                throw IOException(READ_ERROR_MESSAGE)
            }
            FileInputStream(file).use { fis ->
                player.setDataSource(fis.fd)
            }
        } else {
            player.setDataSource(context, uri)
        }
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

        var player: MediaPlayer? = null
        runCatching {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setMediaPlayerDataSource(context, this, uri)
                setOnCompletionListener {
                    stopPreview()
                    onCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    stopPreview()
                    onError()
                    true
                }
                setOnPreparedListener { mp -> mp.start() }
                prepareAsync()
            }
            previewPlayer = player
        }.onFailure {
            runCatching { player?.release() }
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
