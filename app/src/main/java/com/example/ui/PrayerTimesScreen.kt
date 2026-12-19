package com.example.ui

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.example.prayer.CityInfo
import com.example.prayer.CompassQuality
import com.example.prayer.CountryInfo
import com.example.prayer.LocationEngine
import com.example.prayer.PrayerState
import com.example.prayer.PrayerUiState
import com.example.prayer.PrayerViewModel
import com.example.prayer.QiblaEngine
import com.example.prayer.rememberCompassOrientation
import com.example.ui.theme.QuranFontFamily
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerTimesScreen(
    onBackClick: () -> Unit,
    viewModel: PrayerViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val locationEngine = remember { LocationEngine(context) }

    val uiState by viewModel.uiState.collectAsState()
    val selectedCity by viewModel.selectedCity.collectAsState()
    val selectedCountry by viewModel.selectedCountry.collectAsState()
    val iqamahDurations by viewModel.iqamahDurations.collectAsState()
    val adhanAdjustments by viewModel.adhanAdjustments.collectAsState()
    val useGps by viewModel.useGps.collectAsState()
    val playingAudio by viewModel.currentPlayingAudio.collectAsState()

    var showPrayerSettingsDialog by remember { mutableStateOf(false) }
    var isFetchingGps by remember { mutableStateOf(false) }
    var isAutoTheme by remember { mutableStateOf(MosqueBoardTheme.isAutoThemeEnabled(context)) }
    var manualTheme by remember { mutableStateOf(MosqueBoardTheme.loadSaved(context)) }

    val activePrayerForTheme = (uiState as? PrayerUiState.Success)?.let { s ->
        if (s.countdownState.state == PrayerState.COUNTDOWN) {
            s.countdownState.nextPrayerName
        } else {
            s.countdownState.currentPrayerName
        }
    }
    val mosqueTheme = remember(isAutoTheme, manualTheme, activePrayerForTheme) {
        if (isAutoTheme) {
            MosqueBoardTheme.resolveForPrayer(activePrayerForTheme)
        } else {
            manualTheme
        }
    }

    val colors = MaterialTheme.colorScheme

    fun triggerGpsLookup() {
        scope.launch {
            isFetchingGps = true
            try {
                val loc = locationEngine.getCurrentLocation() ?: locationEngine.getLastKnownLocation()
                if (loc != null) {
                    viewModel.enableGps(loc.latitude, loc.longitude, loc.accuracy)
                    Toast.makeText(context, "تم تحديد موقعك بدقة عبر GPS", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "تعذر الحصول على الموقع، تأكد من تفعيل GPS", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "حدث خطأ أثناء تحديد الموقع", Toast.LENGTH_SHORT).show()
            } finally {
                isFetchingGps = false
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            triggerGpsLookup()
        } else {
            Toast.makeText(context, "يرجى منح إذن الموقع لتحديد مواقيت مدينتك تلقائياً", Toast.LENGTH_SHORT).show()
        }
    }

    if (showPrayerSettingsDialog) {
        PrayerAdjustmentsSettingsDialog(
            viewModel = viewModel,
            onDismiss = { showPrayerSettingsDialog = false }
        )
    }

    BackHandler(onBack = onBackClick)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        mosqueTheme.bgTop.copy(alpha = 0.96f),
                        mosqueTheme.bgBottom.copy(alpha = 0.98f)
                    )
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                val barTitleColor = Color(0xFFFFFBF0)
                val barAccentColor = Color(0xFFFFD87A)
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "لوحة مواقيت الصلاة",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = barTitleColor
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("prayer_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "رجوع",
                                tint = barTitleColor
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.refresh() },
                            modifier = Modifier.testTag("prayer_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "تحديث المواقيت",
                                tint = barTitleColor
                            )
                        }
                        IconButton(
                            onClick = { showPrayerSettingsDialog = true },
                            modifier = Modifier.testTag("prayer_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "إعدادات الحساب والدقائق",
                                tint = barAccentColor
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = mosqueTheme.bgTop.copy(alpha = 0.92f),
                        titleContentColor = barTitleColor,
                        navigationIconContentColor = barTitleColor,
                        actionIconContentColor = barTitleColor
                    )
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            // 1. Live Audio Banner (when Adhan or Iqamah is playing)
            AnimatedVisibility(visible = playingAudio != null) {
                playingAudio?.let { audio ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.errorContainer,
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = null,
                                    tint = colors.onErrorContainer
                                )
                                Text(
                                    text = if (audio.isAdhan) {
                                        "يرتفع الآن أذان ${audio.prayerName}"
                                    } else {
                                        "ترتفع الآن إقامة ${audio.prayerName}"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onErrorContainer
                                )
                            }
                            Button(
                                onClick = { viewModel.stopAudio() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.error,
                                    contentColor = colors.onError
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("stop_prayer_audio_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Stop,
                                    contentDescription = "إيقاف الصوت",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إيقاف", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 2. Location & Calculation Engine Control Card
            LocationControlCard(
                selectedCountry = selectedCountry,
                selectedCity = selectedCity,
                countries = viewModel.countries,
                citiesForCountry = remember(selectedCountry) {
                    viewModel.allCities.filter { it.countryCode == selectedCountry.countryCode }
                },
                useGps = useGps,
                isFetchingGps = isFetchingGps,
                activeLocationLabel = (uiState as? PrayerUiState.Success)?.selectedCityNameAr ?: selectedCity.nameAr,
                methodName = (uiState as? PrayerUiState.Success)?.calculationMethodName ?: "",
                onSelectCountry = { viewModel.selectCountry(it) },
                onSelectCity = { viewModel.selectCity(it) },
                onToggleGps = {
                    if (useGps) {
                        viewModel.disableGps()
                    } else if (locationEngine.hasLocationPermission()) {
                        triggerGpsLookup()
                    } else {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                onOpenMethodSettings = { showPrayerSettingsDialog = true }
            )

            // 3. Main Content by UI State
            when (val state = uiState) {
                is PrayerUiState.Loading -> {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = colors.surface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, colors.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = colors.secondary)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "جاري حساب المواقيت الفلكية بدقة...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurface
                            )
                        }
                    }
                }

                is PrayerUiState.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = colors.errorContainer,
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = colors.onErrorContainer,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onErrorContainer,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { viewModel.refresh() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.error,
                                    contentColor = colors.onError
                                )
                            ) {
                                Text("إعادة المحاولة")
                            }
                        }
                    }
                }

                is PrayerUiState.Success -> {
                    // Authentic Multi-Theme Mosque Clock Board (HD Mihrab artwork, auto-theme by prayer time, live clock, Iqamah countdown & 3-column schedule)
                    MosqueClockPrayerBoard(
                        state = state,
                        iqamahDurations = iqamahDurations,
                        selectedTheme = mosqueTheme,
                        isAutoTheme = isAutoTheme,
                        onCycleThemeMode = {
                            isAutoTheme = true
                            MosqueBoardTheme.setAutoThemeEnabled(context, true)
                        },
                        onSelectTheme = { chosen ->
                            isAutoTheme = false
                            manualTheme = chosen
                            MosqueBoardTheme.save(context, chosen, isAuto = false)
                        },
                        onOpenSettings = { showPrayerSettingsDialog = true }
                    )

                    // Sunnah Night Times Card (Adhan2 SunnahTimes)
                    SunnahNightTimesCard(
                        midnight = state.timings.midnight,
                        lastThird = state.timings.lastThird
                    )

                    // Interactive Qibla Compass Card (Adhan2 Qibla)
                    QiblaCompassCard(
                        latitude = state.latitude,
                        longitude = state.longitude,
                        trueQiblaBearing = state.trueQiblaBearing,
                        cityName = state.selectedCityNameAr
                    )

                    // Quick Audio Preview Row
                    QuickAudioPreviewCard(
                        isAdhanPlaying = playingAudio?.isAdhan == true,
                        isIqamahPlaying = playingAudio != null && playingAudio?.isAdhan == false,
                        onPlayAdhan = { viewModel.playAdhanPreview() },
                        onPlayIqamah = { viewModel.playIqamahPreview() },
                        onStop = { viewModel.stopAudio() }
                    )
                }
            }

            Spacer(modifier = Modifier.height(92.dp))
        }
    }
    }
}

@Composable
private fun LocationControlCard(
    selectedCountry: CountryInfo,
    selectedCity: CityInfo,
    countries: List<CountryInfo>,
    citiesForCountry: List<CityInfo>,
    useGps: Boolean,
    isFetchingGps: Boolean,
    activeLocationLabel: String,
    methodName: String,
    onSelectCountry: (CountryInfo) -> Unit,
    onSelectCity: (CityInfo) -> Unit,
    onToggleGps: () -> Unit,
    onOpenMethodSettings: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var countryExpanded by remember { mutableStateOf(false) }
    var cityExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Row: Active Location + GPS Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.secondaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (useGps) Icons.Default.MyLocation else Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = colors.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = activeLocationLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (useGps) "تحديد تلقائي عبر GPS" else "${selectedCountry.nameAr} • ${selectedCity.nameAr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                FilledTonalButton(
                    onClick = onToggleGps,
                    enabled = !isFetchingGps,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (useGps) colors.tertiary else colors.surfaceContainerHigh,
                        contentColor = if (useGps) colors.onTertiary else colors.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .testTag("gps_toggle_button")
                ) {
                    if (isFetchingGps) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colors.onSurface
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.GpsFixed,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (useGps) "GPS مفعل" else "موقعي",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Manual Country & City Dropdowns
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Country Picker
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { countryExpanded = true }
                            .testTag("country_dropdown_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceContainerLow,
                        border = BorderStroke(1.dp, colors.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "الدولة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                                Text(
                                    text = selectedCountry.nameAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "اختر الدولة",
                                tint = colors.onSurfaceVariant
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = countryExpanded,
                        onDismissRequest = { countryExpanded = false },
                        containerColor = colors.surfaceContainerHigh
                    ) {
                        countries.forEach { country ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = country.nameAr,
                                        color = if (country.countryCode == selectedCountry.countryCode) colors.secondary else colors.onSurface,
                                        fontWeight = if (country.countryCode == selectedCountry.countryCode) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    countryExpanded = false
                                    onSelectCountry(country)
                                }
                            )
                        }
                    }
                }

                // City Picker
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { cityExpanded = true }
                            .testTag("city_dropdown_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceContainerLow,
                        border = BorderStroke(1.dp, colors.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "المدينة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                                Text(
                                    text = selectedCity.nameAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "اختر المدينة",
                                tint = colors.onSurfaceVariant
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = cityExpanded,
                        onDismissRequest = { cityExpanded = false },
                        containerColor = colors.surfaceContainerHigh
                    ) {
                        citiesForCountry.forEach { city ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = city.nameAr,
                                        color = if (city.nameEn == selectedCity.nameEn) colors.secondary else colors.onSurface,
                                        fontWeight = if (city.nameEn == selectedCity.nameEn) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    cityExpanded = false
                                    onSelectCity(city)
                                }
                            )
                        }
                    }
                }
            }

            // Active Adhan2 Method Chip
            if (methodName.isNotBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenMethodSettings),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceContainer,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = colors.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "المعيار الفلكي: $methodName",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "تغيير",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerHeroCountdownCard(
    state: PrayerUiState.Success,
    bgIndex: Int,
    onCycleBg: () -> Unit
) {
    val bgDrawables = listOf(R.drawable.bg_prayer_1, R.drawable.bg_prayer_2, R.drawable.bg_prayer_3)
    val selectedBg = bgDrawables[bgIndex % bgDrawables.size]
    val countdown = state.countdownState

    // Fixed dark atmospheric palette ONLY inside the photographic mosque hero banner
    val heroTextPrimary = Color(0xFFFDFBF7)
    val heroTextMuted = Color(0xFFD6E0EA)
    val heroGold = Color(0xFFF3CA6C)
    val heroEmerald = Color(0xFF6EE7B7)

    val statusTitle = when (countdown.state) {
        PrayerState.IQAMAH -> "المتبقي لإقامة صلاة ${countdown.currentPrayerName}"
        PrayerState.PRAYING -> "صلاة ${countdown.currentPrayerName}"
        PrayerState.COUNTDOWN -> "المتبقي لأذان ${countdown.nextPrayerName}"
    }

    val badgeColor = when (countdown.state) {
        PrayerState.IQAMAH -> heroEmerald
        PrayerState.PRAYING -> heroEmerald
        PrayerState.COUNTDOWN -> heroGold
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onCycleBg),
        shape = RoundedCornerShape(26.dp),
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, heroGold.copy(alpha = 0.35f))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = selectedBg),
                contentDescription = "خلفية المسجد",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            // Deep explicit atmospheric scrim ensuring crisp legibility in both Light and Dark themes
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF07111A).copy(alpha = 0.72f),
                                Color(0xFF0A1826).copy(alpha = 0.80f),
                                Color(0xFF050D15).copy(alpha = 0.90f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Row: Hijri Date + Live Time Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.timings.hijriDate,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = heroGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = state.timings.gregorianDate,
                            style = MaterialTheme.typography.labelMedium,
                            color = heroTextMuted
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0F2233).copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, heroGold.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = state.currentTime,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = heroTextPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // Status Chip
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                // Countdown Timer
                Text(
                    text = countdown.countdownText,
                    fontSize = if (countdown.state == PrayerState.PRAYING) 32.sp else 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = heroTextPrimary,
                    letterSpacing = 1.5.sp,
                    textAlign = TextAlign.Center
                )

                // Quranic Verse in Khalid Art Font
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0D1D2B).copy(alpha = 0.70f),
                    border = BorderStroke(1.dp, heroGold.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = "﴿ إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا ﴾",
                        fontFamily = QuranFontFamily,
                        fontSize = 18.sp,
                        lineHeight = 30.sp,
                        color = heroGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

private data class PrayerRowItem(
    val name: String,
    val time24: String,
    val icon: ImageVector,
    val hasIqamah: Boolean
)

@Composable
private fun PrayerScheduleCard(
    state: PrayerUiState.Success,
    iqamahDurations: Map<String, Int>,
    adhanAdjustments: Map<String, Int>,
    onOpenSettings: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val timings = state.timings
    val nextPrayerName = state.countdownState.nextPrayerName
    val currentPrayerName = state.countdownState.currentPrayerName
    val inIqamahOrPraying = state.countdownState.state != PrayerState.COUNTDOWN

    val items = listOf(
        PrayerRowItem("الفجر", timings.fajr, Icons.Default.WbTwilight, true),
        PrayerRowItem("الشروق", timings.sunrise, Icons.Default.WbSunny, false),
        PrayerRowItem("الظهر", timings.dhuhr, Icons.Default.LightMode, true),
        PrayerRowItem("العصر", timings.asr, Icons.Default.Brightness6, true),
        PrayerRowItem("المغرب", timings.maghrib, Icons.Default.NightsStay, true),
        PrayerRowItem("العشاء", timings.isha, Icons.Default.Bedtime, true)
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "جدول الصلوات اليومية",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
                TextButton(
                    onClick = onOpenSettings,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = colors.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "ضبط الدقائق",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.secondary
                    )
                }
            }

            items.forEach { item ->
                val isHighlighted = if (inIqamahOrPraying) {
                    item.name == currentPrayerName
                } else {
                    item.name == nextPrayerName
                }
                val iqamahMins = iqamahDurations[item.name] ?: 15
                val adjMins = adhanAdjustments[item.name] ?: 0
                val iqamahTime12 = if (item.hasIqamah) {
                    formatTime12HourArabic(addMinutesToTime24(item.time24, iqamahMins))
                } else null

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isHighlighted) colors.secondaryContainer else colors.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (isHighlighted) 1.5.dp else 1.dp,
                        color = if (isHighlighted) colors.secondary else colors.outlineVariant.copy(alpha = 0.7f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isHighlighted) colors.secondary else colors.surfaceContainerHigh,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = if (isHighlighted) colors.onSecondary else colors.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isHighlighted) colors.secondary else colors.onSurface
                                    )
                                    if (isHighlighted) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = colors.secondary
                                        ) {
                                            Text(
                                                text = if (inIqamahOrPraying) "الآن" else "التالية",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.onSecondary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (adjMins != 0) {
                                        Text(
                                            text = if (adjMins > 0) "(+$adjMins د)" else "($adjMins د)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }

                                if (iqamahTime12 != null) {
                                    Text(
                                        text = "الإقامة: $iqamahTime12 (+$iqamahMins د)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        text = "وقت طلوع الشمس",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Text(
                            text = formatTime12HourArabic(item.time24),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isHighlighted) colors.secondary else colors.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SunnahNightTimesCard(
    midnight: String,
    lastThird: String
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DarkMode,
                    contentDescription = null,
                    tint = colors.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "أوقات قيام الليل والسنن",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SunnahTimeTile(
                    modifier = Modifier.weight(1f),
                    title = "منتصف الليل",
                    subtitle = "نهاية وقت العشاء الاختياري",
                    timeStr = formatTime12HourArabic(midnight)
                )
                SunnahTimeTile(
                    modifier = Modifier.weight(1f),
                    title = "الثلث الأخير",
                    subtitle = "وقت التهجد والنزول الإلهي",
                    timeStr = formatTime12HourArabic(lastThird)
                )
            }
        }
    }
}

@Composable
private fun SunnahTimeTile(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    timeStr: String
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.secondary,
                textAlign = TextAlign.Center
            )
            Text(
                text = timeStr,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun QiblaCompassCard(
    latitude: Double,
    longitude: Double,
    trueQiblaBearing: Double,
    cityName: String
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val orientation by rememberCompassOrientation(
        context = context,
        latitude = latitude,
        longitude = longitude
    )

    val relativeAngle = QiblaEngine.calculateRelativeQiblaDirection(
        trueQiblaBearing = trueQiblaBearing,
        trueDeviceHeading = orientation.trueHeading
    )
    val shortestDelta = ((relativeAngle + 540f) % 360f) - 180f
    val isAligned = orientation.isSensorAvailable && abs(shortestDelta) <= 6f

    // Continuous angle tracking to avoid 360->0 jump flicker
    var cumulativeAngle by remember { mutableFloatStateOf(relativeAngle) }
    LaunchedEffect(relativeAngle) {
        var diff = relativeAngle - (cumulativeAngle % 360f)
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        cumulativeAngle += diff
    }
    val animatedNeedle by animateFloatAsState(
        targetValue = cumulativeAngle,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "qibla_needle_rotation"
    )

    val dialSurfaceColor = Color(0xFF0E2A2B)
    val dialInnerColor = Color(0xFF091B1C)
    val brassGold = Color(0xFFE7C26B)
    val brassDeep = Color(0xFFB58A35)
    val alignedEmerald = Color(0xFF2ED573)
    val dialRingColor = if (isAligned) alignedEmerald else brassGold
    val dialTickColor = brassGold
    val dialNorthColor = Color(0xFFE85D5D)
    val dialNeedleColor = if (isAligned) alignedEmerald else brassGold
    val dialCenterColor = Color(0xFF0B1F20)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface.copy(alpha = 0.96f),
        border = BorderStroke(
            width = if (isAligned) 2.dp else 1.2.dp,
            color = if (isAligned) alignedEmerald else brassGold.copy(alpha = 0.55f)
        ),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = brassGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, brassGold.copy(alpha = 0.45f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Explore,
                                contentDescription = null,
                                tint = brassDeep,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "بوصلة القبلة الشريفة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        Text(
                            text = "زاوية القبلة من $cityName: ${trueQiblaBearing.roundToInt()}°",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isAligned) alignedEmerald.copy(alpha = 0.18f) else brassGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, if (isAligned) alignedEmerald else brassGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "${trueQiblaBearing.roundToInt()}°",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isAligned) Color(0xFF0E6E3B) else brassDeep,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // Luxury Brass & Emerald Islamic Qibla Compass Dial
            Box(
                modifier = Modifier.size(222.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = size.minDimension / 2f - 4.dp.toPx()
                    val radius = outerRadius - 8.dp.toPx()

                    // Soft emerald alignment halo
                    if (isAligned) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(alignedEmerald.copy(alpha = 0.34f), Color.Transparent),
                                center = center,
                                radius = outerRadius + 4.dp.toPx()
                            ),
                            radius = outerRadius + 4.dp.toPx(),
                            center = center
                        )
                    }

                    // Ornate Metallic Brass Bezel
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(brassGold, brassDeep, brassGold, Color(0xFF9C7225)),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height)
                        ),
                        radius = outerRadius,
                        center = center
                    )

                    // Deep Emerald Dial Face
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(dialSurfaceColor, dialInnerColor),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )

                    // Subtle 8-point Islamic Star Compass Rose inside the dial
                    val starRadius = radius * 0.52f
                    val innerStar = radius * 0.24f
                    val starPath = Path()
                    for (i in 0 until 16) {
                        val r = if (i % 2 == 0) starRadius else innerStar
                        val angle = (i * 22.5 - 90.0) * PI / 180.0
                        val px = center.x + (r * cos(angle)).toFloat()
                        val py = center.y + (r * sin(angle)).toFloat()
                        if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
                    }
                    starPath.close()
                    drawPath(
                        path = starPath,
                        color = brassGold.copy(alpha = 0.14f)
                    )
                    drawPath(
                        path = starPath,
                        color = brassGold.copy(alpha = 0.28f),
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // Inner accent ring
                    drawCircle(
                        color = dialRingColor.copy(alpha = 0.7f),
                        radius = radius - 3.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.6.dp.toPx())
                    )

                    // Degree ticks (every 10 degrees)
                    for (deg in 0 until 360 step 10) {
                        val rad = (deg - 90) * PI / 180.0
                        val isCardinal = deg % 90 == 0
                        val isMajor = deg % 30 == 0
                        val tickLen = when {
                            isCardinal -> 12.dp.toPx()
                            isMajor -> 8.dp.toPx()
                            else -> 4.5.dp.toPx()
                        }
                        val start = Offset(
                            x = center.x + ((radius - 5.dp.toPx() - tickLen) * cos(rad)).toFloat(),
                            y = center.y + ((radius - 5.dp.toPx() - tickLen) * sin(rad)).toFloat()
                        )
                        val end = Offset(
                            x = center.x + ((radius - 5.dp.toPx()) * cos(rad)).toFloat(),
                            y = center.y + ((radius - 5.dp.toPx()) * sin(rad)).toFloat()
                        )
                        drawLine(
                            color = when {
                                deg == 0 -> dialNorthColor
                                isCardinal -> brassGold
                                isMajor -> dialTickColor.copy(alpha = 0.65f)
                                else -> dialTickColor.copy(alpha = 0.30f)
                            },
                            start = start,
                            end = end,
                            strokeWidth = if (isCardinal) 2.5.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Rotating Qibla Pointer with Golden Kaaba Emblem at Tip
                    rotate(degrees = animatedNeedle, pivot = center) {
                        val tipY = center.y - radius + 24.dp.toPx()
                        val arrowPath = Path().apply {
                            moveTo(center.x, tipY)
                            lineTo(center.x - 10.dp.toPx(), center.y + 8.dp.toPx())
                            lineTo(center.x, center.y - 3.dp.toPx())
                            lineTo(center.x + 10.dp.toPx(), center.y + 8.dp.toPx())
                            close()
                        }
                        drawPath(path = arrowPath, color = dialNeedleColor)

                        // Golden Kaaba icon square right above pointer tip
                        val kaabaSize = 14.dp.toPx()
                        val kaabaTopLeft = Offset(center.x - kaabaSize / 2f, tipY - kaabaSize - 2.dp.toPx())
                        drawRect(
                            color = Color(0xFF141414),
                            topLeft = kaabaTopLeft,
                            size = androidx.compose.ui.geometry.Size(kaabaSize, kaabaSize)
                        )
                        drawRect(
                            color = brassGold,
                            topLeft = kaabaTopLeft,
                            size = androidx.compose.ui.geometry.Size(kaabaSize, kaabaSize),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                        // Kiswah gold band
                        drawLine(
                            color = brassGold,
                            start = Offset(kaabaTopLeft.x + 1.5.dp.toPx(), kaabaTopLeft.y + kaabaSize * 0.32f),
                            end = Offset(kaabaTopLeft.x + kaabaSize - 1.5.dp.toPx(), kaabaTopLeft.y + kaabaSize * 0.32f),
                            strokeWidth = 2.dp.toPx()
                        )
                    }

                    // Center brass medallion
                    drawCircle(color = dialNeedleColor, radius = 10.dp.toPx(), center = center)
                    drawCircle(color = dialCenterColor, radius = 4.5.dp.toPx(), center = center)
                }

                // Arabic Cardinal Labels (ش / ج / ق / غ)
                Text(
                    text = "ش",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = dialNorthColor,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 24.dp)
                )
                Text(
                    text = "ج",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = brassGold.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                )
                Text(
                    text = "ق",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = brassGold.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 24.dp)
                )
                Text(
                    text = "غ",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = brassGold.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 24.dp)
                )
            }

            // Alignment or Sensor Hint Banner
            val statusMessage = when {
                !orientation.isSensorAvailable ->
                    "مستشعر البوصلة غير متوفر على هذا الجهاز؛ زاوية القبلة الصحيحة هي ${trueQiblaBearing.roundToInt()}° من الشمال."
                isAligned ->
                    "أنت الآن متجه بدقة نحو القبلة الشريفة ✓"
                orientation.quality == CompassQuality.LOW || orientation.quality == CompassQuality.UNRELIABLE ->
                    "يرجى تحريك الهاتف بشكل رقم 8 لمعايرة البوصلة المغناطيسية"
                shortestDelta > 0 ->
                    "أدر الهاتف نحو اليمين بمقدار ${abs(shortestDelta).roundToInt()}°"
                else ->
                    "أدر الهاتف نحو اليسار بمقدار ${abs(shortestDelta).roundToInt()}°"
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = if (isAligned) colors.tertiaryContainer else colors.surfaceContainerLow
            ) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isAligned) FontWeight.Bold else FontWeight.Medium,
                    color = if (isAligned) colors.onTertiaryContainer else colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickAudioPreviewCard(
    isAdhanPlaying: Boolean,
    isIqamahPlaying: Boolean,
    onPlayAdhan: () -> Unit,
    onPlayIqamah: () -> Unit,
    onStop: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isAdhanPlaying) {
                Button(
                    onClick = onStop,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("prayer_stop_adhan_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError
                    )
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إيقاف الأذان", fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = onPlayAdhan,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("prayer_preview_adhan_btn"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, colors.secondary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.secondary)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تجربة الأذان", fontWeight = FontWeight.Bold)
                }
            }

            if (isIqamahPlaying) {
                Button(
                    onClick = onStop,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("prayer_stop_iqamah_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError
                    )
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إيقاف الإقامة", fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = onPlayIqamah,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("prayer_preview_iqamah_btn"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, colors.tertiary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.tertiary)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تجربة الإقامة", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun formatTime12HourArabic(time24: String): String {
    val clean = time24.replace("٠", "0").replace("١", "1")
        .replace("٢", "2").replace("٣", "3").replace("٤", "4")
        .replace("٥", "5").replace("٦", "6").replace("٧", "7")
        .replace("٨", "8").replace("٩", "9").trim()
    val parts = clean.split(":")
    val hour24 = parts.getOrNull(0)?.toIntOrNull() ?: return time24
    val minute = parts.getOrNull(1)?.substringBefore(" ")?.toIntOrNull() ?: return time24
    val isPm = hour24 >= 12
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    val period = if (isPm) "م" else "ص"
    return String.format(Locale.US, "%d:%02d %s", hour12, minute, period)
}

private fun addMinutesToTime24(time24: String, minutesToAdd: Int): String {
    val clean = time24.replace("٠", "0").replace("١", "1")
        .replace("٢", "2").replace("٣", "3").replace("٤", "4")
        .replace("٥", "5").replace("٦", "6").replace("٧", "7")
        .replace("٨", "8").replace("٩", "9").trim()
    val parts = clean.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return time24
    val m = parts.getOrNull(1)?.substringBefore(" ")?.toIntOrNull() ?: return time24
    val total = (h * 60 + m + minutesToAdd + 1440) % 1440
    return String.format(Locale.US, "%02d:%02d", total / 60, total % 60)
}
