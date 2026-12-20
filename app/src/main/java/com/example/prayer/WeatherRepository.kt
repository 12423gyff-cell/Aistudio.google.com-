package com.example.prayer

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class WeatherSymbol {
    SUNNY,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    STORM,
    SNOW
}

data class WeatherInfo(
    val temperatureC: Int,
    val weatherCode: Int,
    val conditionAr: String,
    val symbol: WeatherSymbol,
    val latitude: Double,
    val longitude: Double,
    val updatedAtMillis: Long
) {
    val formattedTemp: String get() = "${temperatureC}°C"
}

/**
 * Lightweight, zero-API-key HTTPS client for the official Open-Meteo Forecast API.
 * Caches the latest reading per rounded city coordinates so both the in-app Prayer Times
 * board and Home Screen Prayer Board Widget display accurate live weather instantaneously.
 */
object WeatherRepository {
    private const val TAG = "WeatherRepository"
    private const val PREFS_NAME = "weather_cache"
    private const val KEY_TEMP = "temp_c"
    private const val KEY_CODE = "weather_code"
    private const val KEY_LAT = "lat"
    private const val KEY_LON = "lon"
    private const val KEY_UPDATED_AT = "updated_at"
    private const val KEY_HAS_VALUE = "has_value"

    const val DEFAULT_CACHE_MAX_AGE_MS = 30 * 60_000L // 30 minutes
    private const val COORD_TOLERANCE_DEG = 0.08 // ~9km

    fun buildOpenMeteoUrl(latitude: Double, longitude: Double): String {
        val latStr = String.format(Locale.US, "%.4f", latitude)
        val lonStr = String.format(Locale.US, "%.4f", longitude)
        return "https://api.open-meteo.com/v1/forecast?latitude=$latStr&longitude=$lonStr&current=temperature_2m,weather_code&timezone=auto"
    }

    fun mapWmoCode(code: Int): Pair<String, WeatherSymbol> {
        return when (code) {
            0 -> "صافٍ" to WeatherSymbol.SUNNY
            1 -> "صافٍ غالباً" to WeatherSymbol.SUNNY
            2 -> "غائم جزئياً" to WeatherSymbol.PARTLY_CLOUDY
            3 -> "غائم" to WeatherSymbol.CLOUDY
            45, 48 -> "ضباب" to WeatherSymbol.FOG
            51, 53, 55, 56, 57 -> "رذاذ" to WeatherSymbol.RAIN
            61, 63, 65, 66, 67, 80, 81, 82 -> "ماطر" to WeatherSymbol.RAIN
            71, 73, 75, 77, 85, 86 -> "ثلوج" to WeatherSymbol.SNOW
            95, 96, 99 -> "عواصف رعدية" to WeatherSymbol.STORM
            else -> "معتدل" to WeatherSymbol.PARTLY_CLOUDY
        }
    }

    fun parseOpenMeteoJson(
        jsonString: String,
        latitude: Double,
        longitude: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): WeatherInfo? {
        return try {
            val root = JSONObject(jsonString)
            val current = root.optJSONObject("current") ?: return null
            if (!current.has("temperature_2m")) return null
            val tempDouble = current.getDouble("temperature_2m")
            if (tempDouble.isNaN() || tempDouble.isInfinite()) return null
            val code = current.optInt("weather_code", 0)
            val (condition, symbol) = mapWmoCode(code)
            WeatherInfo(
                temperatureC = tempDouble.roundToInt(),
                weatherCode = code,
                conditionAr = condition,
                symbol = symbol,
                latitude = latitude,
                longitude = longitude,
                updatedAtMillis = nowMillis
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse Open-Meteo JSON: ${e.message}")
            null
        }
    }

    fun isCacheFresh(
        cached: WeatherInfo?,
        latitude: Double,
        longitude: Double,
        nowMillis: Long = System.currentTimeMillis(),
        maxAgeMillis: Long = DEFAULT_CACHE_MAX_AGE_MS
    ): Boolean {
        if (cached == null) return false
        val sameLocation = abs(cached.latitude - latitude) <= COORD_TOLERANCE_DEG &&
            abs(cached.longitude - longitude) <= COORD_TOLERANCE_DEG
        val age = nowMillis - cached.updatedAtMillis
        return sameLocation && age in 0..maxAgeMillis
    }

    fun loadCached(context: Context): WeatherInfo? {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (!prefs.getBoolean(KEY_HAS_VALUE, false)) return null
            val temp = prefs.getInt(KEY_TEMP, 0)
            val code = prefs.getInt(KEY_CODE, 0)
            val lat = prefs.getFloat(KEY_LAT, 0f).toDouble()
            val lon = prefs.getFloat(KEY_LON, 0f).toDouble()
            val updatedAt = prefs.getLong(KEY_UPDATED_AT, 0L)
            val (condition, symbol) = mapWmoCode(code)
            WeatherInfo(
                temperatureC = temp,
                weatherCode = code,
                conditionAr = condition,
                symbol = symbol,
                latitude = lat,
                longitude = lon,
                updatedAtMillis = updatedAt
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun saveCached(context: Context, info: WeatherInfo) {
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_HAS_VALUE, true)
                .putInt(KEY_TEMP, info.temperatureC)
                .putInt(KEY_CODE, info.weatherCode)
                .putFloat(KEY_LAT, info.latitude.toFloat())
                .putFloat(KEY_LON, info.longitude.toFloat())
                .putLong(KEY_UPDATED_AT, info.updatedAtMillis)
                .apply()
        } catch (_: Exception) {
        }
    }

    suspend fun getWeather(
        context: Context,
        latitude: Double,
        longitude: Double,
        forceRefresh: Boolean = false
    ): WeatherInfo? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cached = loadCached(context)
        if (!forceRefresh && isCacheFresh(cached, latitude, longitude, now)) {
            return@withContext cached
        }

        val fresh = fetchFromNetwork(latitude, longitude, now)
        if (fresh != null) {
            saveCached(context, fresh)
            return@withContext fresh
        }

        // Graceful fallback to last cached reading for the same area if offline
        return@withContext if (
            cached != null &&
            abs(cached.latitude - latitude) <= 0.5 &&
            abs(cached.longitude - longitude) <= 0.5
        ) {
            cached
        } else {
            null
        }
    }

    private fun fetchFromNetwork(latitude: Double, longitude: Double, nowMillis: Long): WeatherInfo? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(buildOpenMeteoUrl(latitude, longitude))
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            if (code in 200..299) {
                val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
                parseOpenMeteoJson(body, latitude, longitude, nowMillis)
            } else {
                Log.w(TAG, "Open-Meteo returned HTTP $code")
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Open-Meteo request failed: ${e.message}")
            null
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Exception) {
            }
        }
    }
}
