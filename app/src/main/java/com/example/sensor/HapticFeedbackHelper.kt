package com.example.sensor

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.abs

/**
 * Handles haptic feedback when crossing cardinal directions (N, E, S, W)
 * and when aligning with a saved target bearing.
 * Implements hysteresis deadband locks to prevent repeated vibrations from sensor noise.
 */
class HapticFeedbackHelper(private val context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var activeCardinalZone: Int? = null // 0 for N, 90 for E, 180 for S, 270 for W
    private var isTargetBearingLockedOn: Boolean = false
    private var lastTargetBearing: Float? = null

    private val cardinalPoints = listOf(0, 90, 180, 270)

    /**
     * Checks cardinal points and optional saved target bearing and triggers haptic feedback if enabled.
     */
    fun onHeadingChanged(
        heading: Float,
        enabled: Boolean,
        targetBearing: Float? = null
    ) {
        if (targetBearing != lastTargetBearing) {
            lastTargetBearing = targetBearing
            isTargetBearingLockedOn = false
        }

        if (!enabled || vibrator == null || !vibrator.hasVibrator()) {
            return
        }

        val normHeading = (heading % 360f + 360f) % 360f

        // 1. Saved target bearing alert (distinct pulse)
        if (targetBearing != null) {
            val targetDiff = angularDistanceDegrees(normHeading, targetBearing)
            if (targetDiff <= 2.0f) {
                if (!isTargetBearingLockedOn) {
                    isTargetBearingLockedOn = true
                    performTargetHaptic()
                }
            } else if (isTargetBearingLockedOn && targetDiff > 5.0f) {
                isTargetBearingLockedOn = false
            }
        }

        // 2. Cardinal direction ticks (N, E, S, W)
        var matchedPoint: Int? = null
        for (point in cardinalPoints) {
            val diff = abs((normHeading - point + 540f) % 360f - 180f)
            if (diff <= 1.5f) {
                matchedPoint = point
                break
            }
        }

        if (matchedPoint != null) {
            if (activeCardinalZone != matchedPoint) {
                activeCardinalZone = matchedPoint
                // Avoid double-buzzing on the exact same tick if target bearing just fired
                if (targetBearing == null || !isTargetBearingLockedOn) {
                    performHapticTick()
                }
            }
        } else {
            activeCardinalZone?.let { zone ->
                val diff = abs((normHeading - zone + 540f) % 360f - 180f)
                if (diff > 4.0f) {
                    activeCardinalZone = null
                }
            }
        }
    }

    private fun performHapticTick() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(15)
            }
        }
    }

    private fun performTargetHaptic() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 30, 55, 30), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 30, 55, 30), -1)
            }
        }
    }
}
