package com.example.prayer

import android.util.Log

enum class LocationConfidence {
    VALID,
    LOW_ACCURACY,
    STALE,
    INVALID
}

data class LocationQualityPolicy(
    val minAcceptableAccuracyMeters: Float = 200f, // Beyond 200m is considered LOW_ACCURACY
    val maxLocationAgeMillis: Long = 24 * 60 * 60 * 1000L, // 24 hours max age for cache fallback
    val freshLocationAgeMillis: Long = 30 * 60 * 1000L, // 30 minutes for fresh
    val movementThresholdMeters: Double = 15000.0, // 15 km threshold for meaningful movement recalculation
    val significantLocationThresholdMeters: Double = 50000.0 // 50 km significant jump
)

data class ValidatedLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float,
    val timestamp: Long,
    val provider: String,
    val confidence: LocationConfidence,
    val isGpsDerived: Boolean
) {
    companion object {
        fun evaluate(
            latitude: Double,
            longitude: Double,
            accuracy: Float,
            timestamp: Long,
            provider: String,
            policy: LocationQualityPolicy = LocationQualityPolicy(),
            isGpsDerived: Boolean = true
        ): ValidatedLocation {
            // Coordinate bounds check
            if (latitude < -90.0 || latitude > 90.0 || longitude < -180.0 || longitude > 180.0 || (latitude == 0.0 && longitude == 0.0)) {
                Log.w("LocationEngine", "LOCATION_REJECTED: Coordinates ($latitude, $longitude) are out of bounds or Null Island")
                return ValidatedLocation(latitude, longitude, accuracy, timestamp, provider, LocationConfidence.INVALID, isGpsDerived)
            }

            val now = System.currentTimeMillis()
            val age = if (timestamp > 0) now - timestamp else 0L

            val confidence = when {
                age > policy.maxLocationAgeMillis -> {
                    Log.d("LocationEngine", "LOCATION_CONFIDENCE_CHANGED: Location is STALE (age=$age ms)")
                    LocationConfidence.STALE
                }
                accuracy > policy.minAcceptableAccuracyMeters -> {
                    Log.d("LocationEngine", "LOCATION_CONFIDENCE_CHANGED: Location has LOW_ACCURACY (accuracy=$accuracy m)")
                    LocationConfidence.LOW_ACCURACY
                }
                else -> {
                    LocationConfidence.VALID
                }
            }

            return ValidatedLocation(latitude, longitude, accuracy, timestamp, provider, confidence, isGpsDerived)
        }
    }
}
