package com.example.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.prayer.PrayerState
import com.example.prayer.PrayerUiState
import com.example.ui.theme.MILAN_SALT_FEATURE_SETTINGS
import com.example.ui.theme.MilanTitlesFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Seven authentic Mosque Clock Board themes backed by the 7 high-resolution Mihrab arch
 * artworks from prayer_times_backgrounds.zip, tuned for razor-sharp readability on both
 * light-interior (ivory/cream) and dark-interior (royal/emerald/wine/obsidian/navy) boards,
 * with automatic prayer-time switching and instant manual override synced to the widget.
 */
enum class MosqueBoardTheme(
    val id: String,
    val labelAr: String,
    val backgroundResId: Int,
    val isLightInterior: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val archBorder: Color,
    val primaryText: Color,
    val clockColor: Color,
    val timeAccent: Color,
    val headerBarStart: Color,
    val headerBarMid: Color,
    val headerBarEnd: Color,
    val amPmStart: Color,
    val amPmEnd: Color,
    val dividerGold: Color,
    val highlightRowBg: Color,
    val headerMuted: Color
) {
    ROYAL_BLUE_WHITE(
        id = "royal_blue_white",
        labelAr = "الأبيض الملكي",
        backgroundResId = R.drawable.bg_prayer_arch_01_royal_blue_white,
        isLightInterior = true,
        bgTop = Color(0xFF0A3E7E),
        bgBottom = Color(0xFF06254E),
        archBorder = Color(0xFFCFA34C),
        primaryText = Color(0xFF063737),
        clockColor = Color(0xFF053535),
        timeAccent = Color(0xFF0B2C7A),
        headerBarStart = Color(0xFF2962FF),
        headerBarMid = Color(0xFF5C4AD8),
        headerBarEnd = Color(0xFF56637B),
        amPmStart = Color(0xFF3958E5),
        amPmEnd = Color(0xFF5B48CC),
        dividerGold = Color(0xFFCFA34C),
        highlightRowBg = Color(0x1C0B2C7A),
        headerMuted = Color(0xFF1F4068)
    ),
    CRIMSON_CREAM(
        id = "crimson_cream",
        labelAr = "العنابي الكريمي",
        backgroundResId = R.drawable.bg_prayer_arch_02_crimson_cream,
        isLightInterior = true,
        bgTop = Color(0xFF6B1020),
        bgBottom = Color(0xFF38060F),
        archBorder = Color(0xFFC89D4A),
        primaryText = Color(0xFF2C1317),
        clockColor = Color(0xFF3B0E17),
        timeAccent = Color(0xFF7A1222),
        headerBarStart = Color(0xFF8C1829),
        headerBarMid = Color(0xFF6B1A33),
        headerBarEnd = Color(0xFF59434B),
        amPmStart = Color(0xFF8C1829),
        amPmEnd = Color(0xFF61162E),
        dividerGold = Color(0xFFC99D4A),
        highlightRowBg = Color(0x1A7A1222),
        headerMuted = Color(0xFF5E2B33)
    ),
    BEIGE_ROYAL_BLUE(
        id = "beige_royal_blue",
        labelAr = "الأزرق الكلاسيكي",
        backgroundResId = R.drawable.bg_prayer_arch_03_beige_royal_blue,
        isLightInterior = false,
        bgTop = Color(0xFF0B4E73),
        bgBottom = Color(0xFF06273B),
        archBorder = Color(0xFFE7C573),
        primaryText = Color(0xFFFFFFFF),
        clockColor = Color(0xFFFFFFFF),
        timeAccent = Color(0xFFFFD978),
        headerBarStart = Color(0xFF1678B5),
        headerBarMid = Color(0xFF1E5D94),
        headerBarEnd = Color(0xFF0D3959),
        amPmStart = Color(0xFF1B7DB8),
        amPmEnd = Color(0xFF124D7D),
        dividerGold = Color(0xFFE5C16A),
        highlightRowBg = Color(0x2EFFD978),
        headerMuted = Color(0xFFD9EEF9)
    ),
    SILVER_SLATE_TEAL(
        id = "silver_slate_teal",
        labelAr = "الزمردي الفضي",
        backgroundResId = R.drawable.bg_prayer_arch_04_silver_slate_teal,
        isLightInterior = false,
        bgTop = Color(0xFF28464B),
        bgBottom = Color(0xFF172B2F),
        archBorder = Color(0xFFE5C375),
        primaryText = Color(0xFFFBFDFC),
        clockColor = Color(0xFFFFFFFF),
        timeAccent = Color(0xFFF6D57E),
        headerBarStart = Color(0xFF3A727B),
        headerBarMid = Color(0xFF2F5B63),
        headerBarEnd = Color(0xFF203D42),
        amPmStart = Color(0xFF3E7882),
        amPmEnd = Color(0xFF284F56),
        dividerGold = Color(0xFFE2BE6C),
        highlightRowBg = Color(0x2CF6D57E),
        headerMuted = Color(0xFFD4E5E7)
    ),
    MAROON_DARK_WINE(
        id = "maroon_dark_wine",
        labelAr = "العنابي الليلي",
        backgroundResId = R.drawable.bg_prayer_arch_05_maroon_dark_wine,
        isLightInterior = false,
        bgTop = Color(0xFF611026),
        bgBottom = Color(0xFF27040E),
        archBorder = Color(0xFFF0C674),
        primaryText = Color(0xFFFFFBF4),
        clockColor = Color(0xFFFFFBF4),
        timeAccent = Color(0xFFFFD885),
        headerBarStart = Color(0xFF9C1E3E),
        headerBarMid = Color(0xFF7A1835),
        headerBarEnd = Color(0xFF4F0E22),
        amPmStart = Color(0xFFA32244),
        amPmEnd = Color(0xFF6B132C),
        dividerGold = Color(0xFFE8BF6D),
        highlightRowBg = Color(0x2EFFD885),
        headerMuted = Color(0xFFF5D8DF)
    ),
    EMERALD_BLACK(
        id = "emerald_black",
        labelAr = "الأسود الزمردي",
        backgroundResId = R.drawable.bg_prayer_arch_06_emerald_black,
        isLightInterior = false,
        bgTop = Color(0xFF12211F),
        bgBottom = Color(0xFF050A09),
        archBorder = Color(0xFFEEC567),
        primaryText = Color(0xFFFFFFFF),
        clockColor = Color(0xFFFFFFFF),
        timeAccent = Color(0xFFF7CF6C),
        headerBarStart = Color(0xFF1F544A),
        headerBarMid = Color(0xFF183D36),
        headerBarEnd = Color(0xFF122623),
        amPmStart = Color(0xFF235C51),
        amPmEnd = Color(0xFF163832),
        dividerGold = Color(0xFFE6BE62),
        highlightRowBg = Color(0x2CF7CF6C),
        headerMuted = Color(0xFFC8DBD7)
    ),
    SAPPHIRE_NAVY(
        id = "sapphire_navy",
        labelAr = "الكحلي الفجري",
        backgroundResId = R.drawable.bg_prayer_arch_07_sapphire_navy,
        isLightInterior = false,
        bgTop = Color(0xFF0D4A82),
        bgBottom = Color(0xFF041A36),
        archBorder = Color(0xFFF2CA6E),
        primaryText = Color(0xFFFFFFFF),
        clockColor = Color(0xFFFFFFFF),
        timeAccent = Color(0xFFFFD770),
        headerBarStart = Color(0xFF1E74C9),
        headerBarMid = Color(0xFF1B57A6),
        headerBarEnd = Color(0xFF0F3568),
        amPmStart = Color(0xFF227BD1),
        amPmEnd = Color(0xFF144B8F),
        dividerGold = Color(0xFFEBC368),
        highlightRowBg = Color(0x2EFFD770),
        headerMuted = Color(0xFFD2E5F8)
    );

    companion object {
        private const val PREFS_NAME = "prayer_settings"
        private const val KEY_THEME_ID = "mosque_board_theme_id"
        private const val KEY_AUTO_THEME = "mosque_board_auto_theme"

        fun fromId(id: String?): MosqueBoardTheme {
            return entries.find { it.id == id } ?: ROYAL_BLUE_WHITE
        }

        /**
         * Automatically maps the active/upcoming prayer time (plus late-night Qiyam)
         * across all 7 Mihrab arch backgrounds.
         */
        fun resolveForPrayer(prayerName: String?, hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): MosqueBoardTheme {
            val clean = prayerName?.trim().orEmpty()
            return when {
                clean.contains("الفجر") && hourOfDay in 0..2 -> MAROON_DARK_WINE
                clean.contains("الفجر") -> SAPPHIRE_NAVY
                clean.contains("الشروق") -> ROYAL_BLUE_WHITE
                clean.contains("الظهر") -> BEIGE_ROYAL_BLUE
                clean.contains("العصر") -> SILVER_SLATE_TEAL
                clean.contains("المغرب") -> CRIMSON_CREAM
                clean.contains("العشاء") -> EMERALD_BLACK
                else -> ROYAL_BLUE_WHITE
            }
        }

        fun isAutoThemeEnabled(context: Context): Boolean {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getBoolean(KEY_AUTO_THEME, true)
        }

        fun setAutoThemeEnabled(context: Context, enabled: Boolean) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_AUTO_THEME, enabled)
                .apply()
            notifyWidgetSync(context)
        }

        fun loadSaved(context: Context, activePrayerName: String? = null): MosqueBoardTheme {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val auto = prefs.getBoolean(KEY_AUTO_THEME, true)
            if (auto && !activePrayerName.isNullOrBlank()) {
                return resolveForPrayer(activePrayerName)
            }
            return fromId(prefs.getString(KEY_THEME_ID, ROYAL_BLUE_WHITE.id))
        }

        fun save(context: Context, theme: MosqueBoardTheme, isAuto: Boolean = false) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_THEME_ID, theme.id)
                .putBoolean(KEY_AUTO_THEME, isAuto)
                .apply()
            notifyWidgetSync(context)
        }

        private fun notifyWidgetSync(context: Context) {
            try {
                val intent = android.content.Intent("com.example.widget.ACTION_PRAYER_SYNC").apply {
                    setPackage(context.packageName)
                }
                context.sendBroadcast(intent)
            } catch (_: Exception) {}
        }
    }
}

/**
 * Computes 12-hour formatted Iqamah time (`h : mm` or `h:mm`) by adding `offsetMinutes`
 * to a 24-hour `HH:mm` Adhan time string.
 */
fun computeIqamahTime12Hour(adhanTime24: String, offsetMinutes: Int): String {
    val clean = adhanTime24
        .replace("٠", "0").replace("١", "1")
        .replace("٢", "2").replace("٣", "3").replace("٤", "4")
        .replace("٥", "5").replace("٦", "6").replace("٧", "7")
        .replace("٨", "8").replace("٩", "9").trim()
    val parts = clean.split(":")
    if (parts.size < 2) return adhanTime24
    val h = parts[0].toIntOrNull() ?: return adhanTime24
    val m = parts[1].take(2).toIntOrNull() ?: return adhanTime24
    val total = ((h * 60 + m + offsetMinutes) % 1440 + 1440) % 1440
    val newH24 = total / 60
    val newM = total % 60
    val h12 = if (newH24 % 12 == 0) 12 else newH24 % 12
    return String.format(Locale.US, "%d:%02d", h12, newM)
}

fun formatAdhanTime12Hour(adhanTime24: String): String = computeIqamahTime12Hour(adhanTime24, 0)

/**
 * Normalizes Arabic-Indic digits (٠-٩) to Western digits (0-9) so numeric years/dates stay
 * razor-sharp and unambiguous across all Arabic display fonts (including Faseh & Thick Naskh).
 */
fun toWesternDigits(input: String): String = input
    .replace('٠', '0').replace('١', '1').replace('٢', '2').replace('٣', '3').replace('٤', '4')
    .replace('٥', '5').replace('٦', '6').replace('٧', '7').replace('٨', '8').replace('٩', '9')

/**
 * Strips leading Arabic weekday from a combined Hijri date string so the weekday
 * is displayed cleanly once in the crown above the Hijri date.
 */
fun stripWeekdayFromHijri(hijriDate: String, dayNameAr: String): String {
    var result = hijriDate.trim()
    val weekdays = listOf("السبت", "الأحد", "الإثنين", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", dayNameAr)
    for (wd in weekdays) {
        if (wd.isNotBlank() && result.startsWith(wd)) {
            result = result.removePrefix(wd).trim().removePrefix("،").removePrefix("-").trim()
        }
    }
    return result.ifBlank { hijriDate.trim() }
}

private val MosqueVerses = listOf(
    "وَمَن يُؤْمِن بِاللَّهِ يَهْدِ قَلْبَهُ",
    "إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا",
    "وَذَكِّرْ فَإِنَّ الذِّكْرَىٰ تَنفَعُ الْمُؤْمِنِينَ",
    "رَبِّ إِنِّي ظَلَمْتُ نَفْسِي فَاغْفِرْ لِي",
    "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
    "فَاصْبِرْ صَبْرًا جَمِيلًا"
)

/**
 * Reference-accurate Mosque Clock Prayer Board composable matching the exact visual hierarchy:
 * - Full crisp Mihrab arch artwork from the 7 bundled backgrounds (zero muddy dimming)
 * - Top mosque silhouette + unobtrusive city & settings controls
 * - Crown: Day of week flanked by golden diamond lines + Hijri date + Gregorian date
 * - Oversized digital clock (`1 : 24`) with seconds (`48`) stacked above gradient `صباحاً/مساءً` pill
 * - Quranic verse framed by dual 8-point floral Islamic rosettes
 * - Gradient 3-column pill header bar (`الأذان` | `الصلاة` | `الإقامة`)
 * - 6 crisp prayer rows separated by warm golden hairline dividers
 * - Bottom Dhikr + symmetrical golden diamond flourish
 */
@Composable
fun MosqueClockPrayerBoard(
    state: PrayerUiState.Success,
    iqamahDurations: Map<String, Int>,
    selectedTheme: MosqueBoardTheme,
    weatherInfo: com.example.prayer.WeatherInfo? = null,
    isWeatherLoading: Boolean = false,
    onRefreshWeather: () -> Unit = {},
    isAutoTheme: Boolean = true,
    onCycleThemeMode: () -> Unit = {},
    onSelectTheme: (MosqueBoardTheme) -> Unit = {},
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeFont = com.example.ui.theme.LocalAppFontFamily.current
    val activeFontChoice = com.example.ui.theme.LocalAppFontChoice.current
    val boardMetrics = remember(activeFontChoice) { com.example.ui.theme.prayerBoardFontMetrics(activeFontChoice) }
    val numStyle = com.example.ui.theme.LocalPrayerNumeralStyle.current
    val numericFont = com.example.ui.theme.LocalNumericFontFamily.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val boardTz = remember(state.timezoneDisplayName) {
        if (state.timezoneDisplayName.isNotBlank()) TimeZone.getTimeZone(state.timezoneDisplayName) else TimeZone.getDefault()
    }
    val cal = remember(nowMillis, boardTz) {
        Calendar.getInstance(boardTz).apply { timeInMillis = nowMillis }
    }
    val dayOfWeekAr = remember(cal.get(Calendar.DAY_OF_WEEK)) {
        when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> "السبت"
            Calendar.SUNDAY -> "الأحد"
            Calendar.MONDAY -> "الإثنين"
            Calendar.TUESDAY -> "الثلاثاء"
            Calendar.WEDNESDAY -> "الأربعاء"
            Calendar.THURSDAY -> "الخميس"
            else -> "الجمعة"
        }
    }
    val gregorianDateAr = remember(cal.get(Calendar.DAY_OF_YEAR), boardTz) {
        val raw = try {
            SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ar")).apply { timeZone = boardTz }.format(cal.time)
        } catch (_: Exception) {
            SimpleDateFormat("yyyy/MM/dd", Locale.US).apply { timeZone = boardTz }.format(cal.time)
        }
        toWesternDigits(raw)
    }
    val cleanHijri = remember(state.timings.hijriDate, dayOfWeekAr) {
        toWesternDigits(stripWeekdayFromHijri(state.timings.hijriDate, dayOfWeekAr))
    }

    val (clockH12, isPm) = from24Hour(cal.get(Calendar.HOUR_OF_DAY))
    val clockMin = String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE))
    val clockSec = String.format(Locale.US, "%02d", cal.get(Calendar.SECOND))
    val amPmText = if (isPm) "مساءً" else "صباحاً"

    val verseIndex = remember(cal.get(Calendar.HOUR_OF_DAY)) {
        cal.get(Calendar.HOUR_OF_DAY) % MosqueVerses.size
    }

    val countdown = state.countdownState
    val isIqamahActive = countdown.state == PrayerState.IQAMAH

    val prayerRows = remember(state.timings, iqamahDurations) {
        listOf(
            Triple("الفجر", state.timings.fajr, iqamahDurations["الفجر"] ?: 20),
            Triple("الشروق", state.timings.sunrise, 15),
            Triple("الظهر", state.timings.dhuhr, iqamahDurations["الظهر"] ?: 15),
            Triple("العصر", state.timings.asr, iqamahDurations["العصر"] ?: 15),
            Triple("المغرب", state.timings.maghrib, iqamahDurations["المغرب"] ?: 10),
            Triple("العشاء", state.timings.isha, iqamahDurations["العشاء"] ?: 15)
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Main Iconic Mosque Clock Board Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mosque_prayer_board"),
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 14.dp,
            border = BorderStroke(2.2.dp, selectedTheme.archBorder),
            color = selectedTheme.bgBottom
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // 1. Full-HD Mihrab Arch Artwork Background (crystal clear, zero muddy overlay!)
                Image(
                    painter = painterResource(id = selectedTheme.backgroundResId),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.FillBounds
                )

                // 2. Physical Top-Left Live Weather Badge (`25°C` + thermometer/weather glyph)
                //    and Top-Right subtle Mosque / Settings trigger matching reference spandrels
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Surface(
                            onClick = onRefreshWeather,
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0x4DFFFFFF),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .minimumInteractiveComponentSize()
                                .testTag("prayer_board_weather_badge")
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0x5A0A213F), Color(0x3D0A213F))
                                        )
                                    )
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_weather_cloud_pill),
                                    contentDescription = "حالة الطقس",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(width = 30.dp, height = 20.dp)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = when {
                                            weatherInfo != null -> numStyle.format(weatherInfo.formattedTemp)
                                            isWeatherLoading -> "...°C"
                                            else -> "--°C"
                                        },
                                        style = TextStyle(
                                            fontFamily = numericFont,
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            shadow = androidx.compose.ui.graphics.Shadow(
                                                color = Color(0xCC021024),
                                                offset = Offset(0f, 1f),
                                                blurRadius = 4f
                                            )
                                        )
                                    )
                                    WeatherThermometerGlyph(
                                        symbol = weatherInfo?.symbol,
                                        tint = Color.White,
                                        accentGold = Color(0xFFFFD87A),
                                        modifier = Modifier.size(width = 12.dp, height = 18.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.align(Alignment.TopEnd),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = onOpenSettings,
                                shape = CircleShape,
                                color = Color(0x66061224),
                                border = BorderStroke(1.dp, selectedTheme.archBorder.copy(alpha = 0.72f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .testTag("prayer_board_tune_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = "تعديل أوقات الإقامة والأذان",
                                        tint = Color(0xFFFFD87A),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Foreground Content Carefully Positioned Inside the Mihrab Arch
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 84.dp, bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Day of Week flanked by delicate golden diamond lines (exact reference crown)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GoldenSideFlourish(
                            color = selectedTheme.dividerGold,
                            flip = false,
                            modifier = Modifier.width(38.dp).height(10.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = dayOfWeekAr,
                            maxLines = 1,
                            style = TextStyle(
                                fontFamily = activeFont,
                                fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                color = selectedTheme.timeAccent,
                                fontSize = (22f * boardMetrics.dateScale).sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        GoldenSideFlourish(
                            color = selectedTheme.dividerGold,
                            flip = true,
                            modifier = Modifier.width(38.dp).height(10.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Hijri Date
                    if (cleanHijri.isNotBlank()) {
                        Text(
                            text = numStyle.format(cleanHijri),
                            maxLines = 1,
                            style = TextStyle(
                                fontFamily = activeFont,
                                fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                color = selectedTheme.primaryText,
                                fontSize = (18f * boardMetrics.dateScale).sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        )
                    }

                    // Gregorian Date
                    Text(
                        text = numStyle.format(gregorianDateAr),
                        maxLines = 1,
                        style = TextStyle(
                            fontFamily = activeFont,
                            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                            color = selectedTheme.timeAccent,
                            fontSize = (15.5f * boardMetrics.dateScale).sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // HUGE Live Digital Clock (`1 : 24`) + Seconds (`48`) over Gradient `صباحاً/مساءً` Pill
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = numStyle.format("$clockH12 : $clockMin"),
                                style = TextStyle(
                                    fontFamily = numericFont,
                                    fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                    color = selectedTheme.clockColor,
                                    fontSize = 58.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-1).sp
                                )
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = numStyle.format(clockSec),
                                    style = TextStyle(
                                        fontFamily = numericFont,
                                        fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                        color = selectedTheme.clockColor,
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(selectedTheme.amPmStart, selectedTheme.amPmEnd)
                                            )
                                        )
                                        .padding(horizontal = 10.dp, vertical = 3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = amPmText,
                                        style = TextStyle(
                                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Quranic Verse flanked by 8-petal Islamic Rosettes (matching reference!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        IslamicVerseRosette(
                            color = selectedTheme.primaryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isIqamahActive) {
                                "الدعاء بين الأذان والإقامة لا يُرد"
                            } else {
                                MosqueVerses[verseIndex]
                            },
                            style = TextStyle(
                                fontFamily = activeFont,
                                fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                color = selectedTheme.primaryText,
                                fontSize = (16f * boardMetrics.verseScale).sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                lineHeight = (25f * boardMetrics.verseScale).sp
                            ),
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IslamicVerseRosette(
                            color = selectedTheme.primaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Live Iqamah Alert OR Compact Next Prayer Countdown Pill
                    Spacer(modifier = Modifier.height(10.dp))
                    if (isIqamahActive) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = if (selectedTheme.isLightInterior) {
                                selectedTheme.timeAccent.copy(alpha = 0.12f)
                            } else {
                                Color.Black.copy(alpha = 0.34f)
                            },
                            border = BorderStroke(1.4.dp, selectedTheme.dividerGold)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp, horizontal = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "المتبقي لإقامة صلاة ${countdown.currentPrayerName}",
                                    style = TextStyle(
                                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                        fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                        color = selectedTheme.timeAccent,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = numStyle.format(countdown.countdownText),
                                        style = TextStyle(
                                            fontFamily = numericFont,
                                            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                            color = selectedTheme.clockColor,
                                            fontSize = 36.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    } else {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedTheme.isLightInterior) {
                                Color.White.copy(alpha = 0.72f)
                            } else {
                                Color.Black.copy(alpha = 0.28f)
                            },
                            border = BorderStroke(1.dp, selectedTheme.dividerGold.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (countdown.state == PrayerState.PRAYING) {
                                        "أُقيمت صلاة ${countdown.currentPrayerName}"
                                    } else {
                                        "المتبقي لصلاة ${countdown.nextPrayerName}"
                                    },
                                    style = TextStyle(
                                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                        fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                        color = selectedTheme.primaryText,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = numStyle.format(countdown.countdownText),
                                        style = TextStyle(
                                            fontFamily = numericFont,
                                            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                            color = selectedTheme.timeAccent,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // 4. Iconic 3-Stop Gradient Pill Header Bar: الأذان | الصلاة | الإقامة
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        selectedTheme.headerBarStart,
                                        selectedTheme.headerBarMid,
                                        selectedTheme.headerBarEnd
                                    )
                                )
                            )
                            .padding(vertical = 8.dp, horizontal = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "الأذان",
                                maxLines = 1,
                                style = TextStyle(
                                    fontFamily = activeFont,
                                    fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                    color = Color.White,
                                    fontSize = (14.5f * boardMetrics.headerScale).sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "الصلاة",
                                maxLines = 1,
                                style = TextStyle(
                                    fontFamily = activeFont,
                                    fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                    color = Color.White,
                                    fontSize = (14.5f * boardMetrics.headerScale).sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                ),
                                modifier = Modifier.weight(1.08f)
                            )
                            Text(
                                text = "الإقامة",
                                maxLines = 1,
                                style = TextStyle(
                                    fontFamily = activeFont,
                                    fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                    color = Color.White,
                                    fontSize = (14.5f * boardMetrics.headerScale).sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // 5. Six Prayer Rows (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha) with golden hairline dividers
                    prayerRows.forEachIndexed { idx, (name, adhanTime24, iqamahOffset) ->
                        val isHighlighted = when (countdown.state) {
                            PrayerState.IQAMAH, PrayerState.PRAYING -> countdown.currentPrayerName == name
                            PrayerState.COUNTDOWN -> countdown.nextPrayerName == name
                        }
                        val adhan12 = numStyle.format(formatAdhanTime12Hour(adhanTime24).replace(":", " : "))
                        val iqamah12 = numStyle.format(computeIqamahTime12Hour(adhanTime24, iqamahOffset).replace(":", " : "))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isHighlighted) selectedTheme.highlightRowBg else Color.Transparent)
                                .then(
                                    if (isHighlighted) {
                                        Modifier.border(
                                            1.2.dp,
                                            selectedTheme.dividerGold.copy(alpha = 0.85f),
                                            RoundedCornerShape(12.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(onClick = onOpenSettings)
                                .padding(horizontal = 4.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Right Column (RTL Start): Adhan Time
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = adhan12,
                                    maxLines = 1,
                                    style = TextStyle(
                                        fontFamily = numericFont,
                                        fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                        color = selectedTheme.timeAccent,
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Center Column: Prayer Name
                            Text(
                                text = name,
                                maxLines = 1,
                                style = TextStyle(
                                    fontFamily = activeFont,
                                    fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                    color = selectedTheme.primaryText,
                                    fontSize = (23f * boardMetrics.nameScale).sp,
                                    fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.Center
                                ),
                                modifier = Modifier.weight(1.08f)
                            )

                            // Left Column (RTL End): Iqamah Time
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = iqamah12,
                                    maxLines = 1,
                                    style = TextStyle(
                                        fontFamily = numericFont,
                                        fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                                        color = selectedTheme.timeAccent,
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (idx < prayerRows.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color.Transparent,
                                                selectedTheme.dividerGold.copy(alpha = 0.72f),
                                                selectedTheme.dividerGold.copy(alpha = 0.90f),
                                                selectedTheme.dividerGold.copy(alpha = 0.72f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 6. Bottom Dhikr Strip + Centered Golden Star/Diamond Ornament (exact reference footer)
                    Text(
                        text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ سُبْحَانَ اللَّهِ الْعَظِيمِ",
                        maxLines = 1,
                        style = TextStyle(
                            fontFamily = activeFont,
                            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS,
                            color = selectedTheme.primaryText,
                            fontSize = (15.5f * boardMetrics.verseScale).sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    BottomGoldenDiamondDivider(
                        color = selectedTheme.dividerGold,
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(16.dp)
                    )
                }
            }
        }

        // 7. Interactive 7-Background Switcher Strip (Auto by Prayer Time + All 7 Mihrab Themes synced with Widget)
        MosqueThemeSelectorStrip(
            selectedTheme = selectedTheme,
            isAutoTheme = isAutoTheme,
            onEnableAuto = {
                if (!isAutoTheme) onCycleThemeMode()
            },
            onSelectTheme = onSelectTheme
        )
    }
}

@Composable
private fun MosqueThemeSelectorStrip(
    selectedTheme: MosqueBoardTheme,
    isAutoTheme: Boolean,
    onEnableAuto: () -> Unit,
    onSelectTheme: (MosqueBoardTheme) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xCC0A1626),
        border = BorderStroke(1.dp, selectedTheme.archBorder.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "خلفيات لوحة مواقيت الصلاة (التطبيق والويدجت)",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDF8EC)
                    )
                )
                Surface(
                    onClick = onEnableAuto,
                    shape = RoundedCornerShape(12.dp),
                    color = if (isAutoTheme) Color(0xFFE6C27A) else Color(0x33FFFFFF),
                    border = BorderStroke(1.dp, Color(0xFFE6C27A)),
                    modifier = Modifier.testTag("mosque_theme_mode_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "تلقائي حسب وقت الصلاة",
                            tint = if (isAutoTheme) Color(0xFF141B24) else Color(0xFFFFD87A),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "تلقائي",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (isAutoTheme) Color(0xFF141B24) else Color(0xFFFFF8E7)
                            )
                        )
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(MosqueBoardTheme.entries, key = { it.id }) { theme ->
                    val isSelected = !isAutoTheme && selectedTheme == theme
                    val isActiveAuto = isAutoTheme && selectedTheme == theme
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clickable { onSelectTheme(theme) }
                            .testTag("mosque_theme_chip_${theme.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 50.dp, height = 68.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (isSelected || isActiveAuto) 2.2.dp else 1.dp,
                                    color = if (isSelected || isActiveAuto) Color(0xFFFFD87A) else Color.White.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                        ) {
                            Image(
                                painter = painterResource(id = theme.backgroundResId),
                                contentDescription = theme.labelAr,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Text(
                            text = theme.labelAr,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected || isActiveAuto) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected || isActiveAuto) Color(0xFFFFD87A) else Color(0xFFE2E8F0)
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MosqueSilhouetteBadge(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Central onion dome
        val domePath = Path().apply {
            moveTo(w * 0.16f, h * 0.64f)
            cubicTo(w * 0.16f, h * 0.34f, w * 0.34f, h * 0.24f, w * 0.44f, h * 0.12f)
            cubicTo(w * 0.54f, h * 0.24f, w * 0.72f, h * 0.34f, w * 0.72f, h * 0.64f)
            close()
        }
        drawPath(domePath, color = tint)
        // Base arcade rectangle
        drawRect(
            color = tint,
            topLeft = Offset(w * 0.10f, h * 0.64f),
            size = androidx.compose.ui.geometry.Size(w * 0.68f, h * 0.24f)
        )
        // Right minaret
        drawRect(
            color = tint,
            topLeft = Offset(w * 0.81f, h * 0.26f),
            size = androidx.compose.ui.geometry.Size(w * 0.11f, h * 0.62f)
        )
        val minaretTip = Path().apply {
            moveTo(w * 0.79f, h * 0.26f)
            lineTo(w * 0.865f, h * 0.08f)
            lineTo(w * 0.94f, h * 0.26f)
            close()
        }
        drawPath(minaretTip, color = tint)
    }
}

@Composable
private fun GoldenSideFlourish(
    color: Color,
    flip: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val cy = size.height / 2f
        val dX = if (flip) w * 0.28f else w * 0.72f
        val dR = size.height * 0.36f
        drawLine(
            color = color,
            start = Offset(0f, cy),
            end = Offset(w, cy),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        val diamond = Path().apply {
            moveTo(dX, cy - dR)
            lineTo(dX + dR, cy)
            lineTo(dX, cy + dR)
            lineTo(dX - dR, cy)
            close()
        }
        drawPath(diamond, color = color)
    }
}

@Composable
private fun IslamicVerseRosette(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rOuter = size.minDimension * 0.46f
        val rInner = rOuter * 0.52f
        val path = Path()
        for (i in 0 until 16) {
            val angle = (i * PI / 8.0) - PI / 2.0
            val r = if (i % 2 == 0) rOuter else rInner
            val x = cx + (cos(angle) * r).toFloat()
            val y = cy + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = color, style = Stroke(width = 1.3.dp.toPx()))
        drawCircle(color = color, radius = rOuter * 0.22f, center = Offset(cx, cy))
    }
}

@Composable
private fun BottomGoldenDiamondDivider(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val cy = size.height / 2f
        val cx = w / 2f
        val starR = size.height * 0.48f

        drawLine(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, color)),
            start = Offset(0f, cy),
            end = Offset(cx - starR * 1.4f, cy),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.horizontalGradient(listOf(color, Color.Transparent)),
            start = Offset(cx + starR * 1.4f, cy),
            end = Offset(w, cy),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Centered 4-petal golden diamond star
        val star = Path().apply {
            moveTo(cx, cy - starR)
            quadraticTo(cx + starR * 0.22f, cy - starR * 0.22f, cx + starR, cy)
            quadraticTo(cx + starR * 0.22f, cy + starR * 0.22f, cx, cy + starR)
            quadraticTo(cx - starR * 0.22f, cy + starR * 0.22f, cx - starR, cy)
            quadraticTo(cx - starR * 0.22f, cy - starR * 0.22f, cx, cy - starR)
            close()
        }
        drawPath(star, color = color)
    }
}

@Composable
private fun WeatherThermometerGlyph(
    symbol: com.example.prayer.WeatherSymbol?,
    tint: Color,
    accentGold: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val tubeW = w * 0.34f
        val tubeTop = h * 0.08f
        val bulbR = w * 0.32f
        val bulbCy = h - bulbR - h * 0.05f
        val tubeBottom = bulbCy - bulbR * 0.45f

        val mercuryColor = when (symbol) {
            com.example.prayer.WeatherSymbol.RAIN,
            com.example.prayer.WeatherSymbol.STORM,
            com.example.prayer.WeatherSymbol.SNOW -> Color(0xFF7DD3FC)
            com.example.prayer.WeatherSymbol.FOG,
            com.example.prayer.WeatherSymbol.CLOUDY -> Color(0xFFE2E8F0)
            else -> accentGold
        }

        // Glass outline
        drawRoundRect(
            color = tint,
            topLeft = Offset(cx - tubeW / 2f, tubeTop),
            size = androidx.compose.ui.geometry.Size(tubeW, tubeBottom - tubeTop + bulbR * 0.5f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(tubeW / 2f, tubeW / 2f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(
            color = tint,
            radius = bulbR,
            center = Offset(cx, bulbCy),
            style = Stroke(width = 1.6.dp.toPx())
        )
        // Warm mercury column & bulb fill
        drawCircle(
            color = mercuryColor,
            radius = bulbR * 0.66f,
            center = Offset(cx, bulbCy)
        )
        drawLine(
            color = mercuryColor,
            start = Offset(cx, bulbCy - bulbR * 0.3f),
            end = Offset(cx, tubeTop + (tubeBottom - tubeTop) * 0.38f),
            strokeWidth = tubeW * 0.42f,
            cap = StrokeCap.Round
        )
    }
}
