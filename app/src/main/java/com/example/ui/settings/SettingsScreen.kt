package com.example.ui.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.BuildConfig
import com.example.R
import com.example.data.CompassPreferences
import com.example.sensor.LocationDeclinationManager
import com.example.sensor.NorthReference
import com.example.sensor.SmoothingMode
import com.example.ui.compass.CompassDialSettings
import com.example.ui.compass.CompassViewModel
import com.example.ui.components.ConnectedSegmentGroup
import com.example.ui.components.ExpressiveLoadingIndicator
import com.example.ui.components.ExpressiveSwitch
import com.example.ui.components.SegmentOption
import com.example.ui.components.expressivePressScale
import com.example.ui.components.rememberMorphingPressShape
import com.example.ui.components.rememberMorphingSegmentedShape
import com.example.ui.theme.AppThemeState
import com.example.ui.theme.ContrastLevel
import com.example.ui.theme.ExpressiveSegmentedShapes
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.blendColor
import com.example.update.ReleaseInfo
import com.example.update.UpdateCheckResult
import com.example.update.UpdateChecker
import kotlinx.coroutines.launch

private sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data class Available(val release: ReleaseInfo) : UpdateUiState
    data object Error : UpdateUiState
}

/**
 * Dayfall-styled "Compact Expressive" Settings screen:
 * - Collapsing LargeTopAppBar with smooth title interpolation (32sp -> 20sp)
 * - Standalone rounded Contrast card with borderless tonal spring segments
 * - Tight 2.5dp grouped cards with 26dp outer / 6dp inner corners
 * - Active switches smoothly morph to tinted rounded pill cards with check/X thumb icons
 * - Expressive spring press-scale and corner morphing on every row and button
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CompassViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val compassState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var showThemeDialog by remember { mutableStateOf(false) }
    var showDialShapeDialog by remember { mutableStateOf(false) }
    var showNorthRefDialog by remember { mutableStateOf(false) }
    var showSmoothingDialog by remember { mutableStateOf(false) }
    var showCalibrationDialog by remember { mutableStateOf(false) }
    var showPermissionExplanationDialog by remember { mutableStateOf(false) }

    var licensesExpanded by remember { mutableStateOf(false) }
    var updateState by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Idle) }

    val outer = ExpressiveSegmentedShapes.OuterRadius
    val inner = ExpressiveSegmentedShapes.InnerRadius
    val gap = ExpressiveSegmentedShapes.GroupedGap

    BackHandler(enabled = true) {
        when {
            showThemeDialog -> showThemeDialog = false
            showDialShapeDialog -> showDialShapeDialog = false
            showNorthRefDialog -> showNorthRefDialog = false
            showSmoothingDialog -> showSmoothingDialog = false
            showCalibrationDialog -> showCalibrationDialog = false
            showPermissionExplanationDialog -> showPermissionExplanationDialog = false
            else -> onNavigateBack()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            CompassPreferences.setNorthReferenceMode(NorthReference.TRUE_NORTH, context)
            CompassPreferences.updateDeclinationFromLocation(context)
        } else {
            CompassPreferences.setNorthReferenceMode(NorthReference.MAGNETIC, context)
            CompassPreferences.updateDeclinationFromLocation(context)
        }
    }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentTheme = AppThemeState.themeMode,
            onThemeSelected = { mode ->
                CompassPreferences.setThemeMode(mode, context)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showDialShapeDialog) {
        DialShapeSelectionDialog(
            currentShape = CompassDialSettings.currentShape,
            onShapeSelected = { shape ->
                CompassPreferences.setDialShape(shape)
                showDialShapeDialog = false
            },
            onDismiss = { showDialShapeDialog = false }
        )
    }

    if (showNorthRefDialog) {
        NorthReferenceDialog(
            currentRef = CompassPreferences.northReference,
            onRefSelected = { ref ->
                showNorthRefDialog = false
                if (ref == NorthReference.TRUE_NORTH) {
                    if (LocationDeclinationManager.hasLocationPermission(context)) {
                        CompassPreferences.setNorthReferenceMode(NorthReference.TRUE_NORTH, context)
                    } else {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                } else {
                    CompassPreferences.setNorthReferenceMode(NorthReference.MAGNETIC, context)
                }
            },
            onDismiss = { showNorthRefDialog = false }
        )
    }

    if (showSmoothingDialog) {
        SmoothingSelectionDialog(
            currentMode = CompassPreferences.smoothingMode,
            onModeSelected = { mode ->
                CompassPreferences.setSmoothing(mode)
                showSmoothingDialog = false
            },
            onDismiss = { showSmoothingDialog = false }
        )
    }

    if (showCalibrationDialog) {
        CalibrationDialog(
            accuracy = compassState.accuracy,
            fieldStrength = compassState.fieldStrengthMicroTesla,
            onDismiss = { showCalibrationDialog = false }
        )
    }

    if (showPermissionExplanationDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionExplanationDialog = false },
            title = {
                Text(
                    text = stringResource(id = R.string.location_permission_dialog_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(id = R.string.location_permission_dialog_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPermissionExplanationDialog = false
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("location_permission_confirm")
                ) {
                    Text(
                        text = stringResource(id = R.string.permission_grant),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPermissionExplanationDialog = false },
                    modifier = Modifier.testTag("location_permission_dismiss")
                ) {
                    Text(
                        text = stringResource(id = R.string.permission_cancel),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            val collapsedFraction = scrollBehavior.state.collapsedFraction.coerceIn(0f, 1f)
            val titleSize = androidx.compose.ui.unit.lerp(
                MaterialTheme.typography.headlineLarge.fontSize,
                MaterialTheme.typography.titleLarge.fontSize,
                collapsedFraction
            )
            LargeTopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.title_settings),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = titleSize),
                        modifier = Modifier.testTag("settings_screen_title")
                    )
                },
                navigationIcon = {
                    val backInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onNavigateBack,
                        interactionSource = backInteraction,
                        modifier = Modifier
                            .expressivePressScale(backInteraction, pressedScale = 0.88f)
                            .testTag("back_button")
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(id = R.drawable.ic_arrow_back),
                            contentDescription = stringResource(id = R.string.action_back),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                ),
                collapsedHeight = 64.dp,
                expandedHeight = 120.dp,
                scrollBehavior = scrollBehavior
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                // ==========================================
                // SECTION 1: APPEARANCE
                // Standalone Contrast card matching Dayfall screenshot
                // ==========================================
                SettingsSectionHeader(title = stringResource(id = R.string.settings_category_appearance))
                ContrastSettingsCard(
                    selectedContrast = AppThemeState.contrastLevel,
                    onSelectContrast = { level ->
                        CompassPreferences.setContrastLevel(level, context)
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(gap),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val themeDesc = when (AppThemeState.themeMode) {
                        ThemeMode.SYSTEM -> stringResource(id = R.string.theme_system)
                        ThemeMode.LIGHT -> stringResource(id = R.string.theme_light)
                        ThemeMode.DARK -> stringResource(id = R.string.theme_dark)
                    }
                    SettingsRow(
                        title = stringResource(id = R.string.settings_theme_title),
                        description = themeDesc,
                        topRadius = outer,
                        bottomRadius = inner,
                        onClick = { showThemeDialog = true },
                        modifier = Modifier.testTag("setting_theme")
                    )

                    SettingsSwitchRow(
                        title = stringResource(id = R.string.settings_dynamic_color_title),
                        description = stringResource(id = R.string.settings_dynamic_color_desc),
                        checked = AppThemeState.dynamicColorEnabled,
                        topRadius = inner,
                        bottomRadius = outer,
                        onCheckedChange = { CompassPreferences.setDynamicColor(it, context) },
                        modifier = Modifier.testTag("setting_dynamic_color")
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // ==========================================
                // SECTION 2: COMPASS
                // ==========================================
                SettingsSectionHeader(title = stringResource(id = R.string.settings_category_compass))
                Column(
                    verticalArrangement = Arrangement.spacedBy(gap),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val northRefDesc = when (CompassPreferences.northReference) {
                        NorthReference.MAGNETIC -> stringResource(id = R.string.settings_north_ref_magnetic)
                        NorthReference.TRUE_NORTH -> stringResource(id = R.string.settings_north_ref_true)
                    }
                    SettingsRow(
                        title = stringResource(id = R.string.settings_north_ref_title),
                        description = northRefDesc,
                        topRadius = outer,
                        bottomRadius = inner,
                        onClick = { showNorthRefDialog = true },
                        modifier = Modifier.testTag("setting_north_reference")
                    )

                    SettingsRow(
                        title = stringResource(id = R.string.settings_declination_title),
                        description = CompassPreferences.declinationStatus,
                        topRadius = inner,
                        bottomRadius = inner,
                        onClick = {
                            if (!LocationDeclinationManager.hasLocationPermission(context)) {
                                showPermissionExplanationDialog = true
                            } else {
                                CompassPreferences.updateDeclinationFromLocation(context)
                            }
                        },
                        modifier = Modifier.testTag("setting_magnetic_declination")
                    )

                    val smoothingDesc = when (CompassPreferences.smoothingMode) {
                        SmoothingMode.ADAPTIVE -> stringResource(id = R.string.settings_smoothing_adaptive_desc)
                        SmoothingMode.HIGH_STABILITY -> stringResource(id = R.string.settings_smoothing_high_desc)
                        SmoothingMode.RESPONSIVE -> stringResource(id = R.string.settings_smoothing_low_desc)
                    }
                    SettingsRow(
                        title = stringResource(id = R.string.settings_smoothing_title),
                        description = smoothingDesc,
                        topRadius = inner,
                        bottomRadius = inner,
                        onClick = { showSmoothingDialog = true },
                        modifier = Modifier.testTag("setting_sensor_smoothing")
                    )

                    SettingsSwitchRow(
                        title = stringResource(id = R.string.settings_haptics_title),
                        description = stringResource(id = R.string.settings_haptics_desc),
                        checked = CompassPreferences.hapticsEnabled,
                        topRadius = inner,
                        bottomRadius = inner,
                        onCheckedChange = { CompassPreferences.setHaptics(it) },
                        modifier = Modifier.testTag("setting_haptic_feedback")
                    )

                    SettingsRow(
                        title = stringResource(id = R.string.settings_dial_shape_title),
                        description = stringResource(id = CompassDialSettings.currentShape.nameRes),
                        topRadius = inner,
                        bottomRadius = outer,
                        onClick = { showDialShapeDialog = true },
                        modifier = Modifier.testTag("setting_dial_shape")
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // ==========================================
                // SECTION 3: CALIBRATION
                // ==========================================
                SettingsSectionHeader(title = stringResource(id = R.string.settings_category_calibration))
                Surface(
                    shape = ExpressiveSegmentedShapes.single,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                            .testTag("setting_calibration_group")
                    ) {
                        Text(
                            text = stringResource(id = R.string.settings_calibration_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = stringResource(id = R.string.settings_calibration_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        val buttonInteraction = remember { MutableInteractionSource() }
                        val buttonShape = rememberMorphingPressShape(
                            interactionSource = buttonInteraction,
                            defaultRadius = 24.dp,
                            pressedRadius = 12.dp
                        )
                        Button(
                            onClick = { showCalibrationDialog = true },
                            shape = buttonShape,
                            interactionSource = buttonInteraction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .expressivePressScale(buttonInteraction, pressedScale = 0.96f)
                                .testTag("calibrate_button")
                        ) {
                            Text(
                                text = stringResource(id = R.string.action_calibrate),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // ==========================================
                // SECTION 4: UPDATES (hidden when BuildConfig.GITHUB_REPO is blank)
                // ==========================================
                if (UpdateChecker.isEnabled) {
                    Spacer(modifier = Modifier.height(24.dp))
                    SettingsSectionHeader(title = stringResource(id = R.string.settings_category_updates))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(gap),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val updateSubtitle = when (val state = updateState) {
                            UpdateUiState.Idle -> stringResource(id = R.string.settings_check_updates_idle)
                            UpdateUiState.Checking -> stringResource(id = R.string.settings_check_updates_checking)
                            UpdateUiState.UpToDate -> stringResource(id = R.string.settings_check_updates_up_to_date)
                            is UpdateUiState.Available -> stringResource(
                                id = R.string.settings_check_updates_available,
                                state.release.versionName
                            )
                            UpdateUiState.Error -> stringResource(id = R.string.settings_check_updates_error)
                        }

                        val checkInteraction = remember { MutableInteractionSource() }
                        val checkShape = rememberMorphingSegmentedShape(
                            interactionSource = checkInteraction,
                            topRadius = outer,
                            bottomRadius = inner
                        )

                        Surface(
                            onClick = {
                                if (updateState !is UpdateUiState.Checking) {
                                    updateState = UpdateUiState.Checking
                                    scope.launch {
                                        CompassPreferences.recordUpdateCheckTimestamp()
                                        updateState = when (val res = UpdateChecker.checkForUpdates()) {
                                            is UpdateCheckResult.UpdateAvailable -> UpdateUiState.Available(res.release)
                                            UpdateCheckResult.UpToDate -> UpdateUiState.UpToDate
                                            UpdateCheckResult.Disabled,
                                            UpdateCheckResult.Error -> UpdateUiState.Error
                                        }
                                    }
                                }
                            },
                            interactionSource = checkInteraction,
                            shape = checkShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .expressivePressScale(checkInteraction, pressedScale = 0.975f)
                                .testTag("setting_check_updates")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 18.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(id = R.string.settings_check_updates_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val updateEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                                    AnimatedContent(
                                        targetState = updateSubtitle,
                                        transitionSpec = {
                                            fadeIn(updateEffectsSpec)
                                                .togetherWith(fadeOut(updateEffectsSpec))
                                        },
                                        label = "update_subtitle"
                                    ) { text ->
                                        Text(
                                            text = text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                when (val state = updateState) {
                                    UpdateUiState.Checking -> {
                                        Spacer(modifier = Modifier.width(12.dp))
                                        ExpressiveLoadingIndicator(size = 24.dp)
                                    }
                                    is UpdateUiState.Available -> {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        TextButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(state.release.apkDownloadUrl))
                                                    )
                                                }
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("update_download_button")
                                        ) {
                                            Text(
                                                text = stringResource(id = R.string.settings_check_updates_action),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        }

                        SettingsSwitchRow(
                            title = stringResource(id = R.string.settings_auto_updates_title),
                            description = stringResource(id = R.string.settings_auto_updates_desc),
                            checked = CompassPreferences.autoCheckUpdates,
                            topRadius = inner,
                            bottomRadius = outer,
                            onCheckedChange = { CompassPreferences.setAutoCheckUpdatesEnabled(it) },
                            modifier = Modifier.testTag("setting_auto_updates")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // ==========================================
                // SECTION 5: ABOUT
                // ==========================================
                SettingsSectionHeader(title = stringResource(id = R.string.settings_category_about))
                Column(
                    verticalArrangement = Arrangement.spacedBy(gap),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SettingsRow(
                        title = stringResource(id = R.string.settings_version_title),
                        description = BuildConfig.VERSION_NAME,
                        topRadius = outer,
                        bottomRadius = inner,
                        onClick = null,
                        modifier = Modifier.testTag("setting_app_version")
                    )

                    val licenseInteraction = remember { MutableInteractionSource() }
                    val licenseShape = rememberMorphingSegmentedShape(
                        interactionSource = licenseInteraction,
                        topRadius = inner,
                        bottomRadius = if (UpdateChecker.isEnabled) inner else outer
                    )
                    Surface(
                        onClick = { licensesExpanded = !licensesExpanded },
                        interactionSource = licenseInteraction,
                        shape = licenseShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .expressivePressScale(licenseInteraction, pressedScale = 0.975f)
                            .testTag("setting_open_source_licenses")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp)
                        ) {
                            Text(
                                text = stringResource(id = R.string.settings_licenses_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(id = R.string.settings_licenses_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            AnimatedVisibility(
                                visible = licensesExpanded,
                                enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                                    expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
                                exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                                    shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec())
                            ) {
                                Text(
                                    text = stringResource(id = R.string.settings_licenses_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            }
                        }
                    }

                    if (UpdateChecker.isEnabled) {
                        SettingsRow(
                            title = stringResource(id = R.string.settings_source_code_title),
                            description = UpdateChecker.sourceCodeDisplay,
                            topRadius = inner,
                            bottomRadius = outer,
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(UpdateChecker.sourceCodeUrl))
                                    )
                                }
                            },
                            modifier = Modifier.testTag("setting_source_code")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ContrastSettingsCard(
    selectedContrast: ContrastLevel,
    onSelectContrast: (ContrastLevel) -> Unit
) {
    val descriptionRes = when (selectedContrast) {
        ContrastLevel.DEFAULT -> R.string.settings_contrast_desc_default
        ContrastLevel.MEDIUM -> R.string.settings_contrast_desc_medium
        ContrastLevel.HIGH -> R.string.settings_contrast_desc_high
    }

    val options = listOf(
        SegmentOption(ContrastLevel.DEFAULT, stringResource(id = R.string.contrast_default), "contrast_default"),
        SegmentOption(ContrastLevel.MEDIUM, stringResource(id = R.string.contrast_medium), "contrast_medium"),
        SegmentOption(ContrastLevel.HIGH, stringResource(id = R.string.contrast_high), "contrast_high")
    )

    Surface(
        shape = ExpressiveSegmentedShapes.single,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("setting_contrast")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Text(
                text = stringResource(id = R.string.settings_contrast_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Crossfade(
                targetState = descriptionRes,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "contrast_desc"
            ) { res ->
                Text(
                    text = stringResource(id = res),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            ConnectedSegmentGroup(
                options = options,
                selectedValue = selectedContrast,
                onSelect = onSelectContrast
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(
            start = 12.dp,
            end = 12.dp,
            bottom = 10.dp
        )
    )
}

@Composable
private fun SettingsRow(
    title: String,
    description: String,
    topRadius: Dp,
    bottomRadius: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val shape = rememberMorphingSegmentedShape(
            interactionSource = interactionSource,
            topRadius = topRadius,
            bottomRadius = bottomRadius
        )
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = modifier
                .fillMaxWidth()
                .expressivePressScale(interactionSource, pressedScale = 0.975f)
        ) {
            SettingsRowContent(title = title, description = description)
        }
    } else {
        Surface(
            shape = RoundedCornerShape(
                topStart = topRadius,
                topEnd = topRadius,
                bottomStart = bottomRadius,
                bottomEnd = bottomRadius
            ),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = modifier.fillMaxWidth()
        ) {
            SettingsRowContent(title = title, description = description)
        }
    }
}

@Composable
private fun SettingsRowContent(
    title: String,
    description: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Dayfall-style switch row: when toggled ON, the card smoothly animates to a softly
 * primary-tinted rounded pill card (like "Check automatically" in the reference screenshot).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    topRadius: Dp,
    bottomRadius: Dp,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val activeRadius = ExpressiveSegmentedShapes.OuterRadius
    val shape = rememberMorphingSegmentedShape(
        interactionSource = interactionSource,
        topRadius = if (checked) activeRadius else topRadius,
        bottomRadius = if (checked) activeRadius else bottomRadius
    )

    val tintFactor = when (AppThemeState.contrastLevel) {
        ContrastLevel.HIGH -> 0.16f
        ContrastLevel.MEDIUM -> 0.28f
        ContrastLevel.DEFAULT -> 0.36f
    }
    val targetColor = if (checked) {
        blendColor(
            MaterialTheme.colorScheme.surfaceContainer,
            MaterialTheme.colorScheme.primaryContainer,
            tintFactor
        )
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val containerColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "switch_row_bg"
    )

    Surface(
        onClick = { onCheckedChange(!checked) },
        interactionSource = interactionSource,
        shape = shape,
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource, pressedScale = 0.975f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            ExpressiveSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag("switch_${title.lowercase().replace(" ", "_")}")
            )
        }
    }
}
