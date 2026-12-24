package com.example.ui

import android.app.Application
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.compose.BackHandler
import com.example.model.Category
import com.example.model.Zikr
import com.example.ui.theme.BushraFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    categories: List<Category>,
    onBackClick: () -> Unit,
    onQuranClick: (String, String?) -> Unit = { _, _ -> },
    viewModel: ZikrViewModel = viewModel(
        factory = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(LocalContext.current.applicationContext as Application)
    )
) {
    BackHandler(onBack = onBackClick)
    val favoritesList by viewModel.favoritesFlow.collectAsState()
    val progressList by viewModel.progressFlow.collectAsState()
    val context = LocalContext.current
    val settingsManager = remember { com.example.model.SettingsManager.getInstance(context) }
    val textSizeMultiplier by settingsManager.textSizeMultiplier.collectAsState()
    val propheticChapters by com.example.model.PropheticDuasRepository.chaptersFlow.collectAsState()
    val propheticFavIds by com.example.model.PropheticDuasRepository.favoritesFlow.collectAsState()

    LaunchedEffect(Unit) {
        com.example.model.PropheticDuasRepository.loadIfNeeded(context)
    }

    // Find all favorited azkar with their parent category title
    val favoritedItems = remember(favoritesList, categories) {
        val list = mutableListOf<Pair<Zikr, String>>()
        val favoriteIds = favoritesList.map { it.zikrId }.toSet()
        for (category in categories) {
            for (zikr in category.azkar) {
                if (favoriteIds.contains(zikr.id)) {
                    list.add(Pair(zikr, category.title))
                }
            }
        }
        list
    }

    // Find all favorited Prophetic Duas
    val favoritedPropheticDuas = remember(propheticFavIds, propheticChapters) {
        propheticChapters.flatMap { ch -> ch.items }.filter { propheticFavIds.contains(it.id) }
    }

    val secondaryColor = MaterialTheme.colorScheme.secondary

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "المفضلة",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    titleContentColor = secondaryColor,
                    navigationIconContentColor = secondaryColor
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .padding(padding)
        ) {
            if (favoritedItems.isEmpty() && favoritedPropheticDuas.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = secondaryColor.copy(alpha = 0.3f),
                        modifier = Modifier.size(96.dp)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "قائمتك المفضلة فارغة حالياً",
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "احفظ الأذكار وأدعية الأنبياء التي تقرؤها بكثرة لتجدها هنا بسرعة وسهولة.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                            lineHeight = 24.sp
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (favoritedPropheticDuas.isNotEmpty()) {
                        item {
                            Text(
                                text = "أدعية الأنبياء المحفوظة (${favoritedPropheticDuas.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = secondaryColor,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                        itemsIndexed(favoritedPropheticDuas, key = { _, dua -> "prophetic_${dua.id}" }) { idx, dua ->
                            PropheticDuaCard(
                                dua = dua,
                                itemIndex = idx + 1,
                                totalItems = favoritedPropheticDuas.size,
                                textSizeMultiplier = textSizeMultiplier,
                                isFavorite = true,
                                onToggleFavorite = {
                                    com.example.model.PropheticDuasRepository.toggleFavorite(context, dua.id)
                                }
                            )
                        }
                    }

                    if (favoritedItems.isNotEmpty()) {
                        item {
                            Text(
                                text = "أذكار حِصْنُ الْمُؤْمِنِ وَرَفِيقُهُ المحفوظة (${favoritedItems.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = secondaryColor,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        }
                        itemsIndexed(favoritedItems, key = { _, pair -> pair.first.id }) { index, (zikr, categoryTitle) ->
                            val savedProgress = progressList.find { it.zikrId == zikr.id }?.count ?: 0
                            val shortCatTitle = com.example.model.ChapterTitleHelper.getShortTitle(0, categoryTitle)

                            Column(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.small,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, secondaryColor.copy(alpha = 0.3f)),
                                    modifier = Modifier.padding(start = 12.dp, bottom = 4.dp)
                                ) {
                                    Text(
                                        text = shortCatTitle,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = secondaryColor,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }

                                ZikrLuxuryCard(
                                    zikr = zikr,
                                    itemIndex = index + 1,
                                    totalItems = favoritedItems.size,
                                    textSizeMultiplier = textSizeMultiplier,
                                    categoryTitle = categoryTitle,
                                    savedProgress = savedProgress,
                                    isFavorite = true,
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
        }
    }
}
