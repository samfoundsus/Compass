package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * User-selectable contrast level that works independently of the system contrast setting
 * (including Android 13 and older devices).
 */
enum class ContrastLevel {
    DEFAULT,
    MEDIUM,
    HIGH
}

/**
 * Computes WCAG 2.1 relative luminance for an sRGB [Color].
 */
fun relativeLuminance(color: Color): Double {
    fun channel(c: Float): Double {
        val v = c.coerceIn(0f, 1f).toDouble()
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
}

/**
 * Computes WCAG 2.1 contrast ratio between two sRGB [Color] values (range 1.0..21.0).
 */
fun contrastRatio(foreground: Color, background: Color): Double {
    val l1 = relativeLuminance(foreground)
    val l2 = relativeLuminance(background)
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05) / (darker + 0.05)
}

/**
 * Adjusts [foreground] toward pure white or black until it reaches at least [minRatio]
 * against [background]. Used to guarantee contrast on dynamic schemes independently of OS settings.
 */
fun ensureContrast(
    foreground: Color,
    background: Color,
    minRatio: Double,
    preferLighter: Boolean = relativeLuminance(background) < 0.45
): Color {
    if (contrastRatio(foreground, background) >= minRatio) return foreground
    val target = if (preferLighter) Color.White else Color.Black
    var best = target
    var low = 0f
    var high = 1f
    repeat(12) {
        val mid = (low + high) / 2f
        val candidate = blendColor(foreground, target, mid)
        if (contrastRatio(candidate, background) >= minRatio) {
            best = candidate
            high = mid
        } else {
            low = mid
        }
    }
    return best
}

/**
 * Builds neutral tonal fallback Light [ColorScheme] for the requested [ContrastLevel].
 */
fun buildFallbackLightColorScheme(contrast: ContrastLevel): ColorScheme = when (contrast) {
    ContrastLevel.DEFAULT -> lightColorScheme(
        primary = Color(0xFF285EA8),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD7E2FF),
        onPrimaryContainer = Color(0xFF001A40),
        secondary = Color(0xFF565E71),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDAE2F9),
        onSecondaryContainer = Color(0xFF131C2B),
        tertiary = Color(0xFF6B5373),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFF3DAFA),
        onTertiaryContainer = Color(0xFF25112C),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = Color(0xFFF5F6F8),
        onBackground = Color(0xFF1A1C20),
        surface = Color(0xFFF5F6F8),
        onSurface = Color(0xFF1A1C20),
        surfaceVariant = Color(0xFFE0E2EA),
        onSurfaceVariant = Color(0xFF43474E),
        outline = Color(0xFF636872),
        outlineVariant = Color(0xFFC4C6D0),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFEDEFF3),
        surfaceContainer = Color(0xFFE6E8EE),
        surfaceContainerHigh = Color(0xFFDFE2E9),
        surfaceContainerHighest = Color(0xFFD8DBE3)
    )

    ContrastLevel.MEDIUM -> lightColorScheme(
        primary = Color(0xFF1A4785),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFBFD4FF),
        onPrimaryContainer = Color(0xFF001433),
        secondary = Color(0xFF3E4657),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFC7D2EA),
        onSecondaryContainer = Color(0xFF0D1523),
        tertiary = Color(0xFF513B59),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFE3C4EC),
        onTertiaryContainer = Color(0xFF1D0B24),
        error = Color(0xFF93000A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFC4BE),
        onErrorContainer = Color(0xFF330002),
        background = Color(0xFFF7F8FA),
        onBackground = Color(0xFF101216),
        surface = Color(0xFFF7F8FA),
        onSurface = Color(0xFF101216),
        surfaceVariant = Color(0xFFD7DAE4),
        onSurfaceVariant = Color(0xFF2F333A),
        outline = Color(0xFF4A4E57),
        outlineVariant = Color(0xFF8C919C),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFE8EBF0),
        surfaceContainer = Color(0xFFDFE2EA),
        surfaceContainerHigh = Color(0xFFD5D9E2),
        surfaceContainerHighest = Color(0xFFCBCFD9)
    )

    ContrastLevel.HIGH -> lightColorScheme(
        primary = Color(0xFF0E3266),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFF1A4785),
        onPrimaryContainer = Color(0xFFFFFFFF),
        secondary = Color(0xFF262D3B),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFF3E4657),
        onSecondaryContainer = Color(0xFFFFFFFF),
        tertiary = Color(0xFF37223F),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFF513B59),
        onTertiaryContainer = Color(0xFFFFFFFF),
        error = Color(0xFF690005),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFFFFF),
        background = Color(0xFFFFFFFF),
        onBackground = Color(0xFF000000),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF000000),
        surfaceVariant = Color(0xFFCED2DC),
        onSurfaceVariant = Color(0xFF1A1D22),
        outline = Color(0xFF2B2E35),
        outlineVariant = Color(0xFF5C606A),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFECEFF4),
        surfaceContainer = Color(0xFFE1E5EC),
        surfaceContainerHigh = Color(0xFFD5DAE3),
        surfaceContainerHighest = Color(0xFFC8CED8)
    )
}

/**
 * Builds neutral tonal fallback Dark [ColorScheme] for the requested [ContrastLevel].
 * Preserves deep AMOLED-dark background with clear container separation and guaranteed contrast.
 */
fun buildFallbackDarkColorScheme(contrast: ContrastLevel): ColorScheme = when (contrast) {
    ContrastLevel.DEFAULT -> darkColorScheme(
        primary = Color(0xFFA8C7FA),
        onPrimary = Color(0xFF083063),
        primaryContainer = Color(0xFF1D3B68),
        onPrimaryContainer = Color(0xFFD3E3FD),
        secondary = Color(0xFFBCC7DB),
        onSecondary = Color(0xFF1E2838),
        secondaryContainer = Color(0xFF2B3546),
        onSecondaryContainer = Color(0xFFD8E3F8),
        tertiary = Color(0xFFD7BEE4),
        onTertiary = Color(0xFF33203E),
        tertiaryContainer = Color(0xFF422E4F),
        onTertiaryContainer = Color(0xFFF3DAFF),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF560004),
        errorContainer = Color(0xFF7D0008),
        onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF030508),
        onBackground = Color(0xFFE4E6EC),
        surface = Color(0xFF030508),
        onSurface = Color(0xFFE4E6EC),
        surfaceVariant = Color(0xFF181C26),
        onSurfaceVariant = Color(0xFFC0C4CF),
        outline = Color(0xFF7D8392),
        outlineVariant = Color(0xFF282D3A),
        surfaceContainerLowest = Color(0xFF010204),
        surfaceContainerLow = Color(0xFF0B0E15),
        surfaceContainer = Color(0xFF12161F),
        surfaceContainerHigh = Color(0xFF191E29),
        surfaceContainerHighest = Color(0xFF212634)
    )

    ContrastLevel.MEDIUM -> darkColorScheme(
        primary = Color(0xFFBDD6FF),
        onPrimary = Color(0xFF041C3D),
        primaryContainer = Color(0xFF274A7F),
        onPrimaryContainer = Color(0xFFE8F0FF),
        secondary = Color(0xFFCED8EB),
        onSecondary = Color(0xFF121A26),
        secondaryContainer = Color(0xFF364257),
        onSecondaryContainer = Color(0xFFECF2FF),
        tertiary = Color(0xFFE5CFF0),
        onTertiary = Color(0xFF22132B),
        tertiaryContainer = Color(0xFF523B61),
        onTertiaryContainer = Color(0xFFFAF0FF),
        error = Color(0xFFFFC7C0),
        onError = Color(0xFF420003),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFECEA),
        background = Color(0xFF020305),
        onBackground = Color(0xFFF1F3F8),
        surface = Color(0xFF020305),
        onSurface = Color(0xFFF1F3F8),
        surfaceVariant = Color(0xFF212633),
        onSurfaceVariant = Color(0xFFD6DAE4),
        outline = Color(0xFF9AA0B0),
        outlineVariant = Color(0xFF5B6170),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF0E121A),
        surfaceContainer = Color(0xFF171C27),
        surfaceContainerHigh = Color(0xFF212735),
        surfaceContainerHighest = Color(0xFF2B3242)
    )

    ContrastLevel.HIGH -> darkColorScheme(
        primary = Color(0xFFDAE8FF),
        onPrimary = Color(0xFF000000),
        primaryContainer = Color(0xFF9EC0FF),
        onPrimaryContainer = Color(0xFF000000),
        secondary = Color(0xFFE5ECFA),
        onSecondary = Color(0xFF000000),
        secondaryContainer = Color(0xFFB8C6DE),
        onSecondaryContainer = Color(0xFF000000),
        tertiary = Color(0xFFF2E2FA),
        onTertiary = Color(0xFF000000),
        tertiaryContainer = Color(0xFFD4B7E3),
        onTertiaryContainer = Color(0xFF000000),
        error = Color(0xFFFFDAD6),
        onError = Color(0xFF000000),
        errorContainer = Color(0xFFFFACA2),
        onErrorContainer = Color(0xFF000000),
        background = Color(0xFF000000),
        onBackground = Color(0xFFFFFFFF),
        surface = Color(0xFF000000),
        onSurface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFF2A303E),
        onSurfaceVariant = Color(0xFFEAECEF),
        outline = Color(0xFFC2C8D6),
        outlineVariant = Color(0xFF8C92A3),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF12161F),
        surfaceContainer = Color(0xFF1C222F),
        surfaceContainerHigh = Color(0xFF272E3E),
        surfaceContainerHighest = Color(0xFF333B4E)
    )
}

/**
 * Enhances a dynamic [ColorScheme] in place for [ContrastLevel.MEDIUM] and [ContrastLevel.HIGH]
 * so contrast works identically on Android 12/13+ regardless of the system contrast setting.
 */
fun applyContrastAdjustment(
    scheme: ColorScheme,
    isDark: Boolean,
    contrast: ContrastLevel
): ColorScheme {
    if (contrast == ContrastLevel.DEFAULT) {
        return scheme.copy(
            outline = ensureContrast(scheme.outline, scheme.surfaceContainer, 3.0, preferLighter = isDark),
            onSurfaceVariant = ensureContrast(scheme.onSurfaceVariant, scheme.surfaceContainer, 4.5, preferLighter = isDark)
        )
    }

    val isHigh = contrast == ContrastLevel.HIGH
    val textRatio = if (isHigh) 7.0 else 5.8
    val mutedTextRatio = if (isHigh) 6.5 else 5.0
    val outlineRatio = if (isHigh) 4.8 else 3.6
    val stepFactor = if (isHigh) 0.12f else 0.06f

    val bgTarget = if (isDark) Color.Black else Color.White
    val liftTarget = if (isDark) Color.White else Color.Black

    val bg = blendColor(scheme.background, bgTarget, if (isHigh) 0.65f else 0.25f)
    val surf = blendColor(scheme.surface, bgTarget, if (isHigh) 0.65f else 0.25f)
    val cLow = blendColor(scheme.surfaceContainerLow, liftTarget, stepFactor * 0.6f)
    val cMid = blendColor(scheme.surfaceContainer, liftTarget, stepFactor)
    val cHigh = blendColor(scheme.surfaceContainerHigh, liftTarget, stepFactor * 1.3f)
    val cHighest = blendColor(scheme.surfaceContainerHighest, liftTarget, stepFactor * 1.6f)

    val primary = ensureContrast(
        blendColor(scheme.primary, if (isDark) Color.White else Color.Black, if (isHigh) 0.35f else 0.18f),
        cMid,
        if (isHigh) 5.5 else 4.5,
        preferLighter = isDark
    )
    val onPrimary = ensureContrast(scheme.onPrimary, primary, textRatio, preferLighter = !isDark)

    val primaryContainer = if (isHigh) {
        blendColor(scheme.primary, if (isDark) Color.White else Color.Black, if (isDark) 0.20f else 0.18f)
    } else {
        blendColor(scheme.primaryContainer, if (isDark) scheme.primary else Color.Black, 0.14f)
    }
    val onPrimaryContainer = ensureContrast(
        if (isHigh) (if (isDark) Color.Black else Color.White) else scheme.onPrimaryContainer,
        primaryContainer,
        textRatio,
        preferLighter = relativeLuminance(primaryContainer) < 0.45
    )

    val secondaryContainer = if (isHigh) {
        blendColor(scheme.secondaryContainer, liftTarget, 0.18f)
    } else {
        blendColor(scheme.secondaryContainer, liftTarget, 0.08f)
    }
    val onSecondaryContainer = ensureContrast(
        scheme.onSecondaryContainer,
        secondaryContainer,
        textRatio,
        preferLighter = relativeLuminance(secondaryContainer) < 0.45
    )

    val tertiary = ensureContrast(
        blendColor(scheme.tertiary, if (isDark) Color.White else Color.Black, if (isHigh) 0.3f else 0.15f),
        cMid,
        4.5,
        preferLighter = isDark
    )
    val onTertiaryContainer = ensureContrast(
        scheme.onTertiaryContainer,
        scheme.tertiaryContainer,
        textRatio,
        preferLighter = relativeLuminance(scheme.tertiaryContainer) < 0.45
    )

    val onSurface = ensureContrast(
        if (isHigh) (if (isDark) Color.White else Color.Black) else scheme.onSurface,
        cHighest,
        textRatio,
        preferLighter = isDark
    )
    val onSurfaceVariant = ensureContrast(
        blendColor(scheme.onSurfaceVariant, liftTarget, if (isHigh) 0.45f else 0.20f),
        cHigh,
        mutedTextRatio,
        preferLighter = isDark
    )
    val outline = ensureContrast(
        blendColor(scheme.outline, liftTarget, if (isHigh) 0.45f else 0.22f),
        cMid,
        outlineRatio,
        preferLighter = isDark
    )
    val outlineVariant = ensureContrast(
        blendColor(scheme.outlineVariant, liftTarget, if (isHigh) 0.45f else 0.22f),
        cMid,
        if (isHigh) 3.0 else 1.8,
        preferLighter = isDark
    )

    return scheme.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiaryContainer = onTertiaryContainer,
        background = bg,
        onBackground = onSurface,
        surface = surf,
        onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant,
        surfaceContainerLowest = if (isDark) Color.Black else Color.White,
        surfaceContainerLow = cLow,
        surfaceContainer = cMid,
        surfaceContainerHigh = cHigh,
        surfaceContainerHighest = cHighest
    )
}
