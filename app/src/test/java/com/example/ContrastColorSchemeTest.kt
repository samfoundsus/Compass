package com.example

import com.example.ui.theme.ContrastLevel
import com.example.ui.theme.buildFallbackDarkColorScheme
import com.example.ui.theme.buildFallbackLightColorScheme
import com.example.ui.theme.contrastRatio
import com.example.update.UpdateChecker
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastColorSchemeTest {

    @Test
    fun allFallbackSchemesMeetTextAndOutlineContrast() {
        val schemes = buildList {
            ContrastLevel.entries.forEach { level ->
                add("Light-$level" to buildFallbackLightColorScheme(level))
                add("Dark-$level" to buildFallbackDarkColorScheme(level))
            }
        }

        for ((name, scheme) in schemes) {
            val textPairs = listOf(
                "onSurface/surface" to (scheme.onSurface to scheme.surface),
                "onBackground/background" to (scheme.onBackground to scheme.background),
                "onSurface/surfaceContainer" to (scheme.onSurface to scheme.surfaceContainer),
                "onSurface/surfaceContainerLow" to (scheme.onSurface to scheme.surfaceContainerLow),
                "onSurface/surfaceContainerHigh" to (scheme.onSurface to scheme.surfaceContainerHigh),
                "onSurface/surfaceContainerHighest" to (scheme.onSurface to scheme.surfaceContainerHighest),
                "onSurfaceVariant/surface" to (scheme.onSurfaceVariant to scheme.surface),
                "onSurfaceVariant/surfaceContainer" to (scheme.onSurfaceVariant to scheme.surfaceContainer),
                "onPrimary/primary" to (scheme.onPrimary to scheme.primary),
                "onPrimaryContainer/primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
                "onSecondaryContainer/secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
                "onTertiaryContainer/tertiaryContainer" to (scheme.onTertiaryContainer to scheme.tertiaryContainer),
                "onError/error" to (scheme.onError to scheme.error),
                "onErrorContainer/errorContainer" to (scheme.onErrorContainer to scheme.errorContainer)
            )

            for ((pairName, pair) in textPairs) {
                val ratio = contrastRatio(pair.first, pair.second)
                assertTrue(
                    "$name $pairName contrast $ratio must be >= 4.5",
                    ratio >= 4.5
                )
            }

            val uiPairs = listOf(
                "outline/surface" to (scheme.outline to scheme.surface),
                "outline/surfaceContainer" to (scheme.outline to scheme.surfaceContainer),
                "primary/surface" to (scheme.primary to scheme.surface),
                "primary/surfaceContainer" to (scheme.primary to scheme.surfaceContainer)
            )

            for ((pairName, pair) in uiPairs) {
                val ratio = contrastRatio(pair.first, pair.second)
                assertTrue(
                    "$name $pairName contrast $ratio must be >= 3.0",
                    ratio >= 3.0
                )
            }
        }
    }

    @Test
    fun higherContrastLevelsIncreaseTextAndOutlineContrast() {
        val lightDefault = buildFallbackLightColorScheme(ContrastLevel.DEFAULT)
        val lightMedium = buildFallbackLightColorScheme(ContrastLevel.MEDIUM)
        val lightHigh = buildFallbackLightColorScheme(ContrastLevel.HIGH)

        assertTrue(
            contrastRatio(lightMedium.onSurfaceVariant, lightMedium.surfaceContainer) >
                contrastRatio(lightDefault.onSurfaceVariant, lightDefault.surfaceContainer)
        )
        assertTrue(
            contrastRatio(lightHigh.onSurfaceVariant, lightHigh.surfaceContainer) >
                contrastRatio(lightMedium.onSurfaceVariant, lightMedium.surfaceContainer)
        )
        assertTrue(
            contrastRatio(lightHigh.outline, lightHigh.surfaceContainer) >
                contrastRatio(lightMedium.outline, lightMedium.surfaceContainer)
        )

        val darkDefault = buildFallbackDarkColorScheme(ContrastLevel.DEFAULT)
        val darkMedium = buildFallbackDarkColorScheme(ContrastLevel.MEDIUM)
        val darkHigh = buildFallbackDarkColorScheme(ContrastLevel.HIGH)

        assertTrue(
            contrastRatio(darkMedium.onSurfaceVariant, darkMedium.surfaceContainer) >
                contrastRatio(darkDefault.onSurfaceVariant, darkDefault.surfaceContainer)
        )
        assertTrue(
            contrastRatio(darkHigh.onSurfaceVariant, darkHigh.surfaceContainer) >
                contrastRatio(darkMedium.onSurfaceVariant, darkMedium.surfaceContainer)
        )
        assertTrue(
            contrastRatio(darkHigh.outline, darkHigh.surfaceContainer) >
                contrastRatio(darkMedium.outline, darkMedium.surfaceContainer)
        )
    }

    @Test
    fun updateCheckerSemverAndHttpsValidation() {
        assertTrue(UpdateChecker.isVersionNewer("v1.0.2", "1.0.1"))
        assertTrue(UpdateChecker.isVersionNewer("1.1.0", "1.0.9"))
        assertTrue(UpdateChecker.isVersionNewer("2.0.0", "1.9.9"))
        assertFalse(UpdateChecker.isVersionNewer("1.0.2", "1.0.2"))
        assertFalse(UpdateChecker.isVersionNewer("1.0.1", "1.0.2"))
        assertFalse(UpdateChecker.isVersionNewer("invalid", "1.0.0"))

        assertTrue(UpdateChecker.isValidHttpsUrl("https://github.com/org/repo/releases/download/v1.0.0/app.apk"))
        assertFalse(UpdateChecker.isValidHttpsUrl("http://github.com/org/repo/releases/download/v1.0.0/app.apk"))
        assertFalse(UpdateChecker.isValidHttpsUrl("javascript:alert(1)"))
    }
}
