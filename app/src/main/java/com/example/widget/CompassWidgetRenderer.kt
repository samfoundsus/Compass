package com.example.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.sensor.directionForRoundedHeading
import com.example.sensor.roundedHeadingDegrees
import com.example.ui.compass.CompassDialShape
import com.example.ui.theme.AppThemeState
import com.example.ui.theme.ContrastLevel
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.applyContrastAdjustment
import com.example.ui.theme.buildDynamicDarkColorScheme
import com.example.ui.theme.buildDynamicLightColorScheme
import com.example.ui.theme.buildFallbackDarkColorScheme
import com.example.ui.theme.buildFallbackLightColorScheme
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-quality bitmap renderer for the Native Compass AppWidget.
 * Shares exact geometry, uniform 8-label radius, rounded degree/direction consistency,
 * fixed top heading marker, restored center arrow, and Material You / ContrastLevel theming
 * with the main Compass app.
 */
object CompassWidgetRenderer {

    private const val BITMAP_SIZE = 512

    fun renderDialBitmap(
        context: Context,
        shape: CompassDialShape,
        rotationDegrees: Float = 0f,
        headingDegrees: Float = 0f,
        currentDirection: String = "N"
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(BITMAP_SIZE, BITMAP_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val displayDegrees = roundedHeadingDegrees(headingDegrees)
        val displayDirection = directionForRoundedHeading(displayDegrees)

        val isDark = when (AppThemeState.themeMode) {
            ThemeMode.SYSTEM -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }

        val contrast = AppThemeState.contrastLevel
        // 1. Resolve Dynamic / Fallback ColorScheme with user ContrastLevel
        val scheme = if (AppThemeState.dynamicColorEnabled && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            runCatching {
                if (isDark) {
                    buildDynamicDarkColorScheme(context, contrast)
                } else {
                    buildDynamicLightColorScheme(context, contrast)
                }
            }.getOrElse {
                runCatching {
                    val base = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                    applyContrastAdjustment(base, isDark = isDark, contrast = contrast)
                }.getOrElse {
                    if (isDark) buildFallbackDarkColorScheme(contrast) else buildFallbackLightColorScheme(contrast)
                }
            }
        } else {
            if (isDark) buildFallbackDarkColorScheme(contrast) else buildFallbackLightColorScheme(contrast)
        }

        val dialBgColorArgb = scheme.surfaceContainerLow.toArgb()
        val outlineColorArgb = (if (contrast == ContrastLevel.HIGH) {
            scheme.outline
        } else {
            scheme.outlineVariant
        }).copy(alpha = if (contrast == ContrastLevel.DEFAULT) 0.55f else 0.90f).toArgb()
        val onSurfaceArgb = scheme.onSurface.toArgb()
        val onSurfaceVariantArgb = scheme.onSurfaceVariant.toArgb()
        val primaryArgb = scheme.primary.toArgb()

        val mediumTypeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        val regularTypeface = Typeface.create("sans-serif", Typeface.NORMAL)

        // 2. Setup Paints (calm Compact Expressive weights)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = dialBgColorArgb
        }

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = outlineColorArgb
            strokeWidth = if (contrast == ContrastLevel.HIGH) 5f else 3f
        }

        val cardinalTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurfaceVariantArgb
            textSize = BITMAP_SIZE * 0.070f
            typeface = mediumTypeface
            textAlign = Paint.Align.CENTER
        }

        val northTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryArgb
            textSize = BITMAP_SIZE * 0.070f
            typeface = mediumTypeface
            textAlign = Paint.Align.CENTER
        }

        val diagonalTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurfaceVariantArgb
            textSize = BITMAP_SIZE * 0.056f
            typeface = regularTypeface
            textAlign = Paint.Align.CENTER
        }

        val degreeValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurfaceArgb
            textSize = BITMAP_SIZE * 0.140f
            typeface = mediumTypeface
            textAlign = Paint.Align.CENTER
            letterSpacing = -0.02f
        }

        val degreeSymbolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryArgb
            textSize = BITMAP_SIZE * 0.080f
            typeface = mediumTypeface
            textAlign = Paint.Align.LEFT
        }

        val directionTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onSurfaceVariantArgb
            textSize = BITMAP_SIZE * 0.074f
            typeface = mediumTypeface
            textAlign = Paint.Align.CENTER
        }

        val pointerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryArgb
            style = Paint.Style.FILL
        }

        // 3. Layout & Geometry Calculations (symmetrical inset reserves room for fixed top marker)
        val padding = BITMAP_SIZE * 0.068f
        val dialSize = BITMAP_SIZE - 2 * padding
        val radius = dialSize / 2f
        val cx = BITMAP_SIZE / 2f
        val cy = BITMAP_SIZE / 2f

        // 4. Draw Dial Background & Border (with dial rotation)
        val dialPath = CompassDialGeometry.createPathForShape(shape, dialSize, dialSize)
        val matrix = android.graphics.Matrix().apply {
            postTranslate(cx - radius, cy - radius)
            postRotate(-rotationDegrees, cx, cy)
        }
        dialPath.transform(matrix)

        canvas.drawPath(dialPath, fillPaint)
        canvas.drawPath(dialPath, strokePaint)

        // 5. Draw 8 Directional Markers at the exact same uniform radius on every shape
        CompassDialGeometry.DIRECTION_MARKERS.forEach { marker ->
            val radialDist = CompassDialGeometry.getRadialDistance(shape, radius, marker.category)
            val netAngleDeg = marker.angleDegrees - rotationDegrees
            val angleRad = Math.toRadians(netAngleDeg.toDouble())
            val markerX = cx + (radialDist * sin(angleRad)).toFloat()
            val markerY = cy - (radialDist * cos(angleRad)).toFloat()

            val textPaint = when {
                marker.label == "N" -> northTextPaint
                marker.category == MarkerCategory.CARDINAL -> cardinalTextPaint
                else -> diagonalTextPaint
            }
            val verticalOffset = (textPaint.descent() + textPaint.ascent()) / 2f

            canvas.drawText(marker.label, markerX, markerY - verticalOffset, textPaint)
        }

        // 6. Draw Fixed Central Readout (centered bold degree, matched direction, and restored upward pointer arrow)
        val degreeStr = displayDegrees.toString()
        val degreeValWidth = degreeValuePaint.measureText(degreeStr)
        val degreeY = cy - BITMAP_SIZE * 0.045f

        canvas.drawText(degreeStr, cx, degreeY, degreeValuePaint)

        val symbolX = cx + (degreeValWidth / 2f) + (BITMAP_SIZE * 0.012f)
        val symbolY = degreeY - (BITMAP_SIZE * 0.048f)
        canvas.drawText("°", symbolX, symbolY, degreeSymbolPaint)

        val dirY = cy + (BITMAP_SIZE * 0.045f)
        canvas.drawText(displayDirection, cx, dirY, directionTextPaint)

        // Restored center compass pointer arrow pointing up
        val arrowTop = dirY + (BITMAP_SIZE * 0.020f)
        val arrowW = BITMAP_SIZE * 0.042f
        val arrowH = BITMAP_SIZE * 0.052f

        val arrowPath = Path().apply {
            moveTo(cx, arrowTop)
            lineTo(cx + arrowW / 2f, arrowTop + arrowH)
            lineTo(cx, arrowTop + arrowH * 0.78f)
            lineTo(cx - arrowW / 2f, arrowTop + arrowH)
            close()
        }
        canvas.drawPath(arrowPath, pointerPaint)

        // 7. Draw Small Thin Fixed Tick at the top edge (12 o'clock)
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryArgb
            style = Paint.Style.STROKE
            strokeWidth = BITMAP_SIZE * 0.010f
            strokeCap = Paint.Cap.ROUND
        }
        val tickStartY = BITMAP_SIZE * 0.016f
        val tickEndY = BITMAP_SIZE * 0.056f
        canvas.drawLine(cx, tickStartY, cx, tickEndY, tickPaint)

        return bitmap
    }
}
