package com.example.prayer

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

data class LocationMetadata(
    val countryCode: String? = null,
    val countryName: String? = null,
    val adminArea: String? = null,
    val locality: String? = null,
    val resolvedTimezoneId: String,
    val resolvedUtcOffsetHours: Double
)

class TimezoneResolver(private val context: Context) {

    suspend fun resolveLocationMetadata(
        latitude: Double,
        longitude: Double
    ): LocationMetadata = withContext(Dispatchers.IO) {
        var countryCode: String? = null
        var countryName: String? = null
        var adminArea: String? = null
        var locality: String? = null

        // 1. Reverse geocoding solely for metadata (country/city display)
        try {
            if (Geocoder.isPresent()) {
                val geocoder = Geocoder(context, Locale.getDefault())
                val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine<List<Address>?> { cont ->
                        geocoder.getFromLocation(latitude, longitude, 1) { list ->
                            if (cont.isActive) cont.resume(list)
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1)
                }

                if (!addresses.isNullOrEmpty()) {
                    val addr = addresses[0]
                    countryCode = addr.countryCode
                    countryName = addr.countryName
                    adminArea = addr.adminArea
                    locality = addr.locality ?: addr.subAdminArea ?: addr.featureName
                }
            }
        } catch (e: Exception) {
            Log.w("TimezoneResolver", "Geocoder lookup failed for ($latitude, $longitude)", e)
        }

        // 2. Resolve Dynamic Timezone
        val deviceTz = TimeZone.getDefault()
        val resolvedTzId = resolveTimezoneId(latitude, longitude, countryCode, deviceTz)
        val tz = TimeZone.getTimeZone(resolvedTzId)
        val offsetHours = tz.getOffset(System.currentTimeMillis()) / 3600000.0

        LocationMetadata(
            countryCode = countryCode,
            countryName = countryName,
            adminArea = adminArea,
            locality = locality,
            resolvedTimezoneId = resolvedTzId,
            resolvedUtcOffsetHours = offsetHours
        )
    }

    private fun resolveTimezoneId(
        latitude: Double,
        longitude: Double,
        countryCode: String?,
        deviceTz: TimeZone
    ): String {
        // Country-based standard timezone detection if known
        if (countryCode != null) {
            when (countryCode.uppercase(Locale.US)) {
                "YE" -> return "Asia/Aden"
                "SA" -> return "Asia/Riyadh"
                "EG" -> return "Africa/Cairo"
                "AE" -> return "Asia/Dubai"
                "KW" -> return "Asia/Kuwait"
                "QA" -> return "Asia/Qatar"
                "OM" -> return "Asia/Muscat"
                "BH" -> return "Asia/Bahrain"
                "JO" -> return "Asia/Amman"
                "PS" -> return "Asia/Gaza"
                "SY" -> return "Asia/Damascus"
                "IQ" -> return "Asia/Baghdad"
            }
        }

        // Longitude approximate bounds for Middle East if countryCode was null
        if (latitude in 10.0..35.0 && longitude in 30.0..60.0) {
            when {
                longitude in 41.0..55.0 && latitude < 17.0 -> return "Asia/Aden"
                longitude in 34.0..56.0 && latitude in 16.0..32.0 -> return "Asia/Riyadh"
                longitude in 51.0..57.0 && latitude in 22.0..26.5 -> return "Asia/Dubai"
            }
        }

        // Fallback to system default timezone dynamically
        return deviceTz.id ?: "UTC"
    }
}
