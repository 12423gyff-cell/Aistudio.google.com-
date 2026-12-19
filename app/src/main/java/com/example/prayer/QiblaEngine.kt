package com.example.prayer

import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.Qibla

object QiblaEngine {
    // Holy Kaaba Coordinates (Makkah Al-Mukarramah)
    const val KAABA_LATITUDE = 21.4225241
    const val KAABA_LONGITUDE = 39.8261818

    /**
     * Calculates high-precision great-circle Qibla bearing via Batoul Apps Adhan Kotlin (adhan2).
     * Returns true bearing normalized to [0.0, 360.0) degrees clockwise from True North.
     */
    fun calculateTrueQiblaBearing(userLatitude: Double, userLongitude: Double): Double {
        val direction = Qibla(Coordinates(userLatitude, userLongitude)).direction
        return normalizeDegrees(direction)
    }

    /**
     * Normalizes an angle in degrees to [0.0, 360.0).
     */
    fun normalizeDegrees(deg: Double): Double {
        var d = deg % 360.0
        if (d < 0.0) d += 360.0
        return d
    }

    fun normalizeDegrees(deg: Float): Float {
        var d = deg % 360f
        if (d < 0f) d += 360f
        return d
    }

    /**
     * Computes the relative needle angle towards Qibla on the compass dial.
     */
    fun calculateRelativeQiblaDirection(trueQiblaBearing: Double, trueDeviceHeading: Float): Float {
        val diff = (trueQiblaBearing - trueDeviceHeading).toFloat()
        return normalizeDegrees(diff)
    }
}
