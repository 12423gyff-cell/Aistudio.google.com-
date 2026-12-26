package com.example.ui
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.luminance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.Category
import com.example.model.Zikr
import com.example.model.ZikrData
import androidx.lifecycle.viewmodel.compose.viewModel

import com.example.ui.theme.BushraFontFamily
import com.example.ui.theme.HadithFontFamily
import com.example.ui.theme.QuranFontFamily

fun String.removeTashkeel(): String {
    return this.replace(Regex("[\u0617-\u061A\u064B-\u0652]"), "")
}

fun String.normalizeArabic(): String {
    var text = this.replace(Regex("[\u0617-\u061A\u064B-\u0652]"), "") // Remove tashkeel
    text = text.replace(Regex("[أإآٱ]"), "ا") // Normalize Alif
    text = text.replace(Regex("ة"), "ه") // Normalize Teh Marbuta
    text = text.replace(Regex("ى"), "ي") // Normalize Alif Maqsura to Yeh
    return text
}

data class SearchResult(
    val category: Category,
    val matchedZikr: Zikr? = null,
    val isTitleMatch: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryListScreen(
    categories: List<Category>,
    onCategoryClick: (Int) -> Unit,
    onPrayerClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onAlarmClick: () -> Unit = {},
    onTasbeehClick: () -> Unit = {},
    onQuranClick: (String, String?) -> Unit = { _, _ -> },
    viewModel: ZikrViewModel = viewModel(
        factory = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(
            androidx.compose.ui.platform.LocalContext.current.applicationContext as android.app.Application
        )
    )
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("الكل") }
    var showTasbeehDialog by remember { mutableStateOf(false) }
    var fabMenuExpanded by remember { mutableStateOf(false) }

    BackHandler(enabled = fabMenuExpanded) {
        fabMenuExpanded = false
    }
    
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        com.example.alarm.AlarmRepository.load(context)
    }
    val alarms by com.example.alarm.AlarmRepository.alarmsFlow.collectAsState()
    val nextAlarm = remember(alarms) {
        alarms.filter { it.isEnabled }
              .sortedBy { it.hour * 60 + it.minute }
              .firstOrNull()
    }
    
    val progressList by viewModel.progressFlow.collectAsState()
    val favoritesList by viewModel.favoritesFlow.collectAsState()
    
    val settingsManager = remember { com.example.model.SettingsManager.getInstance(context) }
    val appBackgroundId by settingsManager.appBackgroundId.collectAsState()
    val textSizeMultiplier by settingsManager.textSizeMultiplier.collectAsState()
    val accentColorIndex by settingsManager.appAccentColorIndex.collectAsState()
    
    val filters = listOf("الكل", "اليومية", "الصلاة", "منوعات")
    
    val filteredCategories = remember(categories, selectedFilter) {
        when (selectedFilter) {
            "اليومية" -> categories.filter { 
                it.title.contains("صباح") || it.title.contains("مساء") || 
                it.title.contains("استيقاظ") || it.title.contains("نوم") ||
                it.title.contains("يوم")
            }
            "الصلاة" -> categories.filter { 
                it.title.contains("صلاة") || it.title.contains("وضوء") || 
                it.title.contains("أذان") || it.title.contains("مسجد")
            }
            "منوعات" -> categories.filter { 
                !it.title.contains("صباح") && !it.title.contains("مساء") && 
                !it.title.contains("استيقاظ") && !it.title.contains("نوم") &&
                !it.title.contains("صلاة") && !it.title.contains("وضوء") && 
                !it.title.contains("أذان") && !it.title.contains("مسجد")
            }
            else -> categories
        }
    }

    val matchedCategories = remember(searchQuery, filteredCategories) {
        if (searchQuery.isBlank()) return@remember emptyList<Category>()
        val query = searchQuery.normalizeArabic().trim()
        if (query.isEmpty()) return@remember emptyList<Category>()
        filteredCategories.filter { 
            it.title.normalizeArabic().contains(query, ignoreCase = true) ||
            it.displayTitle.normalizeArabic().contains(query, ignoreCase = true)
        }
    }

    val matchedAzkar = remember(searchQuery, filteredCategories) {
        if (searchQuery.isBlank()) return@remember emptyList<Pair<Zikr, Category>>()
        val query = searchQuery.normalizeArabic().trim()
        if (query.isEmpty()) return@remember emptyList<Pair<Zikr, Category>>()
        val list = mutableListOf<Pair<Zikr, Category>>()
        filteredCategories.forEach { category ->
            category.azkar.forEach { zikr ->
                if (zikr.text.normalizeArabic().contains(query, ignoreCase = true)) {
                    list.add(Pair(zikr, category))
                }
            }
        }
        list
    }

    val fabRotation by animateFloatAsState(
        targetValue = if (fabMenuExpanded) 45f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "fab_rotation"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            floatingActionButton = {
                val fabDarkBg = Color(0xFF121C2B)
                val fabLabelBg = Color(0xF5121C2B)
                val fabGoldAccent = Color(0xFFF4CE74)
                val fabGoldBorder = Color(0xFFE6C27A)
                val fabIvoryText = Color(0xFFFDF8EC)

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Option 2: Unified Dark-Gold Floating Tasbeeh Button with Custom Vector Misbaha Icon
                    AnimatedVisibility(
                        visible = fabMenuExpanded,
                        enter = fadeIn() + scaleIn(initialScale = 0.72f) + slideInVertically { it / 2 },
                        exit = fadeOut() + scaleOut(targetScale = 0.72f) + slideOutVertically { it / 2 }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    fabMenuExpanded = false
                                    onTasbeehClick()
                                }
                                .testTag("fab_option_tasbeeh")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = fabLabelBg,
                                border = BorderStroke(1.2.dp, fabGoldBorder.copy(alpha = 0.85f)),
                                shadowElevation = 10.dp
                            ) {
                                Text(
                                    text = "المسبحة والتسبيح",
                                    color = fabIvoryText,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    ),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                            Surface(
                                onClick = {
                                    fabMenuExpanded = false
                                    onTasbeehClick()
                                },
                                shape = CircleShape,
                                color = fabDarkBg,
                                border = BorderStroke(1.8.dp, fabGoldBorder),
                                shadowElevation = 12.dp,
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    MisbahaVectorIcon(
                                        tint = fabGoldAccent,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Option 1: Unified Dark-Gold Floating Azkar Clock Timer Button
                    AnimatedVisibility(
                        visible = fabMenuExpanded,
                        enter = fadeIn() + scaleIn(initialScale = 0.78f) + slideInVertically { it / 3 },
                        exit = fadeOut() + scaleOut(targetScale = 0.78f) + slideOutVertically { it / 3 }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    fabMenuExpanded = false
                                    onAlarmClick()
                                }
                                .testTag("fab_option_alarm")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = fabLabelBg,
                                border = BorderStroke(1.2.dp, fabGoldBorder.copy(alpha = 0.85f)),
                                shadowElevation = 10.dp
                            ) {
                                Text(
                                    text = "مؤقت ساعة الأذكار",
                                    color = fabIvoryText,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    ),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                            Surface(
                                onClick = {
                                    fabMenuExpanded = false
                                    onAlarmClick()
                                },
                                shape = CircleShape,
                                color = fabDarkBg,
                                border = BorderStroke(1.8.dp, fabGoldBorder),
                                shadowElevation = 12.dp,
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Alarm,
                                        contentDescription = "مؤقت ساعة الأذكار",
                                        tint = fabGoldAccent,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Main Floating (+) Speed-Dial Toggle Button (Harmonized Luxury Gold)
                    FloatingActionButton(
                        onClick = { fabMenuExpanded = !fabMenuExpanded },
                        containerColor = fabGoldBorder,
                        contentColor = fabDarkBg,
                        shape = CircleShape,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 10.dp),
                        modifier = Modifier
                            .size(60.dp)
                            .border(1.5.dp, fabIvoryText.copy(alpha = 0.35f), CircleShape)
                            .testTag("home_speed_dial_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = if (fabMenuExpanded) "إغلاق القائمة" else "خيارات المنبه والتسبيح",
                            modifier = Modifier
                                .size(30.dp)
                                .rotate(fabRotation)
                        )
                    }
                }
            }
        ) { paddingValues ->
            Box(modifier = Modifier.fillMaxSize().background(Color.Transparent)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Image(
                        painter = painterResource(id = com.example.R.drawable.header_bg_1782755272017),
                        contentDescription = "Header Image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .padding(top = 16.dp, bottom = 16.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .heightIn(min = 56.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f)),
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { innerTextField ->
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "ابحث عن قسم أو ذكر معين...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                                        )
                                    }
                                    innerTextField()
                                }
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .spotlightTarget(SpotlightTargetId.HOME_SHORTCUTS),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Prayer Times Shortcut
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 60.dp)
                                .clickable { onPrayerClick() },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f)),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🕌", fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "مواقيت الصلاة",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Favorites Shortcut
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 60.dp)
                                .clickable { onFavoritesClick() },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f)),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "المفضلة",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                item {
                    if (nextAlarm != null) {
                        val amPm = if (nextAlarm.hour < 12) "AM" else "PM"
                        val displayHour = if (nextAlarm.hour % 12 == 0) 12 else nextAlarm.hour % 12
                        val displayMinute = String.format(java.util.Locale.US, "%02d", nextAlarm.minute)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                                .clickable(onClick = onAlarmClick),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("المنبه القادم", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleMedium)
                                    Text(nextAlarm.linkedZikrTitle, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                                }
                                Text("$displayHour:$displayMinute $amPm", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 12.dp, bottom = 20.dp)
                    ) {
                        items(filters) { filterName ->
                            val isSelected = filterName == selectedFilter
                            Surface(
                                modifier = Modifier.clickable { 
                                    selectedFilter = filterName 
                                    searchQuery = "" 
                                },
                                shape = RoundedCornerShape(25.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
                                border = BorderStroke(1.2.dp, if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.secondary.copy(alpha = 0.30f)),
                                shadowElevation = 2.dp
                            ) {
                                Text(
                                    text = filterName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 11.dp)
                                )
                            }
                        }
                    }
                }

                if (searchQuery.isNotBlank()) {
                    if (matchedCategories.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "الأقسام المطابقة",
                                    color = MaterialTheme.colorScheme.secondary,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                        items(matchedCategories, key = { it.id }) { category ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp)
                            ) {
                                // Chapter Number Badge above the card
                                Row(
                                    modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = "باب ${convertToArabicNumerals(category.id.toString())}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                            ),
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                CategoryItem(category, onClick = { onCategoryClick(category.id) })
                            }
                        }
                    }

                    if (matchedAzkar.isNotEmpty()) {
                        item {
                            Text(
                                text = "الأذكار المطابقة",
                                color = MaterialTheme.colorScheme.secondary,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                            )
                        }
                        itemsIndexed(matchedAzkar, key = { index, pair -> "search_${pair.first.id}_${pair.second.id}_$index" }) { index, (zikr, category) ->
                            val savedProgress = progressList.find { it.zikrId == zikr.id }?.count ?: 0
                            val isFav = favoritesList.any { it.zikrId == zikr.id }
                            
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 8.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.padding(start = 12.dp, bottom = 4.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
                                ) {
                                    Text(
                                        text = "الباب: ${category.displayTitle}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                
                                ZikrLuxuryCard(
                                    zikr = zikr,
                                    itemIndex = index + 1,
                                    totalItems = matchedAzkar.size,
                                    textSizeMultiplier = textSizeMultiplier,
                                    categoryTitle = category.title,
                                    savedProgress = savedProgress,
                                    isFavorite = isFav,
                                    onProgressUpdate = { count ->
                                        viewModel.saveProgress(zikr.id, count)
                                    },
                                    onFavoriteToggle = {
                                        viewModel.toggleFavorite(zikr.id)
                                    },
                                    onQuranClick = onQuranClick
                                )
                            }
                        }
                    }

                    if (matchedCategories.isEmpty() && matchedAzkar.isEmpty()) {
                        item {
                            Text(
                                text = "لا توجد نتائج مطابقة لبحثك",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(48.dp),
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                    }
                } else {
                    if (filteredCategories.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (categories.isEmpty()) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(24.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(36.dp),
                                            strokeWidth = 3.dp
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Text(
                                            text = "جاري تحميل أبواب حِصْنُ الْمُؤْمِنِ وَرَفِيقُهُ...",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "لا توجد أذكار في هذا القسم",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredCategories, key = { it.id }) { category ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp)
                            ) {
                                // Chapter Number Badge above the card
                                Row(
                                    modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = "باب ${convertToArabicNumerals(category.id.toString())}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                            ),
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                CategoryItem(category, onClick = { onCategoryClick(category.id) })
                            }
                        }
                    }
                }
            }

            // Subtle backdrop scrim when floating speed-dial menu is open
            AnimatedVisibility(
                visible = fabMenuExpanded,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { fabMenuExpanded = false }
                )
            }
        }
        }
    }
}


@Composable
fun TasbeehDialog(onDismiss: () -> Unit) {
    var count by remember { mutableIntStateOf(0) }
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("عداد التسبيح", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(24.dp))
                Text("$count", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Button(onClick = { if (count > 0) count-- }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))) {
                        Text("-", color = MaterialTheme.colorScheme.onSurface)
                    }
                    Button(onClick = { count++ }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)) {
                        Text("+", color = MaterialTheme.colorScheme.onSecondary, fontWeight = FontWeight.Bold)
                    }
                    Button(onClick = { count = 0 }, colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.2f))) {
                        Text("0", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(onClick = onDismiss) {
                    Text("إغلاق", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                }
            }
        }
    }
}

@Composable
fun ActionCard(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
        }
    }
}


@Composable
fun CategoryItem(category: Category, onClick: () -> Unit) {
    val scenicBg = getScenicBgForCategory(category.title)
    val (engSub, arSub) = getCategorySubtext(category.title)
    val isQuran = isQuranCategory(category.title)
    
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = if (isDark) 0.45f else 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 110.dp)
        ) {
            // Scenic Background Image
            if (isQuran) {
                Image(
                    painter = painterResource(id = com.example.R.drawable.quran_surah_banner_ornate),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Image(
                    painter = painterResource(id = scenicBg),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // High-contrast atmospheric gradient to make all text crystal-clear
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF0A0F1D).copy(alpha = 0.95f),
                                Color(0xFF0F172A).copy(alpha = 0.88f),
                                Color(0xFF1E293B).copy(alpha = 0.55f)
                            )
                        )
                    )
            )

            // Foreground content with full text readability
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = category.displayTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Text(
                        text = arSub,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color(0xFFE2E8F0),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = engSub,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.25.sp
                        ),
                        color = Color(0xFFFCD34D).copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Clean circular navigation arrow indicator
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PremiumHeaderBanner(accentColorIndex: Int, modifier: Modifier = Modifier) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val gradientColors = when (accentColorIndex) {
        1 -> if (isDark) listOf(Color(0xFF1E3A8A), Color(0xFF1D4ED8), Color(0xFF3B82F6)) else listOf(Color(0xFFDBEAFE), Color(0xFFBFDBFE), Color(0xFF93C5FD))
        2 -> if (isDark) listOf(Color(0xFF0C4A6E), Color(0xFF0284C7), Color(0xFF38BDF8)) else listOf(Color(0xFFE0F2FE), Color(0xFFBAE6FD), Color(0xFF7DD3FC))
        3 -> if (isDark) listOf(Color(0xFF7F1D1D), Color(0xFFDC2626), Color(0xFFF87171)) else listOf(Color(0xFFFEE2E2), Color(0xFFFECACA), Color(0xFFFCA5A5))
        4 -> if (isDark) listOf(Color(0xFF14532D), Color(0xFF16A34A), Color(0xFF4ADE80)) else listOf(Color(0xFFDCFCE7), Color(0xFFBBF7D0), Color(0xFF86EFAC))
        5 -> if (isDark) listOf(Color(0xFF1F2937), Color(0xFF4B5563), Color(0xFF9CA3AF)) else listOf(Color(0xFFF3F4F6), Color(0xFFE5E7EB), Color(0xFFD1D5DB))
        else -> if (isDark) listOf(Color(0xFF451A03), Color(0xFFB45309), Color(0xFFFFDE95)) else listOf(Color(0xFFFEF3C7), Color(0xFFFDE68A), Color(0xFFFCD34D))
    }

    val gradientBrush = Brush.linearGradient(colors = gradientColors)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradientBrush)
                .border(BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "حِصْنُ الْمُؤْمِنِ وَرَفِيقُهُ",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "أدعية وأذكار من الكتاب والسنة",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Medium
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun SearchResultItem(result: SearchResult, onClick: () -> Unit) {
    val scenicBg = getScenicBgForCategory(result.category.title)
    val (engSub, arSub) = getCategorySubtext(result.category.title)
    val isQuran = isQuranCategory(result.category.title)
    
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = if (isDark) 0.45f else 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 110.dp)
        ) {
            // Scenic Background Image
            if (isQuran) {
                Image(
                    painter = painterResource(id = com.example.R.drawable.quran_surah_banner_ornate),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Image(
                    painter = painterResource(id = scenicBg),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // High-contrast atmospheric gradient
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF0A0F1D).copy(alpha = 0.95f),
                                Color(0xFF0F172A).copy(alpha = 0.88f),
                                Color(0xFF1E293B).copy(alpha = 0.55f)
                            )
                        )
                    )
            )

            // Foreground content with full text readability
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = result.category.displayTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    if (result.matchedZikr != null) {
                        Text(
                            text = result.matchedZikr.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color(0xFFE2E8F0),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = arSub,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color(0xFFE2E8F0),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = engSub,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.25.sp
                        ),
                        color = Color(0xFFFCD34D).copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Navigation arrow
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Crisp custom vector Misbaha (Islamic prayer beads + witness Imam bead + silk tassel)
 * crafted to match the clean geometric visual weight of Material vector icons like Icons.Default.Alarm.
 */
@Composable
fun MisbahaVectorIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.Canvas(
        modifier = modifier
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.40f
        val rx = w * 0.33f
        val ry = h * 0.29f

        // 1. Subtle connecting cord behind beads
        drawOval(
            color = tint.copy(alpha = 0.42f),
            topLeft = androidx.compose.ui.geometry.Offset(cx - rx, cy - ry),
            size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.055f)
        )

        // 2. Nine symmetrical beads around the loop (leaving the bottom center open for the Imam witness bead)
        val beadRadius = w * 0.088f
        val anglesDeg = listOf(-90.0, -56.0, -22.0, 14.0, 48.0, 132.0, 166.0, 202.0, 236.0)
        anglesDeg.forEach { deg ->
            val rad = Math.toRadians(deg)
            val bx = cx + (kotlin.math.cos(rad) * rx).toFloat()
            val by = cy + (kotlin.math.sin(rad) * ry).toFloat()
            drawCircle(
                color = tint,
                radius = beadRadius,
                center = androidx.compose.ui.geometry.Offset(bx, by)
            )
        }

        // 3. Elongated Imam (witness) bead at bottom junction
        val imamTop = cy + ry - h * 0.03f
        val imamH = h * 0.17f
        val imamW = w * 0.14f
        drawRoundRect(
            color = tint,
            topLeft = androidx.compose.ui.geometry.Offset(cx - imamW / 2f, imamTop),
            size = androidx.compose.ui.geometry.Size(imamW, imamH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(imamW / 2f, imamW / 2f)
        )

        // 4. Crisp 3-strand flared silk tassel beneath the Imam bead
        val tasselStartY = imamTop + imamH + h * 0.01f
        val tasselEndY = h * 0.95f
        val strandStroke = w * 0.062f
        val cap = androidx.compose.ui.graphics.StrokeCap.Round
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(cx, tasselStartY),
            end = androidx.compose.ui.geometry.Offset(cx, tasselEndY),
            strokeWidth = strandStroke,
            cap = cap
        )
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(cx - w * 0.02f, tasselStartY),
            end = androidx.compose.ui.geometry.Offset(cx - w * 0.11f, tasselEndY - h * 0.02f),
            strokeWidth = strandStroke * 0.9f,
            cap = cap
        )
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(cx + w * 0.02f, tasselStartY),
            end = androidx.compose.ui.geometry.Offset(cx + w * 0.11f, tasselEndY - h * 0.02f),
            strokeWidth = strandStroke * 0.9f,
            cap = cap
        )
    }
}


