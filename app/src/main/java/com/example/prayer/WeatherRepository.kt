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
 * Multi-provider, zero-API-key HTTPS weather client for the Prayer Times board and Widget.
 * Order:
 *  1. Open-Meteo Forecast API (supports both `current` and legacy `current_weather` schemas)
 *  2. MET Norway Locationforecast 2.0 (global fallback if Open-Meteo is blocked/unreachable)
 *  3. wttr.in JSON API (secondary fallback)
 * Caches readings persistently so both the app and Home Screen widget render instantaneously.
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
    private const val OFFLINE_CACHE_TOLERANCE_DEG = 1.0 // ~110km
    private const val USER_AGENT = "HisnAlMuslimAndroid/1.0 (+https://open-meteo.com)"

    fun buildOpenMeteoUrl(latitude: Double, longitude: Double): String {
        val latStr = String.format(Locale.US, "%.4f", latitude)
        val lonStr = String.format(Locale.US, "%.4f", longitude)
        return "https://api.open-meteo.com/v1/forecast?latitude=$latStr&longitude=$lonStr&current=temperature_2m,weather_code&current_weather=true&timezone=auto"
    }

    fun buildMetNoUrl(latitude: Double, longitude: Double): String {
        val latStr = String.format(Locale.US, "%.4f", latitude)
        val lonStr = String.format(Locale.US, "%.4f", longitude)
        return "https://api.met.no/weatherapi/locationforecast/2.0/compact?lat=$latStr&lon=$lonStr"
    }

    fun buildWttrUrl(latitude: Double, longitude: Double): String {
        val latStr = String.format(Locale.US, "%.4f", latitude)
        val lonStr = String.format(Locale.US, "%.4f", longitude)
        return "https://wttr.in/$latStr,$lonStr?format=j1"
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

    private fun mapMetNoSymbol(symbolCode: String): Pair<Int, Pair<String, WeatherSymbol>> {
        val s = symbolCode.lowercase(Locale.US)
        val wmo = when {
            s.contains("thunder") -> 95
            s.contains("snow") || s.contains("sleet") -> 71
            s.contains("rain") || s.contains("drizzle") -> 61
            s.contains("fog") -> 45
            s.contains("partlycloudy") || s.contains("fair") -> 2
            s.contains("cloudy") -> 3
            s.contains("clear") -> 0
            else -> 2
        }
        return wmo to mapWmoCode(wmo)
    }

    fun parseOpenMeteoJson(
        jsonString: String,
        latitude: Double,
        longitude: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): WeatherInfo? {
        return try {
            val root = JSONObject(jsonString)
            val current = root.optJSONObject("current")
            val legacy = root.optJSONObject("current_weather")
            val tempDouble = when {
                current != null && current.has("temperature_2m") && !current.isNull("temperature_2m") ->
                    current.getDouble("temperature_2m")
                legacy != null && legacy.has("temperature") && !legacy.isNull("temperature") ->
                    legacy.getDouble("temperature")
                else -> return null
            }
            if (tempDouble.isNaN() || tempDouble.isInfinite()) return null
            val code = when {
                current != null && current.has("weather_code") && !current.isNull("weather_code") ->
                    current.optInt("weather_code", 0)
                legacy != null && legacy.has("weathercode") && !legacy.isNull("weathercode") ->
                    legacy.optInt("weathercode", 0)
                else -> 0
            }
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

    fun parseMetNoJson(
        jsonString: String,
        latitude: Double,
        longitude: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): WeatherInfo? {
        return try {
            val root = JSONObject(jsonString)
            val series = root.optJSONObject("properties")?.optJSONArray("timeseries") ?: return null
            if (series.length() == 0) return null
            val firstData = series.getJSONObject(0).optJSONObject("data") ?: return null
            val details = firstData.optJSONObject("instant")?.optJSONObject("details") ?: return null
            if (!details.has("air_temperature") || details.isNull("air_temperature")) return null
            val tempDouble = details.getDouble("air_temperature")
            if (tempDouble.isNaN() || tempDouble.isInfinite()) return null
            val symbolCode = firstData.optJSONObject("next_1_hours")?.optJSONObject("summary")?.optString("symbol_code")
                ?: firstData.optJSONObject("next_6_hours")?.optJSONObject("summary")?.optString("symbol_code")
                ?: "fair_day"
            val (wmo, pair) = mapMetNoSymbol(symbolCode)
            WeatherInfo(
                temperatureC = tempDouble.roundToInt(),
                weatherCode = wmo,
                conditionAr = pair.first,
                symbol = pair.second,
                latitude = latitude,
                longitude = longitude,
                updatedAtMillis = nowMillis
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse MET Norway JSON: ${e.message}")
            null
        }
    }

    fun parseWttrJson(
        jsonString: String,
        latitude: Double,
        longitude: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): WeatherInfo? {
        return try {
            val root = JSONObject(jsonString)
            val cc = root.optJSONArray("current_condition") ?: return null
            if (cc.length() == 0) return null
            val obj = cc.getJSONObject(0)
            val tempInt = obj.optString("temp_C").toDoubleOrNull()?.roundToInt() ?: return null
            val wwo = obj.optString("weatherCode").toIntOrNull() ?: 113
            val wmo = when (wwo) {
                113 -> 0
                116 -> 2
                119, 122 -> 3
                143, 248, 260 -> 45
                200, 386, 389, 392, 395 -> 95
                179, 182, 185, 227, 230, 323, 326, 329, 332, 335, 338, 368, 371 -> 71
                in 176..377 -> 61
                else -> 2
            }
            val (condition, symbol) = mapWmoCode(wmo)
            WeatherInfo(
                temperatureC = tempInt,
                weatherCode = wmo,
                conditionAr = condition,
                symbol = symbol,
                latitude = latitude,
                longitude = longitude,
                updatedAtMillis = nowMillis
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse wttr.in JSON: ${e.message}")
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
                .commit()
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

        val fresh = fetchWithFallbacks(latitude, longitude, now)
        if (fresh != null) {
            saveCached(context, fresh)
            return@withContext fresh
        }

        // Graceful fallback to last cached reading for the same region when offline
        return@withContext if (
            cached != null &&
            abs(cached.latitude - latitude) <= OFFLINE_CACHE_TOLERANCE_DEG &&
            abs(cached.longitude - longitude) <= OFFLINE_CACHE_TOLERANCE_DEG
        ) {
            cached
        } else {
            null
        }
    }

    private fun fetchWithFallbacks(latitude: Double, longitude: Double, nowMillis: Long): WeatherInfo? {
        // Provider 1: Open-Meteo
        httpGet(buildOpenMeteoUrl(latitude, longitude))?.let { body ->
            parseOpenMeteoJson(body, latitude, longitude, nowMillis)?.let { return it }
        }
        // Provider 2: MET Norway Locationforecast 2.0
        httpGet(buildMetNoUrl(latitude, longitude))?.let { body ->
            parseMetNoJson(body, latitude, longitude, nowMillis)?.let { return it }
        }
        // Provider 3: wttr.in JSON
        httpGet(buildWttrUrl(latitude, longitude))?.let { body ->
            parseWttrJson(body, latitude, longitude, nowMillis)?.let { return it }
        }
        return null
    }

    private fun httpGet(urlString: String, redirectsLeft: Int = 2): String? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 10_000
                readTimeout = 10_000
                useCaches = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 307, 308) && redirectsLeft > 0) {
                val loc = conn.getHeaderField("Location")
                if (!loc.isNullOrBlank() && loc.startsWith("https://")) {
                    conn.disconnect()
                    return httpGet(loc, redirectsLeft - 1)
                }
            }
            if (code in 200..299) {
                BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            } else {
                Log.w(TAG, "Weather endpoint $urlString returned HTTP $code")
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Weather request failed ($urlString): ${e.javaClass.simpleName}: ${e.message}")
            null
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Exception) {
            }
        }
    }
}
