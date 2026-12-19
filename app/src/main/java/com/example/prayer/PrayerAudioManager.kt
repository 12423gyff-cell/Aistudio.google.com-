package com.example.prayer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlayingAudioInfo(
    val isAdhan: Boolean,
    val prayerName: String,
    val title: String,
    val startTimeMillis: Long = System.currentTimeMillis()
)

class PrayerAudioManager private constructor(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private val _playingAudioInfo = MutableStateFlow<PlayingAudioInfo?>(null)
    val playingAudioInfo: StateFlow<PlayingAudioInfo?> = _playingAudioInfo.asStateFlow()

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "أصوات الأذان والإقامة",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات رفع صوت الأذان وصوت الإقامة"
                setSound(null, null) // Sound is handled by MediaPlayer
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    @Synchronized
    fun playAdhan(prayerName: String) {
        stopAudio()
        try {
            val mp = MediaPlayer()
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            mp.setAudioAttributes(audioAttributes)
            val afd = context.resources.openRawResourceFd(R.raw.adhan)
            if (afd != null) {
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                mp.prepare()
                mp.isLooping = false
                mp.setVolume(1.0f, 1.0f)
                mp.setOnCompletionListener {
                    Log.d("PrayerAudioManager", "Adhan finished playing")
                    stopAudio()
                }
                mp.setOnErrorListener { _, what, extra ->
                    Log.e("PrayerAudioManager", "Adhan playback error: what=$what extra=$extra")
                    stopAudio()
                    true
                }
                mp.start()
                mediaPlayer = mp
                val info = PlayingAudioInfo(
                    isAdhan = true,
                    prayerName = prayerName,
                    title = "صوت الأذان الخاشع (صلاة $prayerName)"
                )
                _playingAudioInfo.value = info
                showOngoingNotification(info)
                Log.d("PrayerAudioManager", "Started playing Adhan for $prayerName")
            }
        } catch (e: Exception) {
            Log.e("PrayerAudioManager", "Failed to play Adhan", e)
            stopAudio()
        }
    }

    @Synchronized
    fun playIqamah(prayerName: String) {
        stopAudio()
        try {
            val mp = MediaPlayer()
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            mp.setAudioAttributes(audioAttributes)
            val afd = context.resources.openRawResourceFd(R.raw.iqamah)
            if (afd != null) {
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                mp.prepare()
                mp.isLooping = false
                mp.setVolume(1.0f, 1.0f)
                mp.setOnCompletionListener {
                    Log.d("PrayerAudioManager", "Iqamah finished playing")
                    stopAudio()
                }
                mp.setOnErrorListener { _, what, extra ->
                    Log.e("PrayerAudioManager", "Iqamah playback error: what=$what extra=$extra")
                    stopAudio()
                    true
                }
                mp.start()
                mediaPlayer = mp
                val info = PlayingAudioInfo(
                    isAdhan = false,
                    prayerName = prayerName,
                    title = "🤲 أنا في الصلاة (إقامة صلاة $prayerName)"
                )
                _playingAudioInfo.value = info
                showOngoingNotification(info)
                Log.d("PrayerAudioManager", "Started playing Iqamah for $prayerName")
            }
        } catch (e: Exception) {
            Log.e("PrayerAudioManager", "Failed to play Iqamah", e)
            stopAudio()
        }
    }

    @Synchronized
    fun stopAudio() {
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) {
                    mp.stop()
                }
                mp.reset()
                mp.release()
            }
        } catch (e: Exception) {
            Log.e("PrayerAudioManager", "Error releasing MediaPlayer", e)
        } finally {
            mediaPlayer = null
            _playingAudioInfo.value = null
            notificationManager.cancel(NOTIFICATION_ID)
        }
    }

    fun isPlaying(): Boolean {
        return _playingAudioInfo.value != null
    }

    private fun showOngoingNotification(info: PlayingAudioInfo) {
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, PrayerAudioStopReceiver::class.java)
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val titleText = if (info.isAdhan) {
            "🕌 يُرفع الآن صوت الأذان الخاشع (${info.prayerName})"
        } else {
            "🤲 أنا في الصلاة | حان وقت إقامة صلاة ${info.prayerName}"
        }

        val subText = if (info.isAdhan) {
            "الله أكبر الله أكبر.. حان وقت الصلاة"
        } else {
            "قد قامت الصلاة.. استووا واعتدلوا (وضع أنا في الصلاة)"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(titleText)
            .setContentText(subText)
            .setOngoing(true)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentIntent(openAppPendingIntent)
            .addAction(
                android.R.drawable.ic_media_pause,
                "إيقاف / إلغاء الصوت ✕",
                stopPendingIntent
            )
            .build()

        try {
            notificationManager.notify(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            Log.e("PrayerAudioManager", "Failed to show notification", e)
        }
    }

    companion object {
        const val CHANNEL_ID = "prayer_audio_playback_channel"
        const val NOTIFICATION_ID = 998811

        @Volatile
        private var INSTANCE: PrayerAudioManager? = null

        fun getInstance(context: Context): PrayerAudioManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PrayerAudioManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
