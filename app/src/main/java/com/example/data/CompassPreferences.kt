package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.sensor.LocationDeclinationManager
import com.example.sensor.NorthReference
import com.example.sensor.SmoothingMode
import com.example.ui.compass.CompassDialSettings
import com.example.ui.compass.CompassDialShape
import com.example.ui.theme.AppThemeState
import com.example.ui.theme.ContrastLevel
import com.example.ui.theme.ThemeMode
import kotlin.math.abs

/**
 * Persistence layer for appearance, contrast, compass reference, smoothing, haptics, dial shape,
 * saved target bearing, update preferences, and location telemetry using SharedPreferences.
 */
object CompassPreferences {
    private const val PREFS_NAME = "compass_preferences"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_DYNAMIC_COLOR = "dynamic_color"
    private const val KEY_CONTRAST_LEVEL = "contrast_level"
    private const val KEY_DIAL_SHAPE = "dial_shape"
    private const val KEY_NORTH_REF = "north_reference"
    private const val KEY_SMOOTHING_MODE = "smoothing_mode"
    private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
    private const val KEY_SAVED_DECLINATION = "saved_declination"
    private const val KEY_TARGET_BEARING = "target_bearing"
    private const val KEY_AUTO_CHECK_UPDATES = "auto_check_updates"
    private const val KEY_LAST_UPDATE_CHECK_MS = "last_update_check_ms"
    private const val NO_TARGET_BEARING = -1f

    private var prefs: SharedPreferences? = null

    // Observable states
    var northReference by mutableStateOf(NorthReference.MAGNETIC)
    var smoothingMode by mutableStateOf(SmoothingMode.ADAPTIVE)
    var hapticsEnabled by mutableStateOf(true)
    var autoCheckUpdates by mutableStateOf(true)
    var declination by mutableFloatStateOf(0f)
    var declinationStatus by mutableStateOf("Location required")
    var targetBearing by mutableStateOf<Float?>(null)

    // Location telemetry (only populated and shown when location permission is granted)
    var hasLocationPermission by mutableStateOf(false)
    var latitude by mutableStateOf<Double?>(null)
    var longitude by mutableStateOf<Double?>(null)
    var altitudeMeters by mutableStateOf<Double?>(null)
    var hasAltitude by mutableStateOf(false)

    fun init(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp

        // 1. Theme Mode
        val savedTheme = sp.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        AppThemeState.themeMode = runCatching {
            ThemeMode.valueOf(savedTheme ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)

        // 2. Dynamic Color (defaults to true for Material You)
        AppThemeState.dynamicColorEnabled = sp.getBoolean(KEY_DYNAMIC_COLOR, true)

        // 2b. Contrast Level (defaults to DEFAULT)
        val savedContrast = sp.getString(KEY_CONTRAST_LEVEL, ContrastLevel.DEFAULT.name)
        AppThemeState.contrastLevel = runCatching {
            ContrastLevel.valueOf(savedContrast ?: ContrastLevel.DEFAULT.name)
        }.getOrDefault(ContrastLevel.DEFAULT)

        // 2c. Automatic Update Check (defaults to true)
        autoCheckUpdates = sp.getBoolean(KEY_AUTO_CHECK_UPDATES, true)

        // 3. Dial Shape (defaults to Sunny)
        val savedShapeName = sp.getString(KEY_DIAL_SHAPE, "Sunny")
        CompassDialSettings.currentShape = when (savedShapeName) {
            "Circle" -> CompassDialShape.Circle
            "Diamond" -> CompassDialShape.Diamond
            "Octagon" -> CompassDialShape.Octagon
            else -> CompassDialShape.Sunny
        }

        // 4. North Reference (defaults to MAGNETIC)
        val savedNorthRef = sp.getString(KEY_NORTH_REF, NorthReference.MAGNETIC.name)
        val loadedRef = runCatching {
            NorthReference.valueOf(savedNorthRef ?: NorthReference.MAGNETIC.name)
        }.getOrDefault(NorthReference.MAGNETIC)

        val granted = LocationDeclinationManager.hasLocationPermission(context)
        hasLocationPermission = granted

        // If True North was saved but permission is not granted, fall back to Magnetic
        if (loadedRef == NorthReference.TRUE_NORTH && !granted) {
            northReference = NorthReference.MAGNETIC
            sp.edit().putString(KEY_NORTH_REF, NorthReference.MAGNETIC.name).apply()
        } else {
            northReference = loadedRef
        }

        // 5. Smoothing Mode (defaults to ADAPTIVE)
        val savedSmoothing = sp.getString(KEY_SMOOTHING_MODE, SmoothingMode.ADAPTIVE.name)
        smoothingMode = runCatching {
            SmoothingMode.valueOf(savedSmoothing ?: SmoothingMode.ADAPTIVE.name)
        }.getOrDefault(SmoothingMode.ADAPTIVE)

        // 6. Haptic Feedback (defaults to true)
        hapticsEnabled = sp.getBoolean(KEY_HAPTICS_ENABLED, true)

        // 7. Saved target bearing (optional)
        val savedTarget = sp.getFloat(KEY_TARGET_BEARING, NO_TARGET_BEARING)
        targetBearing = if (savedTarget in 0f..360f) (savedTarget % 360f) else null

        // 8. Declination & coordinates if location permission is granted
        declination = sp.getFloat(KEY_SAVED_DECLINATION, 0f)
        updateDeclinationFromLocation(context)
    }

    fun setThemeMode(mode: ThemeMode, context: Context? = null) {
        AppThemeState.themeMode = mode
        prefs?.edit()?.putString(KEY_THEME_MODE, mode.name)?.apply()
        context?.let { com.example.widget.CompassWidgetUpdateManager.updateAllWidgets(it) }
    }

    fun setDynamicColor(enabled: Boolean, context: Context? = null) {
        AppThemeState.dynamicColorEnabled = enabled
        prefs?.edit()?.putBoolean(KEY_DYNAMIC_COLOR, enabled)?.apply()
        context?.let { com.example.widget.CompassWidgetUpdateManager.updateAllWidgets(it) }
    }

    fun setContrastLevel(level: ContrastLevel, context: Context? = null) {
        AppThemeState.contrastLevel = level
        prefs?.edit()?.putString(KEY_CONTRAST_LEVEL, level.name)?.apply()
        context?.let { com.example.widget.CompassWidgetUpdateManager.updateAllWidgets(it) }
    }

    fun setAutoCheckUpdatesEnabled(enabled: Boolean) {
        autoCheckUpdates = enabled
        prefs?.edit()?.putBoolean(KEY_AUTO_CHECK_UPDATES, enabled)?.apply()
    }

    fun getLastUpdateCheckMs(): Long = prefs?.getLong(KEY_LAST_UPDATE_CHECK_MS, 0L) ?: 0L

    fun recordUpdateCheckTimestamp(timestampMs: Long = System.currentTimeMillis()) {
        prefs?.edit()?.putLong(KEY_LAST_UPDATE_CHECK_MS, timestampMs)?.apply()
    }

    fun setDialShape(shape: CompassDialShape) {
        CompassDialSettings.currentShape = shape
        val shapeName = when (shape) {
            CompassDialShape.Sunny -> "Sunny"
            CompassDialShape.Circle -> "Circle"
            CompassDialShape.Diamond -> "Diamond"
            CompassDialShape.Octagon -> "Octagon"
        }
        prefs?.edit()?.putString(KEY_DIAL_SHAPE, shapeName)?.apply()
    }

    fun setNorthReferenceMode(ref: NorthReference, context: Context? = null) {
        val targetRef = if (ref == NorthReference.TRUE_NORTH && context != null && !LocationDeclinationManager.hasLocationPermission(context)) {
            NorthReference.MAGNETIC
        } else {
            ref
        }
        northReference = targetRef
        prefs?.edit()?.putString(KEY_NORTH_REF, targetRef.name)?.apply()
        if (context != null) {
            updateDeclinationFromLocation(context)
        }
    }

    fun setSmoothing(mode: SmoothingMode) {
        smoothingMode = mode
        prefs?.edit()?.putString(KEY_SMOOTHING_MODE, mode.name)?.apply()
    }

    fun setHaptics(enabled: Boolean) {
        hapticsEnabled = enabled
        prefs?.edit()?.putBoolean(KEY_HAPTICS_ENABLED, enabled)?.apply()
    }

    fun setTargetBearingValue(bearing: Float?) {
        if (bearing == null || !bearing.isFinite()) {
            targetBearing = null
            prefs?.edit()?.putFloat(KEY_TARGET_BEARING, NO_TARGET_BEARING)?.apply()
        } else {
            val normalized = (bearing % 360f + 360f) % 360f
            targetBearing = normalized
            prefs?.edit()?.putFloat(KEY_TARGET_BEARING, normalized)?.apply()
        }
    }

    fun checkAndEnforcePermissionState(context: Context) {
        val granted = LocationDeclinationManager.hasLocationPermission(context)
        hasLocationPermission = granted
        if (!granted) {
            clearLocationCoordinates()
            if (northReference == NorthReference.TRUE_NORTH) {
                setNorthReferenceMode(NorthReference.MAGNETIC, context)
            }
            declinationStatus = if (declination != 0f) {
                formatDeclination(declination) + " (Cached)"
            } else {
                "Location required"
            }
        } else {
            updateDeclinationFromLocation(context)
        }
    }

    fun updateDeclinationFromLocation(context: Context) {
        val granted = LocationDeclinationManager.hasLocationPermission(context)
        hasLocationPermission = granted
        if (!granted) {
            clearLocationCoordinates()
            declinationStatus = if (declination != 0f) {
                formatDeclination(declination) + " (Cached)"
            } else {
                "Location required"
            }
            return
        }

        declinationStatus = if (declination != 0f) {
            formatDeclination(declination)
        } else {
            "Locating..."
        }

        LocationDeclinationManager.requestLocation(context) { location ->
            latitude = location.latitude
            longitude = location.longitude
            hasAltitude = location.hasAltitude()
            altitudeMeters = if (location.hasAltitude()) location.altitude else null

            val computedDeclination = LocationDeclinationManager.calculateDeclination(location)
            declination = computedDeclination
            prefs?.edit()?.putFloat(KEY_SAVED_DECLINATION, computedDeclination)?.apply()
            declinationStatus = formatDeclination(computedDeclination)
        }
    }

    private fun clearLocationCoordinates() {
        latitude = null
        longitude = null
        altitudeMeters = null
        hasAltitude = false
    }

    private fun formatDeclination(dec: Float): String {
        val sign = if (dec >= 0) "+" else "-"
        val direction = if (dec >= 0) "E" else "W"
        return String.format(java.util.Locale.US, "%s%.1f° %s", sign, abs(dec), direction)
    }

    fun formatCoordinate(value: Double, isLatitude: Boolean): String {
        val suffix = if (isLatitude) {
            if (value >= 0) "N" else "S"
        } else {
            if (value >= 0) "E" else "W"
        }
        return String.format(java.util.Locale.US, "%.4f° %s", abs(value), suffix)
    }
}
