package com.example.ui

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.Category
import com.example.model.Zikr
import com.example.ui.theme.BushraFontFamily
import com.example.ui.theme.HadithFontFamily
import com.example.ui.theme.QuranFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
fun formatQuranicText(zekrText: String): String {
    var result = zekrText.trim()

    // 1. Surah Al-Ikhlas
    if (result.contains("قُلْ هُوَ") && (result.contains("أَحَدٌ") || result.contains("أَحَدٌۢ")) && !result.contains("الفَلَقِ") && !result.contains("ٱلْفَلَقِ") && !result.contains("النَّاسِ") && !result.contains("ٱلنَّاسِ")) {
        return "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾ اللَّهُ الصَّمَدُ ﴿٢﴾ لَمْ يَلِدْ وَلَمْ يُولَدْ ﴿٣﴾ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ ﴿٤﴾"
    }

    // 2. Surah Al-Falaq
    if (result.contains("قُلْ أَعُوذُ بِرَبِّ") && (result.contains("الْفَلَقِ") || result.contains("ٱلْفَلَقِ")) && !result.contains("أَحَدٌ") && !result.contains("النَّاسِ") && !result.contains("ٱلنَّاسِ")) {
        return "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ﴿١﴾ مِن شَرِّ مَا خَلَقَ ﴿٢﴾ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ﴿٣﴾ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ﴿٤﴾ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ ﴿٥﴾"
    }

    // 3. Surah An-Nas
    if (result.contains("قُلْ أَعُوذُ بِرَبِّ") && (result.contains("النَّاسِ") || result.contains("ٱلنَّاسِ")) && !result.contains("أَحَدٌ") && !result.contains("الْفَلَقِ") && !result.contains("ٱلْفَلَقِ")) {
        return "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ﴿١﴾ مَلِكِ النَّاسِ ﴿٢﴾ إِلَهِ النَّاسِ ﴿٣﴾ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ﴿٤﴾ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ﴿٥﴾ مِنَ الْجِنَّةِ وَالنَّاسِ ﴿٦﴾"
    }

    // 4. Ayat Al-Kursi
    if (result.contains("اللَّهُ لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ") || result.contains("اللّهُ لاَ إِلَـهَ إِلاَّ هُوَ الْحَيُّ الْقَيُّومُ") || result.contains("اللَّهُ لاَ إِلَهَ إِلاَّ هُوَ الْحَيُّ الْقَيُّومُ")) {
        return "اللَّهُ لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ وَلَا يَئُودُهُ حِفْظُهُمَا وَهُوَ الْعَلِيُّ الْعَظِيمُ ﴿٢٥٥﴾"
    }

    // 5. Khawateem Al-Baqarah
    if (result.contains("آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ") || result.contains("آمَنَ الرَّسُولُ بِمَا أُنْزِلَ إِلَيْهِ")) {
        return "آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِّن رُّسُلِهِ وَقَالُوا سَمِعْنَا وَأَطَعْنَا غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيرُ ﴿٢٨٥﴾ لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِن قَبْلِنَا رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا أَنتَ مَوْلَانَا فَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ ﴿٢٨٦﴾"
    }

    // 6. Al-Kafirun
    if (result.contains("قُلْ يَا أَيُّهَا الْكَافِرُونَ") || result.contains("قُلْ يَا أَيُّهَا ٱلْكَـٰفِرُونَ")) {
        return "قُلْ يَا أَيُّهَا الْكَافِرُونَ ﴿١﴾ لَا أَعْبُدُ مَا تَعْبُدُونَ ﴿٢﴾ وَلَا أَنتُمْ عَابِدُونَ مَا أَعْبُدُ ﴿٣﴾ وَلَا أَنَا عَابِدٌ مَّا عَبَدتُّمْ ﴿٤﴾ وَلَا أَنتُمْ عَابِدُونَ مَا أَعْبُدُ ﴿٥﴾ لَكُمْ دِينُكُمْ وَلِيَ دِينِ ﴿٦﴾"
    }

    // 7. Al-Fatihah
    if (result.contains("الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ") && (result.contains("إِيَّاكَ نَعْبُدُ") || result.contains("اهْدِنَا الصِّرَاطَ"))) {
        return "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ﴿١﴾ الرَّحْمَٰنِ الرَّحِيمِ ﴿٢﴾ مَالِكِ يَوْمِ الدِّينِ ﴿٣﴾ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ﴿٤﴾ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ﴿٥﴾ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ ﴿٦﴾"
    }

    // Replacing Surahs in standard Zikrs with correctly formatted and numbered variants
    result = result.replace(
        "﴿قُلْ هُوَ اللَّهُ أَحَدٌ * اللَّهُ الصَّمَدُ* لَمْ يَلِدْ وَلَمْ يُولَدْ* وَلَمْ يَكُن لَّهُ كُفُواً أَحَدٌ﴾",
        "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾ اللَّهُ الصَّمَدُ ﴿٢﴾ لَمْ يَلِدْ وَلَمْ يُولَدْ ﴿٣﴾ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ ﴿٤﴾"
    )
    result = result.replace(
        "﴿قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ* مِن شَرِّ مَا خَلَقَ* وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ* وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ* وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ﴾",
        "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ﴿١﴾ مِن شَرِّ مَا خَلَقَ ﴿٢﴾ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ﴿٣﴾ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ﴿٤﴾ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ ﴿٥﴾"
    )
    result = result.replace(
        "﴿قُلْ أَعُوذُ بِرَبِّ النَّاسِ* مَلِكِ النَّاسِ* إِلَهِ النَّاسِ* مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ* الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ* مِنَ الْجِنَّةِ وَ النَّاسِ﴾",
        "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ﴿١﴾ مَلِكِ النَّاسِ ﴿٢﴾ إِلَهِ النَّاسِ ﴿٣﴾ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ﴿٤﴾ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ﴿٥﴾ مِنَ الْجِنَّةِ وَالنَّاسِ ﴿٦﴾"
    )

    // Remove glued Basmalah prefixes because Basmalah is rendered under the Surah Banner
    result = result.replace("بِسْمِ اللهِ الرَّحْمنِ الرَّحِيمقُلْ هُوَ", "قُلْ هُوَ")
    result = result.replace("بِسْمِ اللهِ الرَّحْمنِ الرَّحِيمقُلْ أَعُوذُ", "قُلْ أَعُوذُ")
    result = result.replace("بِسْمِ اللهِ الرَّحْمنِ الرَّحِيمِقُلْ", "قُلْ")

    // Convert any western numbers inside ﴿ ﴾ to Arabic numerals
    val regex = Regex("﴿\\s*(\\d+)\\s*﴾")
    result = regex.replace(result) { matchResult ->
        "﴿${convertToArabicNumerals(matchResult.groupValues[1])}﴾"
    }

    return result
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZikrListScreen(
    category: Category,
    fromAlarm: Boolean = false,
    onBackClick: () -> Unit,
    onQuranClick: (String, String?) -> Unit = { _, _ -> },
    viewModel: ZikrViewModel = viewModel(
        factory = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(LocalContext.current.applicationContext as Application)
    )
) {
    BackHandler {
        onBackClick()
    }
    val context = LocalContext.current
    val settingsManager = remember { com.example.model.SettingsManager.getInstance(context) }
    val textSizeMultiplier by settingsManager.textSizeMultiplier.collectAsState()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    
    // Auto-scroll states
    var isAutoScrolling by remember { mutableStateOf(false) }
    var scrollSpeed by remember { mutableIntStateOf(2) } // 1: 1x, 2: 2x, 3: 3x, 4: 4x (default natural 2x)
    var isBarExpanded by remember { mutableStateOf(false) }
    
    // Progress state
    val progressList by viewModel.progressFlow.collectAsState()
    val favoritesList by viewModel.favoritesFlow.collectAsState()
    
    // Scroll to first zikr if opened from alarm
    LaunchedEffect(fromAlarm) {
        if (fromAlarm && category.azkar.isNotEmpty()) {
            delay(100) // Small delay to let UI compose
            listState.animateScrollToItem(1)
        }
    }
    
    // Auto-scroll effect with 4 smooth, finely calibrated speeds
    LaunchedEffect(isAutoScrolling, scrollSpeed) {
        if (isAutoScrolling) {
            while (isAutoScrolling) {
                val speed = when(scrollSpeed) {
                    1 -> 1.3f // 1x: قراءة هادئة ومتأنية جداً
                    2 -> 2.4f // 2x: قراءة طبيعية ومريحة ومتوازنة
                    3 -> 4.2f // 3x: قراءة سريعة
                    4 -> 6.5f // 4x: قراءة سريعة جداً لمن يقرأ بحدر
                    else -> 2.4f
                }
                listState.scrollBy(speed)
                delay(16)
            }
        }
    }

    // Pause auto-scroll cleanly when the user manually drags the list
    LaunchedEffect(listState.interactionSource) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                if (isAutoScrolling) {
                    isAutoScrolling = false
                }
            }
        }
    }

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState())
    
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        val scenicBg = getScenicBgForCategory(category.title)
        val surfaceColor = MaterialTheme.colorScheme.surface
        val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        val isQuranCat = isQuranCategory(category.title) || category.azkar.all { it.isQuran }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
        ) {
            if (!isQuranCat) {
                // Scenic illustration header for non-Quran categories
                Image(
                    painter = painterResource(id = scenicBg),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    contentScale = ContentScale.Crop
                )
                
                // Adaptive gradient overlay that softly transitions the header image into the screen background
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    surfaceColor.copy(alpha = if (isDarkTheme) 0.6f else 0.25f),
                                    surfaceColor.copy(alpha = if (isDarkTheme) 0.2f else 0.05f),
                                    surfaceColor.copy(alpha = if (isDarkTheme) 0.85f else 0.45f),
                                    surfaceColor.copy(alpha = if (isDarkTheme) 1.0f else 0.70f)
                                )
                            )
                        )
                )
            }
        }

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = Color.Transparent,
            floatingActionButtonPosition = FabPosition.Center,
            topBar = {
                CenterAlignedTopAppBar(
                    title = { 
                    Text(
                        text = category.displayTitle, 
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                        ), 
                        color = MaterialTheme.colorScheme.onSurface 
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "الرجوع",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkTheme) 0.85f else 0.80f),
                    scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkTheme) 0.95f else 0.90f)
                ),
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            AnimatedContent(
                targetState = isBarExpanded,
                transitionSpec = {
                    if (targetState) {
                        (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.8f, animationSpec = tween(240)))
                            .togetherWith(fadeOut(animationSpec = tween(180)) + scaleOut(targetScale = 0.8f, animationSpec = tween(200)))
                    } else {
                        (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.8f, animationSpec = tween(240)))
                            .togetherWith(fadeOut(animationSpec = tween(180)) + scaleOut(targetScale = 0.8f, animationSpec = tween(200)))
                    }
                },
                label = "AutoScrollNotch"
            ) { expanded ->
                if (!expanded) {
                    // 1. Collapsed Notch: A compact, beautiful circular button that doesn't obstruct the Zikr text
                    Surface(
                        onClick = { isBarExpanded = true },
                        shape = CircleShape,
                        color = if (isAutoScrolling) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkTheme) 0.95f else 0.92f),
                        shadowElevation = 8.dp,
                        border = BorderStroke(
                            1.5.dp,
                            if (isAutoScrolling) MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .size(54.dp)
                            .padding(bottom = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isAutoScrolling) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Pause,
                                        contentDescription = "التمرير التلقائي قيد التشغيل - اضغط للفتح أو الإيقاف",
                                        tint = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "${scrollSpeed}x",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondary
                                    )
                                }
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = "فتح شريط التحكم في حركة الأذكار",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = "تمرير",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // 2. Expanded Strip: Full control bar with arrow collapse, stop/play, 4 speeds, and nudge
                    Card(
                        modifier = Modifier
                            .wrapContentWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkTheme) 0.97f else 0.93f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Collapse Arrow Button (سهم يرجع يلتف وينطرح على شكل دائرة)
                            IconButton(
                                onClick = { isBarExpanded = false },
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                        CircleShape
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "طي الشريط إلى دائرة",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            // Play / Stop Button (إيقاف وتشغيل فوري ومضمون)
                            Surface(
                                onClick = {
                                    isAutoScrolling = !isAutoScrolling
                                },
                                shape = RoundedCornerShape(20.dp),
                                color = if (isAutoScrolling) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                },
                                modifier = Modifier.height(36.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isAutoScrolling) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (isAutoScrolling) "إيقاف التمرير" else "بدء التمرير",
                                        tint = if (isAutoScrolling) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isAutoScrolling) "إيقاف" else "بدء",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        ),
                                        color = if (isAutoScrolling) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // 4 Speeds: 1x, 2x, 3x, 4x
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(1, 2, 3, 4).forEach { speed ->
                                    val isSelected = scrollSpeed == speed
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                            )
                                            .clickable { scrollSpeed = speed },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${speed}x",
                                            color = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            // Manual Fast scroll buttons (Up / Down)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            listState.animateScrollBy(-400f)
                                        }
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = "تحريك لأعلى",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            listState.animateScrollBy(400f)
                                        }
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "تحريك لأسفل",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, 
                end = 16.dp, 
                top = paddingValues.calculateTopPadding() + 8.dp, 
                bottom = paddingValues.calculateBottomPadding() + 80.dp
            ),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                CategoryHeroBanner(
                    category = category,
                    scenicBg = scenicBg,
                    isQuranCat = isQuranCat
                )
            }
            itemsIndexed(category.azkar) { index, zikr ->
                val savedProgress = progressList.find { it.zikrId == zikr.id }?.count ?: 0
                ZikrLuxuryCard(
                    zikr = zikr,
                    itemIndex = index + 1,
                    totalItems = category.azkar.size,
                    textSizeMultiplier = textSizeMultiplier,
                    categoryTitle = category.title,
                    savedProgress = savedProgress,
                    isFavorite = favoritesList.any { it.zikrId == zikr.id },
                    onProgressUpdate = { newCount ->
                        viewModel.saveProgress(zikr.id, newCount)
                    },
                    onFavoriteToggle = {
                        viewModel.toggleFavorite(zikr.id)
                    },
                    onQuranClick = onQuranClick
                )
            }
        }
    }
}
}

@Composable
fun CategoryHeroBanner(
    category: Category,
    scenicBg: Int,
    isQuranCat: Boolean
) {
    val (engSub, arSub) = getCategorySubtext(category.title)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = if (isDark) 0.45f else 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isQuranCat) {
                Image(
                    painter = painterResource(id = R.drawable.quran_surah_banner_ornate),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Image(
                    painter = painterResource(id = scenicBg),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // High-contrast atmospheric gradient to make texts pop vibrantly
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.20f),
                                Color.Black.copy(alpha = 0.50f),
                                Color.Black.copy(alpha = 0.88f)
                            )
                        )
                    )
            )

            // Content on top of banner
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top row: Category icon badge & hadith count chip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0F172A).copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ZikrCategoryIcon(title = category.title, modifier = Modifier.size(20.dp))
                            Text(
                                text = engSub,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                ),
                                color = Color(0xFFF1F5F9),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "${category.azkar.size} أذكار",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.onSecondary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Bottom: Title and Arabic subtext
                Column {
                    Text(
                        text = category.displayTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = if (isQuranCategory(category.title)) QuranFontFamily else BushraFontFamily,
                            fontSize = 22.sp
                        ),
                        color = Color.White,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = arSub,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                        ),
                        color = Color(0xFFCBD5E1),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ZikrLuxuryCard(
    zikr: Zikr,
    itemIndex: Int = 0,
    totalItems: Int = 0,
    textSizeMultiplier: Float = 1.0f, 
    categoryTitle: String,
    savedProgress: Int, 
    isFavorite: Boolean,
    onProgressUpdate: (Int) -> Unit,
    onFavoriteToggle: () -> Unit,
    onQuranClick: (String, String?) -> Unit = { _, _ -> }
) {
    var currentCount by remember(savedProgress) { mutableIntStateOf(savedProgress) }
    val isCompleted = currentCount >= zikr.count
    val view = LocalView.current
    val isDarkCard = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    // Exact Light & Dark card container colors and gold borders matching the v2 previews
    val cardBgColor = if (isDarkCard) {
        if (isCompleted) Color(0xFF151C25).copy(alpha = 0.78f) else Color(0xFF161E27).copy(alpha = 0.86f)
    } else {
        if (isCompleted) Color(0xFFF3EFE6).copy(alpha = 0.82f) else Color(0xFFF7F3EA).copy(alpha = 0.88f)
    }
    val cardBorderColor = if (isDarkCard) {
        Color(0xFFC5A870).copy(alpha = if (isCompleted) 0.28f else 0.48f)
    } else {
        Color(0xFFD2BE96).copy(alpha = if (isCompleted) 0.40f else 0.65f)
    }
    val mainTextColor = if (isDarkCard) {
        if (isCompleted) Color.White.copy(alpha = 0.72f) else Color.White
    } else {
        if (isCompleted) Color(0xFF141414).copy(alpha = 0.68f) else Color(0xFF141414)
    }
    val topIconTint = if (isDarkCard) Color(0xFFB4BDC7) else Color(0xFF5D6268)
    val pillBgColor = if (isDarkCard) Color(0xFF232B34).copy(alpha = 0.90f) else Color(0xFFF2ECE0).copy(alpha = 0.95f)
    val pillBorderColor = if (isDarkCard) Color(0xFFC5A870).copy(alpha = 0.65f) else Color(0xFFC6AE7E).copy(alpha = 0.75f)
    val pillTextColor = if (isDarkCard) Color(0xFFE6D2A2) else Color(0xFF4A3B22)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("zikr_card_${zikr.id}"),
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        border = BorderStroke(1.2.dp, cardBorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isCompleted) 0.dp else 6.dp)
    ) {
        Column(
            modifier = Modifier
                .clickable(enabled = !isCompleted) {
                    if (currentCount < zikr.count) {
                        currentCount++
                        onProgressUpdate(currentCount)
                        view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                    }
                }
                .padding(horizontal = 20.dp, vertical = 22.dp)
                .animateContentSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header Row: Oval index pill on the right (RTL start), Copy / Share / Favorite icons on the left (RTL end)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (itemIndex > 0 && totalItems > 0) {
                    val indexText = "${convertToArabicNumerals(itemIndex.toString())} من ${convertToArabicNumerals(totalItems.toString())}"
                    Surface(
                        color = pillBgColor,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.2.dp, pillBorderColor),
                        shadowElevation = 2.dp
                    ) {
                        Text(
                            text = indexText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            ),
                            color = pillTextColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
                    val context = androidx.compose.ui.platform.LocalContext.current
                    val exportScope = rememberCoroutineScope()
                    var isExportingPng by remember { mutableStateOf(false) }

                    IconButton(
                        onClick = {
                            val richText = formatZikrForCopyAndShare(zikr, categoryTitle)
                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(richText))
                            android.widget.Toast.makeText(
                                context,
                                "تم نسخ الذكر مع عنوان الباب والحديث والتخريج",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("zikr_copy_${zikr.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "نسخ الذكر مع الحديث",
                            tint = topIconTint,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    IconButton(
                        enabled = !isExportingPng,
                        onClick = {
                            isExportingPng = true
                            exportScope.launch {
                                val result = ZikrCardImageExporter.exportAndSaveToDownloads(
                                    context = context,
                                    zikr = zikr,
                                    categoryTitle = categoryTitle,
                                    isDark = isDarkCard
                                )
                                isExportingPng = false
                                result.onSuccess {
                                    android.widget.Toast.makeText(
                                        context,
                                        "تم حفظ صورة الذكر (PNG) في المعرض ومجلد التنزيلات",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                }.onFailure { err ->
                                    android.widget.Toast.makeText(
                                        context,
                                        "تعذر حفظ الصورة: ${err.localizedMessage ?: "خطأ غير متوقع"}",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("zikr_download_png_${zikr.id}")
                    ) {
                        if (isExportingPng) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "تحميل صورة الذكر بصيغة PNG",
                                tint = topIconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val richText = formatZikrForCopyAndShare(zikr, categoryTitle)
                            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(android.content.Intent.EXTRA_TEXT, richText)
                            }
                            context.startActivity(android.content.Intent.createChooser(intent, "مشاركة الذكر"))
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("zikr_share_${zikr.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "مشاركة",
                            tint = topIconTint,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    IconButton(
                        onClick = onFavoriteToggle,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("zikr_favorite_${zikr.id}")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "حفظ",
                            tint = if (isFavorite) MaterialTheme.colorScheme.secondary else topIconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val formattedZekrText = remember(zikr.text) { formatQuranicText(zikr.text ?: "") }
            val isQuran = zikr.isQuran
            val isTripleMuawwidhat = zikr.surahName == "المُعَوِّذَاتُ الثَّلَاثُ" || 
                (formattedZekrText.contains("قُلْ هُوَ اللَّهُ أَحَدٌ") && formattedZekrText.contains("قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ") && formattedZekrText.contains("قُلْ أَعُوذُ بِرَبِّ النَّاسِ"))

            if (isQuran) {
                if (isTripleMuawwidhat) {
                    val ikhlasText = "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾ اللَّهُ الصَّمَدُ ﴿٢﴾ لَمْ يَلِدْ وَلَمْ يُولَدْ ﴿٣﴾ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ ﴿٤﴾"
                    val falaqText = "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ﴿١﴾ مِن شَرِّ مَا خَلَقَ ﴿٢﴾ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ﴿٣﴾ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ﴿٤﴾ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ ﴿٥﴾"
                    val nasText = "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ﴿١﴾ مَلِكِ النَّاسِ ﴿٢﴾ إِلَهِ النَّاسِ ﴿٣﴾ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ﴿٤﴾ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ﴿٥﴾ مِنَ الْجِنَّةِ وَالنَّاسِ ﴿٦﴾"

                    // 1. Surah Al-Ikhlas
                    QuranSurahBanner(
                        title = "سُورَةُ الإِخْلَاصِ",
                        subtitle = "مَكِّيَّةٌ - ٤ آيَاتٍ",
                        modifier = Modifier.padding(bottom = 6.dp),
                        onClick = { onQuranClick("سُورَةُ الإِخْلَاصِ", ikhlasText) }
                    )
                    QuranBasmalah(modifier = Modifier.padding(bottom = 4.dp))
                    QuranicTextRenderer(
                        text = ikhlasText,
                        fontSize = 27f * textSizeMultiplier,
                        baseColor = mainTextColor,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // 2. Surah Al-Falaq
                    QuranSurahBanner(
                        title = "سُورَةُ الفَلَقِ",
                        subtitle = "مَكِّيَّةٌ - ٥ آيَاتٍ",
                        modifier = Modifier.padding(bottom = 6.dp),
                        onClick = { onQuranClick("سُورَةُ الفَلَقِ", falaqText) }
                    )
                    QuranBasmalah(modifier = Modifier.padding(bottom = 4.dp))
                    QuranicTextRenderer(
                        text = falaqText,
                        fontSize = 27f * textSizeMultiplier,
                        baseColor = mainTextColor,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // 3. Surah An-Nas
                    QuranSurahBanner(
                        title = "سُورَةُ النَّاسِ",
                        subtitle = "مَكِّيَّةٌ - ٦ آيَاتٍ",
                        modifier = Modifier.padding(bottom = 6.dp),
                        onClick = { onQuranClick("سُورَةُ النَّاسِ", nasText) }
                    )
                    QuranBasmalah(modifier = Modifier.padding(bottom = 4.dp))
                    QuranicTextRenderer(
                        text = nasText,
                        fontSize = 27f * textSizeMultiplier,
                        baseColor = mainTextColor,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    )
                } else {
                    val surahTitle = zikr.surahName ?: "آيَةٌ قُرْآنِيَّةٌ كَرِيمَةٌ"
                    val surahSubtitle = zikr.surahSubtitle

                    QuranSurahBanner(
                        title = surahTitle,
                        subtitle = surahSubtitle,
                        modifier = Modifier.padding(bottom = 6.dp),
                        onClick = { onQuranClick(surahTitle, formattedZekrText) }
                    )

                    val isSurahWithBasmalah = (surahTitle.contains("الإخلاص") || surahTitle.contains("الإِخْلَاصِ") ||
                                              surahTitle.contains("الفلق") || surahTitle.contains("الفَلَقِ") ||
                                              surahTitle.contains("الناس") || surahTitle.contains("النَّاسِ") ||
                                              surahTitle.contains("الملك") || surahTitle.contains("المُلْكِ") ||
                                              surahTitle.contains("الكافرون") || surahTitle.contains("الكَافِرُونَ") ||
                                              surahTitle.contains("الفاتحة") || surahTitle.contains("الفَاتِحَةِ")) &&
                                              !surahTitle.contains("البَقَرَةِ") && !surahTitle.contains("آلِ عِمْرَانَ")

                    if (isSurahWithBasmalah) {
                        QuranBasmalah(modifier = Modifier.padding(bottom = 6.dp))
                    }

                    QuranicTextRenderer(
                        text = formattedZekrText,
                        fontSize = 27f * textSizeMultiplier,
                        baseColor = mainTextColor,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    )
                }
            } else {
                // Show Hadith preamble card if present (narrative taught by Prophet ﷺ)
                if (!zikr.hadithPreamble.isNullOrBlank() && zikr.hadithPreamble != zikr.hadithContext) {
                    HadithPreambleCard(
                        preamble = zikr.hadithPreamble,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                // Show Hadith narrative / context card ABOVE the Dhikr text
                if (!zikr.hadithContext.isNullOrBlank()) {
                    HadithContextCard(
                        contextText = zikr.hadithContext,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)
                    )
                }

                Text(
                    text = formattedZekrText,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        fontSize = (27f * textSizeMultiplier).sp,
                        lineHeight = (46f * textSizeMultiplier).sp
                    ),
                    color = mainTextColor,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }

            // For Quranic verses, show Hadith virtue / context card below the Quranic text
            if (isQuran && !zikr.hadithContext.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(18.dp))
                HadithContextCard(
                    contextText = zikr.hadithContext,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Show Hadith Source Citation & Verification Grading Badge
            if (!zikr.hadithSource.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(16.dp))
                HadithSourceCard(
                    sourceText = zikr.hadithSource,
                    grading = zikr.hadithGrading,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!zikr.instructions.isNullOrBlank() && zikr.instructions != zikr.hadithContext && zikr.instructions != zikr.hadithSource) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = pillBgColor,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, pillBorderColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = zikr.instructions,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                            fontWeight = FontWeight.Bold
                        ),
                        color = pillTextColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Clean 8-Step Ornate Zikr Counter Button + Side Reset Button
            // (Narrator badge above and progress caption pill below intentionally removed per user feedback)
            val resetRes = if (isDarkCard) R.drawable.btn_reset_dark else R.drawable.btn_reset_light

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                OrnateZikrCounterButton(
                    zikrId = zikr.id,
                    currentCount = currentCount,
                    targetCount = zikr.count,
                    isDark = isDarkCard,
                    onTap = {
                        if (currentCount < zikr.count) {
                            currentCount++
                            onProgressUpdate(currentCount)
                            view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                        }
                    }
                )

                // Reset Button Square (btn_reset_light / btn_reset_dark) aligned to the side
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 12.dp)
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("zikr_reset_${zikr.id}")
                        .clickable {
                            if (currentCount > 0) {
                                currentCount = 0
                                onProgressUpdate(0)
                                view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = resetRes),
                        contentDescription = "إعادة التعيين",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                        alpha = if (currentCount > 0) 1f else 0.72f
                    )
                }
            }
        }
    }
}

/**
 * Pure progress ratio helper for Zikr counter rings (0.0 at zero taps, smoothly advancing to 1.0 on completion).
 */
internal fun computeCounterProgress(currentCount: Int, targetCount: Int): Float {
    if (targetCount <= 0) return 1f
    if (currentCount <= 0) return 0f
    return (currentCount.toFloat() / targetCount.toFloat()).coerceIn(0f, 1f)
}
