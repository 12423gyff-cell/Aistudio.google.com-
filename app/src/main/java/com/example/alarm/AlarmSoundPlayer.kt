package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.R
import java.io.File
import java.io.FileOutputStream

data class SoundOption(
    val key: String,
    val displayName: String,
    val isCustom: Boolean = false
)

object AlarmSoundPlayer {
    private const val TAG = "AlarmSoundPlayer"
    private const val CUSTOM_DIR_NAME = "custom_alarms"

    val DEFAULT_SOUNDS = listOf(
        SoundOption("raw:adhan", "صوت الأذان (القارئ عثمان بن مشعل الحداد) 🕌"),
        SoundOption("raw:iqamah", "صوت الإقامة (القارئ عثمان بن مشعل الحداد) 📢"),
        SoundOption("system_default", "نغمة الجهاز الافتراضية 📱")
    )

    fun getAvailableSounds(context: Context): List<SoundOption> {
        val result = mutableListOf<SoundOption>()
        result.addAll(DEFAULT_SOUNDS)

        // Read user's custom sounds from app internal storage
        val customDir = File(context.filesDir, CUSTOM_DIR_NAME)
        if (customDir.exists() && customDir.isDirectory) {
            val audioExtensions = listOf(".mp3", ".wav", ".m4a", ".aac", ".ogg", ".opus", ".amr", ".3gp", ".m4r", ".flac")
            customDir.listFiles()?.filter { file ->
                file.isFile && audioExtensions.any { ext -> file.name.endsWith(ext, ignoreCase = true) }
            }?.sortedByDescending { it.lastModified() }?.forEach { file ->
                val rawName = file.nameWithoutExtension.removePrefix("custom_")
                // Clean up timestamp prefix if present
                val cleanName = if (rawName.contains("_") && rawName.substringBefore("_").toLongOrNull() != null) {
                    rawName.substringAfter("_")
                } else {
                    rawName
                }
                result.add(
                    SoundOption(
                        key = "custom:${file.absolutePath}",
                        displayName = "🎵 $cleanName",
                        isCustom = true
                    )
                )
            }
        }
        return result
    }

    fun getDisplayName(context: Context, soundKey: String): String {
        DEFAULT_SOUNDS.find { it.key == soundKey }?.let { return it.displayName }
        if (soundKey.startsWith("custom:")) {
            val path = soundKey.removePrefix("custom:")
            val file = File(path)
            val rawName = file.nameWithoutExtension.removePrefix("custom_")
            val cleanName = if (rawName.contains("_") && rawName.substringBefore("_").toLongOrNull() != null) {
                rawName.substringAfter("_")
            } else {
                rawName
            }
            return "🎵 $cleanName"
        }
        if (soundKey == "raw:adhan" || soundKey == "adhan" || soundKey == "raw:adhan_turkish" || soundKey == "adhan_turkish" || soundKey == "adhan_turkish.mp3" || soundKey == "adhan.mp3") {
            return "صوت الأذان (القارئ عثمان بن مشعل الحداد) 🕌"
        }
        if (soundKey == "raw:iqamah" || soundKey == "iqamah" || soundKey == "iqamah.mp3") {
            return "صوت الإقامة (القارئ عثمان بن مشعل الحداد) 📢"
        }
        if (soundKey == "system_default") {
            return "نغمة الجهاز الافتراضية 📱"
        }
        return soundKey
    }

    fun copyCustomAudioFile(context: Context, sourceUri: Uri): SoundOption? {
        return try {
            val contentResolver = context.contentResolver
            var fileName: String? = null
            contentResolver.query(sourceUri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1 && cursor.moveToFirst()) {
                    val name = cursor.getString(nameIndex)
                    if (!name.isNullOrBlank()) {
                        fileName = name
                    }
                }
            }

            // If displayName wasn't retrieved, guess from uri or timestamp
            if (fileName.isNullOrBlank()) {
                val path = sourceUri.path
                fileName = if (path != null && path.contains("/")) {
                    path.substringAfterLast("/")
                } else {
                    "تسجيل_${System.currentTimeMillis()}"
                }
            }

            val mimeType = contentResolver.getType(sourceUri)
            var extension = if (fileName!!.contains(".")) {
                fileName!!.substringAfterLast(".", "")
            } else ""

            if (extension.isBlank()) {
                extension = when (mimeType) {
                    "audio/mpeg", "audio/mp3" -> "mp3"
                    "audio/mp4", "audio/m4a", "audio/x-m4a" -> "m4a"
                    "audio/ogg", "application/ogg" -> "ogg"
                    "audio/wav", "audio/x-wav" -> "wav"
                    "audio/aac", "audio/x-aac" -> "aac"
                    "audio/3gpp", "audio/3gp" -> "3gp"
                    "audio/amr" -> "amr"
                    "audio/opus" -> "opus"
                    else -> "mp3"
                }
            }

            val baseName = if (fileName!!.contains(".")) {
                fileName!!.substringBeforeLast(".")
            } else {
                fileName!!
            }

            val customDir = File(context.filesDir, CUSTOM_DIR_NAME)
            if (!customDir.exists()) {
                customDir.mkdirs()
            }

            // Preserve Arabic & alphanumeric characters, strip illegal filesystem symbols
            val safeBaseName = baseName.replace("""[\\/:*?"<>|]""".toRegex(), "_").trim().take(60)
            val uniqueFileName = "custom_${System.currentTimeMillis()}_${safeBaseName}.${extension}"
            val targetFile = File(customDir, uniqueFileName)

            contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            } ?: run {
                Log.e(TAG, "Failed to open input stream for URI: $sourceUri")
                return null
            }

            val key = "custom:${targetFile.absolutePath}"
            val displayName = "🎵 $safeBaseName"
            Log.d(TAG, "Successfully copied custom sound to ${targetFile.absolutePath}")
            SoundOption(key, displayName, isCustom = true)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy custom audio file: ${e.message}", e)
            null
        }
    }

    fun deleteCustomAudioFile(context: Context, soundKey: String): Boolean {
        return try {
            if (soundKey.startsWith("custom:")) {
                val path = soundKey.removePrefix("custom:")
                val file = File(path)
                if (file.exists() && file.delete()) {
                    Log.d(TAG, "Deleted custom audio file at $path")
                    true
                } else false
            } else false
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting custom audio file", e)
            false
        }
    }

    fun createAndStartPlayer(
        context: Context,
        soundKey: String,
        volume: Float = 0.8f,
        looping: Boolean = true
    ): MediaPlayer? {
        val safeVol = volume.coerceIn(0.1f, 1.0f)
        Log.d(TAG, "createAndStartPlayer called for soundKey: $soundKey, volume: $safeVol, looping: $looping")

        // 1. Custom file from phone storage
        if (soundKey.startsWith("custom:") || soundKey.startsWith("/")) {
            val path = if (soundKey.startsWith("custom:")) soundKey.removePrefix("custom:") else soundKey
            val file = File(path)
            if (file.exists()) {
                try {
                    val mp = MediaPlayer()
                    mp.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    mp.setDataSource(file.absolutePath)
                    mp.prepare()
                    mp.setVolume(safeVol, safeVol)
                    mp.isLooping = looping
                    mp.start()
                    Log.d(TAG, "Started custom sound player from $path")
                    return mp
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to play custom sound: ${e.message}", e)
                }
            }
        }

        // 2. Raw resources (Adhan or Iqamah by Reader Othman Al-Haddad)
        val isAdhan = soundKey.contains("adhan", ignoreCase = true)
        val isIqamah = soundKey.contains("iqamah", ignoreCase = true)
        val rawResId = when {
            isAdhan -> R.raw.adhan
            isIqamah -> R.raw.iqamah
            soundKey.startsWith("raw:") -> {
                val resName = soundKey.removePrefix("raw:")
                context.resources.getIdentifier(resName, "raw", context.packageName).takeIf { it != 0 }
            }
            else -> null
        }

        if (rawResId != null) {
            try {
                val mp = MediaPlayer()
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                val afd = context.resources.openRawResourceFd(rawResId)
                if (afd != null) {
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    mp.prepare()
                    mp.setVolume(1.0f, 1.0f)
                    mp.isLooping = looping
                    mp.start()
                    Log.d(TAG, "Successfully created and started MediaPlayer for raw resource ($soundKey, resId=$rawResId)")
                    return mp
                }
            } catch (e: Exception) {
                Log.e(TAG, "MediaPlayer initialization failed for rawResId $rawResId: ${e.message}", e)
            }
        }

        // 3. Fallback to System Default Alarm / Notification Ringtone
        try {
            val alertUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            if (alertUri != null) {
                val mp = MediaPlayer.create(context, alertUri)
                if (mp != null) {
                    mp.setVolume(safeVol, safeVol)
                    mp.isLooping = looping
                    mp.start()
                    Log.d(TAG, "Started system ringtone fallback")
                    return mp
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Fallback to system sound failed: ${e.message}", e)
        }

        // 4. Ultimate fallback to Adhan
        try {
            val fallbackMp = MediaPlayer.create(context, R.raw.adhan)
            if (fallbackMp != null) {
                fallbackMp.setVolume(safeVol, safeVol)
                fallbackMp.isLooping = looping
                fallbackMp.start()
                return fallbackMp
            }
        } catch (e: Exception) {
            Log.e(TAG, "Ultimate fallback failed: ${e.message}", e)
        }

        return null
    }
}
