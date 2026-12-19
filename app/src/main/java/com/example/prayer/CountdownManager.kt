package com.example.prayer

import java.text.SimpleDateFormat
import java.util.*

enum class PrayerState {
    COUNTDOWN, // Counting down to next prayer
    IQAMAH,    // Iqamah countdown is running
    PRAYING    // Showing "أقيمت الصلاة"
}

data class PrayerTimeInfo(
    val name: String,
    val timeStr: String,
    val calendar: Calendar,
    val hasIqamah: Boolean
)

data class CountdownState(
    val currentPrayerName: String,
    val nextPrayerName: String,
    val state: PrayerState,
    val countdownText: String
)

object CountdownManager {
    private val TIME_REGEX = Regex("""(\d{1,2})\s*:\s*(\d{2})""")

    private fun normalizeDigits(input: String): String {
        return input
            .replace("٠", "0").replace("١", "1")
            .replace("٢", "2").replace("٣", "3").replace("٤", "4")
            .replace("٥", "5").replace("٦", "6").replace("٧", "7")
            .replace("٨", "8").replace("٩", "9")
            .trim()
    }

    private fun resolveTimeZone(timezoneId: String?): TimeZone {
        if (!timezoneId.isNullOrBlank()) {
            val tz = TimeZone.getTimeZone(timezoneId)
            if (tz.id.equals(timezoneId, ignoreCase = true) ||
                timezoneId.equals("UTC", ignoreCase = true) ||
                timezoneId.equals("GMT", ignoreCase = true)
            ) {
                return tz
            }
        }
        return TimeZone.getDefault()
    }

    /**
     * Parses a 24-hour (or suffix-annotated like "20:15 (+03)") prayer time into a Calendar
     * anchored on the given year/month/day in [timeZone]. Returns null only if unparseable.
     */
    private fun parsePrayerCalendar(
        year: Int,
        month: Int,
        day: Int,
        timeStr: String,
        timeZone: TimeZone
    ): Pair<String, Calendar>? {
        val normalized = normalizeDigits(timeStr)
        val match = TIME_REGEX.find(normalized) ?: return null
        val hour = match.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: return null
        val minute = match.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: return null

        val cal = Calendar.getInstance(timeZone).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val cleanStr = String.format(Locale.US, "%02d:%02d", hour, minute)
        return cleanStr to cal
    }

    fun calculateCountdownState(
        currentTimeMillis: Long,
        timings: CachedPrayerTimes,
        iqamahMinutesMap: Map<String, Int>, // e.g. "الفجر" -> 20, "الظهر" -> 15...
        timezoneId: String? = null
    ): CountdownState {
        val targetTz = resolveTimeZone(timezoneId)
        val nowCal = Calendar.getInstance(targetTz).apply { timeInMillis = currentTimeMillis }
        val year = nowCal.get(Calendar.YEAR)
        val month = nowCal.get(Calendar.MONTH)
        val day = nowCal.get(Calendar.DAY_OF_MONTH)

        fun buildPrayer(name: String, timeStr: String, hasIqamah: Boolean, fallbackHour: Int, fallbackMin: Int): PrayerTimeInfo {
            val parsed = parsePrayerCalendar(year, month, day, timeStr, targetTz)
                ?: parsePrayerCalendar(year, month, day, String.format(Locale.US, "%02d:%02d", fallbackHour, fallbackMin), targetTz)!!
            return PrayerTimeInfo(name, parsed.first, parsed.second, hasIqamah)
        }

        val todayPrayers = listOf(
            buildPrayer("الفجر", timings.fajr, true, 4, 45),
            buildPrayer("الشروق", timings.sunrise, false, 6, 5),
            buildPrayer("الظهر", timings.dhuhr, true, 12, 15),
            buildPrayer("العصر", timings.asr, true, 15, 35),
            buildPrayer("المغرب", timings.maghrib, true, 18, 15),
            buildPrayer("العشاء", timings.isha, true, 19, 45)
        )

        // Check if now is before today's Fajr (after midnight, before Fajr)
        val firstPrayer = todayPrayers[0]
        if (currentTimeMillis < firstPrayer.calendar.timeInMillis) {
            val diffMs = (firstPrayer.calendar.timeInMillis - currentTimeMillis).coerceAtLeast(0L)
            return CountdownState(
                currentPrayerName = "العشاء",
                nextPrayerName = "الفجر",
                state = PrayerState.COUNTDOWN,
                countdownText = formatMillis(diffMs)
            )
        }

        // Find the active prayer segment in the target timezone
        var activeIndex = 0
        for (i in todayPrayers.indices) {
            if (currentTimeMillis >= todayPrayers[i].calendar.timeInMillis) {
                activeIndex = i
            }
        }

        val activePrayer = todayPrayers[activeIndex]

        val nextPrayer = if (activeIndex < todayPrayers.size - 1) {
            todayPrayers[activeIndex + 1]
        } else {
            // After Isha (e.g., 9:00 PM / 21:00 or later): next prayer is ALWAYS tomorrow's Fajr
            val tomorrowCal = Calendar.getInstance(targetTz).apply {
                timeInMillis = currentTimeMillis
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val parsedTomorrowFajr = parsePrayerCalendar(
                tomorrowCal.get(Calendar.YEAR),
                tomorrowCal.get(Calendar.MONTH),
                tomorrowCal.get(Calendar.DAY_OF_MONTH),
                timings.fajr,
                targetTz
            ) ?: parsePrayerCalendar(
                tomorrowCal.get(Calendar.YEAR),
                tomorrowCal.get(Calendar.MONTH),
                tomorrowCal.get(Calendar.DAY_OF_MONTH),
                "04:45",
                targetTz
            )!!
            PrayerTimeInfo("الفجر", parsedTomorrowFajr.first, parsedTomorrowFajr.second, true)
        }

        // If the active prayer has Iqamah, check Iqamah state
        if (activePrayer.hasIqamah) {
            val iqamahDurationMs = (iqamahMinutesMap[activePrayer.name] ?: 15) * 60_000L
            val iqamahEndTimeMs = activePrayer.calendar.timeInMillis + iqamahDurationMs

            if (currentTimeMillis < iqamahEndTimeMs) {
                val diffMs = (iqamahEndTimeMs - currentTimeMillis).coerceAtLeast(0L)
                return CountdownState(
                    currentPrayerName = activePrayer.name,
                    nextPrayerName = nextPrayer.name,
                    state = PrayerState.IQAMAH,
                    countdownText = formatMinutesSeconds(diffMs)
                )
            } else {
                val prayingEndMs = iqamahEndTimeMs + (30L * 60_000L)
                if (currentTimeMillis < prayingEndMs && currentTimeMillis < nextPrayer.calendar.timeInMillis) {
                    return CountdownState(
                        currentPrayerName = activePrayer.name,
                        nextPrayerName = nextPrayer.name,
                        state = PrayerState.PRAYING,
                        countdownText = "أقيمت الصلاة"
                    )
                }
            }
        }

        // Standard countdown to next prayer
        val diffMs = (nextPrayer.calendar.timeInMillis - currentTimeMillis).coerceAtLeast(0L)
        return CountdownState(
            currentPrayerName = activePrayer.name,
            nextPrayerName = nextPrayer.name,
            state = PrayerState.COUNTDOWN,
            countdownText = formatMillis(diffMs)
        )
    }

    private fun formatMillis(millis: Long): String {
        val totalSecs = millis / 1000
        val hr = totalSecs / 3600
        val mn = (totalSecs % 3600) / 60
        val sc = totalSecs % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hr, mn, sc)
    }

    private fun formatMinutesSeconds(millis: Long): String {
        val totalSecs = millis / 1000
        val mn = totalSecs / 60
        val sc = totalSecs % 60
        return String.format(Locale.US, "%02d:%02d", mn, sc)
    }
}
