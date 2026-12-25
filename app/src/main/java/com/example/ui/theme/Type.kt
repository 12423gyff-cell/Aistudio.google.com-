package com.example.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.AppFontChoice
import com.example.model.SettingsManager

/**
 * OpenType feature settings default (clean Arabic shaping across all 4 bundled fonts).
 */
const val ARSENICA_FONT_FEATURE_SETTINGS = ""

/** Backward-compatible alias so legacy references resolve safely. */
const val MILAN_SALT_FEATURE_SETTINGS = ARSENICA_FONT_FEATURE_SETTINGS

/**
 * Primary default Arabic font: Lateef ExtraBold 800 — dignified, editorial, calm classic Arabic typography.
 */
val LateefExtraBoldFontFamily = FontFamily(
    Font(R.font.lateef_extrabold, FontWeight.Normal),
    Font(R.font.lateef_extrabold, FontWeight.Medium),
    Font(R.font.lateef_extrabold, FontWeight.SemiBold),
    Font(R.font.lateef_extrabold, FontWeight.Bold),
    Font(R.font.lateef_extrabold, FontWeight.ExtraBold),
    Font(R.font.lateef_extrabold, FontWeight.Black)
)

/**
 * Secondary selectable Arabic font: Faseh (فصيح) with genuine Regular and Bold weights.
 */
val FasehFontFamily = FontFamily(
    Font(R.font.faseh_regular, FontWeight.Normal),
    Font(R.font.faseh_regular, FontWeight.Medium),
    Font(R.font.faseh_bold, FontWeight.SemiBold),
    Font(R.font.faseh_bold, FontWeight.Bold),
    Font(R.font.faseh_bold, FontWeight.ExtraBold),
    Font(R.font.faseh_bold, FontWeight.Black)
)

/**
 * Third selectable Arabic font: Thick Naskh Swash.
 */
val ThickNaskhSwashFontFamily = FontFamily(
    Font(R.font.thick_naskh_swash, FontWeight.Normal),
    Font(R.font.thick_naskh_swash, FontWeight.Medium),
    Font(R.font.thick_naskh_swash, FontWeight.SemiBold),
    Font(R.font.thick_naskh_swash, FontWeight.Bold),
    Font(R.font.thick_naskh_swash, FontWeight.ExtraBold),
    Font(R.font.thick_naskh_swash, FontWeight.Black)
)

/**
 * Fourth selectable Arabic font AND dedicated numeric display font for clocks, prayer times & counters.
 */
val ArsenicaFontFamily = FontFamily(
    Font(R.font.arsenica_arabic_extrabold, FontWeight.Normal),
    Font(R.font.arsenica_arabic_extrabold, FontWeight.Medium),
    Font(R.font.arsenica_arabic_extrabold, FontWeight.SemiBold),
    Font(R.font.arsenica_arabic_extrabold, FontWeight.Bold),
    Font(R.font.arsenica_arabic_extrabold, FontWeight.ExtraBold),
    Font(R.font.arsenica_arabic_extrabold, FontWeight.Black)
)

fun fontFamilyFor(choice: AppFontChoice): FontFamily {
    return when (choice) {
        AppFontChoice.LATEEF_EXTRABOLD -> LateefExtraBoldFontFamily
        AppFontChoice.FASEH -> FasehFontFamily
        AppFontChoice.THICK_NASKH_SWASH -> ThickNaskhSwashFontFamily
        AppFontChoice.ARSENICA -> ArsenicaFontFamily
    }
}

fun fontResFor(choice: AppFontChoice, bold: Boolean = true): Int {
    return when (choice) {
        AppFontChoice.LATEEF_EXTRABOLD -> R.font.lateef_extrabold
        AppFontChoice.FASEH -> if (bold) R.font.faseh_bold else R.font.faseh_regular
        AppFontChoice.THICK_NASKH_SWASH -> R.font.thick_naskh_swash
        AppFontChoice.ARSENICA -> R.font.arsenica_arabic_extrabold
    }
}

fun resolveAppTypeface(
    context: Context,
    choice: AppFontChoice = SettingsManager.getInstance(context).appFontChoice.value,
    bold: Boolean = true
): Typeface {
    return try {
        ResourcesCompat.getFont(context, fontResFor(choice, bold))
            ?: ResourcesCompat.getFont(context, R.font.lateef_extrabold)
            ?: ResourcesCompat.getFont(context, R.font.faseh_bold)
            ?: ResourcesCompat.getFont(context, R.font.arsenica_arabic_extrabold)
            ?: Typeface.DEFAULT_BOLD
    } catch (_: Exception) {
        Typeface.DEFAULT_BOLD
    }
}

/**
 * Resolves the dedicated numeric Typeface (Arsenica) for Canvas-rendered clocks, prayer times & counters.
 */
fun resolveNumericTypeface(context: Context): Typeface {
    return try {
        ResourcesCompat.getFont(context, R.font.arsenica_arabic_extrabold)
            ?: resolveAppTypeface(context)
    } catch (_: Exception) {
        Typeface.DEFAULT_BOLD
    }
}

/**
 * Reactive CompositionLocals driving 100% glitch-free live font switching across every screen
 * while preserving Arsenica strictly for clocks, prayer times, and counters.
 */
val LocalAppFontChoice = staticCompositionLocalOf<AppFontChoice> { AppFontChoice.LATEEF_EXTRABOLD }
val LocalAppFontFamily = staticCompositionLocalOf<FontFamily> { LateefExtraBoldFontFamily }
val LocalNumericFontFamily = staticCompositionLocalOf<FontFamily> { ArsenicaFontFamily }
val LocalPrayerNumeralStyle = staticCompositionLocalOf<com.example.model.PrayerNumeralStyle> {
    com.example.model.PrayerNumeralStyle.WESTERN
}

/**
 * Calibrated optical size multipliers for the Mosque Prayer Board (both Compose & Widget Canvas)
 * so every selectable font renders with balanced, harmonious proportions without shrinking or overflowing.
 */
data class PrayerBoardFontMetrics(
    val nameScale: Float,
    val headerScale: Float,
    val dateScale: Float,
    val verseScale: Float
)

fun prayerBoardFontMetrics(choice: AppFontChoice): PrayerBoardFontMetrics = when (choice) {
    // Lateef ExtraBold has tall ascenders/descenders and a compact visual x-height -> boost gently.
    AppFontChoice.LATEEF_EXTRABOLD -> PrayerBoardFontMetrics(
        nameScale = 1.18f,
        headerScale = 1.14f,
        dateScale = 1.16f,
        verseScale = 1.12f
    )
    // Faseh has clean, well-proportioned letterforms.
    AppFontChoice.FASEH -> PrayerBoardFontMetrics(
        nameScale = 1.0f,
        headerScale = 0.98f,
        dateScale = 1.0f,
        verseScale = 0.98f
    )
    // Thick Naskh Swash has generous wide ornamental strokes -> trim slightly to prevent crowding.
    AppFontChoice.THICK_NASKH_SWASH -> PrayerBoardFontMetrics(
        nameScale = 0.88f,
        headerScale = 0.86f,
        dateScale = 0.88f,
        verseScale = 0.86f
    )
    // Arsenica Arabic ExtraBold is compact and crisp.
    AppFontChoice.ARSENICA -> PrayerBoardFontMetrics(
        nameScale = 0.95f,
        headerScale = 0.93f,
        dateScale = 0.95f,
        verseScale = 0.93f
    )
}

// All legacy aliases resolve to LateefExtraBoldFontFamily as the safe editorial primary default.
val MilanTitlesFontFamily = LateefExtraBoldFontFamily
val KhalidArtFontFamily = LateefExtraBoldFontFamily
val BushraFontFamily = LateefExtraBoldFontFamily
val AppFontFamily = LateefExtraBoldFontFamily
val QuranFontFamily = LateefExtraBoldFontFamily
val HadithFontFamily = LateefExtraBoldFontFamily
val AmiriFontFamily = LateefExtraBoldFontFamily
val ArefRuqaaFontFamily = LateefExtraBoldFontFamily
val CairoFontFamily = LateefExtraBoldFontFamily

/**
 * Builds a complete Material 3 Typography scale calibrated for dignified editorial readability.
 * Lateef ExtraBold gets tuned sizes and generous line-height so tashkeel and classic strokes shine.
 */
fun buildTypography(
    fontFamily: FontFamily,
    choice: AppFontChoice = AppFontChoice.LATEEF_EXTRABOLD
): Typography {
    val lineBoost = when (choice) {
        AppFontChoice.LATEEF_EXTRABOLD -> 1.08f
        AppFontChoice.FASEH -> 1.02f
        AppFontChoice.THICK_NASKH_SWASH -> 1.06f
        AppFontChoice.ARSENICA -> 1.0f
    }
    val sizeBoost = if (choice == AppFontChoice.LATEEF_EXTRABOLD) 1.08f else 1.0f
    return Typography(
        displayLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (36f * sizeBoost).sp,
            lineHeight = (50f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        displayMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (32f * sizeBoost).sp,
            lineHeight = (44f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        displaySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (28f * sizeBoost).sp,
            lineHeight = (40f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        headlineLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (28f * sizeBoost).sp,
            lineHeight = (40f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (24f * sizeBoost).sp,
            lineHeight = (36f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (22f * sizeBoost).sp,
            lineHeight = (33f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (22f * sizeBoost).sp,
            lineHeight = (34f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (18.5f * sizeBoost).sp,
            lineHeight = (29f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        titleSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (16.5f * sizeBoost).sp,
            lineHeight = (26f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18f * sizeBoost).sp,
            lineHeight = (30f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16f * sizeBoost).sp,
            lineHeight = (26f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (15f * sizeBoost).sp,
            lineHeight = (24f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (15.5f * sizeBoost).sp,
            lineHeight = (23f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (14.5f * sizeBoost).sp,
            lineHeight = (21f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (13.5f * sizeBoost).sp,
            lineHeight = (19f * lineBoost).sp,
            letterSpacing = 0.sp
        )
    )
}

val Typography = buildTypography(LateefExtraBoldFontFamily, AppFontChoice.LATEEF_EXTRABOLD)
