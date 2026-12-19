package com.example.prayer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import androidx.core.content.ContextCompat

class PrayerAlarmReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "PrayerAlarmReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra("prayer_name") ?: "الصلاة"
        val audioType = intent.getStringExtra("audio_type") ?: "ADHAN"
        val scheduledTimeMs = intent.getLongExtra("scheduled_time_ms", 0L)

        Log.d(TAG, "Received prayer alarm: prayer=$prayerName, type=$audioType, scheduledTime=$scheduledTimeMs")

        // Acquire WakeLock with 30s auto-expiry to ensure audio service starts without system sleep
        try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "HisnAlMuslim:PrayerAlarmWakeLock"
            )?.acquire(30 * 1000L) // 30 seconds safe timeout
        } catch (e: Exception) {
            Log.e(TAG, "Failed to acquire wakelock", e)
        }

        // Record triggered key in preferences to prevent duplicate foreground triggers
        try {
            val prefs = context.getSharedPreferences("prayer_settings", Context.MODE_PRIVATE)
            val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
            if (audioType == "ADHAN") {
                prefs.edit().putString("last_triggered_adhan_key", "$todayStr-$prayerName-adhan").apply()
            } else {
                prefs.edit().putString("last_triggered_iqamah_key", "$todayStr-$prayerName-iqamah").apply()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error recording triggered prayer alarm key", e)
        }

        // Start PrayerAudioService as Foreground Service
        val serviceIntent = Intent(context, PrayerAudioService::class.java).apply {
            action = PrayerAudioService.ACTION_START_PRAYER_AUDIO
            putExtra("prayer_name", prayerName)
            putExtra("audio_type", audioType)
        }

        try {
            ContextCompat.startForegroundService(context, serviceIntent)
            Log.d(TAG, "PrayerAudioService started in foreground")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start PrayerAudioService", e)
        }

        // Re-schedule future alarms to guarantee continuous coverage
        PrayerAlarmScheduler.scheduleAll(context)
    }
}
