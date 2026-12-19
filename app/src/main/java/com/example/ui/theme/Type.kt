package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * OpenType feature settings for Arsenica Arabic Antiqua Extrabold.
 * Uses clean default Arabic shaping (GSUB contains calt/liga/rlig/ss01-ss10, no 'salt' table).
 */
const val ARSENICA_FONT_FEATURE_SETTINGS = ""

/** Backward-compatible alias so any legacy reference resolves safely to Arsenica defaults. */
const val MILAN_SALT_FEATURE_SETTINGS = ARSENICA_FONT_FEATURE_SETTINGS

/**
 * Unified Arabic display & reading font (Arsenica Arabic Antiqua Extrabold) applied consistently
 * across the entire app: Azkar, Quranic verses, Hadiths, category titles, Settings,
 * navigation chrome, Prayer Times, Alarms, Tasbeeh, PNG exports, and Widgets.
 */
val ArsenicaFontFamily = FontFamily(
    Font(R.font.arsenica_arabic_extrabold, FontWeight.Normal),
    Font(R.font.arsenica_arabic_extrabold, FontWeight.Medium),
    Font(R.font.arsenica_arabic_extrabold, FontWeight.SemiBold),
    Font(R.font.arsenica_arabic_extrabold, FontWeight.Bold),
    Font(R.font.arsenica_arabic_extrabold, FontWeight.ExtraBold),
    Font(R.font.arsenica_arabic_extrabold, FontWeight.Black)
)

// All legacy aliases resolve to ArsenicaFontFamily so every screen shares one cohesive font.
val MilanTitlesFontFamily = ArsenicaFontFamily
val KhalidArtFontFamily = ArsenicaFontFamily
val BushraFontFamily = ArsenicaFontFamily
val AppFontFamily = ArsenicaFontFamily
val QuranFontFamily = ArsenicaFontFamily
val HadithFontFamily = ArsenicaFontFamily
val AmiriFontFamily = ArsenicaFontFamily
val ArefRuqaaFontFamily = ArsenicaFontFamily
val CairoFontFamily = ArsenicaFontFamily

// Full Material 3 Typography scale powered by ArsenicaFontFamily
// Tuned for crisp Arabic legibility and scaled globally by textSizeMultiplier in MyApplicationTheme.
val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = ArsenicaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 52.sp,
        letterSpacing = 0.sp
    ),
    displayMedium = TextStyle(
        fontFamily = ArsenicaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 46.sp,
        letterSpacing = 0.sp
    ),
    displaySmall = TextStyle(
        fontFamily = ArsenicaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 42.sp,
        letterSpacing = 0.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = ArsenicaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 42.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ArsenicaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 38.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = ArsenicaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = ArsenicaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 35.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = ArsenicaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.5.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = ArsenicaFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.5.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = ArsenicaFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = ArsenicaFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 27.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = ArsenicaFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.sp
    ),
    labelLarge = TextStyle(
        fontFamily = ArsenicaFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = ArsenicaFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.5.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = ArsenicaFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    )
)
