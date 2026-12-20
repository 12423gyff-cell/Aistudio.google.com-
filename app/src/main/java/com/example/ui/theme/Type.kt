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
 * OpenType feature settings default (clean Arabic shaping across Faseh, Thick Naskh Swash, and Arsenica).
 */
const val ARSENICA_FONT_FEATURE_SETTINGS = ""

/** Backward-compatible alias so legacy references resolve safely. */
const val MILAN_SALT_FEATURE_SETTINGS = ARSENICA_FONT_FEATURE_SETTINGS

/**
 * Primary default Arabic font: Faseh (فصيح) with genuine Regular and Bold weights.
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
 * Secondary selectable Arabic font: Thick Naskh Swash.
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
 * Third selectable Arabic font: Arsenica Arabic Antiqua Extrabold.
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
        AppFontChoice.FASEH -> FasehFontFamily
        AppFontChoice.THICK_NASKH_SWASH -> ThickNaskhSwashFontFamily
        AppFontChoice.ARSENICA -> ArsenicaFontFamily
    }
}

fun fontResFor(choice: AppFontChoice, bold: Boolean = true): Int {
    return when (choice) {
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
            ?: ResourcesCompat.getFont(context, R.font.faseh_bold)
            ?: ResourcesCompat.getFont(context, R.font.arsenica_arabic_extrabold)
            ?: Typeface.DEFAULT_BOLD
    } catch (_: Exception) {
        Typeface.DEFAULT_BOLD
    }
}

/**
 * Reactive CompositionLocals driving 100% glitch-free live font switching across every screen
 * and nested component without leaving stale static fonts mixed in.
 */
val LocalAppFontChoice = staticCompositionLocalOf<AppFontChoice> { AppFontChoice.FASEH }
val LocalAppFontFamily = staticCompositionLocalOf<FontFamily> { FasehFontFamily }

// All legacy aliases resolve to FasehFontFamily as the safe primary default.
val MilanTitlesFontFamily = FasehFontFamily
val KhalidArtFontFamily = FasehFontFamily
val BushraFontFamily = FasehFontFamily
val AppFontFamily = FasehFontFamily
val QuranFontFamily = FasehFontFamily
val HadithFontFamily = FasehFontFamily
val AmiriFontFamily = FasehFontFamily
val ArefRuqaaFontFamily = FasehFontFamily
val CairoFontFamily = FasehFontFamily

/**
 * Builds a complete Material 3 Typography scale calibrated for the active Arabic font family.
 * Each font receives its optimal line-height multiplier so diacritics and swashes never clip.
 */
fun buildTypography(
    fontFamily: FontFamily,
    choice: AppFontChoice = AppFontChoice.FASEH
): Typography {
    val lineBoost = when (choice) {
        AppFontChoice.FASEH -> 1.02f
        AppFontChoice.THICK_NASKH_SWASH -> 1.06f
        AppFontChoice.ARSENICA -> 1.0f
    }
    return Typography(
        displayLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 36.sp,
            lineHeight = (52f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        displayMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = (46f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        displaySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            lineHeight = (42f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        headlineLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            lineHeight = (42f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = (38f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            lineHeight = (34f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            lineHeight = (35f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.5.sp,
            lineHeight = (30f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        titleSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.5.sp,
            lineHeight = (26f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 18.sp,
            lineHeight = (30f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = (27f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = (25f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.5.sp,
            lineHeight = (24f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.5.sp,
            lineHeight = (22f * lineBoost).sp,
            letterSpacing = 0.sp
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.5.sp,
            lineHeight = (20f * lineBoost).sp,
            letterSpacing = 0.sp
        )
    )
}

val Typography = buildTypography(FasehFontFamily, AppFontChoice.FASEH)
