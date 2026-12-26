package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.prayer.CachedPrayerTimes
import com.example.prayer.CalculationProfileResolver
import com.example.prayer.CountdownManager
import com.example.prayer.PrayerCalculator
import com.example.prayer.PrayerState
import com.example.prayer.WeatherRepository
import com.example.ui.MosqueBoardTheme
import com.example.ui.computeIqamahTime12Hour
import com.example.ui.formatAdhanTime12Hour
import com.example.ui.stripWeekdayFromHijri
import com.example.ui.toWesternDigits
import kotlinx.coroutines.runBlocking
import java.text.SimpleDateFormat
import java.util.*
import kotlin.concurrent.thread

/**
 * Widget 2: Resizable Mosque Clock Prayer Board Widget matching the in-app board 100%.
 * - Clock rendered directly in Barlow Semi Condensed 800 with forced Western LTR digits
 *   (no seconds, never reversed on Arabic locales) and refreshed cleanly at each minute boundary.
 * - Theme-matched centered gradient صباحاً/مساءً pill, corner live weather badge, high-contrast
 *   dark frosted refresh button, 3-column Adhan/Prayer/Iqamah schedule, and safe bottom margin.
 */
class PrayerBoardWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
        scheduleNextTransition(context)
        fetchWeatherAndSyncAsync(context, appWidgetIds, forceRefresh = false)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == ACTION_PRAYER_SYNC ||
            action == ACTION_REFRESH_PRAYER ||
            action == ACTION_AUTO_TICK ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PrayerBoardWidgetProvider::class.java))
            if (ids.isEmpty()) return
            ids.forEach { updateWidget(context, manager, it) }
            scheduleNextTransition(context)
            val force = action == ACTION_REFRESH_PRAYER
            fetchWeatherAndSyncAsync(context, ids, forceRefresh = force)
        }
    }

    private fun fetchWeatherAndSyncAsync(
        context: Context,
        appWidgetIds: IntArray,
        forceRefresh: Boolean
    ) {
        if (appWidgetIds.isEmpty()) return
        val prefs = context.getSharedPreferences("prayer_settings", Context.MODE_PRIVATE)
        val lat = prefs.getFloat("active_lat", 21.4225f).toDouble().let { if (it == 0.0) 21.4225 else it }
        val lon = prefs.getFloat("active_lon", 39.8262f).toDouble().let { if (it == 0.0) 39.8262 else it }
        val cached = WeatherRepository.loadCached(context)
        if (!forceRefresh && WeatherRepository.isCacheFresh(cached, lat, lon)) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        thread(name = "widget-weather-sync", isDaemon = true) {
            try {
                val fresh = runBlocking {
                    WeatherRepository.getWeather(appContext, lat, lon, forceRefresh = forceRefresh)
                }
                if (fresh != null) {
                    val manager = AppWidgetManager.getInstance(appContext)
                    appWidgetIds.forEach { id ->
                        updateWidget(appContext, manager, id)
                    }
                }
            } catch (_: Exception) {
            } finally {
                try {
                    pendingResult.finish()
                } catch (_: Exception) {
                }
            }
        }
    }

    companion object {
        const val ACTION_PRAYER_SYNC = "com.example.widget.ACTION_PRAYER_SYNC"
        const val ACTION_REFRESH_PRAYER = "com.example.widget.ACTION_REFRESH_PRAYER"
        const val ACTION_AUTO_TICK = "com.example.widget.ACTION_AUTO_TICK"
        private const val REQUEST_AUTO_TICK = 5901

        private fun applyMinuteAdjustment(time24: String, deltaMinutes: Int): String {
            if (deltaMinutes == 0) return time24
            val parts = time24.trim().split(":")
            if (parts.size < 2) return time24
            val h = parts[0].toIntOrNull() ?: return time24
            val m = parts[1].take(2).toIntOrNull() ?: return time24
            val total = ((h * 60 + m + deltaMinutes) % 1440 + 1440) % 1440
            return String.format(Locale.US, "%02d:%02d", total / 60, total % 60)
        }

        private fun parseTimeTodayMillis(tz: TimeZone, time24: String): Long? {
            val parts = time24.trim().split(":")
            if (parts.size < 2) return null
            val h = parts[0].toIntOrNull() ?: return null
            val m = parts[1].take(2).toIntOrNull() ?: return null
            return Calendar.getInstance(tz).apply {
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
                set(Calendar.SECOND, 2)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        /**
         * Schedules a lightweight background refresh for the next prayer/noon/midnight boundary
         * (or 30 minutes max) so AM/PM pill, highlighted prayer row, Hijri date, and weather stay fresh.
         */
        fun scheduleNextTransition(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, PrayerBoardWidgetProvider::class.java))
                if (ids.isEmpty()) return

                val prefs = context.getSharedPreferences("prayer_settings", Context.MODE_PRIVATE)
                val lat = prefs.getFloat("active_lat", 21.4225f).toDouble().let { if (it == 0.0) 21.4225 else it }
                val lon = prefs.getFloat("active_lon", 39.8262f).toDouble().let { if (it == 0.0) 39.8262 else it }
                val tzId = prefs.getString("active_tz", TimeZone.getDefault().id) ?: TimeZone.getDefault().id
                val countryCode = prefs.getString("active_country", "SA") ?: "SA"
                val tz = TimeZone.getTimeZone(tzId)
                val nowMs = System.currentTimeMillis()
                val offsetHours = tz.getOffset(nowMs) / 3_600_000.0
                val profile = CalculationProfileResolver(context).resolveProfile(countryCode, lat, lon)
                val raw = PrayerCalculator.calculatePrayerTimes(
                    date = Calendar.getInstance(tz),
                    latitude = lat,
                    longitude = lon,
                    timezoneOffsetHours = offsetHours,
                    profile = profile,
                    timezoneId = tzId
                )

                val nextMinuteTrigger = ((nowMs / 60_000L) + 1L) * 60_000L + 500L
                val candidates = mutableListOf(nextMinuteTrigger)
                listOf(raw.fajr, raw.sunrise, raw.dhuhr, raw.asr, raw.maghrib, raw.isha, "12:00", "00:00").forEach { t ->
                    parseTimeTodayMillis(tz, t)?.let { if (it > nowMs + 15_000L) candidates.add(it) }
                }
                val nextTrigger = candidates.minOrNull() ?: nextMinuteTrigger

                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
                val intent = Intent(context, PrayerBoardWidgetProvider::class.java).apply {
                    action = ACTION_AUTO_TICK
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    REQUEST_AUTO_TICK,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, nextTrigger, pi)
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, nextTrigger, pi)
                }
            } catch (_: Exception) {
            }
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.getSharedPreferences("prayer_settings", Context.MODE_PRIVATE)

            val lat = prefs.getFloat("active_lat", 21.4225f).toDouble().let { if (it == 0.0) 21.4225 else it }
            val lon = prefs.getFloat("active_lon", 39.8262f).toDouble().let { if (it == 0.0) 39.8262 else it }
            val tzId = prefs.getString("active_tz", TimeZone.getDefault().id) ?: TimeZone.getDefault().id
            val countryCode = prefs.getString("active_country", "SA") ?: "SA"
            val cityNameAr = prefs.getString("active_city_name_ar", null)
                ?: prefs.getString("selected_city_ar", null)
                ?: "مكة المكرمة"

            val tz = TimeZone.getTimeZone(tzId)
            val nowMs = System.currentTimeMillis()
            val offsetHours = tz.getOffset(nowMs) / 3_600_000.0
            val profile = CalculationProfileResolver(context).resolveProfile(countryCode, lat, lon)
            val nowCal = Calendar.getInstance(tz).apply { timeInMillis = nowMs }

            val raw = PrayerCalculator.calculatePrayerTimes(
                date = nowCal,
                latitude = lat,
                longitude = lon,
                timezoneOffsetHours = offsetHours,
                profile = profile,
                timezoneId = tzId
            )

            // Apply user's Adhan manual adjustments
            val fajr24 = applyMinuteAdjustment(raw.fajr, prefs.getInt("adhan_adj_الفجر", 0))
            val sunrise24 = applyMinuteAdjustment(raw.sunrise, prefs.getInt("adhan_adj_الشروق", 0))
            val dhuhr24 = applyMinuteAdjustment(raw.dhuhr, prefs.getInt("adhan_adj_الظهر", 0))
            val asr24 = applyMinuteAdjustment(raw.asr, prefs.getInt("adhan_adj_العصر", 0))
            val maghrib24 = applyMinuteAdjustment(raw.maghrib, prefs.getInt("adhan_adj_المغرب", 0))
            val isha24 = applyMinuteAdjustment(raw.isha, prefs.getInt("adhan_adj_العشاء", 0))

            val iqamahMap = mapOf(
                "الفجر" to prefs.getInt("iqamah_الفجر", 20),
                "الظهر" to prefs.getInt("iqamah_الظهر", 15),
                "العصر" to prefs.getInt("iqamah_العصر", 15),
                "المغرب" to prefs.getInt("iqamah_المغرب", 10),
                "العشاء" to prefs.getInt("iqamah_العشاء", 15)
            )

            val arabicLocale = Locale.forLanguageTag("ar")
            val gregStrAr = toWesternDigits(
                SimpleDateFormat("d MMMM yyyy", arabicLocale).apply { timeZone = tz }.format(nowCal.time)
            )
            val dayNameAr = SimpleDateFormat("EEEE", arabicLocale).apply { timeZone = tz }.format(nowCal.time)
            val hijriDate = try {
                val islamicCal = android.icu.util.IslamicCalendar().apply {
                    timeZone = android.icu.util.TimeZone.getTimeZone(tzId)
                    time = nowCal.time
                }
                val hDay = islamicCal.get(android.icu.util.IslamicCalendar.DAY_OF_MONTH)
                val hMonth = islamicCal.get(android.icu.util.IslamicCalendar.MONTH)
                val hYear = islamicCal.get(android.icu.util.IslamicCalendar.YEAR)
                val months = listOf(
                    "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
                    "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
                    "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
                )
                "$dayNameAr $hDay ${months.getOrElse(hMonth) { "" }} $hYear هـ"
            } catch (_: Exception) {
                "$dayNameAr $gregStrAr"
            }

            val cached = CachedPrayerTimes(
                hijriDate = hijriDate,
                gregorianDate = gregStrAr,
                dayName = dayNameAr,
                fajr = fajr24,
                sunrise = sunrise24,
                dhuhr = dhuhr24,
                asr = asr24,
                maghrib = maghrib24,
                isha = isha24,
                midnight = raw.midnight,
                lastThird = raw.lastThird
            )

            val countdown = CountdownManager.calculateCountdownState(
                currentTimeMillis = nowMs,
                timings = cached,
                iqamahMinutesMap = iqamahMap,
                timezoneId = tzId
            )

            val statusLabel = when (countdown.state) {
                PrayerState.IQAMAH -> "المتبقي لإقامة ${countdown.currentPrayerName}: ${countdown.countdownText}"
                PrayerState.PRAYING -> "أقيمت صلاة ${countdown.currentPrayerName}"
                PrayerState.COUNTDOWN -> "الصلاة القادمة: ${countdown.nextPrayerName} بعد ${countdown.countdownText.take(5)}"
            }

            val highlightName = if (countdown.state == PrayerState.COUNTDOWN) {
                countdown.nextPrayerName
            } else {
                countdown.currentPrayerName
            }
            val theme = MosqueBoardTheme.loadSaved(context, activePrayerName = highlightName)

            val rows = listOf(
                PrayerWidgetRow("الفجر", formatAdhanTime12Hour(fajr24), computeIqamahTime12Hour(fajr24, iqamahMap["الفجر"] ?: 20), highlightName == "الفجر"),
                PrayerWidgetRow("الشروق", formatAdhanTime12Hour(sunrise24), computeIqamahTime12Hour(sunrise24, 15), highlightName == "الشروق"),
                PrayerWidgetRow("الظهر", formatAdhanTime12Hour(dhuhr24), computeIqamahTime12Hour(dhuhr24, iqamahMap["الظهر"] ?: 15), highlightName == "الظهر"),
                PrayerWidgetRow("العصر", formatAdhanTime12Hour(asr24), computeIqamahTime12Hour(asr24, iqamahMap["العصر"] ?: 15), highlightName == "العصر"),
                PrayerWidgetRow("المغرب", formatAdhanTime12Hour(maghrib24), computeIqamahTime12Hour(maghrib24, iqamahMap["المغرب"] ?: 10), highlightName == "المغرب"),
                PrayerWidgetRow("العشاء", formatAdhanTime12Hour(isha24), computeIqamahTime12Hour(isha24, iqamahMap["العشاء"] ?: 15), highlightName == "العشاء")
            )

            val hour24 = nowCal.get(Calendar.HOUR_OF_DAY)
            val is24Hour = DateFormat.is24HourFormat(context)
            val amPmText = if (hour24 >= 12) "مساءً" else "صباحاً"
            val clockPattern = if (is24Hour) "HH : mm" else "h : mm"
            val clockDisplay = toWesternDigits(
                SimpleDateFormat(clockPattern, Locale.US).apply { timeZone = tz }.format(nowCal.time)
            )
            val cleanHijri = toWesternDigits(stripWeekdayFromHijri(hijriDate, dayNameAr))

            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 280).coerceAtLeast(170)
            val rawHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 320).coerceAtLeast(190)
            // Keep balanced portrait proportions so tall MIUI cells don't distort or clip bottom rows
            val heightDp = rawHeightDp.coerceIn(190, (widthDp * 1.42f).toInt().coerceAtLeast(240))

            val cachedWeather = WeatherRepository.loadCached(context)
            val boardBitmap = WidgetCardRenderer.renderPrayerBoardBitmap(
                context = context,
                widthDp = widthDp,
                heightDp = heightDp,
                theme = theme,
                cityName = cityNameAr,
                dayNameAr = dayNameAr,
                hijriDate = cleanHijri,
                gregorianDate = gregStrAr,
                clockTime12 = clockDisplay,
                amPmText = amPmText,
                temperatureText = cachedWeather?.formattedTemp.orEmpty(),
                nextPrayerStatus = statusLabel,
                rows = rows,
                reserveClockZone = false
            )

            val views = RemoteViews(context.packageName, R.layout.widget_prayer_board)
            views.setImageViewBitmap(R.id.widget_prayer_board_image, boardBitmap)

            // Tap board -> open Prayer Times screen
            val openIntent = Intent(context, MainActivity::class.java).apply {
                data = Uri.parse("hisn://prayer")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                5000 + appWidgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_prayer_board_image, openPending)

            // Refresh button -> immediately recalculate times + force-refresh live weather
            val refreshIntent = Intent(context, PrayerBoardWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_PRAYER
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                5500 + appWidgetId,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_prayer_refresh_btn, refreshPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
