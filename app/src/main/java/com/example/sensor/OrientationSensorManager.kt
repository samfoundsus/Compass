package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.Surface
import android.view.WindowManager
import com.example.data.CompassPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Manages device hardware sensors (Rotation Vector with Accelerometer + Magnetometer fallback)
 * to stream orientation, heading in degrees [0, 360), matched 8-point direction label,
 * pitch/roll level angles, accuracy, and haptic feedback.
 */
class OrientationSensorManager(private val context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val hapticFeedbackHelper = HapticFeedbackHelper(context)

    fun hasOrientationSensors(): Boolean {
        val sm = sensorManager ?: return false
        val rotationVectorSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rotationVectorSensor != null) return true

        val accelerometer = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        return accelerometer != null && magnetometer != null
    }

    fun getOrientationFlow(): Flow<CompassState> = callbackFlow {
        val sm = sensorManager
        if (sm == null || !hasOrientationSensors()) {
            trySend(CompassState(isSensorAvailable = false))
            awaitClose { }
            return@callbackFlow
        }

        val rotationVectorSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometerSensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometerSensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        val rotationMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)

        val gravityValues = FloatArray(3)
        val geomagneticValues = FloatArray(3)
        var hasGravity = false
        var hasGeomagnetic = false

        val headingFilter = AdaptiveHeadingFilter(CompassPreferences.smoothingMode)
        var lastEmittedHeading = -1f
        var lastEmittedPitch = 0f
        var lastEmittedRoll = 0f
        var lastEmittedAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH

        var latestMagneticHeading = 0f
        var latestEffectiveHeading = 0f
        var latestTrueHeading = 0f
        var latestPitch = 0f
        var latestRoll = 0f

        var rotationVectorAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
        var magnetometerAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
        var hasMagnetometer = magnetometerSensor != null
        var magneticFieldStrength = 45f

        fun effectiveAccuracy(): Int {
            return if (hasMagnetometer) {
                minOf(rotationVectorAccuracy, magnetometerAccuracy)
            } else {
                rotationVectorAccuracy
            }
        }

        fun emitState(force: Boolean = false) {
            val roundedHeading = roundedHeadingDegrees(latestEffectiveHeading)
            val direction = directionForRoundedHeading(roundedHeading)
            val accuracy = effectiveAccuracy()

            val headingDelta = if (lastEmittedHeading < 0f) 999f else {
                abs((latestEffectiveHeading - lastEmittedHeading + 540f) % 360f - 180f)
            }
            val tiltChanged = abs(latestPitch - lastEmittedPitch) >= 0.3f ||
                abs(latestRoll - lastEmittedRoll) >= 0.3f
            val accuracyChanged = accuracy != lastEmittedAccuracy

            if (force || headingDelta >= 0.05f || tiltChanged || accuracyChanged) {
                lastEmittedHeading = latestEffectiveHeading
                lastEmittedPitch = latestPitch
                lastEmittedRoll = latestRoll
                lastEmittedAccuracy = accuracy

                trySend(
                    CompassState(
                        heading = latestEffectiveHeading,
                        magneticHeading = latestMagneticHeading,
                        trueHeading = latestTrueHeading,
                        declination = CompassPreferences.declination,
                        northReference = CompassPreferences.northReference,
                        direction = direction,
                        isSensorAvailable = true,
                        accuracy = accuracy,
                        fieldStrengthMicroTesla = magneticFieldStrength,
                        pitchDegrees = latestPitch,
                        rollDegrees = latestRoll
                    )
                )
            }
        }

        fun applyOrientationAngles(angles: FloatArray): Float? {
            val rawAzimuthDeg = Math.toDegrees(angles[0].toDouble()).toFloat()
            val rawPitchDeg = Math.toDegrees(angles[1].toDouble()).toFloat()
            val rawRollDeg = Math.toDegrees(angles[2].toDouble()).toFloat()

            if (rawPitchDeg.isFinite()) {
                // Smooth lightly to keep bubble level steady yet responsive
                latestPitch = latestPitch + 0.25f * (rawPitchDeg - latestPitch)
            }
            if (rawRollDeg.isFinite()) {
                latestRoll = latestRoll + 0.25f * (rawRollDeg - latestRoll)
            }

            return if (rawAzimuthDeg.isFinite()) {
                (rawAzimuthDeg + 360f) % 360f
            } else null
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                var rawHeading: Float? = null

                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        rotationVectorAccuracy = event.accuracy
                        runCatching {
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                            remapForDisplayRotation(rotationMatrix, remappedMatrix)
                            SensorManager.getOrientation(remappedMatrix, orientationAngles)
                            rawHeading = applyOrientationAngles(orientationAngles)
                        }
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravityValues, 0, minOf(event.values.size, 3))
                        hasGravity = true
                        if (hasGeomagnetic) {
                            rawHeading = computeHeadingFromGravityAndGeomagnetic()
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        magnetometerAccuracy = event.accuracy
                        System.arraycopy(event.values, 0, geomagneticValues, 0, minOf(event.values.size, 3))
                        hasGeomagnetic = true

                        val magX = event.values[0]
                        val magY = event.values[1]
                        val magZ = event.values[2]
                        magneticFieldStrength = sqrt(magX * magX + magY * magY + magZ * magZ)

                        if (hasGravity && rotationVectorSensor == null) {
                            rawHeading = computeHeadingFromGravityAndGeomagnetic()
                        } else if (event.accuracy != lastEmittedAccuracy) {
                            emitState(force = true)
                        }
                    }
                }

                rawHeading?.let { headingValue ->
                    headingFilter.setSmoothingMode(CompassPreferences.smoothingMode)

                    val smoothedMagnetic = headingFilter.filter(headingValue)
                    val activeNorthRef = CompassPreferences.northReference
                    val declination = CompassPreferences.declination

                    val trueHeading = (smoothedMagnetic + declination + 360f) % 360f
                    val effectiveHeading = if (activeNorthRef == NorthReference.TRUE_NORTH) {
                        trueHeading
                    } else {
                        smoothedMagnetic
                    }

                    latestMagneticHeading = smoothedMagnetic
                    latestTrueHeading = trueHeading
                    latestEffectiveHeading = effectiveHeading

                    hapticFeedbackHelper.onHeadingChanged(
                        heading = effectiveHeading,
                        enabled = CompassPreferences.hapticsEnabled,
                        targetBearing = CompassPreferences.targetBearing
                    )

                    emitState()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                when (sensor?.type) {
                    Sensor.TYPE_MAGNETIC_FIELD -> magnetometerAccuracy = accuracy
                    Sensor.TYPE_ROTATION_VECTOR -> rotationVectorAccuracy = accuracy
                    else -> {
                        rotationVectorAccuracy = accuracy
                    }
                }
                emitState(force = true)
            }

            private fun computeHeadingFromGravityAndGeomagnetic(): Float? {
                return runCatching {
                    val r = FloatArray(9)
                    val i = FloatArray(9)
                    if (SensorManager.getRotationMatrix(r, i, gravityValues, geomagneticValues)) {
                        remapForDisplayRotation(r, remappedMatrix)
                        SensorManager.getOrientation(remappedMatrix, orientationAngles)
                        applyOrientationAngles(orientationAngles)
                    } else null
                }.getOrNull()
            }
        }

        var registeredAny = false
        if (rotationVectorSensor != null) {
            registeredAny = sm.registerListener(listener, rotationVectorSensor, SensorManager.SENSOR_DELAY_GAME)
        }

        if (magnetometerSensor != null && rotationVectorSensor != null) {
            hasMagnetometer = sm.registerListener(listener, magnetometerSensor, SensorManager.SENSOR_DELAY_UI)
        }

        if (!registeredAny) {
            val regAccel = if (accelerometerSensor != null) {
                sm.registerListener(listener, accelerometerSensor, SensorManager.SENSOR_DELAY_GAME)
            } else false
            val regMag = if (magnetometerSensor != null) {
                sm.registerListener(listener, magnetometerSensor, SensorManager.SENSOR_DELAY_GAME)
            } else false
            hasMagnetometer = regMag
            registeredAny = regAccel && regMag
        }

        if (!registeredAny) {
            trySend(CompassState(isSensorAvailable = false))
        }

        awaitClose {
            sm.unregisterListener(listener)
        }
    }

    private fun getDisplayRotation(): Int {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
            } else {
                @Suppress("DEPRECATION")
                (context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay?.rotation
            }
        }.getOrNull() ?: Surface.ROTATION_0
    }

    private fun remapForDisplayRotation(inMatrix: FloatArray, outMatrix: FloatArray) {
        val displayRotation = getDisplayRotation()

        when (displayRotation) {
            Surface.ROTATION_0 -> SensorManager.remapCoordinateSystem(
                inMatrix,
                SensorManager.AXIS_X,
                SensorManager.AXIS_Y,
                outMatrix
            )
            Surface.ROTATION_90 -> SensorManager.remapCoordinateSystem(
                inMatrix,
                SensorManager.AXIS_Y,
                SensorManager.AXIS_MINUS_X,
                outMatrix
            )
            Surface.ROTATION_180 -> SensorManager.remapCoordinateSystem(
                inMatrix,
                SensorManager.AXIS_MINUS_X,
                SensorManager.AXIS_MINUS_Y,
                outMatrix
            )
            Surface.ROTATION_270 -> SensorManager.remapCoordinateSystem(
                inMatrix,
                SensorManager.AXIS_MINUS_Y,
                SensorManager.AXIS_X,
                outMatrix
            )
            else -> SensorManager.remapCoordinateSystem(
                inMatrix,
                SensorManager.AXIS_X,
                SensorManager.AXIS_Y,
                outMatrix
            )
        }
    }
}
