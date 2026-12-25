package com.example.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle

/**
 * Curated, eye-friendly color harmonies derived directly from the app's Islamic wallpapers.
 * Every palette is tuned for effortless long-form reading in both Dark and Light modes
 * without harsh saturation or contrast fatigue.
 */
data class AppColorHarmony(
    val index: Int,
    val nameAr: String,
    val darkAccent: Color,
    val darkOnAccent: Color,
    val darkSurfaceTint: Color,
    val lightAccent: Color,
    val lightOnAccent: Color,
    val lightSurfaceTint: Color
)

object AppColorHarmonies {
    val all: List<AppColorHarmony> = listOf(
        // 0: Warm Amber Gold (Default Golden, Dark Gold, Vintage Calligraphy)
        AppColorHarmony(
            index = 0,
            nameAr = "ذهبي كهرماني",
            darkAccent = Color(0xFFE6C27A),
            darkOnAccent = Color(0xFF241902),
            darkSurfaceTint = Color(0xFF1A1E24),
            lightAccent = Color(0xFF8C6620),
            lightOnAccent = Color(0xFFFFFFFF),
            lightSurfaceTint = Color(0xFFFBF7EE)
        ),
        // 1: Silk Emerald (Emerald Silk, Emerald Leaves, Green Calligraphy)
        AppColorHarmony(
            index = 1,
            nameAr = "زمردي حريري",
            darkAccent = Color(0xFF63C29F),
            darkOnAccent = Color(0xFF06261B),
            darkSurfaceTint = Color(0xFF0E1F1D),
            lightAccent = Color(0xFF1C6E54),
            lightOnAccent = Color(0xFFFFFFFF),
            lightSurfaceTint = Color(0xFFF3F9F6)
        ),
        // 2: Teal Arabesque (Teal Gold Arabesque, Andalusian Tiles)
        AppColorHarmony(
            index = 2,
            nameAr = "فيروزي مذهب",
            darkAccent = Color(0xFF5BBBC2),
            darkOnAccent = Color(0xFF052427),
            darkSurfaceTint = Color(0xFF0D1E22),
            lightAccent = Color(0xFF156973),
            lightOnAccent = Color(0xFFFFFFFF),
            lightSurfaceTint = Color(0xFFF2F8F9)
        ),
        // 3: Midnight Sapphire (Navy Border, Midnight Star Pattern, Blue Carpet)
        AppColorHarmony(
            index = 3,
            nameAr = "كحلي ملكي",
            darkAccent = Color(0xFF83AEDB),
            darkOnAccent = Color(0xFF091D33),
            darkSurfaceTint = Color(0xFF101B29),
            lightAccent = Color(0xFF285585),
            lightOnAccent = Color(0xFFFFFFFF),
            lightSurfaceTint = Color(0xFFF4F7FB)
        ),
        // 4: Warm Bronze / Umber (Amber Calligraphy, Brown Brush, Geometric Gold)
        AppColorHarmony(
            index = 4,
            nameAr = "برونزي خطي",
            darkAccent = Color(0xFFD9A978),
            darkOnAccent = Color(0xFF281706),
            darkSurfaceTint = Color(0xFF1C1815),
            lightAccent = Color(0xFF85542B),
            lightOnAccent = Color(0xFFFFFFFF),
            lightSurfaceTint = Color(0xFFFAF5EF)
        ),
        // 5: Dusk Coral Rose (Dusk Minaret, Crimson Mosque, Red Mandala)
        AppColorHarmony(
            index = 5,
            nameAr = "غسقي مرجاني",
            darkAccent = Color(0xFFDE958E),
            darkOnAccent = Color(0xFF2D100D),
            darkSurfaceTint = Color(0xFF1F1619),
            lightAccent = Color(0xFF994A45),
            lightOnAccent = Color(0xFFFFFFFF),
            lightSurfaceTint = Color(0xFFFAF4F3)
        ),
        // 6: Calm Olive Sage (Soft Botanical & Nature Calm)
        AppColorHarmony(
            index = 6,
            nameAr = "زيتوني هادئ",
            darkAccent = Color(0xFFA2BF82),
            darkOnAccent = Color(0xFF1A260D),
            darkSurfaceTint = Color(0xFF151E16),
            lightAccent = Color(0xFF4F6B36),
            lightOnAccent = Color(0xFFFFFFFF),
            lightSurfaceTint = Color(0xFFF5F8F2)
        ),
        // 7: Twilight Plum (Soft Dusk Violet)
        AppColorHarmony(
            index = 7,
            nameAr = "بنفسجي ليلي",
            darkAccent = Color(0xFFB7A1DB),
            darkOnAccent = Color(0xFF1F1333),
            darkSurfaceTint = Color(0xFF181524),
            lightAccent = Color(0xFF634B8C),
            lightOnAccent = Color(0xFFFFFFFF),
            lightSurfaceTint = Color(0xFFF7F5FB)
        ),
        // 8: Pearl Silver / Slate (Charcoal Meem, Vintage Stone)
        AppColorHarmony(
            index = 8,
            nameAr = "فضي لؤلؤي",
            darkAccent = Color(0xFFBCC8D6),
            darkOnAccent = Color(0xFF16202B),
            darkSurfaceTint = Color(0xFF15191F),
            lightAccent = Color(0xFF4D5C6B),
            lightOnAccent = Color(0xFFFFFFFF),
            lightSurfaceTint = Color(0xFFF5F7F9)
        ),
        // 9: Serene Sky (Calm Horizon Cerulean)
        AppColorHarmony(
            index = 9,
            nameAr = "سماوي صافي",
            darkAccent = Color(0xFF72BEE0),
            darkOnAccent = Color(0xFF062130),
            darkSurfaceTint = Color(0xFF101D26),
            lightAccent = Color(0xFF1C6B8C),
            lightOnAccent = Color(0xFFFFFFFF),
            lightSurfaceTint = Color(0xFFF2F8FB)
        )
    )

    fun byIndex(index: Int): AppColorHarmony {
        return all.firstOrNull { it.index == index } ?: all[0]
    }
}

private val LightColorScheme = lightColorScheme(
    primary = md_theme_light_primary,
    onPrimary = md_theme_light_onPrimary,
    primaryContainer = md_theme_light_primaryContainer,
    onPrimaryContainer = md_theme_light_onPrimaryContainer,
    secondary = md_theme_light_secondary,
    onSecondary = md_theme_light_onSecondary,
    secondaryContainer = md_theme_light_secondaryContainer,
    onSecondaryContainer = md_theme_light_onSecondaryContainer,
    tertiary = md_theme_light_tertiary,
    onTertiary = md_theme_light_onTertiary,
    tertiaryContainer = md_theme_light_tertiaryContainer,
    onTertiaryContainer = md_theme_light_onTertiaryContainer,
    background = md_theme_light_background,
    onBackground = md_theme_light_onBackground,
    surface = md_theme_light_surface,
    onSurface = md_theme_light_onSurface,
    surfaceVariant = md_theme_light_surfaceVariant,
    onSurfaceVariant = md_theme_light_onSurfaceVariant,
    surfaceContainerLowest = md_theme_light_surfaceContainerLowest,
    surfaceContainerLow = md_theme_light_surfaceContainerLow,
    surfaceContainer = md_theme_light_surfaceContainer,
    surfaceContainerHigh = md_theme_light_surfaceContainerHigh,
    surfaceContainerHighest = md_theme_light_surfaceContainerHighest,
    outline = md_theme_light_outline,
    outlineVariant = md_theme_light_outlineVariant,
    inverseSurface = md_theme_light_inverseSurface,
    inverseOnSurface = md_theme_light_inverseOnSurface,
    error = md_theme_light_error,
    onError = md_theme_light_onError,
    errorContainer = md_theme_light_errorContainer,
    onErrorContainer = md_theme_light_onErrorContainer,
    scrim = md_theme_light_scrim
)

private val DarkColorScheme = darkColorScheme(
    primary = md_theme_dark_primary,
    onPrimary = md_theme_dark_onPrimary,
    primaryContainer = md_theme_dark_primaryContainer,
    onPrimaryContainer = md_theme_dark_onPrimaryContainer,
    secondary = md_theme_dark_secondary,
    onSecondary = md_theme_dark_onSecondary,
    secondaryContainer = md_theme_dark_secondaryContainer,
    onSecondaryContainer = md_theme_dark_onSecondaryContainer,
    tertiary = md_theme_dark_tertiary,
    onTertiary = md_theme_dark_onTertiary,
    tertiaryContainer = md_theme_dark_tertiaryContainer,
    onTertiaryContainer = md_theme_dark_onTertiaryContainer,
    background = md_theme_dark_background,
    onBackground = md_theme_dark_onBackground,
    surface = md_theme_dark_surface,
    onSurface = md_theme_dark_onSurface,
    surfaceVariant = md_theme_dark_surfaceVariant,
    onSurfaceVariant = md_theme_dark_onSurfaceVariant,
    surfaceContainerLowest = md_theme_dark_surfaceContainerLowest,
    surfaceContainerLow = md_theme_dark_surfaceContainerLow,
    surfaceContainer = md_theme_dark_surfaceContainer,
    surfaceContainerHigh = md_theme_dark_surfaceContainerHigh,
    surfaceContainerHighest = md_theme_dark_surfaceContainerHighest,
    outline = md_theme_dark_outline,
    outlineVariant = md_theme_dark_outlineVariant,
    inverseSurface = md_theme_dark_inverseSurface,
    inverseOnSurface = md_theme_dark_inverseOnSurface,
    error = md_theme_dark_error,
    onError = md_theme_dark_onError,
    errorContainer = md_theme_dark_errorContainer,
    onErrorContainer = md_theme_dark_onErrorContainer,
    scrim = md_theme_dark_scrim
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    textSizeMultiplier: Float = 1.0f,
    accentColorIndex: Int = 0,
    fontChoice: com.example.model.AppFontChoice = com.example.model.AppFontChoice.LATEEF_EXTRABOLD,
    prayerNumeralStyle: com.example.model.PrayerNumeralStyle = com.example.model.PrayerNumeralStyle.WESTERN,
    content: @Composable () -> Unit
) {
    // Strictly ignore OS dynamic colors and system Force Dark — deterministic palette only
    val baseColorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val harmony = AppColorHarmonies.byIndex(accentColorIndex)

    val selectedAccent = if (darkTheme) harmony.darkAccent else harmony.lightAccent
    val selectedOnAccent = if (darkTheme) harmony.darkOnAccent else harmony.lightOnAccent
    val harmonizedSurface = if (darkTheme) {
        lerp(baseColorScheme.surface, harmony.darkSurfaceTint, 0.55f)
    } else {
        lerp(baseColorScheme.surface, harmony.lightSurfaceTint, 0.65f)
    }
    val harmonizedSurfaceLow = if (darkTheme) {
        lerp(baseColorScheme.surfaceContainerLow, harmony.darkSurfaceTint, 0.45f)
    } else {
        lerp(baseColorScheme.surfaceContainerLow, harmony.lightSurfaceTint, 0.50f)
    }
    val harmonizedSurfaceContainer = if (darkTheme) {
        lerp(baseColorScheme.surfaceContainer, harmony.darkSurfaceTint, 0.45f)
    } else {
        lerp(baseColorScheme.surfaceContainer, harmony.lightSurfaceTint, 0.45f)
    }
    val harmonizedOutlineVariant = if (darkTheme) {
        lerp(baseColorScheme.outlineVariant, selectedAccent, 0.22f)
    } else {
        lerp(baseColorScheme.outlineVariant, selectedAccent, 0.20f)
    }

    val colorScheme = baseColorScheme.copy(
        primary = if (darkTheme) lerp(selectedAccent, Color.White, 0.14f) else lerp(selectedAccent, Color(0xFF10202E), 0.25f),
        onPrimary = selectedOnAccent,
        secondary = selectedAccent,
        onSecondary = selectedOnAccent,
        secondaryContainer = if (darkTheme) {
            lerp(harmonizedSurface, selectedAccent, 0.20f)
        } else {
            lerp(Color.White, selectedAccent, 0.14f)
        },
        onSecondaryContainer = if (darkTheme) {
            lerp(selectedAccent, Color.White, 0.25f)
        } else {
            lerp(selectedAccent, Color(0xFF141414), 0.28f)
        },
        surface = harmonizedSurface,
        surfaceContainerLow = harmonizedSurfaceLow,
        surfaceContainer = harmonizedSurfaceContainer,
        outlineVariant = harmonizedOutlineVariant
    )

    val activeFontFamily = fontFamilyFor(fontChoice)
    val baseTypography = buildTypography(activeFontFamily, fontChoice)

    fun TextStyle.scaled(multiplier: Float) = copy(
        fontSize = if (fontSize.isSp) fontSize * multiplier else fontSize,
        lineHeight = if (lineHeight.isSp) lineHeight * multiplier else lineHeight
    )

    val scaledTypography = baseTypography.copy(
        displayLarge = baseTypography.displayLarge.scaled(textSizeMultiplier),
        displayMedium = baseTypography.displayMedium.scaled(textSizeMultiplier),
        displaySmall = baseTypography.displaySmall.scaled(textSizeMultiplier),
        headlineLarge = baseTypography.headlineLarge.scaled(textSizeMultiplier),
        headlineMedium = baseTypography.headlineMedium.scaled(textSizeMultiplier),
        headlineSmall = baseTypography.headlineSmall.scaled(textSizeMultiplier),
        titleLarge = baseTypography.titleLarge.scaled(textSizeMultiplier),
        titleMedium = baseTypography.titleMedium.scaled(textSizeMultiplier),
        titleSmall = baseTypography.titleSmall.scaled(textSizeMultiplier),
        bodyLarge = baseTypography.bodyLarge.scaled(textSizeMultiplier),
        bodyMedium = baseTypography.bodyMedium.scaled(textSizeMultiplier),
        bodySmall = baseTypography.bodySmall.scaled(textSizeMultiplier),
        labelLarge = baseTypography.labelLarge.scaled(textSizeMultiplier),
        labelMedium = baseTypography.labelMedium.scaled(textSizeMultiplier),
        labelSmall = baseTypography.labelSmall.scaled(textSizeMultiplier)
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = scaledTypography
    ) {
        CompositionLocalProvider(
            LocalContentColor provides colorScheme.onSurface,
            LocalAppFontChoice provides fontChoice,
            LocalAppFontFamily provides activeFontFamily,
            LocalNumericFontFamily provides ArsenicaFontFamily,
            LocalPrayerNumeralStyle provides prayerNumeralStyle,
            androidx.compose.material3.LocalTextStyle provides scaledTypography.bodyMedium
        ) {
            content()
        }
    }
}
