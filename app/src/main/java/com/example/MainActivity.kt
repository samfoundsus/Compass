package com.example

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.data.CompassPreferences
import com.example.navigation.CompassNavHost
import com.example.ui.theme.AppThemeState
import com.example.ui.theme.CompassTheme
import com.example.ui.theme.ThemeMode
import com.example.update.UpdateCheckResult
import com.example.update.UpdateChecker

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CompassPreferences.init(applicationContext)
        com.example.widget.CompassWidgetUpdateManager.startSensorStreamIfWidgetsExist(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            val systemDark = isSystemInDarkTheme()
            val isDark = when (AppThemeState.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Keep transparent system bar icon contrast synced with the active in-app theme mode
            LaunchedEffect(isDark) {
                val style = if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = style,
                    navigationBarStyle = style
                )
            }

            CompassTheme(
                darkTheme = isDark,
                dynamicColor = AppThemeState.dynamicColorEnabled,
                contrastLevel = AppThemeState.contrastLevel
            ) {
                val snackbarHostState = remember { SnackbarHostState() }
                val updateMessage = stringResource(id = R.string.snackbar_update_available)
                val updateAction = stringResource(id = R.string.settings_check_updates_action)

                // Silent automatic daily update check (only when GitHub repo is configured)
                LaunchedEffect(Unit) {
                    if (!UpdateChecker.isEnabled || !CompassPreferences.autoCheckUpdates) return@LaunchedEffect
                    val now = System.currentTimeMillis()
                    val lastCheck = CompassPreferences.getLastUpdateCheckMs()
                    if (now - lastCheck < UpdateChecker.AUTO_CHECK_INTERVAL_MS) return@LaunchedEffect

                    CompassPreferences.recordUpdateCheckTimestamp(now)
                    val result = UpdateChecker.checkForUpdates()
                    if (result is UpdateCheckResult.UpdateAvailable) {
                        val action = snackbarHostState.showSnackbar(
                            message = updateMessage,
                            actionLabel = updateAction,
                            duration = SnackbarDuration.Long
                        )
                        if (action == SnackbarResult.ActionPerformed) {
                            runCatching {
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(result.release.apkDownloadUrl)))
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        CompassNavHost()

                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        ) { data ->
                            Snackbar(
                                snackbarData = data,
                                shape = RoundedCornerShape(20.dp),
                                containerColor = MaterialTheme.colorScheme.inverseSurface,
                                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                                actionColor = MaterialTheme.colorScheme.inversePrimary
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        CompassPreferences.checkAndEnforcePermissionState(applicationContext)
        com.example.widget.CompassWidgetUpdateManager.startSensorStreamIfWidgetsExist(applicationContext)
    }
}
