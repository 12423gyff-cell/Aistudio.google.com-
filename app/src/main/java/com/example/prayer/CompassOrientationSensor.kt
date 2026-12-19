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
import kotlin.math.abs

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
    val quality: CompassQuality = CompassQuality.MEDIUM,
    val isSensorAvailable: Boolean = true
)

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
            compassState.value = compassState.value.copy(isSensorAvailable = false, quality = CompassQuality.UNRELIABLE)
            return@DisposableEffect onDispose {}
        }

        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magneticSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magneticSensor == null)) {
            compassState.value = compassState.value.copy(isSensorAvailable = false, quality = CompassQuality.UNRELIABLE)
            return@DisposableEffect onDispose {}
        }

        // Calculate magnetic declination for location
        val declination = if (latitude != null && longitude != null && latitude != 0.0 && longitude != 0.0) {
            try {
                val gField = GeomagneticField(
                    latitude.toFloat(),
                    longitude.toFloat(),
                    altitudeMeters.toFloat(),
                    System.currentTimeMillis()
                )
                gField.declination
            } catch (e: Exception) {
                0f
            }
        } else {
            0f
        }

        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

        var hasRotationVector = false
        var currentQuality = CompassQuality.MEDIUM

        val listener = object : SensorEventListener {
            val rotationMatrix = FloatArray(9)
            val remappedMatrix = FloatArray(9)
            val orientationValues = FloatArray(3)
            val accelerometerReading = FloatArray(3)
            val magnetometerReading = FloatArray(3)
            var lastUpdate = 0L

            override fun onSensorChanged(event: SensorEvent) {
                val now = System.currentTimeMillis()
                if (now - lastUpdate < 25) return // Throttle to ~40fps for high responsiveness without CPU waste
                lastUpdate = now

                var rotationSuccess = false

                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    rotationSuccess = true
                    hasRotationVector = true
                } else if (!hasRotationVector) {
                    if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                        System.arraycopy(event.values, 0, accelerometerReading, 0, 3)
                    } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                        System.arraycopy(event.values, 0, magnetometerReading, 0, 3)
                    }

                    rotationSuccess = SensorManager.getRotationMatrix(
                        rotationMatrix,
                        null,
                        accelerometerReading,
                        magnetometerReading
                    )
                }

                if (rotationSuccess) {
                    // Compensate for display rotation (Portrait vs Landscape 90, 180, 270)
                    val rotation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        try {
                            context.display?.rotation ?: Surface.ROTATION_0
                        } catch (e: Exception) {
                            Surface.ROTATION_0
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        windowManager?.defaultDisplay?.rotation ?: Surface.ROTATION_0
                    }

                    var axisX = SensorManager.AXIS_X
                    var axisY = SensorManager.AXIS_Y

                    when (rotation) {
                        Surface.ROTATION_0 -> {
                            axisX = SensorManager.AXIS_X
                            axisY = SensorManager.AXIS_Y
                        }
                        Surface.ROTATION_90 -> {
                            axisX = SensorManager.AXIS_Y
                            axisY = SensorManager.AXIS_MINUS_X
                        }
                        Surface.ROTATION_180 -> {
                            axisX = SensorManager.AXIS_MINUS_X
                            axisY = SensorManager.AXIS_MINUS_Y
                        }
                        Surface.ROTATION_270 -> {
                            axisX = SensorManager.AXIS_MINUS_Y
                            axisY = SensorManager.AXIS_X
                        }
                    }

                    SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
                    SensorManager.getOrientation(remappedMatrix, orientationValues)

                    // Azimuth in radians -> degrees (-180..180)
                    var azimuthDeg = Math.toDegrees(orientationValues[0].toDouble()).toFloat()
                    val magneticHeading = QiblaEngine.normalizeDegrees(azimuthDeg)

                    // Convert magnetic heading to True Heading using geomagnetic declination
                    val trueHeading = QiblaEngine.normalizeDegrees(magneticHeading + declination)

                    compassState.value = CompassOrientationState(
                        trueHeading = trueHeading,
                        magneticHeading = magneticHeading,
                        magneticDeclination = declination,
                        quality = currentQuality,
                        isSensorAvailable = true
                    )
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                currentQuality = when (accuracy) {
                    SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassQuality.HIGH
                    SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassQuality.MEDIUM
                    SensorManager.SENSOR_STATUS_ACCURACY_LOW -> CompassQuality.LOW
                    SensorManager.SENSOR_STATUS_UNRELIABLE -> CompassQuality.UNRELIABLE
                    else -> CompassQuality.MEDIUM
                }
                Log.d("CompassOrientation", "SENSOR_ACCURACY_CHANGED: Sensor=${sensor?.name}, accuracy=$accuracy -> $currentQuality")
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
