package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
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

    const val KEY_ALARM_SOUND_1 = "raw:alarm_sound_1"
    const val KEY_ALARM_SOUND_2 = "raw:alarm_sound_2"
    const val KEY_SYSTEM_DEFAULT = "system_default"

    val DEFAULT_SOUNDS = listOf(
        SoundOption(KEY_ALARM_SOUND_1, "صوت ١"),
        SoundOption(KEY_ALARM_SOUND_2, "صوت ٢"),
        SoundOption(KEY_SYSTEM_DEFAULT, "نغمة الجهاز الافتراضية")
    )

    /**
     * Migrates legacy Azkar alarm sound keys (old Adhan / Iqamah / soft_bell) to صوت ١.
     * Leaves valid Azkar alarm sounds (صوت ١، صوت ٢، system_default, and custom files) untouched.
     */
    fun normalizeLegacyAzkarSoundKey(soundKey: String?): String {
        val trimmed = soundKey?.trim().orEmpty()
        if (trimmed.isEmpty()) return KEY_ALARM_SOUND_1
        if (trimmed == KEY_ALARM_SOUND_1 || trimmed == KEY_ALARM_SOUND_2 || trimmed == KEY_SYSTEM_DEFAULT) {
            return trimmed
        }
        if (trimmed.startsWith("custom:") || trimmed.startsWith("/")) {
            return trimmed
        }
        val lower = trimmed.lowercase()
        return when {
            lower == "alarm_sound_1" || lower == "sound1" -> KEY_ALARM_SOUND_1
            lower == "alarm_sound_2" || lower == "sound2" -> KEY_ALARM_SOUND_2
            lower.contains("adhan") || lower.contains("iqamah") || lower == "soft_bell.wav" -> KEY_ALARM_SOUND_1
            else -> KEY_ALARM_SOUND_1
        }
    }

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
        val normalized = normalizeLegacyAzkarSoundKey(soundKey)
        DEFAULT_SOUNDS.find { it.key == normalized }?.let { return it.displayName }
        if (normalized.startsWith("custom:")) {
            val path = normalized.removePrefix("custom:")
            val file = File(path)
            val rawName = file.nameWithoutExtension.removePrefix("custom_")
            val cleanName = if (rawName.contains("_") && rawName.substringBefore("_").toLongOrNull() != null) {
                rawName.substringAfter("_")
            } else {
                rawName
            }
            return "🎵 $cleanName"
        }
        return "صوت ١"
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
        looping: Boolean = true,
        allowPrayerAudio: Boolean = false
    ): MediaPlayer? {
        val safeVol = volume.coerceIn(0.1f, 1.0f)
        val effectiveKey = if (allowPrayerAudio) soundKey else normalizeLegacyAzkarSoundKey(soundKey)
        Log.d(TAG, "createAndStartPlayer called for soundKey: $effectiveKey, volume: $safeVol, looping: $looping, allowPrayerAudio: $allowPrayerAudio")

        // 1. Custom file from phone storage
        if (effectiveKey.startsWith("custom:") || effectiveKey.startsWith("/")) {
            val path = if (effectiveKey.startsWith("custom:")) effectiveKey.removePrefix("custom:") else effectiveKey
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

        // 2. Raw resources (Azkar uses صوت ١ / صوت ٢; Prayer Times exclusively uses Adhan / Iqamah)
        val rawResId = if (allowPrayerAudio) {
            when {
                effectiveKey.contains("adhan", ignoreCase = true) -> R.raw.adhan
                effectiveKey.contains("iqamah", ignoreCase = true) -> R.raw.iqamah
                effectiveKey == KEY_ALARM_SOUND_1 -> R.raw.alarm_sound_1
                effectiveKey == KEY_ALARM_SOUND_2 -> R.raw.alarm_sound_2
                else -> null
            }
        } else {
            when (effectiveKey) {
                KEY_ALARM_SOUND_1 -> R.raw.alarm_sound_1
                KEY_ALARM_SOUND_2 -> R.raw.alarm_sound_2
                else -> null
            }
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
                    mp.setVolume(safeVol, safeVol)
                    mp.isLooping = looping
                    mp.start()
                    Log.d(TAG, "Successfully created and started MediaPlayer for raw resource ($effectiveKey, resId=$rawResId)")
                    return mp
                }
            } catch (e: Exception) {
                Log.e(TAG, "MediaPlayer initialization failed for rawResId $rawResId: ${e.message}", e)
            }
        }

        // 3. System Default Alarm / Notification Ringtone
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
                    Log.d(TAG, "Started system ringtone")
                    return mp
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Fallback to system sound failed: ${e.message}", e)
        }

        // 4. Ultimate fallback to صوت ١ (or Adhan only for Prayer Times alarms)
        val fallbackRes = if (allowPrayerAudio) R.raw.adhan else R.raw.alarm_sound_1
        try {
            val fallbackMp = MediaPlayer.create(context, fallbackRes)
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
