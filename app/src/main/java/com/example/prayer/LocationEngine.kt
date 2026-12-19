package com.example.prayer

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.*

class LocationEngine(private val context: Context) {
    private val fusedClient: FusedLocationProviderClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }
    private val policy = LocationQualityPolicy()

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    /**
     * Obtains last known location from Fused Location Provider or fallback LocationManager.
     * Evaluates against LocationQualityPolicy.
     */
    @SuppressLint("MissingPermission")
    suspend fun getLastKnownLocation(): ValidatedLocation? = withContext(Dispatchers.IO) {
        if (!hasLocationPermission()) return@withContext null

        try {
            val fusedLocation = suspendCancellableCoroutine<Location?> { cont ->
                fusedClient.lastLocation
                    .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            }

            if (fusedLocation != null) {
                val validated = ValidatedLocation.evaluate(
                    latitude = fusedLocation.latitude,
                    longitude = fusedLocation.longitude,
                    accuracy = fusedLocation.accuracy,
                    timestamp = fusedLocation.time,
                    provider = fusedLocation.provider ?: "fused",
                    policy = policy
                )
                if (validated.confidence != LocationConfidence.INVALID) {
                    Log.d("LocationEngine", "Obtained last known location from FusedClient: ${validated.latitude}, ${validated.longitude} (confidence=${validated.confidence})")
                    return@withContext validated
                }
            }
        } catch (e: Exception) {
            Log.w("LocationEngine", "FusedLocationProvider failed for lastLocation", e)
        }

        // Fallback to LocationManager
        try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (lm != null) {
                var bestLoc: Location? = null
                val providers = lm.getProviders(true)
                for (p in providers) {
                    val l = lm.getLastKnownLocation(p) ?: continue
                    if (bestLoc == null || l.accuracy < bestLoc.accuracy) {
                        bestLoc = l
                    }
                }
                if (bestLoc != null) {
                    val validated = ValidatedLocation.evaluate(
                        latitude = bestLoc.latitude,
                        longitude = bestLoc.longitude,
                        accuracy = bestLoc.accuracy,
                        timestamp = bestLoc.time,
                        provider = bestLoc.provider ?: "system_lm",
                        policy = policy
                    )
                    if (validated.confidence != LocationConfidence.INVALID) {
                        return@withContext validated
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("LocationEngine", "LocationManager lastLocation error", e)
        }

        return@withContext null
    }

    /**
     * Requests a fresh one-shot current location using FusedLocationProviderClient.
     */
    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): ValidatedLocation? = withContext(Dispatchers.IO) {
        if (!hasLocationPermission()) return@withContext null

        try {
            val cts = CancellationTokenSource()
            val freshLocation = suspendCancellableCoroutine<Location?> { cont ->
                fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                
                cont.invokeOnCancellation {
                    cts.cancel()
                }
            }

            if (freshLocation != null) {
                val validated = ValidatedLocation.evaluate(
                    latitude = freshLocation.latitude,
                    longitude = freshLocation.longitude,
                    accuracy = freshLocation.accuracy,
                    timestamp = freshLocation.time,
                    provider = freshLocation.provider ?: "fused_current",
                    policy = policy
                )
                if (validated.confidence != LocationConfidence.INVALID) {
                    Log.d("LocationEngine", "LOCATION_CHANGED: Fresh location acquired: ${validated.latitude}, ${validated.longitude}, accuracy=${validated.accuracy}m")
                    return@withContext validated
                } else {
                    Log.w("LocationEngine", "LOCATION_REJECTED: Fresh location failed validation")
                }
            }
        } catch (e: Exception) {
            Log.e("LocationEngine", "FusedLocation getCurrentLocation failed", e)
        }

        // Fallback to getLastKnownLocation if fresh fails
        return@withContext getLastKnownLocation()
    }

    companion object {
        /**
         * Calculates great-circle distance between two points in meters using Haversine formula.
         */
        fun calculateDistanceMeters(
            lat1: Double, lon1: Double,
            lat2: Double, lon2: Double
        ): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val rLat1 = Math.toRadians(lat1)
            val rLat2 = Math.toRadians(lat2)

            val a = sin(dLat / 2.0).pow(2.0) +
                    sin(dLon / 2.0).pow(2.0) * cos(rLat1) * cos(rLat2)
            val c = 2.0 * asin(sqrt(a))
            val earthRadiusMeters = 6371000.0
            return earthRadiusMeters * c
        }

        /**
         * Determines if movement between old and new location exceeds movementThreshold,
         * accounting for GPS jitter and accuracy.
         */
        fun isSignificantMovement(
            oldLat: Double, oldLon: Double,
            newLat: Double, newLon: Double,
            newAccuracyMeters: Float = 0f,
            policy: LocationQualityPolicy = LocationQualityPolicy()
        ): Boolean {
            val distance = calculateDistanceMeters(oldLat, oldLon, newLat, newLon)
            // Effective threshold is max of movement threshold or GPS accuracy radius to prevent jitter triggers
            val effectiveThreshold = max(policy.movementThresholdMeters, newAccuracyMeters.toDouble() * 2.0)
            val isSignificant = distance >= effectiveThreshold
            if (isSignificant) {
                Log.d("LocationEngine", "LOCATION_CHANGED: Meaningful movement detected: distance=$distance m (threshold=$effectiveThreshold m)")
            }
            return isSignificant
        }
    }
}
