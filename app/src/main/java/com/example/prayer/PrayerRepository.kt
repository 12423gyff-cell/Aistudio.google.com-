package com.example.prayer

import android.content.Context
import android.util.Log
import com.example.model.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class PrayerRepository(private val context: Context) {
    private val database = AppDatabase.getDatabase(context)
    private val prayerDao = database.prayerTimingDao()

    /**
     * Resolves high-precision prayer times offline-first using the Batoul Apps Adhan Kotlin (adhan2)
     * astronomical ephemeris engine, with local Room caching for fast repeated access.
     */
    suspend fun getPrayerTimes(
        calendar: Calendar,
        latitude: Double,
        longitude: Double,
        timezoneId: String,
        timezoneOffsetHours: Double,
        profile: CalculationProfile,
        displayCityName: String = "",
        displayCountryName: String = ""
    ): CachedPrayerTimes = withContext(Dispatchers.IO) {
        val targetTz = TimeZone.getTimeZone(timezoneId)
        val localCal = Calendar.getInstance(targetTz).apply {
            timeInMillis = calendar.timeInMillis
        }

        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = targetTz
        }
        val dateStr = dateFormat.format(localCal.time)

        val cacheKey = PrayerCacheKey.create(
            latitude = latitude,
            longitude = longitude,
            date = dateStr,
            timezoneId = timezoneId,
            method = profile.methodId,
            madhhab = profile.asrMadhhab,
            tuning = profile.tuningMinutes,
            latitudeAdjustment = "ADHAN2_${profile.latitudeAdjustment}",
            midnightMode = profile.midnightMode
        )
        val dateKey = cacheKey.toKeyString()

        // 1. Check local Room Database cache
        try {
            val cached = prayerDao.getTiming(dateKey)
            if (cached != null) {
                Log.d("PrayerRepository", "ADHAN2_CACHE_HIT: $dateKey")
                return@withContext CachedPrayerTimes(
                    hijriDate = cached.hijriDate,
                    gregorianDate = cached.gregorianDate,
                    dayName = cached.dayName,
                    fajr = cached.fajr,
                    sunrise = cached.sunrise,
                    dhuhr = cached.dhuhr,
                    asr = cached.asr,
                    maghrib = cached.maghrib,
                    isha = cached.isha,
                    midnight = cached.midnight,
                    lastThird = cached.lastThird,
                    isFromCache = false
                )
            }
        } catch (e: Exception) {
            Log.e("PrayerRepository", "Failed to query local cache", e)
        }

        // 2. Compute instantaneously with Batoul Apps Adhan Kotlin astronomical engine
        val computedTimes = PrayerCalculator.calculatePrayerTimes(
            date = localCal,
            latitude = latitude,
            longitude = longitude,
            timezoneOffsetHours = timezoneOffsetHours,
            profile = profile,
            timezoneId = timezoneId
        )

        val arabicLocale = Locale.forLanguageTag("ar")
        val gregStrAr = SimpleDateFormat("d MMMM yyyy", arabicLocale).apply {
            timeZone = targetTz
        }.format(localCal.time)
        val dayOfWeekAr = SimpleDateFormat("EEEE", arabicLocale).apply {
            timeZone = targetTz
        }.format(localCal.time)

        val hijriStrAr = try {
            val islamicCal = android.icu.util.IslamicCalendar()
            islamicCal.timeZone = android.icu.util.TimeZone.getTimeZone(timezoneId)
            islamicCal.time = localCal.time
            val hDay = islamicCal.get(android.icu.util.IslamicCalendar.DAY_OF_MONTH)
            val hMonth = islamicCal.get(android.icu.util.IslamicCalendar.MONTH)
            val hYear = islamicCal.get(android.icu.util.IslamicCalendar.YEAR)
            val islamicMonths = listOf(
                "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
                "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
                "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
            )
            val mName = islamicMonths.getOrElse(hMonth) { "" }
            "$dayOfWeekAr $hDay $mName $hYear هـ"
        } catch (e: Exception) {
            "$dayOfWeekAr $gregStrAr"
        }

        val entity = PrayerTimingEntity(
            dateKey = dateKey,
            city = displayCityName,
            country = displayCountryName,
            hijriDate = hijriStrAr,
            gregorianDate = gregStrAr,
            dayName = dayOfWeekAr,
            fajr = computedTimes.fajr,
            sunrise = computedTimes.sunrise,
            dhuhr = computedTimes.dhuhr,
            asr = computedTimes.asr,
            maghrib = computedTimes.maghrib,
            isha = computedTimes.isha,
            midnight = computedTimes.midnight,
            lastThird = computedTimes.lastThird,
            timestamp = System.currentTimeMillis()
        )

        try {
            prayerDao.insertTiming(entity)
            val oneMonthAgo = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
            prayerDao.deleteOldTimings(oneMonthAgo)
        } catch (e: Exception) {
            Log.e("PrayerRepository", "Failed to save adhan2 timings to Room cache", e)
        }

        return@withContext CachedPrayerTimes(
            hijriDate = hijriStrAr,
            gregorianDate = gregStrAr,
            dayName = dayOfWeekAr,
            fajr = computedTimes.fajr,
            sunrise = computedTimes.sunrise,
            dhuhr = computedTimes.dhuhr,
            asr = computedTimes.asr,
            maghrib = computedTimes.maghrib,
            isha = computedTimes.isha,
            midnight = computedTimes.midnight,
            lastThird = computedTimes.lastThird,
            isFromCache = false
        )
    }

    suspend fun invalidateCacheForLocation(latitude: Double, longitude: Double) = withContext(Dispatchers.IO) {
        val latBucket = String.format(Locale.US, "%.2f", latitude)
        val lonBucket = String.format(Locale.US, "%.2f", longitude)
        val pattern = "${latBucket},${lonBucket}%"
        try {
            prayerDao.invalidatePattern(pattern)
            Log.d("PrayerRepository", "Invalidated cache pattern: $pattern")
        } catch (e: Exception) {
            Log.e("PrayerRepository", "Failed to invalidate cache", e)
        }
    }
}
