package com.example.sensor

import android.hardware.SensorManager
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class NorthReference {
    MAGNETIC,
    TRUE_NORTH
}

/**
 * State representing current heading, cardinal direction, level tilt, sensor availability,
 * and calibration metrics.
 */
data class CompassState(
    val heading: Float = 0f,
    val magneticHeading: Float = 0f,
    val trueHeading: Float = 0f,
    val declination: Float = 0f,
    val northReference: NorthReference = NorthReference.MAGNETIC,
    val direction: String = "N",
    val isSensorAvailable: Boolean = true,
    val accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
    val fieldStrengthMicroTesla: Float = 45f,
    val pitchDegrees: Float = 0f,
    val rollDegrees: Float = 0f
) {
    /** Rounded integer heading in [0, 359], shared between degree readout and direction label. */
    val roundedHeading: Int
        get() = roundedHeadingDegrees(heading)

    /** True when the sensor reports low or unreliable accuracy. */
    val isLowAccuracy: Boolean
        get() = isSensorAvailable && (
            accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
            )

    /** Combined tilt angle from flat in degrees. */
    val tiltDegrees: Float
        get() = hypot(pitchDegrees, rollDegrees)

    /** True when the phone is lying approximately flat. */
    val isFlat: Boolean
        get() = tiltDegrees <= 2.5f
}

/**
 * Normalizes any float heading to a rounded integer degree in [0, 359].
 * Ensures 359.6° rounds to 0° (North) consistently everywhere.
 */
fun roundedHeadingDegrees(heading: Float): Int {
    if (!heading.isFinite()) return 0
    val normalized = (heading % 360f + 360f) % 360f
    return normalized.roundToInt() % 360
}

/**
 * Computes the exact 8-point compass direction label from a rounded integer heading [0, 359].
 * Boundaries sit cleanly at half-sectors (22.5°, 67.5°, 112.5°, 157.5°, 202.5°, 247.5°, 292.5°, 337.5°):
 * - 338°..359°, 0°..22° -> N
 * - 23°..67° -> NE
 * - 68°..112° -> E
 * - 113°..157° -> SE
 * - 158°..202° -> S
 * - 203°..247° -> SW
 * - 248°..292° -> W  (291° is W)
 * - 293°..337° -> NW
 */
fun directionForRoundedHeading(headingDegrees: Int): String {
    val deg = (headingDegrees % 360 + 360) % 360
    return when {
        deg >= 338 || deg <= 22 -> "N"
        deg <= 67 -> "NE"
        deg <= 112 -> "E"
        deg <= 157 -> "SE"
        deg <= 202 -> "S"
        deg <= 247 -> "SW"
        deg <= 292 -> "W"
        else -> "NW"
    }
}

/**
 * Computes 8-way cardinal/intercardinal direction name from a normalized heading degree
 * with optional boundary hysteresis.
 */
fun calculateDirectionSector(
    heading: Float,
    currentSector: String = "N",
    hysteresisDeg: Float = 1.0f
): String {
    val normalized = (heading % 360f + 360f) % 360f

    if (hysteresisDeg > 0f && isWithinSector(normalized, currentSector, hysteresisDeg)) {
        return currentSector
    }

    return when {
        normalized >= 337.5f || normalized < 22.5f -> "N"
        normalized < 67.5f -> "NE"
        normalized < 112.5f -> "E"
        normalized < 157.5f -> "SE"
        normalized < 202.5f -> "S"
        normalized < 247.5f -> "SW"
        normalized < 292.5f -> "W"
        else -> "NW"
    }
}

/**
 * Shortest angular distance in degrees [0, 180] between two headings.
 */
fun angularDistanceDegrees(a: Float, b: Float): Float {
    val delta = ((a - b + 540f) % 360f + 360f) % 360f - 180f
    return kotlin.math.abs(delta)
}

private fun isWithinSector(heading: Float, sector: String, margin: Float): Boolean {
    val (start, end) = when (sector) {
        "N" -> 337.5f - margin to 22.5f + margin
        "NE" -> 22.5f - margin to 67.5f + margin
        "E" -> 67.5f - margin to 112.5f + margin
        "SE" -> 112.5f - margin to 157.5f + margin
        "S" -> 157.5f - margin to 202.5f + margin
        "SW" -> 202.5f - margin to 247.5f + margin
        "W" -> 247.5f - margin to 292.5f + margin
        "NW" -> 292.5f - margin to 337.5f + margin
        else -> return false
    }

    return if (sector == "N") {
        heading >= start || heading < end
    } else {
        heading in start..end
    }
}
