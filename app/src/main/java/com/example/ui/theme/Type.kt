package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font as GoogleComposeFont
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.example.R

private val googleFontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

private val googleSansFlex = GoogleFont("Google Sans Flex")
private val robotoFlex = GoogleFont("Roboto Flex")
private val systemSansSerif = DeviceFontFamilyName("sans-serif")

/**
 * Downloadable font family using Google Sans Flex with Roboto Flex and system sans-serif fallbacks.
 * Weights are capped at 600 for a calm, compact Material 3 Expressive hierarchy matching Dayfall.
 */
val AppFontFamily = FontFamily(
    GoogleComposeFont(googleFont = googleSansFlex, fontProvider = googleFontProvider, weight = FontWeight.Normal),
    GoogleComposeFont(googleFont = googleSansFlex, fontProvider = googleFontProvider, weight = FontWeight.Medium),
    GoogleComposeFont(googleFont = googleSansFlex, fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
    GoogleComposeFont(googleFont = robotoFlex, fontProvider = googleFontProvider, weight = FontWeight.Normal),
    GoogleComposeFont(googleFont = robotoFlex, fontProvider = googleFontProvider, weight = FontWeight.Medium),
    GoogleComposeFont(googleFont = robotoFlex, fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
    Font(familyName = systemSansSerif, weight = FontWeight.Normal),
    Font(familyName = systemSansSerif, weight = FontWeight.Medium),
    Font(familyName = systemSansSerif, weight = FontWeight.SemiBold)
)

/**
 * Calm Dayfall-inspired "Compact Expressive" typography scale:
 * - Large top bar title: 32sp / 500
 * - Collapsed top bar & dialog titles: 20sp / 500
 * - Section headers: 14sp / 500 in primary
 * - Row titles: 16sp / 500
 * - Body / supporting: 14sp / 400
 * - Buttons / segments / chips: 14sp / 500
 * - Captions (minimum anywhere): 12sp / 400
 * - No weight above 600, no wide letter spacing, no ALL CAPS.
 */
val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 44.sp,
        lineHeight = 50.sp,
        letterSpacing = (-0.3).sp
    ),
    displayMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.25).sp
    ),
    displaySmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.15).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp
    ),
    titleLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    ),
    labelLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    )
)
