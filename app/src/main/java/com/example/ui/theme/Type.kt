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
 * Fourth selectable Arabic font.
 */
val ArsenicaFontFamily = FontFamily(
    Font(R.font.arsenica_arabic_extrabold, FontWeight.Normal),
    Font(R.font.arsenica_arabic_extrabold, FontWeight.Medium),
    Font(R.font.arsenica_arabic_extrabold, FontWeight.SemiBold),
    Font(R.font.arsenica_arabic_extrabold, FontWeight.Bold),
    Font(R.font.arsenica_arabic_extrabold, FontWeight.ExtraBold),
    Font(R.font.arsenica_arabic_extrabold, FontWeight.Black)
)

/**
 * Fifth selectable Arabic font AND permanently fixed typography on the Mosque Prayer Board
 * (in-app, widget, and exported PNG card) at crisp ExtraBold 800 weight.
 */
val AlmaraiFontFamily = FontFamily(
    Font(R.font.almarai_regular, FontWeight.Normal),
    Font(R.font.almarai_regular, FontWeight.Medium),
    Font(R.font.almarai_bold, FontWeight.SemiBold),
    Font(R.font.almarai_bold, FontWeight.Bold),
    Font(R.font.almarai_extrabold, FontWeight.ExtraBold),
    Font(R.font.almarai_extrabold, FontWeight.Black)
)

/**
 * Primary dedicated numeric display font: Barlow Semi Condensed ExtraBold 800 —
 * razor-sharp condensed geometric numerals strictly for clocks, prayer times, seconds,
 * weather temperature, counters, and ayah medallions.
 */
val BarlowSemiCondensedFontFamily = FontFamily(
    Font(R.font.barlow_semi_condensed_regular, FontWeight.Normal),
    Font(R.font.barlow_semi_condensed_semibold, FontWeight.Medium),
    Font(R.font.barlow_semi_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_semi_condensed_bold, FontWeight.Bold),
    Font(R.font.barlow_semi_condensed_extrabold, FontWeight.ExtraBold),
    Font(R.font.barlow_semi_condensed_extrabold, FontWeight.Black)
)

/**
 * Bundled Uthmani Mushaf font used for rotating Quranic verses inside ornate brackets
 * on the Mosque Prayer Board and its exported screenshot card.
 */
val QuranUthmaniFontFamily = FontFamily(
    Font(R.font.quran_font, FontWeight.Normal),
    Font(R.font.quran_font, FontWeight.Medium),
    Font(R.font.quran_font, FontWeight.SemiBold),
    Font(R.font.quran_font, FontWeight.Bold),
    Font(R.font.quran_font, FontWeight.ExtraBold)
)

fun fontFamilyFor(choice: AppFontChoice): FontFamily {
    return when (choice) {
        AppFontChoice.LATEEF_EXTRABOLD -> LateefExtraBoldFontFamily
        AppFontChoice.FASEH -> FasehFontFamily
        AppFontChoice.THICK_NASKH_SWASH -> ThickNaskhSwashFontFamily
        AppFontChoice.ARSENICA -> ArsenicaFontFamily
        AppFontChoice.ALMARAI -> AlmaraiFontFamily
    }
}

fun fontResFor(choice: AppFontChoice, bold: Boolean = true): Int {
    return when (choice) {
        AppFontChoice.LATEEF_EXTRABOLD -> R.font.lateef_extrabold
        AppFontChoice.FASEH -> if (bold) R.font.faseh_bold else R.font.faseh_regular
        AppFontChoice.THICK_NASKH_SWASH -> R.font.thick_naskh_swash
        AppFontChoice.ARSENICA -> R.font.arsenica_arabic_extrabold
        AppFontChoice.ALMARAI -> if (bold) R.font.almarai_extrabold else R.font.almarai_regular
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
            ?: ResourcesCompat.getFont(context, R.font.almarai_extrabold)
            ?: ResourcesCompat.getFont(context, R.font.faseh_bold)
            ?: Typeface.DEFAULT_BOLD
    } catch (_: Exception) {
        Typeface.DEFAULT_BOLD
    }
}

/**
 * Resolves the dedicated numeric Typeface (Barlow Semi Condensed ExtraBold 800) for
 * Canvas-rendered clocks, prayer times, weather temperature & counters.
 */
fun resolveNumericTypeface(context: Context): Typeface {
    return try {
        ResourcesCompat.getFont(context, R.font.barlow_semi_condensed_extrabold)
            ?: resolveAppTypeface(context)
    } catch (_: Exception) {
        Typeface.DEFAULT_BOLD
    }
}

/**
 * Resolves the fixed Almarai ExtraBold 800 Typeface for Mosque Prayer Board Canvas rendering.
 */
fun resolveAlmaraiTypeface(context: Context, bold: Boolean = true): Typeface {
    return try {
        ResourcesCompat.getFont(
            context,
            if (bold) R.font.almarai_extrabold else R.font.almarai_bold
        ) ?: resolveAppTypeface(context, AppFontChoice.ALMARAI, bold)
    } catch (_: Exception) {
        Typeface.DEFAULT_BOLD
    }
}

/**
 * Resolves the bundled Uthmani Mushaf Typeface for Quranic verses on the Prayer Board & exporter.
 */
fun resolveQuranUthmaniTypeface(context: Context): Typeface {
    return try {
        ResourcesCompat.getFont(context, R.font.quran_font)
            ?: resolveAlmaraiTypeface(context, bold = false)
    } catch (_: Exception) {
        Typeface.DEFAULT
    }
}

/**
 * Reactive CompositionLocals driving glitch-free live font switching across every screen
 * while preserving Barlow Semi Condensed 800 strictly for clocks, prayer times & counters.
 */
val LocalAppFontChoice = staticCompositionLocalOf<AppFontChoice> { AppFontChoice.LATEEF_EXTRABOLD }
val LocalAppFontFamily = staticCompositionLocalOf<FontFamily> { LateefExtraBoldFontFamily }
val LocalNumericFontFamily = staticCompositionLocalOf<FontFamily> { BarlowSemiCondensedFontFamily }

/**
 * Calibrated optical size multipliers for the Mosque Prayer Board (both Compose & Widget Canvas).
 */
data class PrayerBoardFontMetrics(
    val nameScale: Float,
    val headerScale: Float,
    val dateScale: Float,
    val verseScale: Float
)

fun prayerBoardFontMetrics(choice: AppFontChoice): PrayerBoardFontMetrics = when (choice) {
    AppFontChoice.LATEEF_EXTRABOLD -> PrayerBoardFontMetrics(
        nameScale = 1.18f,
        headerScale = 1.14f,
        dateScale = 1.16f,
        verseScale = 1.12f
    )
    AppFontChoice.FASEH -> PrayerBoardFontMetrics(
        nameScale = 1.0f,
        headerScale = 0.98f,
        dateScale = 1.0f,
        verseScale = 0.98f
    )
    AppFontChoice.THICK_NASKH_SWASH -> PrayerBoardFontMetrics(
        nameScale = 0.88f,
        headerScale = 0.86f,
        dateScale = 0.88f,
        verseScale = 0.86f
    )
    AppFontChoice.ARSENICA -> PrayerBoardFontMetrics(
        nameScale = 0.95f,
        headerScale = 0.93f,
        dateScale = 0.95f,
        verseScale = 0.93f
    )
    AppFontChoice.ALMARAI -> PrayerBoardFontMetrics(
        nameScale = 1.0f,
        headerScale = 1.0f,
        dateScale = 1.0f,
        verseScale = 1.0f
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
        AppFontChoice.ALMARAI -> 1.0f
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
