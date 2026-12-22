package com.example.prayer

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class CityInfo(
    val nameAr: String,
    val nameEn: String,
    val countryAr: String,
    val countryEn: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String
)

data class CountryInfo(
    val nameAr: String,
    val nameEn: String,
    val countryCode: String
)

class PrayerViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val repository = PrayerRepository(context)
    private val locationEngine = LocationEngine(context)
    private val timezoneResolver = TimezoneResolver(context)
    private val profileResolver = CalculationProfileResolver(context)
    private val prefs = context.getSharedPreferences("prayer_settings", Context.MODE_PRIVATE)

    companion object {
        // Preset catalog for manual selector mode (City metadata)
        val allCities = listOf(
        // Iraq (العراق)
        CityInfo("بغداد", "Baghdad", "العراق", "Iraq", "IQ", 33.3152, 44.3661, "Asia/Baghdad"),
        CityInfo("النجف الأشرف", "Najaf", "العراق", "Iraq", "IQ", 32.0000, 44.3333, "Asia/Baghdad"),
        CityInfo("كربلاء المقدسة", "Karbala", "العراق", "Iraq", "IQ", 32.6160, 44.0249, "Asia/Baghdad"),
        CityInfo("البصرة", "Basra", "العراق", "Iraq", "IQ", 30.5081, 47.7835, "Asia/Baghdad"),
        CityInfo("الموصل / نينوى", "Mosul", "العراق", "Iraq", "IQ", 36.3489, 43.1577, "Asia/Baghdad"),
        CityInfo("أربيل", "Erbil", "العراق", "Iraq", "IQ", 36.1911, 44.0092, "Asia/Baghdad"),
        CityInfo("السليمانية", "Sulaymaniyah", "العراق", "Iraq", "IQ", 35.5558, 45.4351, "Asia/Baghdad"),
        CityInfo("كركوك", "Kirkuk", "العراق", "Iraq", "IQ", 35.4681, 44.3922, "Asia/Baghdad"),
        CityInfo("الحلة / بابل", "Hillah", "العراق", "Iraq", "IQ", 32.4833, 44.4333, "Asia/Baghdad"),
        CityInfo("الكوت / واسط", "Kut", "العراق", "Iraq", "IQ", 32.5128, 45.8183, "Asia/Baghdad"),
        CityInfo("العمارة / ميسان", "Amarah", "العراق", "Iraq", "IQ", 31.8439, 47.1450, "Asia/Baghdad"),
        CityInfo("الناصرية / ذي قار", "Nasiriyah", "العراق", "Iraq", "IQ", 31.0539, 46.2573, "Asia/Baghdad"),
        CityInfo("الديوانية / القادسية", "Diwaniyah", "العراق", "Iraq", "IQ", 31.9922, 44.9250, "Asia/Baghdad"),
        CityInfo("الرمادي / الأنبار", "Ramadi", "العراق", "Iraq", "IQ", 33.4308, 43.3089, "Asia/Baghdad"),
        CityInfo("السماوة / المثنى", "Samawah", "العراق", "Iraq", "IQ", 31.3314, 45.2797, "Asia/Baghdad"),
        CityInfo("بعقوبة / ديالى", "Baqubah", "العراق", "Iraq", "IQ", 33.7461, 44.6439, "Asia/Baghdad"),
        CityInfo("تكريت / صلاح الدين", "Tikrit", "العراق", "Iraq", "IQ", 34.6072, 43.6786, "Asia/Baghdad"),
        CityInfo("دهوك", "Duhok", "العراق", "Iraq", "IQ", 36.8679, 42.9885, "Asia/Baghdad"),

        // Saudi Arabia
        CityInfo("مكة المكرمة", "Makkah", "المملكة العربية السعودية", "Saudi Arabia", "SA", 21.4225, 39.8262, "Asia/Riyadh"),
        CityInfo("المدينة المنورة", "Madinah", "المملكة العربية السعودية", "Saudi Arabia", "SA", 24.4672, 39.6111, "Asia/Riyadh"),
        CityInfo("الرياض", "Riyadh", "المملكة العربية السعودية", "Saudi Arabia", "SA", 24.7136, 46.6753, "Asia/Riyadh"),
        CityInfo("جدة", "Jeddah", "المملكة العربية السعودية", "Saudi Arabia", "SA", 21.5433, 39.1728, "Asia/Riyadh"),
        CityInfo("الدمام", "Dammam", "المملكة العربية السعودية", "Saudi Arabia", "SA", 26.4207, 50.0888, "Asia/Riyadh"),
        CityInfo("أبها", "Abha", "المملكة العربية السعودية", "Saudi Arabia", "SA", 18.2164, 42.5053, "Asia/Riyadh"),
        CityInfo("تبوك", "Tabuk", "المملكة العربية السعودية", "Saudi Arabia", "SA", 28.3998, 36.5668, "Asia/Riyadh"),
        CityInfo("بريدة", "Buraydah", "المملكة العربية السعودية", "Saudi Arabia", "SA", 26.3260, 43.9750, "Asia/Riyadh"),
        CityInfo("الطائف", "Taif", "المملكة العربية السعودية", "Saudi Arabia", "SA", 21.2854, 40.4244, "Asia/Riyadh"),
        CityInfo("الأحساء", "Al Ahsa", "المملكة العربية السعودية", "Saudi Arabia", "SA", 25.3833, 49.5833, "Asia/Riyadh"),
        CityInfo("نجران", "Najran", "المملكة العربية السعودية", "Saudi Arabia", "SA", 17.4924, 44.1277, "Asia/Riyadh"),
        CityInfo("جازان", "Jizan", "المملكة العربية السعودية", "Saudi Arabia", "SA", 16.8892, 42.5511, "Asia/Riyadh"),

        // Yemen
        CityInfo("صنعاء", "Sana'a", "اليمن", "Yemen", "YE", 15.3694, 44.1910, "Asia/Aden"),
        CityInfo("عدن", "Aden", "اليمن", "Yemen", "YE", 12.77957, 45.03852, "Asia/Aden"),
        CityInfo("تعز", "Taiz", "اليمن", "Yemen", "YE", 13.5794, 44.0206, "Asia/Aden"),
        CityInfo("المكلا", "Mukalla", "اليمن", "Yemen", "YE", 14.5417, 49.1250, "Asia/Aden"),
        CityInfo("الحديدة", "Hodeidah", "اليمن", "Yemen", "YE", 14.7978, 42.9544, "Asia/Aden"),
        CityInfo("إب", "Ibb", "اليمن", "Yemen", "YE", 13.9722, 44.1792, "Asia/Aden"),
        CityInfo("ذمار", "Dhamar", "اليمن", "Yemen", "YE", 14.5427, 44.4011, "Asia/Aden"),
        CityInfo("مأرب", "Marib", "اليمن", "Yemen", "YE", 15.4619, 45.3253, "Asia/Aden"),

        // Egypt
        CityInfo("القاهرة", "Cairo", "مصر", "Egypt", "EG", 30.0444, 31.2357, "Africa/Cairo"),
        CityInfo("الإسكندرية", "Alexandria", "مصر", "Egypt", "EG", 31.2001, 29.9187, "Africa/Cairo"),
        CityInfo("الجيزة", "Giza", "مصر", "Egypt", "EG", 30.0131, 31.2089, "Africa/Cairo"),
        CityInfo("المنصورة", "Mansoura", "مصر", "Egypt", "EG", 31.0413, 31.3785, "Africa/Cairo"),
        CityInfo("أسوان", "Aswan", "مصر", "Egypt", "EG", 24.0889, 32.8998, "Africa/Cairo"),
        CityInfo("الأقصر", "Luxor", "مصر", "Egypt", "EG", 25.6872, 32.6396, "Africa/Cairo"),

        // UAE
        CityInfo("دبي", "Dubai", "الإمارات العربية المتحدة", "United Arab Emirates", "AE", 25.2048, 55.2708, "Asia/Dubai"),
        CityInfo("أبوظبي", "Abu Dhabi", "الإمارات العربية المتحدة", "United Arab Emirates", "AE", 24.4539, 54.3773, "Asia/Dubai"),
        CityInfo("الشارقة", "Sharjah", "الإمارات العربية المتحدة", "United Arab Emirates", "AE", 25.3463, 55.4209, "Asia/Dubai"),
        CityInfo("العين", "Al Ain", "الإمارات العربية المتحدة", "United Arab Emirates", "AE", 24.1302, 55.8023, "Asia/Dubai"),

        // Kuwait
        CityInfo("الكويت", "Kuwait City", "الكويت", "Kuwait", "KW", 29.3759, 47.9774, "Asia/Kuwait"),
        CityInfo("الجهراء", "Al Jahra", "الكويت", "Kuwait", "KW", 29.3375, 47.6581, "Asia/Kuwait"),

        // Qatar
        CityInfo("الدوحة", "Doha", "قطر", "Qatar", "QA", 25.2854, 51.5310, "Asia/Qatar"),
        CityInfo("الريان", "Al Rayyan", "قطر", "Qatar", "QA", 25.2917, 51.4244, "Asia/Qatar"),

        // Oman
        CityInfo("مسقط", "Muscat", "سلطنة عمان", "Oman", "OM", 23.5859, 58.4059, "Asia/Muscat"),
        CityInfo("صلالة", "Salalah", "سلطنة عمان", "Oman", "OM", 17.0151, 54.0924, "Asia/Muscat"),

        // Bahrain
        CityInfo("المنامة", "Manama", "البحرين", "Bahrain", "BH", 26.2285, 50.5860, "Asia/Bahrain"),

        // Jordan
        CityInfo("عمان", "Amman", "الأردن", "Jordan", "JO", 31.9539, 35.9106, "Asia/Amman"),
        CityInfo("إربد", "Irbid", "الأردن", "Jordan", "JO", 32.5568, 35.8469, "Asia/Amman"),

        // Palestine
        CityInfo("القدس الشريف", "Jerusalem", "فلسطين", "Palestine", "PS", 31.7683, 35.2137, "Asia/Jerusalem"),
        CityInfo("غزة", "Gaza", "فلسطين", "Palestine", "PS", 31.5017, 34.4668, "Asia/Gaza"),

        // Syria
        CityInfo("دمشق", "Damascus", "سوريا", "Syria", "SY", 33.5138, 36.2765, "Asia/Damascus")
    )

    val countries = listOf(
        CountryInfo("العراق", "Iraq", "IQ"),
        CountryInfo("المملكة العربية السعودية", "Saudi Arabia", "SA"),
        CountryInfo("اليمن", "Yemen", "YE"),
        CountryInfo("مصر", "Egypt", "EG"),
        CountryInfo("الإمارات العربية المتحدة", "United Arab Emirates", "AE"),
        CountryInfo("الكويت", "Kuwait", "KW"),
        CountryInfo("قطر", "Qatar", "QA"),
        CountryInfo("سلطنة عمان", "Oman", "OM"),
        CountryInfo("البحرين", "Bahrain", "BH"),
        CountryInfo("الأردن", "Jordan", "JO"),
        CountryInfo("فلسطين", "Palestine", "PS"),
        CountryInfo("سوريا", "Syria", "SY")
    )
    }

    val allCities get() = Companion.allCities
    val countries get() = Companion.countries

    private val _selectedCity = MutableStateFlow(loadSelectedCity())
    val selectedCity: StateFlow<CityInfo> = _selectedCity.asStateFlow()

    private val _selectedCountry = MutableStateFlow(loadSelectedCountry())
    val selectedCountry: StateFlow<CountryInfo> = _selectedCountry.asStateFlow()

    private val _uiState = MutableStateFlow<PrayerUiState>(PrayerUiState.Loading)
    val uiState: StateFlow<PrayerUiState> = _uiState.asStateFlow()

    private val _weatherState = MutableStateFlow<WeatherInfo?>(WeatherRepository.loadCached(context))
    val weatherState: StateFlow<WeatherInfo?> = _weatherState.asStateFlow()

    private val _isWeatherLoading = MutableStateFlow(false)
    val isWeatherLoading: StateFlow<Boolean> = _isWeatherLoading.asStateFlow()

    private val _iqamahDurations = MutableStateFlow(loadIqamahDurations())
    val iqamahDurations: StateFlow<Map<String, Int>> = _iqamahDurations.asStateFlow()

    private val _adhanAdjustments = MutableStateFlow(loadAdhanAdjustments())
    val adhanAdjustments: StateFlow<Map<String, Int>> = _adhanAdjustments.asStateFlow()

    private val prayerAudioManager = PrayerAudioManager.getInstance(application)
    val currentPlayingAudio: StateFlow<PlayingAudioInfo?> = prayerAudioManager.playingAudioInfo

    private val _autoTurkishAdhanEnabled = MutableStateFlow(prefs.getBoolean("auto_turkish_adhan_enabled", false))
    val autoTurkishAdhanEnabled: StateFlow<Boolean> = _autoTurkishAdhanEnabled.asStateFlow()

    private val _autoIqamahEnabled = MutableStateFlow(prefs.getBoolean("auto_iqamah_enabled", false))
    val autoIqamahEnabled: StateFlow<Boolean> = _autoIqamahEnabled.asStateFlow()

    private var lastTriggeredAdhanKey: String? = prefs.getString("last_triggered_adhan_key", null)
    private var lastTriggeredIqamahKey: String? = prefs.getString("last_triggered_iqamah_key", null)

    private val _useGps = MutableStateFlow(prefs.getBoolean("use_gps", false))
    val useGps: StateFlow<Boolean> = _useGps.asStateFlow()

    private val _gpsCoordinates = MutableStateFlow<Pair<Double, Double>?>(
        if (prefs.getBoolean("use_gps", false) && prefs.getBoolean("has_saved_gps", false)) {
            val savedLat = prefs.getFloat("gps_lat", 0f).toDouble()
            val savedLon = prefs.getFloat("gps_lon", 0f).toDouble()
            if (savedLat != 0.0 && savedLon != 0.0) Pair(savedLat, savedLon) else null
        } else null
    )
    val gpsCoordinates: StateFlow<Pair<Double, Double>?> = _gpsCoordinates.asStateFlow()

    private val _activeLocationName = MutableStateFlow<String?>(prefs.getString("gps_location_name", null))
    val activeLocationName: StateFlow<String?> = _activeLocationName.asStateFlow()

    private var tickerJob: Job? = null
    private var weatherJob: Job? = null
    private var cachedTimings: CachedPrayerTimes? = null
    private var lastLoadedDayOfYear: Int = -1

    // Active calculation parameters for the current state
    private var currentActiveLatitude: Double = 0.0
    private var currentActiveLongitude: Double = 0.0
    private var currentTrueQiblaBearing: Double = 0.0
    private var currentMethodName: String = ""
    private var currentTimezoneName: String = ""

    init {
        if (!prefs.contains("auto_turkish_adhan_enabled")) {
            prefs.edit().putBoolean("auto_turkish_adhan_enabled", false).apply()
        }
        if (!prefs.contains("auto_iqamah_enabled")) {
            prefs.edit().putBoolean("auto_iqamah_enabled", false).apply()
        }
        loadTimings()
        startTicker()
        try {
            PrayerAlarmScheduler.scheduleAll(application)
        } catch (e: Exception) {
            Log.e("PrayerViewModel", "Error scheduling prayer alarms on init", e)
        }
    }

    fun selectCity(city: CityInfo) {
        viewModelScope.launch {
            _selectedCity.value = city
            saveSelectedCity(city)
            _useGps.value = false
            _gpsCoordinates.value = null
            prefs.edit().putBoolean("use_gps", false).apply()
            loadTimings()
        }
    }

    fun selectCountry(country: CountryInfo) {
        viewModelScope.launch {
            _selectedCountry.value = country
            val countryCities = allCities.filter { it.countryEn == country.nameEn }
            if (countryCities.isNotEmpty()) {
                selectCity(countryCities[0])
            }
        }
    }

    /**
     * Updates GPS coordinates with validation, accuracy awareness, and jitter protection.
     */
    fun enableGps(lat: Double, lon: Double, accuracyMeters: Float = 10f) {
        val oldLat = prefs.getFloat("gps_lat", 0f).toDouble()
        val oldLon = prefs.getFloat("gps_lon", 0f).toDouble()
        val hasSaved = prefs.getBoolean("has_saved_gps", false)

        val isSignificantMovement = if (hasSaved && oldLat != 0.0 && oldLon != 0.0) {
            LocationEngine.isSignificantMovement(oldLat, oldLon, lat, lon, accuracyMeters)
        } else {
            true
        }

        prefs.edit()
            .putBoolean("use_gps", true)
            .putBoolean("has_saved_gps", true)
            .putFloat("gps_lat", lat.toFloat())
            .putFloat("gps_lon", lon.toFloat())
            .apply()

        _useGps.value = true
        _gpsCoordinates.value = Pair(lat, lon)

        if (isSignificantMovement || _uiState.value !is PrayerUiState.Success) {
            Log.d("PrayerViewModel", "RECALCULATE_TRIGGERED: Significant movement or initial GPS lock: ($lat, $lon)")
            loadTimings()
        } else {
            Log.d("PrayerViewModel", "RECALCULATE_SKIPPED: Minor GPS jitter within accuracy threshold ($accuracyMeters m)")
        }
    }

    fun hasSavedGps(): Boolean {
        return prefs.getBoolean("has_saved_gps", false)
    }

    fun disableGps() {
        prefs.edit().putBoolean("use_gps", false).apply()
        _useGps.value = false
        _gpsCoordinates.value = null
        loadTimings()
    }

    fun updateIqamahDuration(prayerName: String, minutes: Int) {
        _iqamahDurations.value = _iqamahDurations.value.toMutableMap().apply {
            put(prayerName, minutes)
        }
        prefs.edit().putInt("iqamah_$prayerName", minutes).apply()
        val currentCityName = if (_useGps.value) {
            _activeLocationName.value ?: "موقع GPS تلقائي"
        } else {
            _selectedCity.value.nameAr
        }
        updateStateWithTime(System.currentTimeMillis(), currentCityName)
        try {
            PrayerAlarmScheduler.scheduleAll(context)
        } catch (e: Exception) {
            Log.e("PrayerViewModel", "Error scheduling prayer alarms on iqamah change", e)
        }
        notifyPrayerWidgets()
    }

    fun updateAdhanAdjustment(prayerName: String, minutes: Int) {
        val updated = _adhanAdjustments.value.toMutableMap()
        updated[prayerName] = minutes
        _adhanAdjustments.value = updated
        prefs.edit().putInt("adhan_adj_$prayerName", minutes).apply()
        val currentCityName = if (_useGps.value) {
            _activeLocationName.value ?: "موقع GPS تلقائي"
        } else {
            _selectedCity.value.nameAr
        }
        updateStateWithTime(System.currentTimeMillis(), currentCityName)
        try {
            PrayerAlarmScheduler.scheduleAll(context)
        } catch (e: Exception) {
            Log.e("PrayerViewModel", "Error scheduling prayer alarms on adhan adjustment change", e)
        }
        notifyPrayerWidgets()
    }

    fun resetAdhanAdjustments() {
        val defaultAdj = mapOf(
            "الفجر" to 0,
            "الشروق" to 0,
            "الظهر" to 0,
            "العصر" to 0,
            "المغرب" to 0,
            "العشاء" to 0
        )
        _adhanAdjustments.value = defaultAdj
        val editor = prefs.edit()
        defaultAdj.keys.forEach { editor.putInt("adhan_adj_$it", 0) }
        editor.apply()
        val currentCityName = if (_useGps.value) {
            _activeLocationName.value ?: "موقع GPS تلقائي"
        } else {
            _selectedCity.value.nameAr
        }
        updateStateWithTime(System.currentTimeMillis(), currentCityName)
        try {
            PrayerAlarmScheduler.scheduleAll(context)
        } catch (e: Exception) {
            Log.e("PrayerViewModel", "Error scheduling prayer alarms on reset adjustments", e)
        }
        notifyPrayerWidgets()
    }

    fun updateCalculationMethod(methodId: Int) {
        prefs.edit().putInt("pref_calculation_method", methodId).apply()
        loadTimings()
    }

    fun updateAsrMadhhab(madhhab: Int) {
        prefs.edit().putInt("pref_asr_madhhab", madhhab).apply()
        loadTimings()
    }

    fun getCurrentCalculationMethod(): Int = prefs.getInt("pref_calculation_method", -1)
    fun getCurrentAsrMadhhab(): Int = prefs.getInt("pref_asr_madhhab", -1)

    fun refresh() {
        loadTimings(forceWeatherRefresh = true)
    }

    fun refreshWeather(forceRefresh: Boolean = true) {
        val lat = if (currentActiveLatitude != 0.0) {
            currentActiveLatitude
        } else {
            prefs.getFloat("active_lat", _selectedCity.value.latitude.toFloat()).toDouble()
        }
        val lon = if (currentActiveLongitude != 0.0) {
            currentActiveLongitude
        } else {
            prefs.getFloat("active_lon", _selectedCity.value.longitude.toFloat()).toDouble()
        }
        refreshWeatherAsync(lat, lon, forceRefresh = forceRefresh)
    }

    private fun refreshWeatherAsync(latitude: Double, longitude: Double, forceRefresh: Boolean = false) {
        if (!forceRefresh && weatherJob?.isActive == true) return
        weatherJob?.cancel()
        weatherJob = viewModelScope.launch {
            _isWeatherLoading.value = true
            try {
                var info = WeatherRepository.getWeather(
                    context = context,
                    latitude = latitude,
                    longitude = longitude,
                    forceRefresh = forceRefresh
                )
                if (info == null) {
                    // One quick automatic retry in case network/Wi-Fi finished associating after launch
                    delay(2500L)
                    info = WeatherRepository.getWeather(
                        context = context,
                        latitude = latitude,
                        longitude = longitude,
                        forceRefresh = true
                    )
                }
                if (info != null) {
                    val changed = _weatherState.value?.temperatureC != info.temperatureC ||
                        _weatherState.value?.weatherCode != info.weatherCode
                    _weatherState.value = info
                    if (changed) {
                        notifyPrayerWidgets()
                    }
                }
            } finally {
                _isWeatherLoading.value = false
            }
        }
    }

    private fun loadTimings(forceWeatherRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.value = PrayerUiState.Loading
            try {
                val cal = Calendar.getInstance()

                val (latitude, longitude, countryCode, cityNameAr, cityNameEn, countryNameEn) = if (_useGps.value) {
                    val lat = prefs.getFloat("gps_lat", 0f).toDouble()
                    val lon = prefs.getFloat("gps_lon", 0f).toDouble()

                    if (lat == 0.0 && lon == 0.0) {
                        // Fallback to selected city if GPS values are zero
                        val city = _selectedCity.value
                        Tuple6(city.latitude, city.longitude, city.countryCode, city.nameAr, city.nameEn, city.countryEn)
                    } else {
                        // Dynamic Geocoding & Timezone resolution for GPS
                        val meta = timezoneResolver.resolveLocationMetadata(lat, lon)
                        val nameAr = if (!meta.locality.isNullOrBlank()) {
                            "${meta.locality}${if (!meta.countryName.isNullOrBlank()) "، " + meta.countryName else ""}"
                        } else {
                            "موقع GPS تلقائي"
                        }
                        _activeLocationName.value = nameAr
                        prefs.edit().putString("gps_location_name", nameAr).apply()
                        Tuple6(lat, lon, meta.countryCode, nameAr, "GPS Location", meta.countryName ?: "GPS")
                    }
                } else {
                    val city = _selectedCity.value
                    Tuple6(city.latitude, city.longitude, city.countryCode, city.nameAr, city.nameEn, city.countryEn)
                }

                // Resolve dynamic timezone and calculation profile
                val meta = timezoneResolver.resolveLocationMetadata(latitude, longitude)
                val profile = profileResolver.resolveProfile(countryCode ?: meta.countryCode, latitude, longitude)

                currentActiveLatitude = latitude
                currentActiveLongitude = longitude
                currentTrueQiblaBearing = QiblaEngine.calculateTrueQiblaBearing(latitude, longitude)
                currentMethodName = profile.methodName
                currentTimezoneName = meta.resolvedTimezoneId

                val timings = repository.getPrayerTimes(
                    calendar = cal,
                    latitude = latitude,
                    longitude = longitude,
                    timezoneId = meta.resolvedTimezoneId,
                    timezoneOffsetHours = meta.resolvedUtcOffsetHours,
                    profile = profile,
                    displayCityName = cityNameEn,
                    displayCountryName = countryNameEn
                )

                cachedTimings = timings
                lastLoadedDayOfYear = cal.get(Calendar.DAY_OF_YEAR)

                // Persist active calculation coordinates for background alarms
                prefs.edit()
                    .putFloat("active_lat", latitude.toFloat())
                    .putFloat("active_lon", longitude.toFloat())
                    .putString("active_tz", meta.resolvedTimezoneId)
                    .putString("active_country", countryCode ?: meta.countryCode ?: "YE")
                    .apply()

                // Reschedule exact background prayer alarms & smart Azkar reminders
                try {
                    PrayerAlarmScheduler.scheduleAll(context)
                    SmartAzkarReminderScheduler.scheduleNext(context)
                } catch (e: Exception) {
                    Log.e("PrayerViewModel", "Failed to schedule background prayer alarms", e)
                }

                // Persist active city label for Home Screen Prayer Widget
                prefs.edit().putString("active_city_name_ar", cityNameAr).apply()

                updateStateWithTime(System.currentTimeMillis(), cityNameAr)
                refreshWeatherAsync(latitude, longitude, forceRefresh = forceWeatherRefresh)
                notifyPrayerWidgets()
            } catch (e: Exception) {
                Log.e("PrayerViewModel", "Error loading prayer times", e)
                _uiState.value = PrayerUiState.Error("فشل تحميل المواقيت: ${e.localizedMessage}")
            }
        }
    }

    private fun notifyPrayerWidgets() {
        try {
            val intent = android.content.Intent("com.example.widget.ACTION_PRAYER_SYNC").apply {
                setPackage(context.packageName)
            }
            context.sendBroadcast(intent)
        } catch (_: Exception) {
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                val cal = Calendar.getInstance()

                // Automatic midnight reload when day boundary flips
                if (cachedTimings != null && cal.get(Calendar.DAY_OF_YEAR) != lastLoadedDayOfYear) {
                    Log.d("PrayerViewModel", "DATE_BOUNDARY_CHANGED: New day detected, recalculating prayer times.")
                    loadTimings()
                } else {
                    val currentCityName = if (_useGps.value) {
                        _activeLocationName.value ?: "موقع GPS تلقائي"
                    } else {
                        _selectedCity.value.nameAr
                    }
                    updateStateWithTime(now, currentCityName)
                }
                delay(1000)
            }
        }
    }

    private fun updateStateWithTime(currentTimeMillis: Long, cityNameAr: String) {
        val rawTimings = cachedTimings ?: return
        val adjustedTimings = applyAdjustments(rawTimings, _adhanAdjustments.value)

        val cityTz = if (currentTimezoneName.isNotBlank()) TimeZone.getTimeZone(currentTimezoneName) else TimeZone.getDefault()
        val timeFormat = SimpleDateFormat("hh:mm:ss a", Locale.forLanguageTag("ar")).apply {
            timeZone = cityTz
        }
        val currentTimeStr = timeFormat.format(Date(currentTimeMillis))

        val countdown = CountdownManager.calculateCountdownState(
            currentTimeMillis = currentTimeMillis,
            timings = adjustedTimings,
            iqamahMinutesMap = _iqamahDurations.value,
            timezoneId = currentTimezoneName
        )

        _uiState.value = PrayerUiState.Success(
            timings = adjustedTimings,
            countdownState = countdown,
            currentTime = currentTimeStr,
            selectedCityNameAr = cityNameAr,
            isOfflineMode = rawTimings.isFromCache,
            latitude = currentActiveLatitude,
            longitude = currentActiveLongitude,
            trueQiblaBearing = currentTrueQiblaBearing,
            calculationMethodName = currentMethodName,
            timezoneDisplayName = currentTimezoneName
        )

        // Automatically trigger Turkish Adhan and Iqamah when exact time arrives
        checkAudioTriggers(currentTimeMillis, adjustedTimings)
    }

    private fun applyAdjustments(timings: CachedPrayerTimes, adjustments: Map<String, Int>): CachedPrayerTimes {
        return timings.copy(
            fajr = adjustPrayerTime(timings.fajr, adjustments["الفجر"] ?: 0),
            sunrise = adjustPrayerTime(timings.sunrise, adjustments["الشروق"] ?: 0),
            dhuhr = adjustPrayerTime(timings.dhuhr, adjustments["الظهر"] ?: 0),
            asr = adjustPrayerTime(timings.asr, adjustments["العصر"] ?: 0),
            maghrib = adjustPrayerTime(timings.maghrib, adjustments["المغرب"] ?: 0),
            isha = adjustPrayerTime(timings.isha, adjustments["العشاء"] ?: 0)
        )
    }

    private fun adjustPrayerTime(timeStr: String, offsetMinutes: Int): String {
        if (offsetMinutes == 0 || !timeStr.contains(":")) return timeStr
        return try {
            val parts = timeStr.trim().split(":")
            val hours = parts[0].toInt()
            val minutes = parts[1].toInt()
            val totalMinutes = (hours * 60 + minutes + offsetMinutes + 1440) % 1440
            val newH = totalMinutes / 60
            val newM = totalMinutes % 60
            String.format(Locale.US, "%02d:%02d", newH, newM)
        } catch (e: Exception) {
            timeStr
        }
    }

    private fun loadAdhanAdjustments(): Map<String, Int> {
        return mapOf(
            "الفجر" to prefs.getInt("adhan_adj_الفجر", 0),
            "الشروق" to prefs.getInt("adhan_adj_الشروق", 0),
            "الظهر" to prefs.getInt("adhan_adj_الظهر", 0),
            "العصر" to prefs.getInt("adhan_adj_العصر", 0),
            "المغرب" to prefs.getInt("adhan_adj_المغرب", 0),
            "العشاء" to prefs.getInt("adhan_adj_العشاء", 0)
        )
    }

    private fun loadSelectedCity(): CityInfo {
        val nameEn = prefs.getString("city_en", "Aden") ?: "Aden"
        val found = allCities.find { it.nameEn == nameEn }
        return found ?: allCities[0]
    }

    private fun loadSelectedCountry(): CountryInfo {
        val city = _selectedCity.value
        return countries.find { it.countryCode == city.countryCode } ?: countries[0]
    }

    private fun saveSelectedCity(city: CityInfo) {
        prefs.edit().putString("city_en", city.nameEn).apply()
        val country = countries.find { it.countryCode == city.countryCode }
        if (country != null) {
            _selectedCountry.value = country
        }
    }

    private fun loadIqamahDurations(): Map<String, Int> {
        return mapOf(
            "الفجر" to prefs.getInt("iqamah_الفجر", 20),
            "الظهر" to prefs.getInt("iqamah_الظهر", 15),
            "العصر" to prefs.getInt("iqamah_العصر", 15),
            "المغرب" to prefs.getInt("iqamah_المغرب", 10),
            "العشاء" to prefs.getInt("iqamah_العشاء", 15)
        )
    }

    /**
     * Checks if current time hits exact Adhan or Iqamah moments.
     * Fires automatically and exactly ONCE per prayer ("ولا يتكرر مره واحده فقط").
     */
    private fun checkAudioTriggers(currentTimeMillis: Long, timings: CachedPrayerTimes) {
        val cityTz = if (currentTimezoneName.isNotBlank()) TimeZone.getTimeZone(currentTimezoneName) else TimeZone.getDefault()
        val nowCal = Calendar.getInstance(cityTz).apply { timeInMillis = currentTimeMillis }
        val datePrefix = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = cityTz }.format(nowCal.time)
        val format = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { timeZone = cityTz }

        val prayersToCheck = listOf(
            "الفجر" to timings.fajr,
            "الظهر" to timings.dhuhr,
            "العصر" to timings.asr,
            "المغرب" to timings.maghrib,
            "العشاء" to timings.isha
        )

        for ((name, timeStr) in prayersToCheck) {
            val safeTime = timeStr.replace("٠", "0").replace("١", "1")
                .replace("٢", "2").replace("٣", "3").replace("٤", "4")
                .replace("٥", "5").replace("٦", "6").replace("٧", "7")
                .replace("٨", "8").replace("٩", "9").trim()

            val prayerDate = try {
                format.parse("$datePrefix $safeTime")
            } catch (e: Exception) {
                null
            } ?: continue

            val adhanTimeMs = prayerDate.time

            // 1. Auto Turkish Adhan trigger (fires within 60s window, exactly once)
            if (_autoTurkishAdhanEnabled.value) {
                if (currentTimeMillis >= adhanTimeMs && currentTimeMillis < adhanTimeMs + 60_000L) {
                    val adhanKey = "$datePrefix-$name-adhan"
                    if (lastTriggeredAdhanKey != adhanKey) {
                        lastTriggeredAdhanKey = adhanKey
                        prefs.edit().putString("last_triggered_adhan_key", adhanKey).apply()
                        Log.d("PrayerViewModel", "AUTO_ADHAN_TRIGGERED: $name on $datePrefix")
                        prayerAudioManager.playAdhan(name)
                    }
                }
            }

            // 2. Auto Iqamah trigger (fires when adhanTimeMs + iqamahMinutes is reached, exactly once)
            if (_autoIqamahEnabled.value) {
                val iqamahDurationMs = (_iqamahDurations.value[name] ?: 15) * 60 * 1000L
                val iqamahTimeMs = adhanTimeMs + iqamahDurationMs
                if (currentTimeMillis >= iqamahTimeMs && currentTimeMillis < iqamahTimeMs + 60_000L) {
                    val iqamahKey = "$datePrefix-$name-iqamah"
                    if (lastTriggeredIqamahKey != iqamahKey) {
                        lastTriggeredIqamahKey = iqamahKey
                        prefs.edit().putString("last_triggered_iqamah_key", iqamahKey).apply()
                        Log.d("PrayerViewModel", "AUTO_IQAMAH_TRIGGERED: $name on $datePrefix")
                        prayerAudioManager.playIqamah(name)
                    }
                }
            }
        }
    }

    fun toggleAutoTurkishAdhan(enabled: Boolean) {
        prefs.edit().putBoolean("auto_turkish_adhan_enabled", enabled).apply()
        _autoTurkishAdhanEnabled.value = enabled
        com.example.model.SettingsManager.getInstance(context).setAutoTurkishAdhanEnabled(enabled)
        try {
            PrayerAlarmScheduler.scheduleAll(context)
        } catch (e: Exception) {
            Log.e("PrayerViewModel", "Error scheduling prayer alarms on toggle Adhan", e)
        }
    }

    fun toggleAutoIqamah(enabled: Boolean) {
        prefs.edit().putBoolean("auto_iqamah_enabled", enabled).apply()
        _autoIqamahEnabled.value = enabled
        com.example.model.SettingsManager.getInstance(context).setAutoIqamahEnabled(enabled)
        try {
            PrayerAlarmScheduler.scheduleAll(context)
        } catch (e: Exception) {
            Log.e("PrayerViewModel", "Error scheduling prayer alarms on toggle Iqamah", e)
        }
    }

    fun playAdhanPreview(prayerName: String = "الفجر") {
        prayerAudioManager.playAdhan(prayerName)
    }

    fun playTurkishAdhanPreview(prayerName: String = "الفجر") {
        playAdhanPreview(prayerName)
    }

    fun playIqamahPreview(prayerName: String = "الفجر") {
        prayerAudioManager.playIqamah(prayerName)
    }

    fun stopAudio() {
        prayerAudioManager.stopAudio()
    }

    override fun onCleared() {
        super.onCleared()
        tickerJob?.cancel()
    }

    private data class Tuple6<A, B, C, D, E, F>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E,
        val sixth: F
    )
}
