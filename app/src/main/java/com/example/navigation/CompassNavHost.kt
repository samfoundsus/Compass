package com.example.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.ui.compass.CompassScreen
import com.example.ui.settings.SettingsScreen

/**
 * Hosts top-level screen transitions using AnimatedContent with fade + subtle scale (0.94x in / 0.97x out)
 * driven by the active [MaterialTheme.motionScheme] (automatically snaps when system animations are disabled).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CompassNavHost(
    modifier: Modifier = Modifier,
    startDestination: String = Screen.Compass.route
) {
    var currentRoute by rememberSaveable { mutableStateOf(startDestination) }

    BackHandler(enabled = currentRoute != Screen.Compass.route) {
        currentRoute = Screen.Compass.route
    }

    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    AnimatedContent(
        targetState = currentRoute,
        transitionSpec = {
            (fadeIn(animationSpec = effectsSpec) +
                scaleIn(initialScale = 0.94f, animationSpec = spatialSpec))
                .togetherWith(
                    fadeOut(animationSpec = effectsSpec) +
                        scaleOut(targetScale = 0.97f, animationSpec = spatialSpec)
                )
        },
        modifier = modifier,
        label = "screen_transition"
    ) { route ->
        when (route) {
            Screen.Settings.route -> SettingsScreen(
                onNavigateBack = { currentRoute = Screen.Compass.route }
            )
            else -> CompassScreen(
                onNavigateToSettings = { currentRoute = Screen.Settings.route }
            )
        }
    }
}
