package com.example.prayer

import android.util.Log

enum class DiagnosticIssueType {
    NONE,
    LOCATION_UNAVAILABLE,
    LOCATION_LOW_ACCURACY,
    LOCATION_STALE,
    TIMEZONE_MISMATCH,
    CALCULATION_METHOD_MISMATCH,
    PROVIDER_DISCREPANCY,
    COMPASS_SENSOR_UNAVAILABLE,
    COMPASS_SENSOR_UNRELIABLE,
    DATE_BOUNDARY_CHANGE
}

data class DiagnosticReport(
    val issueType: DiagnosticIssueType,
    val description: String,
    val suggestedAction: String,
    val timestamp: Long = System.currentTimeMillis()
)

object PrayerDiagnosticLayer {
    fun diagnoseLocation(validatedLocation: ValidatedLocation?): DiagnosticReport {
        if (validatedLocation == null) {
            return DiagnosticReport(
                issueType = DiagnosticIssueType.LOCATION_UNAVAILABLE,
                description = "Location could not be determined. Device location services may be off or permissions lacking.",
                suggestedAction = "Check GPS settings or use city fallback."
            )
        }

        return when (validatedLocation.confidence) {
            LocationConfidence.INVALID -> DiagnosticReport(
                issueType = DiagnosticIssueType.LOCATION_UNAVAILABLE,
                description = "Coordinates are invalid or zero.",
                suggestedAction = "Discard coordinates."
            )
            LocationConfidence.STALE -> DiagnosticReport(
                issueType = DiagnosticIssueType.LOCATION_STALE,
                description = "Location is older than freshness threshold.",
                suggestedAction = "Request fresh one-shot location when possible."
            )
            LocationConfidence.LOW_ACCURACY -> DiagnosticReport(
                issueType = DiagnosticIssueType.LOCATION_LOW_ACCURACY,
                description = "Accuracy radius is wide (${validatedLocation.accuracy}m).",
                suggestedAction = "Apply wider movement threshold before recalculating."
            )
            LocationConfidence.VALID -> DiagnosticReport(
                issueType = DiagnosticIssueType.NONE,
                description = "Location is fresh and precise (${validatedLocation.accuracy}m).",
                suggestedAction = "Proceed with calculation."
            )
        }
    }

    fun diagnoseCompass(isSensorAvailable: Boolean, quality: CompassQuality): DiagnosticReport {
        if (!isSensorAvailable) {
            return DiagnosticReport(
                issueType = DiagnosticIssueType.COMPASS_SENSOR_UNAVAILABLE,
                description = "Rotation vector and magnetic sensors are unavailable on this device.",
                suggestedAction = "Display static Qibla bearing direction."
            )
        }

        return when (quality) {
            CompassQuality.UNRELIABLE, CompassQuality.LOW -> DiagnosticReport(
                issueType = DiagnosticIssueType.COMPASS_SENSOR_UNRELIABLE,
                description = "Compass sensor precision is degraded by magnetic interference.",
                suggestedAction = "Calibrate compass by moving device in figure-8 pattern."
            )
            CompassQuality.MEDIUM, CompassQuality.HIGH -> DiagnosticReport(
                issueType = DiagnosticIssueType.NONE,
                description = "Compass calibration is reliable ($quality).",
                suggestedAction = "Normal operation."
            )
        }
    }
}
