package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.model.ZikrData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HisnAlMuslimApp(intent: android.content.Intent? = null, onIntentHandled: () -> Unit = {}) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val categories by ZikrData.categoriesFlow.collectAsState()
    val error by ZikrData.errorFlow.collectAsState()
    val propheticChapters by com.example.model.PropheticDuasRepository.chaptersFlow.collectAsState()
    val propheticFavorites by com.example.model.PropheticDuasRepository.favoritesFlow.collectAsState()
    
    val settingsManager = remember { com.example.model.SettingsManager.getInstance(context) }
    val appBackgroundId by settingsManager.appBackgroundId.collectAsState()
    val wallpaperOverlayAlpha by settingsManager.wallpaperOverlayAlpha.collectAsState()
    val hasCompletedOnboarding by settingsManager.hasCompletedOnboarding.collectAsState()
    val spotlightRegistry = remember { SpotlightTargetRegistry() }
    var tourStepIndex by remember { mutableIntStateOf(0) }
    val tourSteps = defaultSpotlightTourSteps

    LaunchedEffect(hasCompletedOnboarding) {
        if (!hasCompletedOnboarding) {
            tourStepIndex = 0
            spotlightRegistry.clear()
        }
    }

    LaunchedEffect(hasCompletedOnboarding, tourStepIndex, categories) {
        if (!hasCompletedOnboarding) {
            val step = tourSteps.getOrNull(tourStepIndex) ?: return@LaunchedEffect
            val targetRoute = if (step.id == SpotlightTargetId.AZKAR_RAIL) {
                val validCatId = categories.firstOrNull { it.id == 1 }?.id
                    ?: categories.firstOrNull()?.id
                    ?: 1
                "category/$validCatId?fromAlarm=false"
            } else {
                step.routeForNavigation
            }
            val current = navController.currentBackStackEntry?.destination?.route
            val alreadyAtTarget = if (step.id == SpotlightTargetId.AZKAR_RAIL) {
                current?.startsWith("category/") == true
            } else {
                current == targetRoute
            }
            if (!alreadyAtTarget) {
                try {
                    if (targetRoute == "categories") {
                        navController.navigate("categories") {
                            popUpTo("categories") { inclusive = false }
                            launchSingleTop = true
                        }
                    } else {
                        navController.navigate(targetRoute) {
                            popUpTo("categories") { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                } catch (_: Exception) {
                }
            }
        }
    }

    LaunchedEffect(intent, categories) {
        val uriStr = intent?.data?.toString()
        if (uriStr != null) {
            try {
                when {
                    uriStr.startsWith("hisn://prayer") -> {
                        navController.navigate("categories") {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                        navController.navigate("prayer") {
                            launchSingleTop = true
                        }
                        onIntentHandled()
                    }
                    uriStr.startsWith("hisn://tasbeeh") -> {
                        navController.navigate("categories") {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                        navController.navigate("tasbeeh") {
                            launchSingleTop = true
                        }
                        onIntentHandled()
                    }
                    uriStr.startsWith("hisn://alarm") -> {
                        navController.navigate("categories") {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                        navController.navigate("alarm") {
                            launchSingleTop = true
                        }
                        onIntentHandled()
                    }
                    uriStr.startsWith("hisn://category/") && categories.isNotEmpty() -> {
                        val categoryIdStr = uriStr.substringAfter("hisn://category/").substringBefore("?")
                        val categoryId = categoryIdStr.toIntOrNull()
                        val fromAlarm = uriStr.contains("fromAlarm=true")

                        if (categoryId != null) {
                            navController.navigate("categories") {
                                popUpTo(navController.graph.id) { inclusive = true }
                            }
                            navController.navigate("category/$categoryId?fromAlarm=$fromAlarm") {
                                launchSingleTop = true
                            }
                        }
                        onIntentHandled()
                    }
                    uriStr.startsWith("hisn://smart_category") && categories.isNotEmpty() -> {
                        val parsed = android.net.Uri.parse(uriStr)
                        val query = parsed.getQueryParameter("query").orEmpty().trim()
                        val matched = if (query.isNotBlank()) {
                            categories.firstOrNull { it.title.contains(query) }
                                ?: categories.firstOrNull { query.contains(it.title) }
                        } else null
                        if (matched != null) {
                            navController.navigate("categories") {
                                popUpTo(navController.graph.id) { inclusive = true }
                            }
                            navController.navigate("category/${matched.id}?fromAlarm=false") {
                                launchSingleTop = true
                            }
                        }
                        onIntentHandled()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                onIntentHandled()
            }
        }
    }

    val notificationPermLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            com.example.prayer.SmartAzkarReminderScheduler.scheduleNext(context)
        }
    }

    LaunchedEffect(Unit) {
        ZikrData.loadData(context)
        com.example.model.PropheticDuasRepository.loadIfNeeded(context)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val prefs = context.getSharedPreferences("smart_azkar_reminders_state", android.content.Context.MODE_PRIVATE)
            val alreadyAsked = prefs.getBoolean("asked_post_notifications", false)
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted && !alreadyAsked) {
                prefs.edit().putBoolean("asked_post_notifications", true).apply()
                notificationPermLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    if (error != null) {
        androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Red.copy(alpha=0.3f)), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.lazy.LazyColumn { item { androidx.compose.material3.Text(error ?: "", color = androidx.compose.ui.graphics.Color.White) } }
        }
        return
    }

    val rootSafeBg = remember(appBackgroundId) {
        try {
            context.resources.getResourceName(appBackgroundId)
            appBackgroundId
        } catch (e: Exception) {
            com.example.R.drawable.wp_emerald_arch_allah
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route
            
            if (currentRoute == "categories" || currentRoute == "prophetic_duas" || currentRoute == "favorites" || currentRoute == "settings") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    shadowElevation = 16.dp,
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .height(76.dp)
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val items = listOf(
                            Triple("categories", "الرئيسية", Icons.Default.Home),
                            Triple("prophetic_duas", "أدعية الأنبياء", Icons.Default.AutoStories),
                            Triple("favorites", "المفضلة", Icons.Default.Favorite),
                            Triple("settings", "الإعدادات", Icons.Default.Settings)
                        )
                        
                        items.forEach { (route, label, icon) ->
                            val isSelected = currentRoute == route
                            val tabWeight = if (route == "prophetic_duas") 1.32f else 0.90f
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .weight(tabWeight)
                                    .fillMaxHeight()
                                    .testTag("nav_tab_$route")
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        navController.navigate(route) {
                                            popUpTo("categories") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.foundation.layout.Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 48.dp, height = 34.dp)
                                            .background(
                                                color = if (isSelected) MaterialTheme.colorScheme.secondary.copy(alpha = 0.20f) else Color.Transparent,
                                                shape = RoundedCornerShape(12.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                            modifier = Modifier.size(23.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = androidx.compose.ui.unit.TextUnit(11.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Global persistent wallpaper background (reuse validated rootSafeBg)
            Image(
                painter = painterResource(id = rootSafeBg),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            
            // Crisp HD wallpaper visibility by default (both Light & Dark modes),
            // with optional user-adjustable veil from Settings (0%..75%)
            val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            if (wallpaperOverlayAlpha > 0.005f) {
                val veilBase = if (isDarkTheme) Color.Black else MaterialTheme.colorScheme.surface
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(veilBase.copy(alpha = wallpaperOverlayAlpha))
                )
            }
            
            // Main navigation content: full edge-to-edge on all routes so screen backgrounds
            // extend seamlessly under the status bar / camera notch and system navigation bar.
            // Inner Scaffolds own top/bottom system bar insets; outer Scaffold only reserves bottom bar height on tab routes.
            val currentNavEntry by navController.currentBackStackEntryAsState()
            val currentRoute = currentNavEntry?.destination?.route
            val isTabRoute = currentRoute == "categories" ||
                currentRoute == "prophetic_duas" ||
                currentRoute == "favorites" ||
                currentRoute == "settings"
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isTabRoute) {
                            Modifier
                                .padding(paddingValues)
                                .consumeWindowInsets(paddingValues)
                        } else {
                            Modifier
                        }
                    )
            ) {
                CompositionLocalProvider(LocalSpotlightRegistry provides spotlightRegistry) {
                NavHost(navController = navController, startDestination = "categories") {
                    composable("categories") {
                        CategoryListScreen(
                            categories = categories,
                            onCategoryClick = { categoryId ->
                                navController.navigate("category/$categoryId?fromAlarm=false")
                            },
                            onPrayerClick = { navController.navigate("prayer") },
                            onFavoritesClick = { navController.navigate("favorites") },
                            onAlarmClick = { navController.navigate("alarm") },
                            onTasbeehClick = { navController.navigate("tasbeeh") },
                            onQuranClick = { surahName, text ->
                                val route = if (text != null) {
                                    "quran/${android.net.Uri.encode(surahName)}?text=${android.net.Uri.encode(text)}"
                                } else {
                                    "quran/${android.net.Uri.encode(surahName)}"
                                }
                                navController.navigate(route)
                            }
                        )
                    }
                    composable("alarm") {
                        AzkarAlarmScreen(
                            categories = categories,
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    composable("tasbeeh") {
                        TasbeehScreen(
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    composable(
                        route = "category/{categoryId}?fromAlarm={fromAlarm}",
                        arguments = listOf(
                            androidx.navigation.navArgument("categoryId") {
                                type = androidx.navigation.NavType.StringType
                            },
                            androidx.navigation.navArgument("fromAlarm") {
                                type = androidx.navigation.NavType.BoolType
                                defaultValue = false
                            }
                        ),
                        deepLinks = listOf(
                            androidx.navigation.navDeepLink { uriPattern = "hisn://category/{categoryId}?fromAlarm={fromAlarm}" },
                            androidx.navigation.navDeepLink { uriPattern = "hisn://category/{categoryId}" }
                        )
                    ) { backStackEntry ->
                        val categoryId = backStackEntry.arguments?.getString("categoryId")?.toIntOrNull()
                        val fromAlarm = backStackEntry.arguments?.getBoolean("fromAlarm") ?: false
                        val category = remember(categories, categoryId) {
                            categories.find { it.id == categoryId }
                        }

                        if (category != null) {
                            ZikrListScreen(
                                category = category,
                                fromAlarm = fromAlarm,
                                onBackClick = { navController.popBackStack() },
                                onQuranClick = { surahName, text ->
                                    val route = if (text != null) {
                                        "quran/${android.net.Uri.encode(surahName)}?text=${android.net.Uri.encode(text)}"
                                    } else {
                                        "quran/${android.net.Uri.encode(surahName)}"
                                    }
                                    navController.navigate(route)
                                }
                            )
                        } else if (categories.isEmpty()) {
                            // Waiting for categories to load from background IO
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = androidx.compose.ui.Alignment.Center
                            ) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        } else {
                            // Category genuinely not found
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = androidx.compose.ui.Alignment.Center
                            ) {
                                androidx.compose.foundation.layout.Column(
                                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(24.dp)
                                ) {
                                    androidx.compose.material3.Text(
                                        text = "عذراً، لم يتم العثور على هذا الباب",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
                                    androidx.compose.material3.Button(
                                        onClick = { navController.popBackStack() },
                                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary
                                        )
                                    ) {
                                        androidx.compose.material3.Text("العودة للأبواب")
                                    }
                                }
                            }
                        }
                    }
                    composable("prayer") {
                        PrayerTimesScreen(onBackClick = { navController.popBackStack() })
                    }
                    composable("favorites") {
                        FavoritesScreen(
                            categories = categories,
                            onBackClick = { navController.popBackStack() },
                            onQuranClick = { surahName, text ->
                                val route = if (text != null) {
                                    "quran/${android.net.Uri.encode(surahName)}?text=${android.net.Uri.encode(text)}"
                                } else {
                                    "quran/${android.net.Uri.encode(surahName)}"
                                }
                                navController.navigate(route)
                            }
                        )
                    }
                    composable("prophetic_duas") {
                        PropheticDuasHomeScreen(
                            chapters = propheticChapters,
                            favorites = propheticFavorites,
                            onChapterClick = { chapterId ->
                                navController.navigate("prophetic_chapter/$chapterId")
                            },
                            onQuickSubGroupClick = { chId, sgId ->
                                navController.navigate("prophetic_subgroup/$chId/${android.net.Uri.encode(sgId)}")
                            },
                            onToggleFavorite = { duaId ->
                                com.example.model.PropheticDuasRepository.toggleFavorite(context, duaId)
                            }
                        )
                    }
                    composable(
                        route = "prophetic_chapter/{chapterId}",
                        arguments = listOf(
                            androidx.navigation.navArgument("chapterId") {
                                type = androidx.navigation.NavType.IntType
                            }
                        )
                    ) { backStackEntry ->
                        val chapterId = backStackEntry.arguments?.getInt("chapterId") ?: 1
                        val chapter = remember(propheticChapters, chapterId) {
                            propheticChapters.find { it.id == chapterId }
                        }
                        if (chapter != null) {
                            PropheticChapterDetailScreen(
                                chapter = chapter,
                                favorites = propheticFavorites,
                                onBackClick = { navController.popBackStack() },
                                onSubGroupClick = { chId, sgId ->
                                    navController.navigate("prophetic_subgroup/$chId/${android.net.Uri.encode(sgId)}")
                                },
                                onToggleFavorite = { duaId ->
                                    com.example.model.PropheticDuasRepository.toggleFavorite(context, duaId)
                                }
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                    composable(
                        route = "prophetic_subgroup/{chapterId}/{subGroupId}",
                        arguments = listOf(
                            androidx.navigation.navArgument("chapterId") {
                                type = androidx.navigation.NavType.IntType
                            },
                            androidx.navigation.navArgument("subGroupId") {
                                type = androidx.navigation.NavType.StringType
                            }
                        )
                    ) { backStackEntry ->
                        val chapterId = backStackEntry.arguments?.getInt("chapterId") ?: 1
                        val subGroupId = backStackEntry.arguments?.getString("subGroupId") ?: ""
                        val chapter = remember(propheticChapters, chapterId) {
                            propheticChapters.find { it.id == chapterId }
                        }
                        val subGroup = remember(chapter, subGroupId) {
                            chapter?.subGroups?.find { it.id == subGroupId }
                        }
                        if (chapter != null && subGroup != null) {
                            PropheticSubGroupDetailScreen(
                                sectionTitle = chapter.title,
                                subGroup = subGroup,
                                favorites = propheticFavorites,
                                onBackClick = { navController.popBackStack() },
                                onToggleFavorite = { duaId ->
                                    com.example.model.PropheticDuasRepository.toggleFavorite(context, duaId)
                                }
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                    composable("settings") {
                        SettingsScreen(onBackClick = { navController.popBackStack() })
                    }
                    composable(
                        route = "quran/{surahName}?text={text}",
                        arguments = listOf(
                            androidx.navigation.navArgument("surahName") { type = androidx.navigation.NavType.StringType },
                            androidx.navigation.navArgument("text") { 
                                type = androidx.navigation.NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { backStackEntry ->
                        val surahName = backStackEntry.arguments?.getString("surahName") ?: "سورة"
                        val text = backStackEntry.arguments?.getString("text")
                        QuranReadingScreen(
                            title = surahName,
                            customText = text,
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }
                }
            }
        }
    }

    if (!hasCompletedOnboarding) {
        LiveSpotlightTourOverlay(
            steps = tourSteps,
            currentStepIndex = tourStepIndex,
            registry = spotlightRegistry,
            onStepChange = { nextIdx ->
                tourStepIndex = nextIdx.coerceIn(0, tourSteps.lastIndex)
            },
            onFinish = {
                settingsManager.markOnboardingCompleted()
                spotlightRegistry.clear()
                try {
                    navController.navigate("categories") {
                        popUpTo("categories") { inclusive = false }
                        launchSingleTop = true
                    }
                } catch (_: Exception) {
                }
            }
        )
    }
    }
}
