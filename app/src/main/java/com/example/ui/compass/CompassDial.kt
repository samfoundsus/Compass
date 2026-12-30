package com.example.ui.compass

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sensor.angularDistanceDegrees
import com.example.sensor.directionForRoundedHeading
import com.example.sensor.roundedHeadingDegrees
import com.example.ui.theme.PlusJakartaSans
import com.example.widget.CompassDialGeometry
import com.example.widget.MarkerCategory
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val OuterCardinalDirectionTextStyle = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 23.sp,
    lineHeight = 26.sp,
    letterSpacing = (-0.2).sp
)

private val OuterDiagonalDirectionTextStyle = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.SemiBold,
    fontSize = 18.sp,
    lineHeight = 21.sp,
    letterSpacing = 0.sp
)

/**
 * Reusable, Material 3 Expressive Compass Dial component.
 *
 * - All 8 direction labels sit at the exact same radius on every dial shape.
 * - Direction label and degree readout derive from the same rounded heading integer.
 * - A fixed top marker at 12 o'clock shows where the phone is pointing (moved from center).
 * - Optional saved target bearing is rendered directly on the rotating dial with a guide arc.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CompassDial(
    modifier: Modifier = Modifier,
    shape: CompassDialShape = CompassDialShape.Sunny,
    rotationDegrees: Float = 0f,
    headingDegrees: Float = 0f,
    currentDirection: String = "N",
    targetBearing: Float? = null
) {
    // Derive displayed integer degree and 8-point direction label from the exact same rounded heading
    val displayDegrees = roundedHeadingDegrees(headingDegrees)
    val displayDirection = directionForRoundedHeading(displayDegrees)

    val isOnTarget = targetBearing != null && angularDistanceDegrees(headingDegrees, targetBearing) <= 2.0f
    val topMarkerColor by animateColorAsState(
        targetValue = if (isOnTarget) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "top_marker_color"
    )
    val targetColor = MaterialTheme.colorScheme.tertiary
    val northHighlightColor = MaterialTheme.colorScheme.primary
    val labelDefaultColor = MaterialTheme.colorScheme.onSurfaceVariant
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    // Reserve a small top inset inside the dial container for the fixed top heading tick
    val dialPaddingForMarker = 14.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        // 1. Rotating Outer Dial (slightly inset so the fixed top marker clears the rim cleanly)
        Surface(
            shape = shape.shape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = 1.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            ),
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Inset symmetrically so the dial stays dead-center inside its bounding box
                    val insetPx = dialPaddingForMarker.toPx()
                    val scale = ((size.minDimension - insetPx * 2f) / size.minDimension).coerceAtLeast(0.5f)
                    scaleX = scale
                    scaleY = scale
                    rotationZ = -rotationDegrees
                }
                .testTag("compass_dial_surface")
        ) {
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                val sizePx = constraints.maxWidth.toFloat()
                val radiusPx = sizePx / 2f

                // Optional subtle inner tick ring and target bearing marker rotating with the dial
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension / 2f

                    // Subtle cardinal tick marks at outer safe ring (inside every shape valley)
                    val tickOuter = r * 0.785f
                    val tickInnerMinor = r * 0.755f
                    val tickInnerMajor = r * 0.74f
                    for (deg in 0 until 360 step 15) {
                        val rad = Math.toRadians(deg.toDouble())
                        val isCardinal = deg % 90 == 0
                        val inner = if (isCardinal) tickInnerMajor else tickInnerMinor
                        val start = Offset(
                            cx + (inner * sin(rad)).toFloat(),
                            cy - (inner * cos(rad)).toFloat()
                        )
                        val end = Offset(
                            cx + (tickOuter * sin(rad)).toFloat(),
                            cy - (tickOuter * cos(rad)).toFloat()
                        )
                        drawLine(
                            color = if (deg == 0) {
                                northHighlightColor
                            } else {
                                labelDefaultColor.copy(alpha = if (isCardinal) 0.5f else 0.2f)
                            },
                            start = start,
                            end = end,
                            strokeWidth = if (isCardinal) 3.dp.toPx() else 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Saved target bearing pin on the rotating dial ring
                    if (targetBearing != null) {
                        val targetRad = Math.toRadians(targetBearing.toDouble())
                        val markerR = r * 0.77f
                        val tx = cx + (markerR * sin(targetRad)).toFloat()
                        val ty = cy - (markerR * cos(targetRad)).toFloat()

                        // Draw a crisp rounded diamond beacon pointing outward toward the top rim
                        val diamondRadius = 7.dp.toPx()
                        val pinPath = Path().apply {
                            moveTo(tx, ty - diamondRadius)
                            lineTo(tx + diamondRadius, ty)
                            lineTo(tx, ty + diamondRadius)
                            lineTo(tx - diamondRadius, ty)
                            close()
                        }
                        drawPath(path = pinPath, color = targetColor)
                        drawCircle(
                            color = onSurfaceColor.copy(alpha = 0.2f),
                            radius = diamondRadius + 3.dp.toPx(),
                            center = Offset(tx, ty),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }

                // All 8 Directional Labels positioned at the exact same radius on every shape
                val uniformRadiusPx = radiusPx * CompassDialGeometry.UNIFORM_LABEL_RADIUS_RATIO
                CompassDialGeometry.DIRECTION_MARKERS.forEach { marker ->
                    val angleRad = Math.toRadians(marker.angleDegrees.toDouble())
                    val xOffset = (uniformRadiusPx * sin(angleRad)).roundToInt()
                    val yOffset = (-uniformRadiusPx * cos(angleRad)).roundToInt()

                    val textStyle = when (marker.category) {
                        MarkerCategory.CARDINAL -> OuterCardinalDirectionTextStyle
                        MarkerCategory.DIAGONAL -> OuterDiagonalDirectionTextStyle
                    }

                    val labelColor = if (marker.label == "N") {
                        northHighlightColor
                    } else {
                        labelDefaultColor
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset { IntOffset(xOffset, yOffset) }
                            .graphicsLayer {
                                rotationZ = rotationDegrees
                            }
                            .testTag("dial_label_${marker.label}")
                    ) {
                        Text(
                            text = marker.label,
                            style = textStyle,
                            color = labelColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // 2. Fixed Shortest-Path Guide Arc from top pointer to target bearing (when off target)
        if (targetBearing != null && !isOnTarget) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val insetPx = dialPaddingForMarker.toPx()
                        val scale = ((size.minDimension - insetPx * 2f) / size.minDimension).coerceAtLeast(0.5f)
                        scaleX = scale
                        scaleY = scale
                    }
            ) {
                val arcR = size.minDimension / 2f * 0.77f
                val signedDelta = ((targetBearing - rotationDegrees + 540f) % 360f + 360f) % 360f - 180f
                drawArc(
                    color = targetColor.copy(alpha = 0.35f),
                    startAngle = -90f,
                    sweepAngle = signedDelta,
                    useCenter = false,
                    topLeft = Offset(size.width / 2f - arcR, size.height / 2f - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // 3. Fixed Central Readout Area: bold expressive degree, matched direction label, and restored center pointer arrow
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .testTag("compass_center_readout")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$displayDegrees",
                        fontFamily = PlusJakartaSans,
                        fontSize = 52.sp,
                        lineHeight = 56.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.5).sp,
                        color = onSurfaceColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("heading_degrees_text")
                    )
                    Text(
                        text = "°",
                        fontFamily = PlusJakartaSans,
                        fontSize = 28.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = topMarkerColor,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 12.dp, y = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = displayDirection,
                    fontFamily = PlusJakartaSans,
                    fontSize = 24.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = if (isOnTarget) targetColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("heading_direction_text")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Restored center compass pointer arrow pointing up
                CompassPointer(
                    color = topMarkerColor,
                    modifier = Modifier
                        .size(width = 16.dp, height = 20.dp)
                        .testTag("compass_center_arrow")
                )
            }
        }

        // 4. Small thin fixed tick at the top edge (12 o'clock) showing where the phone is pointing
        TopHeadingTick(
            color = topMarkerColor,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(width = 6.dp, height = 13.dp)
                .testTag("compass_top_marker")
        )
    }
}

/**
 * Minimal, clean center compass pointer arrow pointing upward.
 * Mathematically symmetrical on the horizontal X center axis.
 */
@Composable
private fun CompassPointer(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val path = Path().apply {
            moveTo(w / 2f, 0f) // Top tip on exact horizontal center
            lineTo(w, h) // Bottom right
            lineTo(w / 2f, h * 0.78f) // Inner notch on exact horizontal center
            lineTo(0f, h) // Bottom left
            close()
        }

        drawPath(path = path, color = color)
    }
}

/**
 * Small thin fixed tick at the top edge (12 o'clock) of the dial as the heading marker.
 */
@Composable
private fun TopHeadingTick(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val strokeW = 2.5.dp.toPx()
        val pad = strokeW / 2f
        drawLine(
            color = color,
            start = Offset(cx, pad),
            end = Offset(cx, size.height - pad),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}
