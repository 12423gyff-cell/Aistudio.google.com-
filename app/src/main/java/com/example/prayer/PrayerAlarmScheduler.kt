package com.example.prayer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.MainActivity
import java.text.SimpleDateFormat
import java.util.*

object PrayerAlarmScheduler {
    private const val TAG = "PrayerAlarmScheduler"
    const val ACTION_PRAYER_ALARM = "com.example.prayer.ACTION_PRAYER_ALARM"

    val PRAYER_NAMES = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")

    private val REQUEST_CODES = mapOf(
        "الفجر_ADHAN" to 7001,
        "الفجر_IQAMAH" to 7002,
        "الظهر_ADHAN" to 7003,
        "الظهر_IQAMAH" to 7004,
        "العصر_ADHAN" to 7005,
        "العصر_IQAMAH" to 7006,
        "المغرب_ADHAN" to 7007,
        "المغرب_IQAMAH" to 7008,
        "العشاء_ADHAN" to 7009,
        "العشاء_IQAMAH" to 7010
    )

    fun scheduleAll(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = context.getSharedPreferences("prayer_settings", Context.MODE_PRIVATE)

        val autoTurkishAdhan = prefs.getBoolean("auto_turkish_adhan_enabled", false)
        val autoIqamah = prefs.getBoolean("auto_iqamah_enabled", false)

        if (!autoTurkishAdhan && !autoIqamah) {
            Log.d(TAG, "Both Turkish Adhan and Iqamah are disabled. Canceling all prayer alarms.")
            cancelAll(context)
            return
        }

        // Retrieve active coordinates and timezone, with fallback to selected city if not yet stored
        var lat = prefs.getFloat("active_lat", 0f).toDouble()
        var lon = prefs.getFloat("active_lon", 0f).toDouble()
        if (lat == 0.0 && lon == 0.0) {
            val cityNameEn = prefs.getString("city_en", "Aden") ?: "Aden"
            val matchedCity = PrayerViewModel.allCities.find { it.nameEn == cityNameEn } ?: PrayerViewModel.allCities[0]
            lat = matchedCity.latitude
            lon = matchedCity.longitude
            prefs.edit()
                .putFloat("active_lat", lat.toFloat())
                .putFloat("active_lon", lon.toFloat())
                .putString("active_tz", matchedCity.timezoneId)
                .putString("active_country", matchedCity.countryCode)
                .apply()
        }
        val tzId = prefs.getString("active_tz", "Asia/Aden") ?: "Asia/Aden"
        val countryCode = prefs.getString("active_country", "YE") ?: "YE"

        val profileResolver = CalculationProfileResolver(context)
        val profile = profileResolver.resolveProfile(countryCode, lat, lon)

        val now = System.currentTimeMillis()
        val targetTz = TimeZone.getTimeZone(tzId)
        val todayCal = Calendar.getInstance(targetTz).apply { timeInMillis = now }
        val tomorrowCal = Calendar.getInstance(targetTz).apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, 1)
        }

        val tzOffsetToday = targetTz.getOffset(todayCal.timeInMillis) / 3600000.0
        val todayTimes = PrayerCalculator.calculatePrayerTimes(
            date = todayCal,
            latitude = lat,
            longitude = lon,
            timezoneOffsetHours = tzOffsetToday,
            profile = profile,
            timezoneId = tzId
        )

        val tzOffsetTomorrow = targetTz.getOffset(tomorrowCal.timeInMillis) / 3600000.0
        val tomorrowTimes = PrayerCalculator.calculatePrayerTimes(
            date = tomorrowCal,
            latitude = lat,
            longitude = lon,
            timezoneOffsetHours = tzOffsetTomorrow,
            profile = profile,
            timezoneId = tzId
        )

        val todayMap = mapOf(
            "الفجر" to todayTimes.fajr,
            "الظهر" to todayTimes.dhuhr,
            "العصر" to todayTimes.asr,
            "المغرب" to todayTimes.maghrib,
            "العشاء" to todayTimes.isha
        )

        val tomorrowMap = mapOf(
            "الفجر" to tomorrowTimes.fajr,
            "الظهر" to tomorrowTimes.dhuhr,
            "العصر" to tomorrowTimes.asr,
            "المغرب" to tomorrowTimes.maghrib,
            "العشاء" to tomorrowTimes.isha
        )

        for (prayer in PRAYER_NAMES) {
            val todayBase = todayMap[prayer] ?: continue
            val tomorrowBase = tomorrowMap[prayer] ?: continue
            val adjMinutes = prefs.getInt("adhan_adj_$prayer", 0)
            val iqamahDurationMinutes = prefs.getInt("iqamah_$prayer", getDefaultIqamah(prayer))

            val todayAdhanMs = parseTimeToMillis(todayCal, todayBase, adjMinutes)
            val todayIqamahMs = todayAdhanMs + (iqamahDurationMinutes * 60 * 1000L)

            val tomorrowAdhanMs = parseTimeToMillis(tomorrowCal, tomorrowBase, adjMinutes)
            val tomorrowIqamahMs = tomorrowAdhanMs + (iqamahDurationMinutes * 60 * 1000L)

            // Next Adhan is today's if still in the future (> now + 2000L), otherwise tomorrow's
            val nextAdhanMs = if (todayAdhanMs > now + 2000L) todayAdhanMs else tomorrowAdhanMs
            // Next Iqamah is today's if still in the future (> now + 2000L), otherwise tomorrow's
            val nextIqamahMs = if (todayIqamahMs > now + 2000L) todayIqamahMs else tomorrowIqamahMs

            // 1. Schedule Adhan (Turkish Adhan)
            if (autoTurkishAdhan && nextAdhanMs > now + 1000L) {
                val adhanCode = REQUEST_CODES["${prayer}_ADHAN"] ?: 7000
                scheduleExactAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    triggerAtMs = nextAdhanMs,
                    requestCode = adhanCode,
                    prayerName = prayer,
                    audioType = "ADHAN"
                )
            }

            // 2. Schedule Iqamah
            if (autoIqamah && nextIqamahMs > now + 1000L) {
                val iqamahCode = REQUEST_CODES["${prayer}_IQAMAH"] ?: 7000
                scheduleExactAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    triggerAtMs = nextIqamahMs,
                    requestCode = iqamahCode,
                    prayerName = prayer,
                    audioType = "IQAMAH"
                )
            }
        }
    }

    private fun scheduleExactAlarm(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMs: Long,
        requestCode: Int,
        prayerName: String,
        audioType: String
    ) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = ACTION_PRAYER_ALARM
            putExtra("prayer_name", prayerName)
            putExtra("audio_type", audioType)
            putExtra("scheduled_time_ms", triggerAtMs)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            val showIntent = Intent(context, MainActivity::class.java)
            val showPendingIntent = PendingIntent.getActivity(
                context,
                requestCode + 100,
                showIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMs, showPendingIntent)
            alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            Log.d(TAG, "Scheduled AlarmClock for $prayerName ($audioType) at ${Date(triggerAtMs)}")
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm permission denied, falling back to setAndAllowWhileIdle", e)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
                } else {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
                }
            } catch (ex: Exception) {
                Log.e(TAG, "Failed to set fallback alarm for $prayerName", ex)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error scheduling alarm for $prayerName", e)
        }
    }

    fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        for ((_, code) in REQUEST_CODES) {
            val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = ACTION_PRAYER_ALARM
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
        Log.d(TAG, "All prayer alarms canceled.")
    }

    private fun parseTimeToMillis(calendar: Calendar, timeStr: String, offsetMinutes: Int): Long {
        val safeTime = timeStr.replace("٠", "0").replace("١", "1")
            .replace("٢", "2").replace("٣", "3").replace("٤", "4")
            .replace("٥", "5").replace("٦", "6").replace("٧", "7")
            .replace("٨", "8").replace("٩", "9").trim()
        val parts = safeTime.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.substringBefore(" ")?.toIntOrNull() ?: 0

        val targetCal = Calendar.getInstance().apply {
            timeInMillis = calendar.timeInMillis
            timeZone = calendar.timeZone
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (offsetMinutes != 0) {
                add(Calendar.MINUTE, offsetMinutes)
            }
        }
        return targetCal.timeInMillis
    }

    private fun getDefaultIqamah(prayer: String): Int {
        return when (prayer) {
            "الفجر" -> 20
            "الظهر", "العصر", "العشاء" -> 15
            "المغرب" -> 10
            else -> 15
        }
    }
}
