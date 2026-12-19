package com.example.prayer

import java.util.Locale

data class PrayerCacheKey(
    val locationBucket: String, // approx 0.05 degree bucket (approx 5km)
    val date: String, // yyyy-MM-dd
    val timezoneId: String,
    val method: Int,
    val madhhab: Int,
    val tuningHash: Int = 0,
    val latitudeAdjustment: String = "NONE",
    val midnightMode: String = "STANDARD"
) {
    fun toKeyString(): String {
        return "${locationBucket}#${date}#${timezoneId}#m${method}#s${madhhab}#t${tuningHash}#${latitudeAdjustment}#${midnightMode}"
    }

    companion object {
        fun create(
            latitude: Double,
            longitude: Double,
            date: String,
            timezoneId: String,
            method: Int,
            madhhab: Int,
            tuning: Map<String, Int> = emptyMap(),
            latitudeAdjustment: String = "NONE",
            midnightMode: String = "STANDARD"
        ): PrayerCacheKey {
            // Bucket coordinates to 2 decimal places (~1.1 km precision) to prevent GPS micro-jitter cache misses
            val latBucket = String.format(Locale.US, "%.2f", latitude)
            val lonBucket = String.format(Locale.US, "%.2f", longitude)
            val locBucket = "${latBucket},${lonBucket}"
            val tuningHash = tuning.hashCode()

            return PrayerCacheKey(
                locationBucket = locBucket,
                date = date,
                timezoneId = timezoneId,
                method = method,
                madhhab = madhhab,
                tuningHash = tuningHash,
                latitudeAdjustment = latitudeAdjustment,
                midnightMode = midnightMode
            )
        }
    }
}
