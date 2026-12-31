package com.example.ui.settings

import android.hardware.SensorManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.sensor.NorthReference
import com.example.sensor.SmoothingMode
import com.example.ui.compass.CompassDialSettings
import com.example.ui.compass.CompassDialShape
import com.example.ui.theme.ThemeMode

@Composable
fun NorthReferenceDialog(
    currentRef: NorthReference,
    onRefSelected: (NorthReference) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        NorthReference.MAGNETIC to stringResource(id = R.string.settings_north_ref_magnetic),
        NorthReference.TRUE_NORTH to stringResource(id = R.string.settings_north_ref_true)
    )

    SingleChoiceSettingsDialog(
        title = stringResource(id = R.string.settings_north_ref_title),
        options = options,
        selected = currentRef,
        tagPrefix = "north_ref_",
        dismissTag = "north_ref_cancel",
        onSelected = onRefSelected,
        onDismiss = onDismiss
    )
}

@Composable
fun SmoothingSelectionDialog(
    currentMode: SmoothingMode,
    onModeSelected: (SmoothingMode) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        SmoothingMode.ADAPTIVE to stringResource(id = R.string.settings_smoothing_adaptive_desc),
        SmoothingMode.HIGH_STABILITY to stringResource(id = R.string.settings_smoothing_high_desc),
        SmoothingMode.RESPONSIVE to stringResource(id = R.string.settings_smoothing_low_desc)
    )

    SingleChoiceSettingsDialog(
        title = stringResource(id = R.string.settings_smoothing_title),
        options = options,
        selected = currentMode,
        tagPrefix = "smoothing_",
        dismissTag = "smoothing_cancel",
        onSelected = onModeSelected,
        onDismiss = onDismiss
    )
}

@Composable
fun ThemeSelectionDialog(
    currentTheme: ThemeMode,
    onThemeSelected: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        ThemeMode.SYSTEM to stringResource(id = R.string.theme_system),
        ThemeMode.LIGHT to stringResource(id = R.string.theme_light),
        ThemeMode.DARK to stringResource(id = R.string.theme_dark)
    )

    SingleChoiceSettingsDialog(
        title = stringResource(id = R.string.settings_theme_title),
        options = options,
        selected = currentTheme,
        tagPrefix = "theme_option_",
        dismissTag = "theme_dialog_dismiss_button",
        onSelected = onThemeSelected,
        onDismiss = onDismiss
    )
}

@Composable
fun DialShapeSelectionDialog(
    currentShape: CompassDialShape,
    onShapeSelected: (CompassDialShape) -> Unit,
    onDismiss: () -> Unit
) {
    val options = CompassDialSettings.availableShapes.map { shape ->
        shape to stringResource(id = shape.nameRes)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(id = R.string.settings_dial_shape_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
            ) {
                options.forEach { (shape, label) ->
                    val isSelected = shape == currentShape
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = isSelected,
                                onClick = { onShapeSelected(shape) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 12.dp, horizontal = 8.dp)
                            .testTag("dial_shape_option_${label.lowercase()}")
                    ) {
                        RadioButton(selected = isSelected, onClick = null)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dialog_dismiss_button")
            ) {
                Text(
                    text = stringResource(id = R.string.action_cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    )
}

@Composable
fun CalibrationDialog(
    accuracy: Int,
    fieldStrength: Float,
    onDismiss: () -> Unit
) {
    val accuracyText = when (accuracy) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> stringResource(id = R.string.calibration_accuracy_high)
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> stringResource(id = R.string.calibration_accuracy_medium)
        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> stringResource(id = R.string.calibration_accuracy_low)
        else -> stringResource(id = R.string.calibration_accuracy_unreliable)
    }

    val badgeColor = when (accuracy) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> MaterialTheme.colorScheme.primaryContainer
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.errorContainer
    }

    val badgeTextColor = when (accuracy) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> MaterialTheme.colorScheme.onPrimaryContainer
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onErrorContainer
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(id = R.string.calibration_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = badgeColor,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Text(
                        text = accuracyText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = badgeTextColor,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(id = R.string.calibration_field_strength, fieldStrength),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(id = R.string.calibration_instruction),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(id = R.string.calibration_field_normal),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("calibration_done_button")
            ) {
                Text(
                    text = stringResource(id = R.string.calibration_done),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    )
}

@Composable
private fun <T : Enum<T>> SingleChoiceSettingsDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    tagPrefix: String,
    dismissTag: String,
    onSelected: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
            ) {
                options.forEach { (value, label) ->
                    val isSelected = value == selected
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = isSelected,
                                onClick = { onSelected(value) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 12.dp, horizontal = 8.dp)
                            .testTag("$tagPrefix${value.name.lowercase()}")
                    ) {
                        RadioButton(selected = isSelected, onClick = null)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag(dismissTag)
            ) {
                Text(
                    text = stringResource(id = R.string.action_cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    )
}
