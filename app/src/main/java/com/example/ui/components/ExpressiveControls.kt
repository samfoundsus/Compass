package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalReduceMotion

/**
 * Applies lively Material 3 Expressive spring scale feedback on press.
 * Uses [MaterialTheme.motionScheme]'s fast spatial spring (instant snap when reduced motion is enabled).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.expressivePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "expressive_press_scale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Returns an animated [RoundedCornerShape] that morphs smoothly when pressed using
 * the active [MaterialTheme.motionScheme]'s fast spatial spring (instant when reduced motion is on).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberMorphingPressShape(
    interactionSource: MutableInteractionSource,
    defaultRadius: Dp = 24.dp,
    pressedRadius: Dp = 12.dp
): Shape {
    val isPressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (isPressed) pressedRadius else defaultRadius,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "morph_press_corner"
    )
    return RoundedCornerShape(corner)
}

/**
 * Returns an animated [RoundedCornerShape] with independent top and bottom corner radii
 * that spring-morph when state changes (e.g. grouped row → standalone pill when toggled ON)
 * or when pressed.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberMorphingSegmentedShape(
    interactionSource: MutableInteractionSource,
    topRadius: Dp,
    bottomRadius: Dp,
    pressedRadius: Dp = 14.dp
): Shape {
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedTop by animateDpAsState(
        targetValue = if (isPressed) pressedRadius else topRadius,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "seg_top_corner"
    )
    val animatedBottom by animateDpAsState(
        targetValue = if (isPressed) pressedRadius else bottomRadius,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "seg_bottom_corner"
    )
    return RoundedCornerShape(
        topStart = animatedTop,
        topEnd = animatedTop,
        bottomStart = animatedBottom,
        bottomEnd = animatedBottom
    )
}

/**
 * Compact Expressive Switch with check mark (ON) and X (OFF) thumb icons,
 * spring thumb motion, and light haptic feedback.
 */
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    Switch(
        checked = checked,
        onCheckedChange = { next ->
            if (enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(next)
            }
        },
        enabled = enabled,
        thumbContent = {
            Icon(
                imageVector = ImageVector.vectorResource(
                    id = if (checked) R.drawable.ic_check else R.drawable.ic_close
                ),
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize)
            )
        },
        colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            checkedIconColor = MaterialTheme.colorScheme.primary,
            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            uncheckedBorderColor = MaterialTheme.colorScheme.outline,
            uncheckedIconColor = MaterialTheme.colorScheme.surfaceContainerHighest
        ),
        modifier = modifier
    )
}

data class SegmentOption<T>(
    val value: T,
    val label: String,
    val testTag: String = ""
)

/**
 * Equal-width connected segmented toggle button group styled after Dayfall:
 * - Selected segment morphs into a full pill in `primaryContainer` with animated spring check icon.
 * - Unselected segments use clean tonal `surfaceContainerHigh` with no harsh outer border.
 * - Tight 3dp gap, spring corner & press-scale feedback, 48dp minimum touch target, non-truncating labels.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ConnectedSegmentGroup(
    options: List<SegmentOption<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = option.value == selectedValue
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()

            val outerRadius = 22.dp
            val innerDefault = 6.dp
            val pressedRadius = 10.dp

            val startTarget = when {
                isPressed -> pressedRadius
                isSelected || index == 0 -> outerRadius
                else -> innerDefault
            }
            val endTarget = when {
                isPressed -> pressedRadius
                isSelected || index == options.lastIndex -> outerRadius
                else -> innerDefault
            }

            val startCorner by animateDpAsState(
                targetValue = startTarget,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "seg_start_$index"
            )
            val endCorner by animateDpAsState(
                targetValue = endTarget,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "seg_end_$index"
            )
            val shape = RoundedCornerShape(
                topStart = startCorner,
                bottomStart = startCorner,
                topEnd = endCorner,
                bottomEnd = endCorner
            )

            val containerColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "seg_container_$index"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "seg_content_$index"
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
            ) {
                Surface(
                    onClick = {
                        if (!isSelected) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(option.value)
                        }
                    },
                    shape = shape,
                    color = containerColor,
                    contentColor = contentColor,
                    interactionSource = interactionSource,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 42.dp)
                        .expressivePressScale(interactionSource, pressedScale = 0.94f)
                        .semantics {
                            role = Role.RadioButton
                            selected = isSelected
                        }
                        .then(
                            if (option.testTag.isNotEmpty()) Modifier.testTag(option.testTag) else Modifier
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                                scaleIn(initialScale = 0.6f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                                expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                                scaleOut(targetScale = 0.6f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                                shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec())
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(id = R.drawable.ic_check),
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                        }

                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = contentColor,
                            textAlign = TextAlign.Center,
                            softWrap = true
                        )
                    }
                }
            }
        }
    }
}

/**
 * Morphing Material 3 Expressive [LoadingIndicator] for short waits,
 * automatically swapped to a static circular indicator when system "Remove animations" is enabled.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    if (LocalReduceMotion.current) {
        CircularProgressIndicator(
            progress = { 0.72f },
            strokeWidth = 2.5.dp,
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = modifier.size(size)
        )
    } else {
        LoadingIndicator(
            color = MaterialTheme.colorScheme.primary,
            modifier = modifier.size(size)
        )
    }
}

/**
 * Expressive wavy linear progress indicator for longer tasks,
 * automatically swapped to a static linear indicator when system "Remove animations" is enabled.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier
) {
    if (LocalReduceMotion.current) {
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = modifier.fillMaxWidth()
        )
    } else {
        LinearWavyProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = modifier.fillMaxWidth()
        )
    }
}
