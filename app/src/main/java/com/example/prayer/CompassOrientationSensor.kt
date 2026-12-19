package com.example.prayer

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.util.Log
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

enum class CompassQuality {
    HIGH,
    MEDIUM,
    LOW,
    UNRELIABLE
}

data class CompassOrientationState(
    val trueHeading: Float = 0f,
    val magneticHeading: Float = 0f,
    val magneticDeclination: Float = 0f,
    val hasValidDeclination: Boolean = false,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val isLevel: Boolean = true,
    val quality: CompassQuality = CompassQuality.MEDIUM,
    val isSensorAvailable: Boolean = true
)

/**
 * Pure-Kotlin circular angle & sensor smoothing math (zero Android deps for direct JVM testing).
 */
object CompassMath {
    /**
     * Shortest signed angular difference from [currentDeg] to [targetDeg] in [-180, 180].
     * Positive means turn clockwise (right); negative means turn counter-clockwise (left).
     */
    fun shortestSignedDeltaDegrees(targetDeg: Double, currentDeg: Double): Float {
        var diff = ((targetDeg - currentDeg) % 360.0).toFloat()
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    /**
     * Circular exponential moving average using unit vector interpolation (sin/cos)
     * so heading smoothly wraps across 359° <-> 0° with zero jumping or spin artifacts.
     */
    fun circularLowPassFilter(prevDeg: Float, targetDeg: Float, alpha: Float): Float {
        val a = alpha.coerceIn(0f, 1f)
        val prevRad = prevDeg * PI / 180.0
        val nextRad = targetDeg * PI / 180.0
        val x = (1.0 - a) * cos(prevRad) + a * cos(nextRad)
        val y = (1.0 - a) * sin(prevRad) + a * sin(nextRad)
        val blendedDeg = Math.toDegrees(atan2(y, x)).toFloat()
        return QiblaEngine.normalizeDegrees(blendedDeg)
    }

    /**
     * Standard low-pass smoothing for 3-axis accelerometer / magnetometer readings.
     */
    fun lowPassVector(prev: FloatArray, next: FloatArray, alpha: Float, out: FloatArray = prev): FloatArray {
        val a = alpha.coerceIn(0f, 1f)
        for (i in 0 until minOf(prev.size, next.size, out.size)) {
            out[i] = prev[i] + a * (next[i] - prev[i])
        }
        return out
    }

    /**
     * Returns true when the phone is held sufficiently flat for peak magnetic compass accuracy.
     */
    fun isLevelForCompass(pitchDeg: Float, rollDeg: Float, maxTiltDeg: Float = 22f): Boolean {
        return abs(pitchDeg) <= maxTiltDeg && abs(rollDeg) <= maxTiltDeg
    }
}

@Composable
fun rememberCompassOrientation(
    context: Context,
    latitude: Double? = null,
    longitude: Double? = null,
    altitudeMeters: Double = 0.0
): State<CompassOrientationState> {
    val compassState = remember { mutableStateOf(CompassOrientationState()) }

    DisposableEffect(context, latitude, longitude) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        if (sensorManager == null) {
            compassState.value = compassState.value.copy(
                isSensorAvailable = false,
                quality = CompassQuality.UNRELIABLE
            )
            return@DisposableEffect onDispose {}
        }

        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magneticSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magneticSensor == null)) {
            compassState.value = compassState.value.copy(
                isSensorAvailable = false,
                quality = CompassQuality.UNRELIABLE
            )
            return@DisposableEffect onDispose {}
        }

        val hasCoords = latitude != null && longitude != null &&
            !(latitude == 0.0 && longitude == 0.0) &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0

        val declination = if (hasCoords) {
            try {
                GeomagneticField(
                    latitude!!.toFloat(),
                    longitude!!.toFloat(),
                    altitudeMeters.toFloat(),
                    System.currentTimeMillis()
                ).declination
            } catch (_: Exception) {
                0f
            }
        } else {
            0f
        }

        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

        var hasRotationVector = false
        var currentQuality = CompassQuality.MEDIUM
        var hasHeadingSeed = false
        var smoothedMagneticHeading = 0f
        var smoothedPitch = 0f
        var smoothedRoll = 0f

        val listener = object : SensorEventListener {
            val rotationMatrix = FloatArray(9)
            val remappedMatrix = FloatArray(9)
            val orientationValues = FloatArray(3)
            val truncatedVector = FloatArray(4)
            val accelerometerReading = FloatArray(3)
            val magnetometerReading = FloatArray(3)
            var hasAccel = false
            var hasMag = false
            var lastUpdate = 0L

            override fun onSensorChanged(event: SensorEvent) {
                val now = System.currentTimeMillis()
                // Feed raw fallback sensors continuously so low-pass filter stays responsive
                if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    if (!hasAccel) {
                        System.arraycopy(event.values, 0, accelerometerReading, 0, 3)
                        hasAccel = true
                    } else {
                        CompassMath.lowPassVector(accelerometerReading, event.values, 0.16f)
                    }
                } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    if (!hasMag) {
                        System.arraycopy(event.values, 0, magnetometerReading, 0, 3)
                        hasMag = true
                    } else {
                        CompassMath.lowPassVector(magnetometerReading, event.values, 0.16f)
                    }
                }

                if (now - lastUpdate < 24) return
                lastUpdate = now

                var rotationSuccess = false
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    val vec = if (event.values.size > 4) {
                        // Safe truncation prevents OEM IllegalArgumentException on >4-element vectors
                        System.arraycopy(event.values, 0, truncatedVector, 0, 4)
                        truncatedVector
                    } else {
                        event.values
                    }
                    try {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, vec)
                        rotationSuccess = true
                        hasRotationVector = true
                    } catch (_: IllegalArgumentException) {
                        rotationSuccess = false
                    }
                } else if (!hasRotationVector && hasAccel && hasMag) {
                    rotationSuccess = SensorManager.getRotationMatrix(
                        rotationMatrix,
                        null,
                        accelerometerReading,
                        magnetometerReading
                    )
                }

                if (!rotationSuccess) return

                // First inspect un-remapped pitch/roll for level bubble & upright compensation
                val baseOrientation = FloatArray(3)
                SensorManager.getOrientation(rotationMatrix, baseOrientation)
                val rawPitchDeg = Math.toDegrees(baseOrientation[1].toDouble()).toFloat()
                val rawRollDeg = Math.toDegrees(baseOrientation[2].toDouble()).toFloat()

                val rotation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    try {
                        context.display?.rotation ?: Surface.ROTATION_0
                    } catch (_: Exception) {
                        Surface.ROTATION_0
                    }
                } else {
                    @Suppress("DEPRECATION")
                    windowManager?.defaultDisplay?.rotation ?: Surface.ROTATION_0
                }

                val isHeldUpright = abs(rawPitchDeg) > 55f
                val (axisX, axisY) = when (rotation) {
                    Surface.ROTATION_90 -> SensorManager.AXIS_Y to if (isHeldUpright) SensorManager.AXIS_Z else SensorManager.AXIS_MINUS_X
                    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to if (isHeldUpright) SensorManager.AXIS_MINUS_Z else SensorManager.AXIS_MINUS_Y
                    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to if (isHeldUpright) SensorManager.AXIS_Z else SensorManager.AXIS_X
                    else -> SensorManager.AXIS_X to if (isHeldUpright) SensorManager.AXIS_Z else SensorManager.AXIS_Y
                }

                SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
                SensorManager.getOrientation(remappedMatrix, orientationValues)

                val rawAzimuthDeg = Math.toDegrees(orientationValues[0].toDouble()).toFloat()
                val rawMagneticHeading = QiblaEngine.normalizeDegrees(rawAzimuthDeg)

                if (!hasHeadingSeed) {
                    smoothedMagneticHeading = rawMagneticHeading
                    smoothedPitch = rawPitchDeg
                    smoothedRoll = rawRollDeg
                    hasHeadingSeed = true
                } else {
                    // Adaptive alpha: snappier when turning fast, rock-steady when holding still
                    val turnMag = abs(
                        CompassMath.shortestSignedDeltaDegrees(
                            rawMagneticHeading.toDouble(),
                            smoothedMagneticHeading.toDouble()
                        )
                    )
                    val headingAlpha = when {
                        turnMag > 25f -> 0.42f
                        turnMag > 8f -> 0.24f
                        else -> 0.14f
                    }
                    smoothedMagneticHeading = CompassMath.circularLowPassFilter(
                        smoothedMagneticHeading,
                        rawMagneticHeading,
                        headingAlpha
                    )
                    smoothedPitch = smoothedPitch + 0.18f * (rawPitchDeg - smoothedPitch)
                    smoothedRoll = smoothedRoll + 0.18f * (rawRollDeg - smoothedRoll)
                }

                // True North = Magnetic North + Eastward Magnetic Declination
                val trueHeading = QiblaEngine.normalizeDegrees(smoothedMagneticHeading + declination)

                compassState.value = CompassOrientationState(
                    trueHeading = trueHeading,
                    magneticHeading = smoothedMagneticHeading,
                    magneticDeclination = declination,
                    hasValidDeclination = hasCoords,
                    pitchDeg = smoothedPitch,
                    rollDeg = smoothedRoll,
                    isLevel = CompassMath.isLevelForCompass(smoothedPitch, smoothedRoll),
                    quality = currentQuality,
                    isSensorAvailable = true
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                currentQuality = when (accuracy) {
                    SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassQuality.HIGH
                    SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassQuality.MEDIUM
                    SensorManager.SENSOR_STATUS_ACCURACY_LOW -> CompassQuality.LOW
                    SensorManager.SENSOR_STATUS_UNRELIABLE -> CompassQuality.UNRELIABLE
                    else -> CompassQuality.MEDIUM
                }
                compassState.value = compassState.value.copy(quality = currentQuality)
                Log.d("CompassOrientation", "Accuracy updated: ${sensor?.name} -> $currentQuality")
            }
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magneticSensor, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    return compassState
}
