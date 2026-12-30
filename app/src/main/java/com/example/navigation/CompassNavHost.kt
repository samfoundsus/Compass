package com.example.navigation

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.compass.CompassScreen
import com.example.ui.settings.SettingsScreen

private val ExpressiveSlideSpring = spring<IntOffset>(
    dampingRatio = 0.86f,
    stiffness = Spring.StiffnessMediumLow
)

private val ExpressiveFadeSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMedium
)

@Composable
fun CompassNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Compass.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = {
            slideInHorizontally(
                initialOffsetX = { (it * 0.30f).toInt() },
                animationSpec = ExpressiveSlideSpring
            ) + fadeIn(animationSpec = ExpressiveFadeSpring)
        },
        exitTransition = {
            slideOutHorizontally(
                targetOffsetX = { -(it * 0.22f).toInt() },
                animationSpec = ExpressiveSlideSpring
            ) + fadeOut(animationSpec = ExpressiveFadeSpring)
        },
        popEnterTransition = {
            slideInHorizontally(
                initialOffsetX = { -(it * 0.22f).toInt() },
                animationSpec = ExpressiveSlideSpring
            ) + fadeIn(animationSpec = ExpressiveFadeSpring)
        },
        popExitTransition = {
            slideOutHorizontally(
                targetOffsetX = { (it * 0.30f).toInt() },
                animationSpec = ExpressiveSlideSpring
            ) + fadeOut(animationSpec = ExpressiveFadeSpring)
        }
    ) {
        composable(route = Screen.Compass.route) {
            CompassScreen(
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        composable(route = Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
