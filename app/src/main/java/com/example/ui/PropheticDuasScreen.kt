package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PropheticChapter
import com.example.model.PropheticDuasRepository
import com.example.model.PropheticSubGroup
import com.example.model.SettingsManager
import com.example.ui.theme.QuranFontFamily

/**
 * Level 1: Main Encyclopedia Home (4 Grand Sections: Prophets, Quranic "Rabbana", Prophetic Sunnah, Companions)
 * with instant global Arabic search across all 138+ supplications, stories, and references.
 */
@Composable
fun PropheticDuasHomeScreen(
    chapters: List<PropheticChapter>,
    favorites: Set<String>,
    onChapterClick: (Int) -> Unit,
    onQuickSubGroupClick: (Int, String) -> Unit = { _, _ -> },
    onToggleFavorite: (String) -> Unit
) {
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager.getInstance(context) }
    val textSizeMultiplier by settingsManager.textSizeMultiplier.collectAsState()
    val colors = MaterialTheme.colorScheme

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("الكل") }

    val filterOptions = listOf(
        "الكل",
        "أنبياء",
        "قرآن",
        "نبوية",
        "صحابة",
        "المفضلة"
    )

    val allDuas = remember(chapters) {
        chapters.flatMap { ch -> ch.items.map { item -> item to ch } }
    }
    val totalSubGroupsCount = remember(chapters) {
        chapters.sumOf { it.subGroups.size }
    }
    val totalDuasCount = allDuas.size

    val searchMatches = remember(searchQuery, allDuas) {
        if (searchQuery.isBlank()) emptyList()
        else {
            val q = searchQuery.normalizeArabic().trim()
            if (q.isEmpty()) emptyList()
            else allDuas.filter { (dua, ch) ->
                dua.title.normalizeArabic().contains(q, ignoreCase = true) ||
                    dua.prophetOrTopic.normalizeArabic().contains(q, ignoreCase = true) ||
                    dua.duaText.normalizeArabic().contains(q, ignoreCase = true) ||
                    dua.story.normalizeArabic().contains(q, ignoreCase = true) ||
                    dua.sourceReference.normalizeArabic().contains(q, ignoreCase = true) ||
                    ch.title.normalizeArabic().contains(q, ignoreCase = true)
            }
        }
    }

    val favoriteDuas = remember(favorites, allDuas) {
        allDuas.filter { (dua, _) -> favorites.contains(dua.id) }
    }

    val visibleChapters = remember(chapters, selectedFilter) {
        if (selectedFilter == "الكل" || selectedFilter == "المفضلة") chapters
        else chapters.filter { it.filterTag == selectedFilter }
    }

    val quickStories = remember(chapters) {
        val targetIds = listOf(
            "sg_ibrahim" to "إبراهيم",
            "sg_musa_harun" to "موسى",
            "sg_nuh" to "نوح",
            "sg_yaqub_yusuf" to "يوسف ويعقوب",
            "sg_ayyub_yunus" to "أيوب ويونس",
            "sg_zakariyya_isa" to "زكريا وعيسى",
            "sg_rabbana_stories" to "أهل الكهف",
            "sg_rabbana_hidayah" to "أدعية ربنا",
            "sg_muhammad_quran" to "النبي ﷺ",
            "sg_abubakr" to "أبو بكر",
            "sg_umar" to "عمر",
            "sg_aisha" to "عائشة"
        )
        targetIds.mapNotNull { (sgId, shortLabel) ->
            chapters.firstNotNullOfOrNull { ch ->
                ch.subGroups.find { it.id == sgId }?.let { sg ->
                    Triple(ch.id, sg, shortLabel)
                }
            }
        }
    }

    if (chapters.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = colors.secondary)
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Atmospheric Header Banner
        item {
            PropheticHeroHeader(
                sectionsCount = chapters.size,
                subGroupsCount = totalSubGroupsCount,
                duasCount = totalDuasCount,
                favoritesCount = favorites.size
            )
        }

        // 2. Smart Global Arabic Search Bar
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                shape = RoundedCornerShape(18.dp),
                color = colors.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.2.dp, colors.secondary.copy(alpha = 0.42f)),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "بحث",
                        tint = colors.secondary,
                        modifier = Modifier.size(23.dp)
                    )
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.secondary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("prophetic_search_input"),
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "ابحث باسم نبي، صحابي، أو دعاء «ربنا»...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("prophetic_search_clear")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "مسح البحث",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Filter Chips Row
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(filterOptions) { filter ->
                    val isSelected = selectedFilter == filter
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedFilter = filter }
                            .testTag("prophetic_filter_$filter"),
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) colors.secondary else colors.surface.copy(alpha = 0.94f),
                        contentColor = if (isSelected) colors.onSecondary else colors.onSurface,
                        border = BorderStroke(
                            width = 1.2.dp,
                            color = if (isSelected) colors.secondary else colors.secondary.copy(alpha = 0.30f)
                        ),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (filter == "المفضلة") {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = filter,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 3b. Quick Illustrated Jump Strip (Direct 1-tap access to Prophets, Stories & Companions)
        if (searchQuery.isBlank() && selectedFilter != "المفضلة" && quickStories.isNotEmpty()) {
            item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = colors.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "وصول سريع لقصص الأدعية",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(quickStories, key = { it.second.id }) { (chId, sg, label) ->
                                Surface(
                                    modifier = Modifier
                                        .width(106.dp)
                                        .height(114.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onQuickSubGroupClick(chId, sg.id) }
                                        .testTag("quick_story_${sg.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, Color(0xFFF3CA6C).copy(alpha = 0.50f)),
                                    shadowElevation = 3.dp
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Image(
                                            painter = painterResource(id = PropheticDuasRepository.resolveDrawableRes(sg.imageKey)),
                                            contentDescription = label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = listOf(
                                                            Color(0xFF061019).copy(alpha = 0.14f),
                                                            Color(0xFF061019).copy(alpha = 0.55f),
                                                            Color(0xFF061019).copy(alpha = 0.92f)
                                                        )
                                                    )
                                                )
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color(0xFF0B1C2B).copy(alpha = 0.80f),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                        ) {
                                            Text(
                                                text = "${sg.items.size}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFF3CA6C),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFDFBF7),
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                    }
                }
            }
        }

        // 4. Content Switching: Global Search OR Favorites OR 4 Grand Sections
        if (searchQuery.isNotBlank()) {
            if (searchMatches.isEmpty()) {
                item {
                    PropheticEmptyStateCard(
                        icon = Icons.Default.SearchOff,
                        title = "لم يتم العثور على نتائج مطابقة",
                        subtitle = "جرّب البحث باسم نبي مثل: إبراهيم، موسى، يونس، أو كلمة «ربنا»، أو صحابي مثل: أبو بكر أو عمر."
                    )
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surface.copy(alpha = 0.93f),
                        border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "نتائج البحث الشامل (${searchMatches.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.secondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
                itemsIndexed(searchMatches, key = { _, pair -> pair.first.id }) { idx, (dua, _) ->
                    PropheticDuaCard(
                        dua = dua,
                        itemIndex = idx + 1,
                        totalItems = searchMatches.size,
                        textSizeMultiplier = textSizeMultiplier,
                        isFavorite = favorites.contains(dua.id),
                        onToggleFavorite = { onToggleFavorite(dua.id) }
                    )
                }
            }
        } else if (selectedFilter == "المفضلة") {
            if (favoriteDuas.isEmpty()) {
                item {
                    PropheticEmptyStateCard(
                        icon = Icons.Default.FavoriteBorder,
                        title = "لا توجد أدعية محفوظة في المفضلة بعد",
                        subtitle = "اضغط على أيقونة القلب داخل أي دعاء لحفظه والرجوع إليه سريعاً هنا."
                    )
                }
            } else {
                itemsIndexed(favoriteDuas, key = { _, pair -> pair.first.id }) { idx, (dua, _) ->
                    PropheticDuaCard(
                        dua = dua,
                        itemIndex = idx + 1,
                        totalItems = favoriteDuas.size,
                        textSizeMultiplier = textSizeMultiplier,
                        isFavorite = true,
                        onToggleFavorite = { onToggleFavorite(dua.id) }
                    )
                }
            }
        } else {
            items(visibleChapters, key = { it.id }) { chapter ->
                PropheticChapterCard(
                    chapter = chapter,
                    onClick = { onChapterClick(chapter.id) }
                )
            }
        }
    }
}

/**
 * Level 2: Section Sub-Groups Screen (e.g., inside "أدعية الأنبياء" displays cards for each Prophet:
 * إبراهيم، موسى، نوح، أيوب، يونس، سليمان، زكريا... Tapping any Prophet opens Level 3 with all their duas).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PropheticChapterDetailScreen(
    chapter: PropheticChapter,
    favorites: Set<String>,
    onBackClick: () -> Unit,
    onSubGroupClick: (Int, String) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager.getInstance(context) }
    val textSizeMultiplier by settingsManager.textSizeMultiplier.collectAsState()
    val colors = MaterialTheme.colorScheme

    var query by remember { mutableStateOf("") }
    val hasSubGroups = chapter.subGroups.isNotEmpty()

    val filteredDuas = remember(query, chapter.items) {
        if (query.isBlank()) emptyList()
        else {
            val q = query.normalizeArabic().trim()
            if (q.isEmpty()) emptyList()
            else chapter.items.filter { dua ->
                dua.title.normalizeArabic().contains(q, ignoreCase = true) ||
                    dua.prophetOrTopic.normalizeArabic().contains(q, ignoreCase = true) ||
                    dua.duaText.normalizeArabic().contains(q, ignoreCase = true) ||
                    dua.story.normalizeArabic().contains(q, ignoreCase = true)
            }
        }
    }

    val filteredSubGroups = remember(query, chapter.subGroups) {
        if (query.isBlank()) chapter.subGroups
        else {
            val q = query.normalizeArabic().trim()
            if (q.isEmpty()) chapter.subGroups
            else chapter.subGroups.filter { sg ->
                sg.title.normalizeArabic().contains(q, ignoreCase = true) ||
                    sg.subtitle.normalizeArabic().contains(q, ignoreCase = true) ||
                    sg.items.any { dua ->
                        dua.title.normalizeArabic().contains(q, ignoreCase = true) ||
                            dua.duaText.normalizeArabic().contains(q, ignoreCase = true)
                    }
            }
        }
    }

    BackHandler(onBack = onBackClick)

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = chapter.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("prophetic_chapter_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = colors.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = colors.surface.copy(alpha = 0.94f),
                    titleContentColor = colors.onSurface,
                    navigationIconContentColor = colors.onSurface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Section Intro Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface.copy(alpha = 0.95f),
                    border = BorderStroke(1.2.dp, colors.secondary.copy(alpha = 0.38f)),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.secondaryContainer
                            ) {
                                Text(
                                    text = if (chapter.id == 1) "${chapter.subGroups.size} أنبياء ومجموعات" else "${chapter.subGroups.size} أبواب فرعية",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "${chapter.items.size} دعاءً موثقاً",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.secondary
                            )
                        }
                        if (chapter.intro.isNotBlank()) {
                            Text(
                                text = chapter.intro,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Inline Search inside Section
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = colors.secondary,
                            modifier = Modifier.size(21.dp)
                        )
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                            cursorBrush = SolidColor(colors.secondary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("section_search_input"),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (query.isEmpty()) {
                                        Text(
                                            text = if (chapter.id == 1) "ابحث باسم نبي (إبراهيم، موسى، يونس...)" else "ابحث داخل هذا القسم...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "مسح",
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (query.isNotBlank()) {
                if (filteredDuas.isEmpty()) {
                    item {
                        PropheticEmptyStateCard(
                            icon = Icons.Default.SearchOff,
                            title = "لا توجد نتائج مطابقة",
                            subtitle = "امسح عبارة البحث لعرض جميع المجموعات داخل هذا القسم."
                        )
                    }
                } else {
                    itemsIndexed(filteredDuas, key = { _, dua -> dua.id }) { index, dua ->
                        PropheticDuaCard(
                            dua = dua,
                            itemIndex = index + 1,
                            totalItems = filteredDuas.size,
                            textSizeMultiplier = textSizeMultiplier,
                            isFavorite = favorites.contains(dua.id),
                            onToggleFavorite = { onToggleFavorite(dua.id) }
                        )
                    }
                }
            } else if (hasSubGroups) {
                itemsIndexed(filteredSubGroups, key = { _, sg -> sg.id }) { index, subGroup ->
                    PropheticSubGroupCard(
                        index = index + 1,
                        subGroup = subGroup,
                        onClick = { onSubGroupClick(chapter.id, subGroup.id) }
                    )
                }
            } else {
                itemsIndexed(chapter.items, key = { _, dua -> dua.id }) { index, dua ->
                    PropheticDuaCard(
                        dua = dua,
                        itemIndex = index + 1,
                        totalItems = chapter.items.size,
                        textSizeMultiplier = textSizeMultiplier,
                        isFavorite = favorites.contains(dua.id),
                        onToggleFavorite = { onToggleFavorite(dua.id) }
                    )
                }
            }
        }
    }
}

/**
 * Level 3: Sub-Group / Prophet Detail Screen
 * (e.g., entering "إبراهيم الخليل عليه السلام" shows all 10 of his individual supplications with full story & verse).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PropheticSubGroupDetailScreen(
    sectionTitle: String,
    subGroup: PropheticSubGroup,
    favorites: Set<String>,
    onBackClick: () -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager.getInstance(context) }
    val textSizeMultiplier by settingsManager.textSizeMultiplier.collectAsState()
    val colors = MaterialTheme.colorScheme

    var query by remember { mutableStateOf("") }

    val filteredItems = remember(query, subGroup.items) {
        if (query.isBlank()) subGroup.items
        else {
            val q = query.normalizeArabic().trim()
            if (q.isEmpty()) subGroup.items
            else subGroup.items.filter { dua ->
                dua.title.normalizeArabic().contains(q, ignoreCase = true) ||
                    dua.duaText.normalizeArabic().contains(q, ignoreCase = true) ||
                    dua.story.normalizeArabic().contains(q, ignoreCase = true)
            }
        }
    }

    BackHandler(onBack = onBackClick)

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = subGroup.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("prophetic_subgroup_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = colors.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = colors.surface.copy(alpha = 0.94f),
                    titleContentColor = colors.onSurface,
                    navigationIconContentColor = colors.onSurface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sub-Group Intro Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface.copy(alpha = 0.95f),
                    border = BorderStroke(1.2.dp, colors.secondary.copy(alpha = 0.38f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.secondaryContainer,
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Text(
                                    text = sectionTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${subGroup.items.size} أدعية",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.secondary,
                                maxLines = 1
                            )
                        }
                        if (subGroup.intro.isNotBlank()) {
                            Text(
                                text = subGroup.intro,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (subGroup.items.size > 4) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, colors.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = colors.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                                cursorBrush = SolidColor(colors.secondary),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (query.isEmpty()) {
                                            Text(
                                                text = "تصفية أدعية ${subGroup.title}...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.onSurfaceVariant
                                            )
                                        }
                                        inner()
                                    }
                                }
                            )
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { query = "" },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "مسح",
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                item {
                    PropheticEmptyStateCard(
                        icon = Icons.Default.SearchOff,
                        title = "لا توجد نتائج مطابقة",
                        subtitle = "امسح عبارة البحث لعرض جميع الأدعية."
                    )
                }
            } else {
                itemsIndexed(filteredItems, key = { _, dua -> dua.id }) { index, dua ->
                    PropheticDuaCard(
                        dua = dua,
                        itemIndex = index + 1,
                        totalItems = filteredItems.size,
                        textSizeMultiplier = textSizeMultiplier,
                        isFavorite = favorites.contains(dua.id),
                        onToggleFavorite = { onToggleFavorite(dua.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PropheticHeroHeader(
    sectionsCount: Int,
    subGroupsCount: Int,
    duasCount: Int,
    favoritesCount: Int
) {
    val overlayWhite = Color(0xFFFDFBF7)
    val overlayMuted = Color(0xFFE2E8F0)
    val overlayGold = Color(0xFFF3CA6C)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.2.dp, overlayGold.copy(alpha = 0.45f)),
        shadowElevation = 5.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = PropheticDuasRepository.resolveDrawableRes("madinah_arch")),
                contentDescription = "موسوعة أدعية الأنبياء والقرآن والسنة",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF07111A).copy(alpha = 0.72f),
                                Color(0xFF0A1926).copy(alpha = 0.85f),
                                Color(0xFF050D15).copy(alpha = 0.93f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = overlayGold.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, overlayGold.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "الموسوعة الشاملة الموثّقة من الكتاب والسنة وأقوال الصحابة",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = overlayGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = "مَوْسُوعَةُ الأَدْعِيَةِ وَأَدْعِيَةِ الأَنْبِيَاءِ",
                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                    fontSize = 27.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = overlayWhite,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "أدعية الأنبياء مرتبة لكل نبي، وأدعية «ربنا» في القرآن، وجوامع السنة، ومأثورات الصحابة بالقصص والتوثيق",
                    style = MaterialTheme.typography.bodySmall,
                    color = overlayMuted,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroStatChip(label = "$sectionsCount أقسام", gold = overlayGold)
                    HeroStatChip(label = "$subGroupsCount فرعاً", gold = overlayGold)
                    HeroStatChip(label = "$duasCount دعاءً", gold = overlayGold)
                    if (favoritesCount > 0) {
                        HeroStatChip(label = "$favoritesCount مفضلة", gold = overlayGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatChip(label: String, gold: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF0D2030).copy(alpha = 0.84f),
        border = BorderStroke(1.dp, gold.copy(alpha = 0.40f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFDFBF7),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun PropheticChapterCard(
    chapter: PropheticChapter,
    onClick: () -> Unit
) {
    val imageRes = PropheticDuasRepository.resolveDrawableRes(chapter.imageKey)
    val overlayWhite = Color(0xFFFDFBF7)
    val overlaySub = Color(0xFFE2E8F0)
    val overlayGold = Color(0xFFF3CA6C)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 182.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("prophetic_chapter_card_${chapter.id}"),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, overlayGold.copy(alpha = 0.42f)),
        shadowElevation = 4.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 182.dp)) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = chapter.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF061019).copy(alpha = 0.92f),
                                Color(0xFF091826).copy(alpha = 0.78f),
                                Color(0xFF061019).copy(alpha = 0.62f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = overlayGold.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, overlayGold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "القسم ${chapter.id}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = overlayGold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        if (chapter.subGroups.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF0E2133).copy(alpha = 0.80f)
                            ) {
                                Text(
                                    text = "${chapter.subGroups.size} فروع • ${chapter.items.size} دعاءً",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = overlayWhite,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = chapter.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = overlayWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = chapter.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = overlaySub,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = overlayGold.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, overlayGold.copy(alpha = 0.65f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "فتح القسم",
                            tint = overlayWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PropheticSubGroupCard(
    index: Int,
    subGroup: PropheticSubGroup,
    onClick: () -> Unit
) {
    val imageRes = PropheticDuasRepository.resolveDrawableRes(subGroup.imageKey)
    val overlayWhite = Color(0xFFFDFBF7)
    val overlaySub = Color(0xFFE2E8F0)
    val overlayGold = Color(0xFFF3CA6C)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 148.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("prophetic_subgroup_card_${subGroup.id}"),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.2.dp, overlayGold.copy(alpha = 0.38f)),
        shadowElevation = 4.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 148.dp)) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = subGroup.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF061019).copy(alpha = 0.92f),
                                Color(0xFF0B1A28).copy(alpha = 0.78f),
                                Color(0xFF061019).copy(alpha = 0.58f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = overlayGold.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, overlayGold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "$index",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = overlayGold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF0E2133).copy(alpha = 0.82f)
                        ) {
                            Text(
                                text = if (subGroup.items.size == 1) "دعاء واحد موثّق" else "${subGroup.items.size} أدعية موثّقة",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = overlayWhite,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = subGroup.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = overlayWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (subGroup.subtitle.isNotBlank()) {
                        Text(
                            text = subGroup.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = overlaySub,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = overlayGold.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, overlayGold.copy(alpha = 0.65f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "عرض الأدعية",
                            tint = overlayWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PropheticEmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.secondary.copy(alpha = 0.55f),
                modifier = Modifier.size(54.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
