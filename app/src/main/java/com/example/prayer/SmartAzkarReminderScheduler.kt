package com.example.prayer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.util.Calendar
import java.util.TimeZone

enum class SmartReminderSlot(
    val id: String,
    val requestCode: Int,
    val titleAr: String,
    val messagesAr: List<String>,
    val targetCategoryQuery: String
) {
    MORNING(
        id = "morning",
        requestCode = 7101,
        titleAr = "أذكار الصباح",
        messagesAr = listOf(
            "أصبحنا وأصبح الملك لله — خذ دقيقة لتحصين يومك بأذكار الصباح.",
            "ابدأ صباحك بطمأنينة وذكرٍ يحفظك ويبارك في يومك.",
            "حان وقت أذكار الصباح، اجعل أول أنفاس يومك بذكر الله."
        ),
        targetCategoryQuery = "أذكار الصباح"
    ),
    DUHA(
        id = "duha",
        requestCode = 7102,
        titleAr = "تذكير الضحى والذكر",
        messagesAr = listOf(
            "سبحان الله وبحمده، سبحان الله العظيم — صدقة عن كل مفصل في جسدك.",
            "استرح لحظة مع ركعتي الضحى وذكرٍ خفيف يجدّد نشاطك.",
            "لا تغفل عن بركة هذا الوقت: لا حول ولا قوة إلا بالله."
        ),
        targetCategoryQuery = "أذكار الصباح"
    ),
    EVENING(
        id = "evening",
        requestCode = 7103,
        titleAr = "أذكار المساء",
        messagesAr = listOf(
            "أمسينا وأمسى الملك لله — حصّن مساءك وليلتك بأذكار المساء.",
            "مع سكون المساء، جدّد طمأنينة قلبك بأذكار المساء المباركة.",
            "حان وقت أذكار المساء، دقائق قليلة تحمل لك سكينة وحفظاً."
        ),
        targetCategoryQuery = "أذكار المساء"
    ),
    SLEEP(
        id = "sleep",
        requestCode = 7104,
        titleAr = "أذكار النوم",
        messagesAr = listOf(
            "باسمك ربي وضعت جنبي — اختم يومك بأذكار النوم والسكينة.",
            "قبل أن تغمض عينيك، لا تنسَ أذكار النوم وآية الكرسي.",
            "ليلة هادئة مباركة بإذن الله؛ اقرأ أذكار النوم لتنام على طمأنينة."
        ),
        targetCategoryQuery = "أذكار النوم"
    ),
    FRIDAY_SALAWAT(
        id = "friday_salawat",
        requestCode = 7105,
        titleAr = "نفحات الجمعة",
        messagesAr = listOf(
            "اللهم صلِّ وسلّم على نبينا محمد ﷺ — أكثروا من الصلاة عليه في يوم الجمعة.",
            "جمعة مباركة! لا تنسَ سورة الكهف وكثرة الصلاة على النبي ﷺ."
        ),
        targetCategoryQuery = "الصلاة على النبي"
    );

    fun pickMessage(dayOfYear: Int): String {
        return messagesAr[kotlin.math.abs(dayOfYear) % messagesAr.size]
    }
}

data class ScheduledSmartReminder(
    val slot: SmartReminderSlot,
    val triggerAtMillis: Long
)

/**
 * Pure-Kotlin prayer-anchored scheduling engine (also directly JVM-testable).
 * Automatically picks smart, gentle Azkar reminders tied to calculated Fajr, Sunrise,
 * Asr, Isha, and Friday windows without requiring any cluttered user settings.
 */
object SmartAzkarReminderCalculator {

    private fun parseMinutesOfDay(time24: String): Int? {
        val clean = time24
            .replace("٠", "0").replace("١", "1")
            .replace("٢", "2").replace("٣", "3").replace("٤", "4")
            .replace("٥", "5").replace("٦", "6").replace("٧", "7")
            .replace("٨", "8").replace("٩", "9").trim()
        val parts = clean.split(":")
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].take(2).toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    private fun atMinuteOfDay(baseCal: Calendar, minuteOfDay: Int): Long {
        val safe = minuteOfDay.coerceIn(0, 23 * 60 + 59)
        return (baseCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, safe / 60)
            set(Calendar.MINUTE, safe % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun buildDailyCandidates(
        dayCal: Calendar,
        fajr24: String,
        sunrise24: String,
        asr24: String,
        isha24: String
    ): List<ScheduledSmartReminder> {
        val result = mutableListOf<ScheduledSmartReminder>()

        parseMinutesOfDay(fajr24)?.let { fajrMin ->
            result.add(ScheduledSmartReminder(SmartReminderSlot.MORNING, atMinuteOfDay(dayCal, (fajrMin + 15).coerceAtMost(9 * 60))))
        }
        parseMinutesOfDay(sunrise24)?.let { sunriseMin ->
            result.add(ScheduledSmartReminder(SmartReminderSlot.DUHA, atMinuteOfDay(dayCal, (sunriseMin + 25).coerceAtMost(10 * 60 + 30))))
        }
        if (dayCal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY) {
            result.add(ScheduledSmartReminder(SmartReminderSlot.FRIDAY_SALAWAT, atMinuteOfDay(dayCal, 10 * 60 + 30)))
        }
        parseMinutesOfDay(asr24)?.let { asrMin ->
            result.add(ScheduledSmartReminder(SmartReminderSlot.EVENING, atMinuteOfDay(dayCal, (asrMin + 15).coerceAtMost(18 * 60 + 30))))
        }
        parseMinutesOfDay(isha24)?.let { ishaMin ->
            val sleepMin = (ishaMin + 75).coerceIn(20 * 60 + 30, 22 * 60 + 45)
            result.add(ScheduledSmartReminder(SmartReminderSlot.SLEEP, atMinuteOfDay(dayCal, sleepMin)))
        }

        return result.sortedBy { it.triggerAtMillis }
    }

    fun pickNextReminder(
        nowMillis: Long,
        todayCandidates: List<ScheduledSmartReminder>,
        tomorrowCandidates: List<ScheduledSmartReminder>
    ): ScheduledSmartReminder? {
        val minFuture = nowMillis + 60_000L // Never trigger immediately in the same minute
        return todayCandidates.firstOrNull { it.triggerAtMillis >= minFuture }
            ?: tomorrowCandidates.firstOrNull { it.triggerAtMillis >= minFuture }
    }
}

object SmartAzkarReminderScheduler {
    private const val TAG = "SmartAzkarScheduler"
    const val ACTION_SMART_REMINDER = "com.example.prayer.ACTION_SMART_AZKAR_REMINDER"
    const val EXTRA_SLOT_ID = "slot_id"
    private const val REQUEST_CODE = 7100

    fun scheduleNext(context: Context) {
        try {
            val prefs = context.getSharedPreferences("prayer_settings", Context.MODE_PRIVATE)
            val lat = prefs.getFloat("active_lat", 21.4225f).toDouble().let { if (it == 0.0) 21.4225 else it }
            val lon = prefs.getFloat("active_lon", 39.8262f).toDouble().let { if (it == 0.0) 39.8262 else it }
            val tzId = prefs.getString("active_tz", TimeZone.getDefault().id) ?: TimeZone.getDefault().id
            val countryCode = prefs.getString("active_country", "SA") ?: "SA"
            val tz = TimeZone.getTimeZone(tzId)
            val offsetHours = tz.getOffset(System.currentTimeMillis()) / 3_600_000.0
            val profile = CalculationProfileResolver(context).resolveProfile(countryCode, lat, lon)

            val nowMillis = System.currentTimeMillis()
            val todayCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
            val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }

            val todayRaw = PrayerCalculator.calculatePrayerTimes(todayCal, lat, lon, offsetHours, profile, tzId)
            val tomorrowRaw = PrayerCalculator.calculatePrayerTimes(tomorrowCal, lat, lon, offsetHours, profile, tzId)

            val todayCandidates = SmartAzkarReminderCalculator.buildDailyCandidates(
                todayCal, todayRaw.fajr, todayRaw.sunrise, todayRaw.asr, todayRaw.isha
            )
            val tomorrowCandidates = SmartAzkarReminderCalculator.buildDailyCandidates(
                tomorrowCal, tomorrowRaw.fajr, tomorrowRaw.sunrise, tomorrowRaw.asr, tomorrowRaw.isha
            )

            val next = SmartAzkarReminderCalculator.pickNextReminder(nowMillis, todayCandidates, tomorrowCandidates)
                ?: return

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, SmartAzkarReminderReceiver::class.java).apply {
                action = ACTION_SMART_REMINDER
                putExtra(EXTRA_SLOT_ID, next.slot.id)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Use gentle battery-friendly inexact/windowed alarm (ideal for reminder notifications)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.triggerAtMillis, pending)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, next.triggerAtMillis, pending)
            }
            Log.d(TAG, "Scheduled smart reminder ${next.slot.id} at ${next.triggerAtMillis}")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to schedule smart Azkar reminder: ${e.message}")
        }
    }
}
