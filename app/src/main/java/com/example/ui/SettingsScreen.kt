package com.example.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.SettingsManager
import com.example.prayer.PrayerViewModel
import com.example.ui.theme.AppColorHarmonies
import com.example.ui.theme.BushraFontFamily
import com.example.ui.theme.QuranFontFamily

private data class WallpaperItem(
    val titleAr: String,
    val drawableRes: Int,
    val recommendedAccentIndex: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    viewModel: ZikrViewModel = viewModel(),
    prayerViewModel: PrayerViewModel = viewModel()
) {
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager.getInstance(context) }

    val themeMode by settingsManager.themeMode.collectAsState()
    val textSizeMultiplier by settingsManager.textSizeMultiplier.collectAsState()
    val appFontChoice by settingsManager.appFontChoice.collectAsState()
    val prayerNumeralStyle by settingsManager.prayerNumeralStyle.collectAsState()
    val wallpaperOverlayAlpha by settingsManager.wallpaperOverlayAlpha.collectAsState()
    val appBackgroundId by settingsManager.appBackgroundId.collectAsState()
    val accentColorIndex by settingsManager.appAccentColorIndex.collectAsState()
    val autoTurkishAdhanEnabled by settingsManager.autoTurkishAdhanEnabled.collectAsState()
    val autoIqamahEnabled by settingsManager.autoIqamahEnabled.collectAsState()
    val playingAudio by prayerViewModel.currentPlayingAudio.collectAsState()

    var showPrayerAdjustmentsDialog by remember { mutableStateOf(false) }

    val colors = MaterialTheme.colorScheme

    if (showPrayerAdjustmentsDialog) {
        PrayerAdjustmentsSettingsDialog(
            viewModel = prayerViewModel,
            onDismiss = { showPrayerAdjustmentsDialog = false }
        )
    }

    BackHandler(onBack = onBackClick)

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "الإعدادات",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = colors.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = colors.surface.copy(alpha = 0.90f),
                    titleContentColor = colors.onSurface,
                    navigationIconContentColor = colors.onSurface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. App Identity Hero Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = colors.surface.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.35f)),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        border = BorderStroke(2.dp, colors.secondary),
                        modifier = Modifier.size(68.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo_1782755246317),
                            contentDescription = "شعار تطبيق حِصْنُ الْمُؤْمِنِ وَرَفِيقُهُ",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "حِصْنُ الْمُؤْمِنِ وَرَفِيقُهُ",
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.secondary
                        )
                        Text(
                            text = "أدعية وأذكار من الكتاب والسنة • ومواقيت الصلاة",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.secondaryContainer
                        ) {
                            Text(
                                text = "الإصدار 2.0 • محرك Adhan الفلكي",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // 2. Locked Theme Mode Selector (Dark / Light — independent of System Force Dark)
            SettingsCardContainer(
                title = "المظهر والسمة الثابتة",
                icon = Icons.Default.Contrast
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ThemePreviewOptionCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("theme_dark_button"),
                        title = "الوضع الليلي",
                        subtitle = "داكن مريح للعين",
                        isSelected = themeMode == 2,
                        previewSurface = Color(0xFF0E1924),
                        previewCard = Color(0xFF1A2C3E),
                        previewAccent = Color(0xFFF3CA6C),
                        previewText = Color(0xFFF4F7FA),
                        onClick = { settingsManager.setThemeMode(2) }
                    )

                    ThemePreviewOptionCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("theme_light_button"),
                        title = "الوضع النهاري",
                        subtitle = "فاتح عالي التباين",
                        isSelected = themeMode == 1,
                        previewSurface = Color(0xFFF8F4EC),
                        previewCard = Color(0xFFFFFFFF),
                        previewAccent = Color(0xFF9A6B00),
                        previewText = Color(0xFF14212E),
                        onClick = { settingsManager.setThemeMode(1) }
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = colors.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "حماية التباين مفعلة: ألوان التطبيق ثابتة ولا تتأثر بالوضع الليلي التلقائي للجهاز",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onTertiaryContainer
                        )
                    }
                }
            }

            // 3. Prayer Times, Adhan & Iqamah Section
            SettingsCardContainer(
                title = "مواقيت الصلاة والأذان والإقامة",
                icon = Icons.Default.NotificationsActive
            ) {
                SettingsToggleRow(
                    title = "صوت الأذان التلقائي",
                    subtitle = "يؤذن تلقائياً بصوت القارئ عثمان بن مشعل الحداد عند دخول وقت الصلاة بدقة",
                    statusTag = if (autoTurkishAdhanEnabled) "مفعل" else "معطل",
                    isStatusPositive = autoTurkishAdhanEnabled,
                    isChecked = autoTurkishAdhanEnabled,
                    testTag = "toggle_auto_adhan",
                    onCheckedChange = { enabled ->
                        settingsManager.setAutoTurkishAdhanEnabled(enabled)
                        prayerViewModel.toggleAutoTurkishAdhan(enabled)
                    }
                )

                HorizontalDivider(
                    color = colors.outlineVariant,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )

                SettingsToggleRow(
                    title = "صوت الإقامة التلقائي",
                    subtitle = "تنبيه الإقامة تلقائياً بعد انتهاء المدة المحددة لكل فريضة",
                    statusTag = if (autoIqamahEnabled) "مفعل" else "معطل",
                    isStatusPositive = autoIqamahEnabled,
                    isChecked = autoIqamahEnabled,
                    testTag = "toggle_auto_iqamah",
                    onCheckedChange = { enabled ->
                        settingsManager.setAutoIqamahEnabled(enabled)
                        prayerViewModel.toggleAutoIqamah(enabled)
                    }
                )

                HorizontalDivider(
                    color = colors.outlineVariant,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )

                // Open Prayer Adjustments Dialog
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPrayerAdjustmentsDialog = true }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .testTag("open_prayer_adjustments_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = "طريقة الحساب وتعديل الدقائق والإقامة",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.secondary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "اختيار الهيئة الفلكية، مذهب العصر، تعديل دقائق الأذان، ومدة الإقامة",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.secondaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "فتح الإعدادات",
                                tint = colors.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = colors.outlineVariant,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )

                // Audio Test Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (playingAudio?.isAdhan == true) {
                        Button(
                            onClick = { prayerViewModel.stopAudio() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_stop_adhan_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.error,
                                contentColor = colors.onError
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إيقاف الأذان", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { prayerViewModel.playAdhanPreview() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_preview_adhan_button"),
                            border = BorderStroke(1.2.dp, colors.secondary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.secondary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تجربة الأذان", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (playingAudio != null && playingAudio?.isAdhan == false) {
                        Button(
                            onClick = { prayerViewModel.stopAudio() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_stop_iqamah_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.error,
                                contentColor = colors.onError
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إيقاف الإقامة", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { prayerViewModel.playIqamahPreview() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_preview_iqamah_button"),
                            border = BorderStroke(1.2.dp, colors.tertiary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.tertiary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تجربة الإقامة", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            val wallpapers = remember {
                listOf(
                    WallpaperItem("محراب الزمرد", R.drawable.wp_emerald_arch_allah, 1),
                    WallpaperItem("النافذة الأندلسية", R.drawable.wp_islamic_window, 2),
                    WallpaperItem("خشوع المصلي", R.drawable.wp_muslim_praying, 0),
                    WallpaperItem("الركن اليماني", R.drawable.wp_kaaba_corner, 0),
                    WallpaperItem("مكة بين السحاب", R.drawable.wp_makkah_clock_clouds, 3),
                    WallpaperItem("الكعبة المشرفة", R.drawable.wp_kaaba_front, 0),
                    WallpaperItem("قبة الصخرة", R.drawable.wp_dome_of_the_rock, 4),
                    WallpaperItem("سماء الحرم", R.drawable.wp_makkah_clock_sky, 2),
                    WallpaperItem("كسوة الكعبة", R.drawable.wp_kaaba_kiswah, 0),
                    WallpaperItem("سجادة التراث الأخضر", R.drawable.wp_rug_heritage_green, 1),
                    WallpaperItem("السجادة الفيروزية", R.drawable.wp_rug_turquoise_floral, 2),
                    WallpaperItem("سجادة العاج البنفسجي", R.drawable.wp_rug_ivory_plum, 7),
                    WallpaperItem("سجادة السندس الدافئة", R.drawable.wp_rug_warm_amber, 0),
                    WallpaperItem("محراب الأبيض الملكي", R.drawable.bg_prayer_arch_01_royal_blue_white, 3),
                    WallpaperItem("محراب العنابي الكريمي", R.drawable.bg_prayer_arch_02_crimson_cream, 5),
                    WallpaperItem("محراب الأزرق الكلاسيكي", R.drawable.bg_prayer_arch_03_beige_royal_blue, 3),
                    WallpaperItem("محراب الزمردي الفضي", R.drawable.bg_prayer_arch_04_silver_slate_teal, 2),
                    WallpaperItem("محراب العنابي الليلي", R.drawable.bg_prayer_arch_05_maroon_dark_wine, 5),
                    WallpaperItem("محراب الأسود الزمردي", R.drawable.bg_prayer_arch_06_emerald_black, 1),
                    WallpaperItem("محراب الكحلي الفجري", R.drawable.bg_prayer_arch_07_sapphire_navy, 3)
                )
            }
            val activeWallpaperRecommendedAccent = remember(appBackgroundId) {
                wallpapers.firstOrNull { it.drawableRes == appBackgroundId }?.recommendedAccentIndex ?: 0
            }
            val isDarkNow = themeMode != 1

            // 4. Wallpaper Gallery Carousel + Live Wallpaper Clarity / Scrim Slider
            SettingsCardContainer(
                title = "خلفيات التطبيق عالية الدقة",
                icon = Icons.Default.Wallpaper
            ) {
                Text(
                    text = "تظهر الخلفية الآن بوضوح تام في الوضعين النهاري والليلي، ويمكنك ضبط درجة التعتيم الخفيف أدناه حسب راحتك.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(wallpapers) { item ->
                        val isSelected = appBackgroundId == item.drawableRes
                        val matchedHarmony = AppColorHarmonies.byIndex(item.recommendedAccentIndex)
                        val dotColor = if (isDarkNow) matchedHarmony.darkAccent else matchedHarmony.lightAccent

                        Box(
                            modifier = Modifier
                                .size(width = 108.dp, height = 148.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) colors.secondary else colors.outlineVariant,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    settingsManager.setAppBackgroundId(item.drawableRes)
                                    settingsManager.setAppAccentColorIndex(item.recommendedAccentIndex)
                                    Toast.makeText(
                                        context,
                                        "تم تطبيق الخلفية مع لونها المتناغم (${matchedHarmony.nameAr})",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                        ) {
                            Image(
                                painter = painterResource(id = item.drawableRes),
                                contentDescription = item.titleAr,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color(0xE6060E16))
                                        )
                                    )
                                    .padding(horizontal = 6.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = item.titleAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            // Harmonized color preview dot in top-start
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(7.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                            )
                            if (isSelected) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.secondary,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "محدد",
                                            tint = colors.onSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = colors.outlineVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )

                // Wallpaper Scrim / Clarity Slider (0% = 100% pure crisp wallpaper, up to 75%)
                val scrimPercent = (wallpaperOverlayAlpha * 100f).toInt()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "طبقة التعتيم فوق الخلفية",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.secondaryContainer
                        ) {
                            Text(
                                text = if (scrimPercent == 0) "خلفية صافية 100%" else "$scrimPercent%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Slider(
                        value = wallpaperOverlayAlpha,
                        onValueChange = { settingsManager.setWallpaperOverlayAlpha(it) },
                        valueRange = 0f..0.75f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallpaper_overlay_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = colors.secondary,
                            activeTrackColor = colors.secondary,
                            inactiveTrackColor = colors.outlineVariant
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = listOf(
                            0.0f to "صافية",
                            0.08f to "واضحة",
                            0.25f to "هادئة",
                            0.50f to "مظللة"
                        )
                        presets.forEach { (alphaVal, label) ->
                            val isPresetSelected = kotlin.math.abs(wallpaperOverlayAlpha - alphaVal) < 0.04f
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { settingsManager.setWallpaperOverlayAlpha(alphaVal) }
                                    .testTag("wallpaper_scrim_preset_${(alphaVal * 100).toInt()}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (isPresetSelected) colors.secondary else colors.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (isPresetSelected) colors.secondary else colors.outlineVariant
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPresetSelected) colors.onSecondary else colors.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Eye-Friendly Wallpaper-Harmonized Color Swatches
            SettingsCardContainer(
                title = "ألوان التطبيق المتناغمة والمريحة للعين",
                icon = Icons.Default.Palette
            ) {
                Text(
                    text = "درجات ألوان هادئة مشتقة من خلفيات التطبيق لتمنحك تناسقاً مريحاً وتلون حلقة العداد والبطاقات تلقائياً.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(AppColorHarmonies.all) { harmony ->
                        val selected = accentColorIndex == harmony.index
                        val isRecommendedForBg = activeWallpaperRecommendedAccent == harmony.index
                        val primaryTone = if (isDarkNow) harmony.darkAccent else harmony.lightAccent
                        val softTone = if (isDarkNow) harmony.darkSurfaceTint else harmony.lightSurfaceTint

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .width(86.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) colors.secondaryContainer.copy(alpha = 0.70f)
                                    else Color.Transparent
                                )
                                .clickable { settingsManager.setAppAccentColorIndex(harmony.index) }
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .testTag("accent_color_${harmony.index}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(primaryTone, softTone)
                                        )
                                    )
                                    .border(
                                        width = if (selected) 3.dp else 1.5.dp,
                                        color = if (selected) primaryTone else colors.outlineVariant,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(primaryTone),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = harmony.nameAr,
                                            tint = if (isDarkNow) harmony.darkOnAccent else harmony.lightOnAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = harmony.nameAr,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.secondary else colors.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isRecommendedForBg) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.secondary.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "متناغم",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.secondary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Unified Font Style Switcher (Lateef ExtraBold / Faseh / Thick Naskh Swash / Arsenica) in a spacious 2x2 grid
            SettingsCardContainer(
                title = "نوع وحجم الخط في كامل التطبيق",
                icon = Icons.Default.FormatSize
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.model.AppFontChoice.entries.chunked(2).forEach { rowChoices ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowChoices.forEach { choice ->
                                val isSelected = appFontChoice == choice
                                val previewFamily = com.example.ui.theme.fontFamilyFor(choice)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 76.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { settingsManager.setAppFontChoice(choice) }
                                        .testTag("font_choice_${choice.key}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) colors.secondaryContainer else colors.surfaceContainerLow,
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) colors.secondary else colors.outlineVariant
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                                    ) {
                                        Text(
                                            text = choice.labelAr,
                                            fontFamily = previewFamily,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isSelected) colors.onSecondaryContainer else colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = choice.subtitleAr,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 11.sp,
                                            color = if (isSelected) colors.secondary else colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    text = "تظهر أرقام الساعة والمواقيت والعدادات تلقائياً بخط Arsenica الواضح والمميز.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )

                HorizontalDivider(
                    color = colors.outlineVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )

                // Arabic-Indic vs Western numeral style toggle for Prayer Times Board, Clock & Widgets
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "أرقام مواقيت الصلاة والساعة (التطبيق والويدجت)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.example.model.PrayerNumeralStyle.entries.forEach { style ->
                            val isSelected = prayerNumeralStyle == style
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        settingsManager.setPrayerNumeralStyle(style)
                                        Toast.makeText(
                                            context,
                                            "تم تفعيل الأرقام ال${style.labelAr} (${style.sample})",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    .testTag("prayer_numerals_${style.key}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) colors.secondaryContainer else colors.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) colors.secondary else colors.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = style.labelAr,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) colors.onSecondaryContainer else colors.onSurface
                                    )
                                    Text(
                                        text = style.sample,
                                        fontFamily = com.example.ui.theme.LocalNumericFontFamily.current,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = if (isSelected) colors.secondary else colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = colors.outlineVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )

                val fontPercent = (textSizeMultiplier * 100f).toInt()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "يكبّر أسماء الأذكار والإعدادات والنصوص معاً",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.secondaryContainer
                        ) {
                            Text(
                                text = "$fontPercent%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Slider(
                        value = textSizeMultiplier,
                        onValueChange = { settingsManager.setTextSizeMultiplier(it) },
                        valueRange = 0.85f..1.50f,
                        steps = 12,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("font_size_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = colors.secondary,
                            activeTrackColor = colors.secondary,
                            inactiveTrackColor = colors.outlineVariant
                        )
                    )

                    val sizes = listOf(
                        0.9f to "متوسط",
                        1.0f to "واضح",
                        1.2f to "كبير",
                        1.4f to "كبير جداً"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sizes.forEach { (multiplier, label) ->
                            val isSelected = kotlin.math.abs(textSizeMultiplier - multiplier) < 0.04f
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { settingsManager.setTextSizeMultiplier(multiplier) }
                                    .testTag("font_size_${(multiplier * 100).toInt()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) colors.secondary else colors.surfaceContainerLow,
                                contentColor = if (isSelected) colors.onSecondary else colors.onSurface,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) colors.secondary else colors.outlineVariant
                                )
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Preview Box
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾",
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                            fontSize = (22f * textSizeMultiplier).sp,
                            lineHeight = (36f * textSizeMultiplier).sp,
                            color = colors.secondary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "معاينة خط واجهة التطبيق وأسماء الأذكار بالحجم المختار",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // 7. Data Management
            SettingsCardContainer(
                title = "إدارة البيانات والعدادات",
                icon = Icons.Default.Storage
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.resetCounters()
                            Toast.makeText(context, "تم تصفير جميع عدادات الأذكار بنجاح", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .testTag("reset_azkar_counters_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تصفير جميع عدادات الأذكار",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        Text(
                            text = "إعادة تعيين عداد التسبيح والأذكار اليومية إلى الصفر",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.errorContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = "تصفير العدادات",
                                tint = colors.onErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = colors.outlineVariant,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            settingsManager.replayOnboardingAndTips()
                            Toast.makeText(context, "تم تفعيل الدليل التعريفي والتلميحات الذكية", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .testTag("replay_onboarding_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "إعادة عرض الدليل التعريفي والتلميحات",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        Text(
                            text = "عرض بطاقات الترحيب التعريفية وتلميحات الشاشات من جديد",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.secondaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "إعادة عرض الدليل التعريفي",
                                tint = colors.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 8. Acknowledgment Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.30f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = colors.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "كلمة شكر وتقدير",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                    }
                    Text(
                        text = "تسجيلات الأذان والإقامة في التطبيق بصوت القارئ عثمان بن مشعل الحداد حفظه الله وبارك فيه وفي والديه، سائلين الله تعالى أن يجعله في ميزان حسناتهم ونفعاً للمسلمين.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        lineHeight = 22.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(92.dp))
        }
    }
}

@Composable
private fun SettingsCardContainer(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.surface.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.30f))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.secondary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colors.surface.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, colors.outlineVariant),
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(vertical = 8.dp),
                content = content
            )
        }
    }
}

@Composable
private fun ThemePreviewOptionCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    isSelected: Boolean,
    previewSurface: Color,
    previewCard: Color,
    previewAccent: Color,
    previewText: Color,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) colors.secondaryContainer else colors.surfaceContainerLow,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) colors.secondary else colors.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Mini UI preview swatch
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(previewSurface)
                    .border(1.dp, previewAccent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(8.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(previewAccent)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(previewCard)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(previewText.copy(alpha = 0.7f))
                        )
                    }
                }
                if (isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = colors.secondary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(20.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "محدد",
                                tint = colors.onSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) colors.secondary else colors.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String? = null,
    statusTag: String? = null,
    isStatusPositive: Boolean = true,
    isChecked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!isChecked) }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    fontWeight = FontWeight.Bold
                )
                if (statusTag != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isStatusPositive) colors.tertiaryContainer else colors.surfaceContainerHighest
                    ) {
                        Text(
                            text = statusTag,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isStatusPositive) colors.onTertiaryContainer else colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }

        Switch(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onSecondary,
                checkedTrackColor = colors.secondary,
                uncheckedThumbColor = colors.onSurfaceVariant,
                uncheckedTrackColor = colors.surfaceContainerHighest,
                uncheckedBorderColor = colors.outline
            )
        )
    }
}
