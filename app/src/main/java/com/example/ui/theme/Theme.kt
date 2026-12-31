package com.example.ui.theme

import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * Global theme configuration state accessible across the app.
 */
object AppThemeState {
    var dynamicColorEnabled by mutableStateOf(true)
    var themeMode by mutableStateOf(ThemeMode.SYSTEM)
    var contrastLevel by mutableStateOf(ContrastLevel.DEFAULT)
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

/**
 * True when the user enabled system "Remove animations" (`ANIMATOR_DURATION_SCALE == 0f`).
 */
val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * Instant [MotionScheme] used when system animations are disabled.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val SnapMotionScheme: MotionScheme = object : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = snap()
}

private fun isSystemRemoveAnimationsEnabled(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}.getOrDefault(false)

@Composable
private fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    var reduceMotion by remember { mutableStateOf(isSystemRemoveAnimationsEnabled(context)) }

    DisposableEffect(context) {
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduceMotion = isSystemRemoveAnimationsEnabled(context)
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(uri, false, observer)
        }
        reduceMotion = isSystemRemoveAnimationsEnabled(context)
        onDispose {
            runCatching {
                context.contentResolver.unregisterContentObserver(observer)
            }
        }
    }

    return reduceMotion
}

/**
 * Interpolates between a base surface color and a tint color for subtle Material You tonal washes.
 */
fun blendColor(base: Color, tint: Color, factor: Float): Color {
    val f = factor.coerceIn(0f, 1f)
    return Color(
        red = base.red * (1f - f) + tint.red * f,
        green = base.green * (1f - f) + tint.green * f,
        blue = base.blue * (1f - f) + tint.blue * f,
        alpha = 1f
    )
}

/**
 * Builds the Dynamic Light color scheme using Android 12+ Monet engine
 * with a subtle wallpaper-derived tonal wash and explicit contrast adjustment.
 */
fun buildDynamicLightColorScheme(
    context: Context,
    contrast: ContrastLevel = AppThemeState.contrastLevel
): ColorScheme {
    val dynamic = dynamicLightColorScheme(context)
    val dynamicPrimary = dynamic.primary

    val baseNeutralBg = Color(0xFFF5F6FA)
    val tintedBg = blendColor(baseNeutralBg, dynamicPrimary, 0.05f)
    val tintedSurface = blendColor(baseNeutralBg, dynamicPrimary, 0.05f)
    val tintedContainerLowest = Color(0xFFFFFFFF)
    val tintedContainerLow = blendColor(Color(0xFFEBECEF), dynamicPrimary, 0.08f)
    val tintedContainer = blendColor(Color(0xFFE4E6EA), dynamicPrimary, 0.10f)
    val tintedContainerHigh = blendColor(Color(0xFFDDDFE5), dynamicPrimary, 0.12f)
    val tintedContainerHighest = blendColor(Color(0xFFD6D9E0), dynamicPrimary, 0.14f)
    val tintedSurfaceVariant = blendColor(Color(0xFFDEE1EB), dynamicPrimary, 0.07f)
    val tintedOutlineVariant = blendColor(Color(0xFFC3C7D2), dynamicPrimary, 0.06f)

    val base = dynamic.copy(
        background = tintedBg,
        surface = tintedSurface,
        surfaceContainerLowest = tintedContainerLowest,
        surfaceContainerLow = tintedContainerLow,
        surfaceContainer = tintedContainer,
        surfaceContainerHigh = tintedContainerHigh,
        surfaceContainerHighest = tintedContainerHighest,
        surfaceVariant = tintedSurfaceVariant,
        outlineVariant = tintedOutlineVariant
    )
    return applyContrastAdjustment(base, isDark = false, contrast = contrast)
}

/**
 * Builds the Dynamic Dark color scheme using the Android 12+ Monet engine
 * with a deep AMOLED-black background, subtle wallpaper-derived dynamic tint,
 * and explicit contrast adjustment.
 */
fun buildDynamicDarkColorScheme(
    context: Context,
    contrast: ContrastLevel = AppThemeState.contrastLevel
): ColorScheme {
    val dynamic = dynamicDarkColorScheme(context)
    val dynamicPrimary = dynamic.primary

    val backgroundAmoledBase = Color(0xFF010204)
    val tintedBg = blendColor(backgroundAmoledBase, dynamicPrimary, 0.12f)
    val tintedSurface = blendColor(backgroundAmoledBase, dynamicPrimary, 0.12f)

    val tintedContainerLowest = Color(0xFF000102)
    val tintedContainerLow = blendColor(Color(0xFF07080E), dynamicPrimary, 0.18f)
    val tintedContainer = blendColor(Color(0xFF0D1017), dynamicPrimary, 0.18f)
    val tintedContainerHigh = blendColor(Color(0xFF141720), dynamicPrimary, 0.18f)
    val tintedContainerHighest = blendColor(Color(0xFF1A1E28), dynamicPrimary, 0.18f)
    val tintedSurfaceVariant = blendColor(Color(0xFF151922), dynamicPrimary, 0.18f)
    val tintedOutlineVariant = blendColor(Color(0xFF1E222D), dynamicPrimary, 0.15f)

    val base = dynamic.copy(
        background = tintedBg,
        surface = tintedSurface,
        surfaceContainerLowest = tintedContainerLowest,
        surfaceContainerLow = tintedContainerLow,
        surfaceContainer = tintedContainer,
        surfaceContainerHigh = tintedContainerHigh,
        surfaceContainerHighest = tintedContainerHighest,
        surfaceVariant = tintedSurfaceVariant,
        outlineVariant = tintedOutlineVariant
    )
    return applyContrastAdjustment(base, isDark = true, contrast = contrast)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CompassTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    contrastLevel: ContrastLevel = AppThemeState.contrastLevel,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val reduceMotion = rememberReduceMotion()
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) {
                buildDynamicDarkColorScheme(context, contrastLevel)
            } else {
                buildDynamicLightColorScheme(context, contrastLevel)
            }
        }
        darkTheme -> buildFallbackDarkColorScheme(contrastLevel)
        else -> buildFallbackLightColorScheme(contrastLevel)
    }

    val motionScheme = if (reduceMotion) SnapMotionScheme else MotionScheme.expressive()

    CompositionLocalProvider(
        LocalSpacing provides Spacing(),
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}

object CompassThemeTokens {
    val spacing: Spacing
        @Composable
        @ReadOnlyComposable
        get() = LocalSpacing.current
}
