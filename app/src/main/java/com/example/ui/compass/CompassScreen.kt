package com.example.ui.compass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.CompassPreferences
import com.example.ui.components.expressivePressScale
import com.example.ui.components.rememberMorphingPressShape
import com.example.ui.theme.CompassThemeTokens

/**
 * Main Compass screen redesigned with Material 3 Expressive:
 * - Truly centered dial on screen with fixed top heading marker and uniform 8-label radius.
 * - Low accuracy figure-8 banner when sensor accuracy is low/unreliable.
 * - Compact bubble level pill showing when the phone is flat.
 * - Saveable target bearing shown on the dial with haptic alert.
 * - Latitude, longitude, and altitude shown under the dial only when location permission is granted.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CompassScreen(
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CompassViewModel = viewModel()
) {
    val spacing = CompassThemeTokens.spacing
    val compassState by viewModel.uiState.collectAsStateWithLifecycle()

    // UI-only lock state
    var isLocked by remember { mutableStateOf(false) }
    var lockedHeading by remember { mutableFloatStateOf(0f) }

    // Target bearing dialog state
    var showTargetBearingDialog by remember { mutableStateOf(false) }

    val activeHeading = if (isLocked) lockedHeading else compassState.heading
    val savedTargetBearing = CompassPreferences.targetBearing

    if (showTargetBearingDialog) {
        TargetBearingDialog(
            currentHeading = activeHeading,
            savedTarget = savedTargetBearing,
            onSave = { bearing ->
                CompassPreferences.setTargetBearingValue(bearing)
                showTargetBearingDialog = false
            },
            onClear = {
                CompassPreferences.setTargetBearingValue(null)
                showTargetBearingDialog = false
            },
            onDismiss = { showTargetBearingDialog = false }
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxSize()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val availableWidth = maxWidth
            val availableHeight = maxHeight

            // Compute dial size so it sits truly centered while always clearing top bar & bottom telemetry
            val dialSize = min(
                availableWidth * 0.90f,
                (availableHeight - 230.dp).coerceAtLeast(220.dp)
            ).coerceIn(220.dp, 400.dp)

            // 1. Truly centered Compass Dial (or graceful sensor-unavailable fallback)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = spacing.small)
            ) {
                if (!compassState.isSensorAvailable) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .padding(horizontal = spacing.large)
                            .testTag("sensor_unavailable_container")
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(id = R.drawable.ic_explore_off),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(id = R.string.compass_sensor_unavailable),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(id = R.string.compass_sensor_unavailable_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    CompassDial(
                        shape = CompassDialSettings.currentShape,
                        rotationDegrees = activeHeading,
                        headingDegrees = activeHeading,
                        currentDirection = compassState.direction,
                        targetBearing = savedTargetBearing,
                        modifier = Modifier.size(dialSize)
                    )
                }
            }

            // 2. Top App Bar + optional Low Accuracy Banner overlaid at top so dial remains vertically centered
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                CompassTopBar(
                    isLocked = isLocked,
                    hasTargetBearing = savedTargetBearing != null,
                    onToggleLock = {
                        if (!isLocked) {
                            lockedHeading = compassState.heading
                            isLocked = true
                        } else {
                            isLocked = false
                        }
                    },
                    onOpenTargetBearing = { showTargetBearingDialog = true },
                    onNavigateToSettings = onNavigateToSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = spacing.medium, end = 12.dp, top = spacing.small, bottom = spacing.small)
                )

                AnimatedVisibility(
                    visible = compassState.isLowAccuracy,
                    enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                        expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
                    exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                        shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("low_accuracy_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = ImageVector.vectorResource(id = R.drawable.ic_warning),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(id = R.string.compass_low_accuracy_banner),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // 3. Bottom Telemetry Area: Bubble Level, Target Bearing chip (when set), and permission-gated Coordinates
            if (compassState.isSensorAvailable) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    AnimatedVisibility(
                        visible = savedTargetBearing != null,
                        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                            expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
                        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                            shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec())
                    ) {
                        savedTargetBearing?.let { target ->
                            TargetBearingChip(
                                targetBearing = target,
                                currentHeading = activeHeading,
                                onEdit = { showTargetBearingDialog = true },
                                onClear = { CompassPreferences.setTargetBearingValue(null) }
                            )
                        }
                    }

                    BubbleLevelPill(
                        pitchDegrees = compassState.pitchDegrees,
                        rollDegrees = compassState.rollDegrees,
                        isFlat = compassState.isFlat,
                        tiltDegrees = compassState.tiltDegrees
                    )

                    // Show latitude, longitude, and altitude ONLY if location permission is granted
                    AnimatedVisibility(
                        visible = CompassPreferences.hasLocationPermission,
                        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
                    ) {
                        CoordinatesPill(
                            latitude = CompassPreferences.latitude,
                            longitude = CompassPreferences.longitude,
                            altitudeMeters = CompassPreferences.altitudeMeters,
                            hasAltitude = CompassPreferences.hasAltitude
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompassTopBar(
    isLocked: Boolean,
    hasTargetBearing: Boolean,
    onToggleLock: () -> Unit,
    onOpenTargetBearing: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val targetInteraction = remember { MutableInteractionSource() }
    val lockInteraction = remember { MutableInteractionSource() }
    val settingsInteraction = remember { MutableInteractionSource() }

    val targetShape = rememberMorphingPressShape(targetInteraction, defaultRadius = 24.dp, pressedRadius = 10.dp)
    val lockShape = rememberMorphingPressShape(lockInteraction, defaultRadius = 24.dp, pressedRadius = 10.dp)
    val settingsShape = rememberMorphingPressShape(settingsInteraction, defaultRadius = 24.dp, pressedRadius = 10.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
    ) {
        Text(
            text = stringResource(id = R.string.title_compass),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("title_compass")
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilledTonalIconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenTargetBearing()
                },
                shape = targetShape,
                interactionSource = targetInteraction,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (hasTargetBearing) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    contentColor = if (hasTargetBearing) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ),
                modifier = Modifier
                    .expressivePressScale(targetInteraction, pressedScale = 0.88f)
                    .testTag("target_bearing_button")
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(id = R.drawable.ic_target),
                    contentDescription = stringResource(id = R.string.action_target_heading),
                    modifier = Modifier.size(20.dp)
                )
            }

            FilledTonalIconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleLock()
                },
                shape = lockShape,
                interactionSource = lockInteraction,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (isLocked) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    contentColor = if (isLocked) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ),
                modifier = Modifier
                    .expressivePressScale(lockInteraction, pressedScale = 0.88f)
                    .testTag("lock_button")
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(
                        id = if (isLocked) R.drawable.ic_lock else R.drawable.ic_lock_open
                    ),
                    contentDescription = stringResource(
                        id = if (isLocked) R.string.action_unlock_heading else R.string.action_lock_heading
                    ),
                    modifier = Modifier.size(20.dp)
                )
            }

            FilledTonalIconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onNavigateToSettings()
                },
                shape = settingsShape,
                interactionSource = settingsInteraction,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier
                    .expressivePressScale(settingsInteraction, pressedScale = 0.88f)
                    .testTag("settings_button")
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(id = R.drawable.ic_settings),
                    contentDescription = stringResource(id = R.string.action_settings),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
