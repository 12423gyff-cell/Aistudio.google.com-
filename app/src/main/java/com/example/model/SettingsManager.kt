package com.example.model

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppFontChoice(
    val key: String,
    val labelAr: String,
    val subtitleAr: String
) {
    LATEEF_EXTRABOLD(
        key = "lateef_extrabold",
        labelAr = "لطيف عريض",
        subtitleAr = "الأساسي · Lateef 800"
    ),
    FASEH(
        key = "faseh",
        labelAr = "فصيح",
        subtitleAr = "Faseh"
    ),
    THICK_NASKH_SWASH(
        key = "thick_naskh_swash",
        labelAr = "النسخ",
        subtitleAr = "Thick Naskh"
    ),
    ARSENICA(
        key = "arsenica",
        labelAr = "أرسينيكا",
        subtitleAr = "Arsenica"
    );

    companion object {
        fun fromKey(key: String?): AppFontChoice {
            return entries.firstOrNull { it.key == key } ?: LATEEF_EXTRABOLD
        }
    }
}

enum class PrayerNumeralStyle(
    val key: String,
    val labelAr: String,
    val sample: String
) {
    WESTERN(key = "western", labelAr = "إنجليزية", sample = "12:30"),
    ARABIC_INDIC(key = "arabic_indic", labelAr = "عربية", sample = "١٢:٣٠");

    fun format(text: String): String = when (this) {
        WESTERN -> text.map { ch ->
            when (ch) {
                '٠' -> '0'; '١' -> '1'; '٢' -> '2'; '٣' -> '3'; '٤' -> '4'
                '٥' -> '5'; '٦' -> '6'; '٧' -> '7'; '٨' -> '8'; '٩' -> '9'
                else -> ch
            }
        }.joinToString("")
        ARABIC_INDIC -> text.map { ch ->
            when (ch) {
                in '0'..'9' -> "٠١٢٣٤٥٦٧٨٩"[ch - '0']
                else -> ch
            }
        }.joinToString("")
    }

    companion object {
        fun fromKey(key: String?): PrayerNumeralStyle {
            return entries.firstOrNull { it.key == key } ?: WESTERN
        }
    }
}

class SettingsManager(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    // Strict explicit theme lock: 1 = Light, 2 = Dark (default).
    // Legacy value 0 ("Auto") is normalized to 2 (Dark) so the OS never hijacks app colors.
    private fun resolveLockedThemeMode(): Int {
        val stored = prefs.getInt("theme_mode", 2)
        return if (stored == 1) 1 else 2
    }

    private fun resolveInitialFontChoice(): AppFontChoice {
        val migratedKey = "migrated_default_font_lateef_v1"
        if (!prefs.getBoolean(migratedKey, false)) {
            prefs.edit()
                .putBoolean(migratedKey, true)
                .putString("app_font_choice", AppFontChoice.LATEEF_EXTRABOLD.key)
                .apply()
            return AppFontChoice.LATEEF_EXTRABOLD
        }
        return AppFontChoice.fromKey(prefs.getString("app_font_choice", AppFontChoice.LATEEF_EXTRABOLD.key))
    }

    private val _themeMode = MutableStateFlow(resolveLockedThemeMode())
    val themeMode: StateFlow<Int> = _themeMode.asStateFlow()

    private val _textSizeMultiplier = MutableStateFlow(prefs.getFloat("text_size_multiplier", 1.0f).coerceIn(0.85f, 1.50f))
    val textSizeMultiplier: StateFlow<Float> = _textSizeMultiplier.asStateFlow()

    private val _appFontChoice = MutableStateFlow(resolveInitialFontChoice())
    val appFontChoice: StateFlow<AppFontChoice> = _appFontChoice.asStateFlow()

    // Default 0.06f shows the HD wallpaper crisply in both Light & Dark modes; user can adjust 0%..75% in Settings
    private val _wallpaperOverlayAlpha = MutableStateFlow(prefs.getFloat("wallpaper_overlay_alpha", 0.06f).coerceIn(0f, 0.75f))
    val wallpaperOverlayAlpha: StateFlow<Float> = _wallpaperOverlayAlpha.asStateFlow()

    private val _appBackgroundId = MutableStateFlow(getInitialBackgroundId(appContext, prefs))
    val appBackgroundId: StateFlow<Int> = _appBackgroundId.asStateFlow()

    private fun getInitialBackgroundId(context: Context, prefs: SharedPreferences): Int {
        val defaultId = R.drawable.wp_emerald_arch_allah
        val validWallpapers = setOf(
            // General HD App Wallpapers (13 unique)
            R.drawable.wp_emerald_arch_allah,
            R.drawable.wp_islamic_window,
            R.drawable.wp_muslim_praying,
            R.drawable.wp_kaaba_corner,
            R.drawable.wp_makkah_clock_clouds,
            R.drawable.wp_kaaba_front,
            R.drawable.wp_dome_of_the_rock,
            R.drawable.wp_makkah_clock_sky,
            R.drawable.wp_kaaba_kiswah,
            R.drawable.wp_rug_heritage_green,
            R.drawable.wp_rug_turquoise_floral,
            R.drawable.wp_rug_ivory_plum,
            R.drawable.wp_rug_warm_amber,
            // Cloned / shared Prayer Times Mihrab Arch Backgrounds (7)
            R.drawable.bg_prayer_arch_01_royal_blue_white,
            R.drawable.bg_prayer_arch_02_crimson_cream,
            R.drawable.bg_prayer_arch_03_beige_royal_blue,
            R.drawable.bg_prayer_arch_04_silver_slate_teal,
            R.drawable.bg_prayer_arch_05_maroon_dark_wine,
            R.drawable.bg_prayer_arch_06_emerald_black,
            R.drawable.bg_prayer_arch_07_sapphire_navy
        )
        val savedId = prefs.getInt("app_background_id", defaultId)
        return if (savedId in validWallpapers) {
            try {
                context.resources.getResourceName(savedId)
                savedId
            } catch (e: Exception) {
                defaultId
            }
        } else {
            prefs.edit().putInt("app_background_id", defaultId).apply()
            defaultId
        }
    }

    private val _appAccentColorIndex = MutableStateFlow(prefs.getInt("app_accent_color_index", 0)) // 0=Gold, 1=Emerald, ...
    val appAccentColorIndex: StateFlow<Int> = _appAccentColorIndex.asStateFlow()

    private val _autoTurkishAdhanEnabled = MutableStateFlow(prefs.getBoolean("auto_turkish_adhan_enabled", false))
    val autoTurkishAdhanEnabled: StateFlow<Boolean> = _autoTurkishAdhanEnabled.asStateFlow()

    private val _autoIqamahEnabled = MutableStateFlow(prefs.getBoolean("auto_iqamah_enabled", false))
    val autoIqamahEnabled: StateFlow<Boolean> = _autoIqamahEnabled.asStateFlow()

    private val _prayerNumeralStyle = MutableStateFlow(
        PrayerNumeralStyle.fromKey(prefs.getString("prayer_numeral_style", PrayerNumeralStyle.WESTERN.key))
    )
    val prayerNumeralStyle: StateFlow<PrayerNumeralStyle> = _prayerNumeralStyle.asStateFlow()

    private val _azkarRailOnRight = MutableStateFlow(prefs.getBoolean("azkar_rail_on_right", true))
    val azkarRailOnRight: StateFlow<Boolean> = _azkarRailOnRight.asStateFlow()

    private val _azkarRailVerticalFraction = MutableStateFlow(
        prefs.getFloat("azkar_rail_vertical_fraction", 0.56f).coerceIn(0.14f, 0.84f)
    )
    val azkarRailVerticalFraction: StateFlow<Float> = _azkarRailVerticalFraction.asStateFlow()

    private val _hasCompletedOnboarding = MutableStateFlow(prefs.getBoolean("has_completed_onboarding_v1", false))
    val hasCompletedOnboarding: StateFlow<Boolean> = _hasCompletedOnboarding.asStateFlow()

    private val _dismissedTips = MutableStateFlow(
        (prefs.getStringSet("dismissed_smart_tips_v1", emptySet()) ?: emptySet()).toSet()
    )
    val dismissedTips: StateFlow<Set<String>> = _dismissedTips.asStateFlow()

    /**
     * Re-synchronizes locked theme & display settings from SharedPreferences on Activity resume
     * so returning to the app always restores the exact user-selected theme without OS drift.
     */
    fun syncFromPrefs() {
        val locked = resolveLockedThemeMode()
        if (_themeMode.value != locked) {
            _themeMode.value = locked
        }
        val savedMultiplier = prefs.getFloat("text_size_multiplier", 1.0f).coerceIn(0.85f, 1.50f)
        if (_textSizeMultiplier.value != savedMultiplier) {
            _textSizeMultiplier.value = savedMultiplier
        }
        val savedFont = AppFontChoice.fromKey(prefs.getString("app_font_choice", AppFontChoice.LATEEF_EXTRABOLD.key))
        if (_appFontChoice.value != savedFont) {
            _appFontChoice.value = savedFont
        }
        val savedOverlay = prefs.getFloat("wallpaper_overlay_alpha", 0.06f).coerceIn(0f, 0.75f)
        if (_wallpaperOverlayAlpha.value != savedOverlay) {
            _wallpaperOverlayAlpha.value = savedOverlay
        }
        val savedAccent = prefs.getInt("app_accent_color_index", 0)
        if (_appAccentColorIndex.value != savedAccent) {
            _appAccentColorIndex.value = savedAccent
        }
        val savedNumStyle = PrayerNumeralStyle.fromKey(
            prefs.getString("prayer_numeral_style", PrayerNumeralStyle.WESTERN.key)
        )
        if (_prayerNumeralStyle.value != savedNumStyle) {
            _prayerNumeralStyle.value = savedNumStyle
        }
        val savedRight = prefs.getBoolean("azkar_rail_on_right", true)
        if (_azkarRailOnRight.value != savedRight) {
            _azkarRailOnRight.value = savedRight
        }
        val savedFrac = prefs.getFloat("azkar_rail_vertical_fraction", 0.56f).coerceIn(0.14f, 0.84f)
        if (_azkarRailVerticalFraction.value != savedFrac) {
            _azkarRailVerticalFraction.value = savedFrac
        }
    }

    fun setThemeMode(mode: Int) {
        val locked = if (mode == 1) 1 else 2
        prefs.edit().putInt("theme_mode", locked).apply()
        _themeMode.value = locked
    }

    fun setAppFontChoice(choice: AppFontChoice) {
        if (_appFontChoice.value == choice && prefs.getString("app_font_choice", null) == choice.key) {
            return
        }
        prefs.edit()
            .putBoolean("migrated_default_font_faseh_v1", true)
            .putString("app_font_choice", choice.key)
            .apply()
        _appFontChoice.value = choice
        notifyWidgetsOfFontChange()
    }

    private fun notifyWidgetsOfFontChange() {
        listOf(
            "com.example.widget.ACTION_PRAYER_SYNC",
            "com.example.widget.ACTION_TASBEEH_SYNC",
            "com.example.widget.ACTION_ALARM_SYNC"
        ).forEach { action ->
            try {
                appContext.sendBroadcast(Intent(action).apply { setPackage(appContext.packageName) })
            } catch (_: Exception) {
            }
        }
    }

    fun setAutoTurkishAdhanEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("auto_turkish_adhan_enabled", enabled).apply()
        _autoTurkishAdhanEnabled.value = enabled
    }

    fun setAutoIqamahEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("auto_iqamah_enabled", enabled).apply()
        _autoIqamahEnabled.value = enabled
    }

    fun setTextSizeMultiplier(multiplier: Float) {
        val clamped = multiplier.coerceIn(0.85f, 1.50f)
        prefs.edit().putFloat("text_size_multiplier", clamped).apply()
        _textSizeMultiplier.value = clamped
    }

    fun setWallpaperOverlayAlpha(alpha: Float) {
        val clamped = alpha.coerceIn(0f, 0.75f)
        prefs.edit().putFloat("wallpaper_overlay_alpha", clamped).apply()
        _wallpaperOverlayAlpha.value = clamped
    }

    fun setAppBackgroundId(resId: Int) {
        prefs.edit().putInt("app_background_id", resId).apply()
        _appBackgroundId.value = resId
    }

    fun setAppAccentColorIndex(index: Int) {
        prefs.edit().putInt("app_accent_color_index", index).apply()
        _appAccentColorIndex.value = index
    }

    fun setPrayerNumeralStyle(style: PrayerNumeralStyle) {
        if (_prayerNumeralStyle.value == style && prefs.getString("prayer_numeral_style", null) == style.key) return
        prefs.edit().putString("prayer_numeral_style", style.key).apply()
        _prayerNumeralStyle.value = style
        notifyWidgetsOfFontChange()
    }

    fun setAzkarRailPosition(onRight: Boolean, verticalFraction: Float) {
        val clamped = verticalFraction.coerceIn(0.14f, 0.84f)
        prefs.edit()
            .putBoolean("azkar_rail_on_right", onRight)
            .putFloat("azkar_rail_vertical_fraction", clamped)
            .apply()
        _azkarRailOnRight.value = onRight
        _azkarRailVerticalFraction.value = clamped
    }

    fun markOnboardingCompleted() {
        prefs.edit().putBoolean("has_completed_onboarding_v1", true).apply()
        _hasCompletedOnboarding.value = true
    }

    fun markTipDismissed(tipKey: String) {
        val updated = _dismissedTips.value + tipKey
        prefs.edit().putStringSet("dismissed_smart_tips_v1", updated).apply()
        _dismissedTips.value = updated
    }

    fun replayOnboardingAndTips() {
        prefs.edit()
            .putBoolean("has_completed_onboarding_v1", false)
            .putStringSet("dismissed_smart_tips_v1", emptySet())
            .apply()
        _dismissedTips.value = emptySet()
        _hasCompletedOnboarding.value = false
    }

    companion object {
        @Volatile
        private var INSTANCE: SettingsManager? = null

        fun getInstance(context: Context): SettingsManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SettingsManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
