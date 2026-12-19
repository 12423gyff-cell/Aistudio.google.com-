package com.example.prayer

import android.util.Log
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.SunnahTimes
import com.batoulapps.adhan2.data.AdhanInstant
import com.batoulapps.adhan2.data.DateComponents
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.SimpleTimeZone
import java.util.TimeZone
import kotlin.math.roundToInt

object PrayerCalculator {
    private const val TAG = "PrayerCalculator"

    /**
     * High-precision astronomical prayer time calculation powered by Batoul Apps Adhan Kotlin (adhan2).
     * Uses full VSOP87/Jean Meeus solar ephemeris, high-latitude protection, official method adjustments,
     * and Sunnah night calculations (middle of the night and last third of the night).
     */
    fun calculatePrayerTimes(
        date: Calendar,
        latitude: Double,
        longitude: Double,
        timezoneOffsetHours: Double,
        profile: CalculationProfile,
        timezoneId: String? = null
    ): FallbackTimes {
        val targetTimeZone = resolveTargetTimeZone(timezoneId, timezoneOffsetHours)

        return try {
            val localCal = Calendar.getInstance(targetTimeZone).apply {
                timeInMillis = date.timeInMillis
            }

            val coordinates = Coordinates(
                latitude = latitude.coerceIn(-89.9, 89.9),
                longitude = longitude.coerceIn(-180.0, 180.0)
            )
            val dateComponents = DateComponents(
                year = localCal.get(Calendar.YEAR),
                month = localCal.get(Calendar.MONTH) + 1,
                day = localCal.get(Calendar.DAY_OF_MONTH)
            )

            val params = profile.toAdhanParameters(coordinates)
            val prayerTimes = PrayerTimes(coordinates, dateComponents, params)
            val sunnahTimes = SunnahTimes(prayerTimes)

            FallbackTimes(
                fajr = formatInstant(prayerTimes.fajr, targetTimeZone),
                sunrise = formatInstant(prayerTimes.sunrise, targetTimeZone),
                dhuhr = formatInstant(prayerTimes.dhuhr, targetTimeZone),
                asr = formatInstant(prayerTimes.asr, targetTimeZone),
                maghrib = formatInstant(prayerTimes.maghrib, targetTimeZone),
                isha = formatInstant(prayerTimes.isha, targetTimeZone),
                midnight = formatInstant(sunnahTimes.middleOfTheNight, targetTimeZone),
                lastThird = formatInstant(sunnahTimes.lastThirdOfTheNight, targetTimeZone)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Adhan2 calculation fallback triggered for ($latitude, $longitude): ${e.message}", e)
            FallbackTimes(
                fajr = "04:45",
                sunrise = "06:05",
                dhuhr = "12:15",
                asr = "15:35",
                maghrib = "18:15",
                isha = "19:45",
                midnight = "23:30",
                lastThird = "01:15"
            )
        }
    }

    /**
     * Backward-compatible wrapper using Umm Al-Qura defaults.
     */
    fun calculateFallbackTimes(
        date: Calendar,
        latitude: Double,
        longitude: Double,
        timezone: Double
    ): FallbackTimes {
        val defaultProfile = CalculationProfile(
            methodId = 4,
            methodName = CalculationProfileResolver.methodNameForId(4),
            asrMadhhab = 0,
            fajrAngle = 18.5,
            ishaAngle = 0.0,
            ishaMinutesAfterMaghrib = 90
        )
        return calculatePrayerTimes(date, latitude, longitude, timezone, defaultProfile)
    }

    private fun resolveTargetTimeZone(timezoneId: String?, timezoneOffsetHours: Double): TimeZone {
        if (!timezoneId.isNullOrBlank()) {
            val tz = TimeZone.getTimeZone(timezoneId)
            // Verify timezoneId is recognized (not silently defaulting to GMT unless requested)
            if (tz.id.equals(timezoneId, ignoreCase = true) || timezoneId.equals("GMT", ignoreCase = true) || timezoneId.equals("UTC", ignoreCase = true)) {
                return tz
            }
        }
        val offsetMillis = (timezoneOffsetHours * 3600_000.0).roundToInt()
        return SimpleTimeZone(offsetMillis, "FIXED_OFFSET")
    }

    private fun formatInstant(instant: AdhanInstant, timeZone: TimeZone): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.US)
        sdf.timeZone = timeZone
        return sdf.format(Date(instant.toEpochMilliseconds()))
    }
}
