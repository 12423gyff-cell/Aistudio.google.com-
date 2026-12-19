package com.example.prayer

sealed class PrayerUiState {
    object Loading : PrayerUiState()
    data class Success(
        val timings: CachedPrayerTimes,
        val countdownState: CountdownState,
        val currentTime: String,
        val selectedCityNameAr: String,
        val isOfflineMode: Boolean = false,
        val latitude: Double = 0.0,
        val longitude: Double = 0.0,
        val trueQiblaBearing: Double = 0.0,
        val calculationMethodName: String = "",
        val timezoneDisplayName: String = ""
    ) : PrayerUiState()
    data class Error(val message: String) : PrayerUiState()
}
