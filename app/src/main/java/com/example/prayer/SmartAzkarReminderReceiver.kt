package com.example.prayer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class SmartAzkarReminderReceiver : BroadcastReceiver() {

    companion object {
        private const val CHANNEL_ID = "smart_azkar_reminders"
        private const val CHANNEL_NAME = "تذكيرات الأذكار الذكية"
        private const val PREFS_NAME = "smart_azkar_reminders_state"
    }

    override fun onReceive(context: Context, intent: Intent) {
        try {
            val slotId = intent.getStringExtra(SmartAzkarReminderScheduler.EXTRA_SLOT_ID)
            val slot = SmartReminderSlot.entries.firstOrNull { it.id == slotId }

            if (slot != null) {
                val cal = Calendar.getInstance()
                val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
                val dedupeKey = "${dayKey}_${slot.id}"
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val alreadySent = prefs.getString("last_key_${slot.id}", null) == dedupeKey

                if (!alreadySent && NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                    ensureChannel(context)
                    val message = slot.pickMessage(cal.get(Calendar.DAY_OF_YEAR))
                    val deepLinkUri = Uri.parse("hisn://smart_category?query=${Uri.encode(slot.targetCategoryQuery)}")
                    val openIntent = Intent(context, MainActivity::class.java).apply {
                        data = deepLinkUri
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    val contentPending = PendingIntent.getActivity(
                        context,
                        slot.requestCode,
                        openIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle(slot.titleAr)
                        .setContentText(message)
                        .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setCategory(NotificationCompat.CATEGORY_REMINDER)
                        .setAutoCancel(true)
                        .setContentIntent(contentPending)
                        .build()

                    NotificationManagerCompat.from(context).notify(slot.requestCode, notification)
                    prefs.edit().putString("last_key_${slot.id}", dedupeKey).apply()
                    Log.d("SmartAzkarReceiver", "Delivered smart reminder: ${slot.id}")
                }
            }
        } catch (e: Exception) {
            Log.w("SmartAzkarReceiver", "Error delivering smart reminder: ${e.message}")
        } finally {
            // Always schedule the next prayer-anchored reminder window
            SmartAzkarReminderScheduler.scheduleNext(context)
        }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "رسائل تذكير لطيفة بأذكار الصباح والمساء والنوم حسب أوقات الصلاة"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }
}
