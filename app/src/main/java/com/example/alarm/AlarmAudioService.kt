package com.example.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity

class AlarmAudioService : Service() {

    companion object {
        const val TAG = "AlarmAudioService"
        const val ACTION_START_ALARM = "com.example.alarm.ACTION_START_ALARM"
        const val ACTION_STOP_ALARM = "com.example.alarm.ACTION_STOP_ALARM"
        const val CHANNEL_ID = "azkar_alarm_channel_v3"

        @Volatile
        var isRinging = false
            private set

        @Volatile
        var currentAlarmId = -1
            private set

        fun stopAlarm(context: Context) {
            val intent = Intent(context, AlarmAudioService::class.java).apply {
                action = ACTION_STOP_ALARM
            }
            context.startService(intent)
        }
    }

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "AlarmAudioService created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START_ALARM
        Log.d(TAG, "AlarmAudioService onStartCommand with action: $action")

        if (action == ACTION_STOP_ALARM) {
            stopRingingAndFinish()
            return START_NOT_STICKY
        }

        val alarmId = intent?.getIntExtra("alarm_id", -1) ?: -1
        currentAlarmId = alarmId
        val zikrTitle = intent?.getStringExtra("zikr_title") ?: "تنبيه الأذكار"
        val linkedZikrId = intent?.getIntExtra("linked_zikr_id", -1) ?: -1
        val sound = AlarmSoundPlayer.normalizeLegacyAzkarSoundKey(intent?.getStringExtra("sound"))
        val useVibration = intent?.getBooleanExtra("vibration", true) ?: true
        val volume = intent?.getFloatExtra("volume", 0.8f) ?: 0.8f

        // 1. Acquire partial wake lock for 10 minutes max
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "HisnAlMuslim:AlarmWakeLock"
            ).apply {
                acquire(10 * 60 * 1000L)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to acquire wake lock: ${e.message}")
        }

        // 2. Ensure Notification Channel
        createNotificationChannel()

        // 3. Prepare Full-screen and Action Intents
        val fullScreenIntent = Intent(this, AlarmActivity::class.java).apply {
            setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("alarm_id", alarmId)
            putExtra("zikr_title", zikrTitle)
            putExtra("linked_zikr_id", linkedZikrId)
            putExtra("sound", sound)
            putExtra("vibration", useVibration)
            putExtra("volume", volume)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            alarmId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Dismiss intent
        val dismissIntent = Intent(this, AlarmAudioService::class.java).apply {
            setAction(ACTION_STOP_ALARM)
        }
        val dismissPendingIntent = PendingIntent.getService(
            this,
            alarmId + 200000,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Open Azkar intent
        val openAzkarIntent = Intent(this, MainActivity::class.java).apply {
            setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (linkedZikrId > 0) {
                setData(Uri.parse("hisn://category/$linkedZikrId?fromAlarm=true"))
            }
        }
        val openAzkarPendingIntent = PendingIntent.getActivity(
            this,
            alarmId + 300000,
            openAzkarIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(zikrTitle)
            .setContentText("حان الآن موعد الذكر • اضغط للإيقاف أو القراءة")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .setOngoing(true)
            .setAutoCancel(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "إيقاف المنبه", dismissPendingIntent)
            .addAction(android.R.drawable.ic_menu_agenda, "فتح الأذكار", openAzkarPendingIntent)
            .build()

        startForeground(if (alarmId > 0) alarmId else 9999, notification)
        isRinging = true

        // 4. Start Vibrator
        if (useVibration) {
            try {
                vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vibratorManager.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                val pattern = longArrayOf(0, 800, 400, 800, 400)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(pattern, 0)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to vibrate: ${e.message}")
            }
        }

        // 5. Play Sound
        try {
            mediaPlayer?.release()
            mediaPlayer = AlarmSoundPlayer.createAndStartPlayer(
                context = this,
                soundKey = sound,
                volume = volume,
                looping = true
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start audio playback: ${e.message}")
        }

        // 6. Launch AlarmActivity (full screen UI)
        try {
            startActivity(fullScreenIntent)
            Log.d(TAG, "Successfully launched AlarmActivity from service")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start AlarmActivity from service: ${e.message}")
        }

        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "منبه الأذكار",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "قناة منبه الأذكار الرسمية بصوت عالي وأولوية قصوى"
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun stopRingingAndFinish() {
        Log.d(TAG, "stopRingingAndFinish called")
        isRinging = false
        currentAlarmId = -1

        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing mediaPlayer: ${e.message}")
        }

        try {
            vibrator?.cancel()
            vibrator = null
        } catch (e: Exception) {
            Log.e(TAG, "Error cancelling vibrator: ${e.message}")
        }

        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
            wakeLock = null
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing wakeLock: ${e.message}")
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopRingingAndFinish()
        super.onDestroy()
        Log.d(TAG, "AlarmAudioService destroyed")
    }
}
