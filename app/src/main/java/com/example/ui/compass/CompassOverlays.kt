package com.example.ui.compass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CompassPreferences
import com.example.sensor.angularDistanceDegrees
import com.example.sensor.roundedHeadingDegrees
import com.example.ui.components.rememberMorphingPressShape
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Compact Material 3 Expressive bubble level pill showing when the phone is flat.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BubbleLevelPill(
    pitchDegrees: Float,
    rollDegrees: Float,
    isFlat: Boolean,
    tiltDegrees: Float,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (isFlat) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "level_container_color"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isFlat) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "level_content_color"
    )
    val bubbleColor by animateColorAsState(
        targetValue = if (isFlat) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.secondary
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "level_bubble_color"
    )
    val ringColor = contentColor.copy(alpha = 0.35f)

    // Normalize tilt to [-1f, 1f] over a ±25° range and clamp inside the circular vial
    val maxTiltRange = 25f
    val rawX = (-rollDegrees / maxTiltRange).coerceIn(-1f, 1f)
    val rawY = (pitchDegrees / maxTiltRange).coerceIn(-1f, 1f)
    val mag = hypot(rawX, rawY)
    val clampedTarget = if (mag > 1f) Offset(rawX / mag, rawY / mag) else Offset(rawX, rawY)

    val animatedBubble by animateOffsetAsState(
        targetValue = clampedTarget,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "bubble_offset"
    )

    val desc = stringResource(id = R.string.level_content_desc)
    val labelText = if (isFlat) {
        stringResource(id = R.string.level_label_flat)
    } else {
        stringResource(id = R.string.level_label_tilt, tiltDegrees.roundToInt().coerceAtMost(90))
    }

    Surface(
        shape = CircleShape,
        color = containerColor,
        tonalElevation = if (isFlat) 2.dp else 0.dp,
        modifier = modifier
            .semantics { contentDescription = desc }
            .testTag("bubble_level_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp)
        ) {
            Canvas(modifier = Modifier.size(30.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val vialRadius = size.minDimension / 2f - 1.5.dp.toPx()
                val bubbleRadius = 5.dp.toPx()
                val maxTravel = (vialRadius - bubbleRadius - 1.5.dp.toPx()).coerceAtLeast(1f)

                // Outer vial ring
                drawCircle(
                    color = ringColor,
                    radius = vialRadius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                // Inner center target ring
                drawCircle(
                    color = ringColor.copy(alpha = 0.55f),
                    radius = bubbleRadius + 2.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                // Moving bubble
                val bubbleCenter = Offset(
                    center.x + animatedBubble.x * maxTravel,
                    center.y + animatedBubble.y * maxTravel
                )
                drawCircle(
                    color = bubbleColor,
                    radius = bubbleRadius,
                    center = bubbleCenter
                )
            }

            Text(
                text = labelText,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Compact pill displaying saved target bearing status with a 48dp accessible clear action.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TargetBearingChip(
    targetBearing: Float,
    currentHeading: Float,
    onEdit: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetRounded = roundedHeadingDegrees(targetBearing)
    val delta = angularDistanceDegrees(currentHeading, targetBearing)
    val isOnTarget = delta <= 2.0f

    val containerColor by animateColorAsState(
        targetValue = if (isOnTarget) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "target_chip_container"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isOnTarget) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "target_chip_content"
    )

    val text = if (isOnTarget) {
        stringResource(id = R.string.target_bearing_on_target, targetRounded)
    } else {
        "${stringResource(id = R.string.target_bearing_chip, targetRounded)} • ${stringResource(id = R.string.target_bearing_delta, delta.roundToInt())}"
    }

    val interactionSource = remember { MutableInteractionSource() }
    val chipShape = rememberMorphingPressShape(interactionSource, defaultRadius = 24.dp, pressedRadius = 10.dp)

    Surface(
        onClick = onEdit,
        shape = chipShape,
        interactionSource = interactionSource,
        color = containerColor,
        modifier = modifier.testTag("target_bearing_chip")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, end = 2.dp)
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(id = R.drawable.ic_target),
                contentDescription = null,
                tint = if (isOnTarget) contentColor else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IconButton(
                onClick = onClear,
                modifier = Modifier.testTag("clear_target_bearing_button")
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(id = R.drawable.ic_close),
                    contentDescription = stringResource(id = R.string.action_clear_target),
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Coordinates readout pill shown under the dial strictly when location permission is granted.
 */
@Composable
fun CoordinatesPill(
    latitude: Double?,
    longitude: Double?,
    altitudeMeters: Double?,
    hasAltitude: Boolean,
    modifier: Modifier = Modifier
) {
    val desc = stringResource(id = R.string.coordinates_content_desc)
    val text = if (latitude != null && longitude != null) {
        val latStr = CompassPreferences.formatCoordinate(latitude, isLatitude = true)
        val lonStr = CompassPreferences.formatCoordinate(longitude, isLatitude = false)
        val altStr = if (hasAltitude && altitudeMeters != null) {
            stringResource(id = R.string.coordinates_altitude_meters, altitudeMeters.roundToInt())
        } else {
            stringResource(id = R.string.coordinates_altitude_unavailable)
        }
        "$latStr  •  $lonStr  •  $altStr"
    } else {
        stringResource(id = R.string.coordinates_locating)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .semantics { contentDescription = desc }
            .testTag("coordinates_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(id = R.drawable.ic_location_on),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Expressive dialog to save, adjust, or clear a target compass bearing (0°–359°).
 */
@Composable
fun TargetBearingDialog(
    currentHeading: Float,
    savedTarget: Float?,
    onSave: (Float) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val currentRounded = roundedHeadingDegrees(currentHeading)
    val initialDeg = savedTarget?.let { roundedHeadingDegrees(it) } ?: currentRounded

    var sliderValue by remember { mutableFloatStateOf(initialDeg.toFloat()) }
    var textValue by remember { mutableStateOf(initialDeg.toString()) }
    var lastHapticStep by remember { mutableFloatStateOf((initialDeg / 15) * 15f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(id = R.string.target_bearing_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.target_bearing_dialog_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = textValue,
                    onValueChange = { input ->
                        val digitsOnly = input.filter { it.isDigit() }.take(3)
                        textValue = digitsOnly
                        digitsOnly.toIntOrNull()?.let { parsed ->
                            sliderValue = parsed.coerceIn(0, 359).toFloat()
                        }
                    },
                    label = { Text(stringResource(id = R.string.target_bearing_input_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("target_bearing_input")
                )

                Slider(
                    value = sliderValue,
                    onValueChange = { value ->
                        val rounded = value.roundToInt().coerceIn(0, 359)
                        val step = (rounded / 15) * 15f
                        if (step != lastHapticStep) {
                            lastHapticStep = step
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        sliderValue = rounded.toFloat()
                        textValue = rounded.toString()
                    },
                    valueRange = 0f..359f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("target_bearing_slider")
                )

                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        sliderValue = currentRounded.toFloat()
                        textValue = currentRounded.toString()
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("target_bearing_use_current_button")
                ) {
                    Text(
                        text = stringResource(id = R.string.target_bearing_use_current, currentRounded),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        },
        dismissButton = {
            Row {
                if (savedTarget != null) {
                    TextButton(
                        onClick = onClear,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.testTag("target_bearing_dialog_clear")
                    ) {
                        Text(
                            text = stringResource(id = R.string.target_bearing_clear),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("target_bearing_dialog_cancel")
                ) {
                    Text(
                        text = stringResource(id = R.string.action_cancel),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val value = textValue.toIntOrNull()?.coerceIn(0, 359) ?: sliderValue.roundToInt().coerceIn(0, 359)
                    onSave(value.toFloat())
                },
                shape = CircleShape,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("target_bearing_dialog_save")
            ) {
                Text(
                    text = stringResource(id = R.string.target_bearing_save),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    )
}
