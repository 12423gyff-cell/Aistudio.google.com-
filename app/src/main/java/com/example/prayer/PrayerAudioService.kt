package com.example.prayer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PrayerAudioService : Service() {

    companion object {
        private const val TAG = "PrayerAudioService"
        const val ACTION_START_PRAYER_AUDIO = "com.example.prayer.ACTION_START_PRAYER_AUDIO"
        const val ACTION_STOP_PRAYER_AUDIO = "com.example.prayer.ACTION_STOP_PRAYER_AUDIO"
        const val CHANNEL_ID = "prayer_adhan_iqamah_channel_v1"
        const val NOTIFICATION_ID = 9091

        @Volatile
        var isPlaying = false
            private set

        fun stopPrayerAudio(context: Context) {
            val intent = Intent(context, PrayerAudioService::class.java).apply {
                action = ACTION_STOP_PRAYER_AUDIO
            }
            context.startService(intent)
        }

        fun stopAudio(context: Context) {
            stopPrayerAudio(context)
        }
    }

    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "PrayerAudioService created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START_PRAYER_AUDIO

        if (action == ACTION_STOP_PRAYER_AUDIO) {
            Log.d(TAG, "Stopping prayer audio requested")
            stopPlaybackAndFinish()
            return START_NOT_STICKY
        }

        val prayerName = intent?.getStringExtra("prayer_name") ?: "الصلاة"
        val audioType = intent?.getStringExtra("audio_type") ?: "ADHAN"

        Log.d(TAG, "Starting prayer audio: prayer=$prayerName, type=$audioType")

        // 1. Acquire WakeLock
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = pm?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "HisnAlMuslim:PrayerAudioPlaybackWakeLock"
            )?.apply {
                acquire(8 * 60 * 1000L) // 8 minutes max
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to acquire wakelock", e)
        }

        // 2. Ensure Channel & Post Notification
        createNotificationChannel()
        val notification = buildForegroundNotification(prayerName, audioType)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        // Record triggered key in preferences to prevent duplicate foreground triggers
        try {
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val prefs = getSharedPreferences("prayer_settings", Context.MODE_PRIVATE)
            if (audioType == "ADHAN") {
                prefs.edit().putString("last_triggered_adhan_key", "$todayStr-$prayerName-adhan").apply()
            } else {
                prefs.edit().putString("last_triggered_iqamah_key", "$todayStr-$prayerName-iqamah").apply()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating prayer audio keys in service", e)
        }

        // 3. Start MediaPlayer
        playAudio(prayerName, audioType)

        return START_NOT_STICKY
    }

    private fun playAudio(prayerName: String, audioType: String) {
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null

        val resId = if (audioType == "ADHAN") {
            R.raw.adhan
        } else {
            R.raw.iqamah
        }

        try {
            val player = MediaPlayer()
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )

            val afd = resources.openRawResourceFd(resId)
            if (afd != null) {
                player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                player.prepare()
                player.isLooping = false
                player.setVolume(1.0f, 1.0f)
                player.start()
                isPlaying = true
                mediaPlayer = player

                player.setOnCompletionListener {
                    Log.d(TAG, "Playback completed naturally for $prayerName ($audioType)")
                    stopPlaybackAndFinish()
                }

                player.setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                    stopPlaybackAndFinish()
                    true
                }
            } else {
                Log.e(TAG, "Raw resource descriptor not found for $resId")
                stopPlaybackAndFinish()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play prayer audio: ${e.message}", e)
            stopPlaybackAndFinish()
        }
    }

    private fun buildForegroundNotification(prayerName: String, audioType: String): Notification {
        val title = if (audioType == "ADHAN") {
            "🕌 يُرفع الآن صوت الأذان الخاشع (صلاة $prayerName)"
        } else {
            "🤲 أنا في الصلاة | حان موعد إقامة صلاة $prayerName"
        }

        val text = if (audioType == "ADHAN") {
            "الله أكبر الله أكبر.. حي على الصلاة، حي على الفلاح"
        } else {
            "قد قامت الصلاة.. استووا واعتدلوا أثابكم الله (وضع أنا في الصلاة)"
        }

        val fullScreenIntent = Intent(this, com.example.alarm.AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("is_prayer_alarm", true)
            putExtra("prayer_name", prayerName)
            putExtra("audio_type", audioType)
            putExtra("sound", if (audioType == "ADHAN") "raw:adhan" else "raw:iqamah")
            putExtra("vibration", true)
            putExtra("volume", 1.0f)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            8880,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data = android.net.Uri.parse("hisn://prayer")
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            8881,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, PrayerAudioService::class.java).apply {
            action = ACTION_STOP_PRAYER_AUDIO
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            8882,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .setOngoing(true)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "إيقاف الصوت ✕",
                stopPendingIntent
            )
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "الأذان والإقامة",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات مواقيت الصلاة وصوت الأذان وصوت الإقامة"
                setSound(null, null)
                enableVibration(true)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun stopPlaybackAndFinish() {
        isPlaying = false
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing mediaPlayer", e)
        } finally {
            mediaPlayer = null
        }

        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing wake lock", e)
        } finally {
            wakeLock = null
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopPlaybackAndFinish()
        super.onDestroy()
        Log.d(TAG, "PrayerAudioService destroyed")
    }
}
