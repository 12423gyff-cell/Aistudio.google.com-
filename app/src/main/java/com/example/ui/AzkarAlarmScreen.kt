package com.example.ui

import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.alarm.AlarmItem
import com.example.alarm.AlarmRepository
import com.example.alarm.AlarmScheduler
import com.example.alarm.AlarmSoundPlayer
import com.example.model.Category
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.*

val GoldAccent: Color
    @Composable
    get() = MaterialTheme.colorScheme.secondary
val DeepBlue: Color
    @Composable
    get() = MaterialTheme.colorScheme.background
val PlumCard: Color
    @Composable
    get() = MaterialTheme.colorScheme.surface
val WarmWhite: Color
    @Composable
    get() = MaterialTheme.colorScheme.onSurface

val ArabicFont = com.example.ui.theme.BushraFontFamily

fun formatRemainingTime(triggerTime: Long): String {
    val diff = triggerTime - System.currentTimeMillis()
    if (diff <= 0) return "الآن"
    val days = diff / (1000 * 60 * 60 * 24)
    val hours = (diff / (1000 * 60 * 60)) % 24
    val minutes = (diff / (1000 * 60)) % 60

    val parts = mutableListOf<String>()
    if (days > 0) parts.add("$days يوم")
    if (hours > 0) parts.add("$hours س")
    if (minutes > 0) parts.add("$minutes د")
    if (parts.isEmpty()) parts.add("أقل من دقيقة")

    return "بعد " + parts.joinToString(" و")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AzkarAlarmScreen(categories: List<Category>, onBackClick: () -> Unit) {
    BackHandler(onBack = onBackClick)
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        AlarmRepository.load(context)
    }
    val alarms by AlarmRepository.alarmsFlow.collectAsState()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    var showCreateDialog by remember { mutableStateOf(false) }
    var alarmToEdit by remember { mutableStateOf<AlarmItem?>(null) }

    // Live ticking clock for authentic iOS Clock hero display
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val nextAlarmPair = remember(alarms, currentTimeMillis) {
        alarms
            .filter { it.isEnabled }
            .map { it to AlarmScheduler.getNextTriggerTime(it) }
            .minByOrNull { it.second }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val screenBackdrop = if (isDark) {
        Brush.verticalGradient(listOf(Color(0xE808080A), Color(0xEC111216), Color(0xF208080A)))
    } else {
        Brush.verticalGradient(listOf(Color(0xECF4F3EE), Color(0xE8EAE7DF), Color(0xF0F4F3EE)))
    }
    val iosCardSurface = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val iosPrimaryText = if (isDark) Color.White else Color(0xFF161618)
    val iosSecondaryText = if (isDark) Color(0xFF98989F) else Color(0xFF6B6B72)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(screenBackdrop)
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                contentPadding = PaddingValues(top = 10.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. iPhone Clock Style Top Navigation Row
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onBackClick,
                            shape = CircleShape,
                            color = iosCardSurface.copy(alpha = 0.92f),
                            border = BorderStroke(0.8.dp, iosSecondaryText.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("alarm_back_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "رجوع",
                                    tint = IosAmberAccent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        Text(
                            text = "ساعة ومنبه الأذكار",
                            color = iosPrimaryText,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                        )

                        Surface(
                            onClick = {
                                alarmToEdit = null
                                showCreateDialog = true
                            },
                            shape = CircleShape,
                            color = IosAmberAccent,
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("alarm_add_top_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "إضافة منبه جديد",
                                    tint = Color.Black,
                                    modifier = Modifier.size(25.dp)
                                )
                            }
                        }
                    }
                }

                // 2. Hero Live Digital Clock & Next Scheduled Azkar Banner (iOS Sleep/Alarm Card)
                item {
                    val cal = remember(currentTimeMillis) {
                        Calendar.getInstance().apply { timeInMillis = currentTimeMillis }
                    }
                    val (liveH12, livePm) = from24Hour(cal.get(Calendar.HOUR_OF_DAY))
                    val liveMin = String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE))
                    val liveSec = String.format(Locale.US, "%02d", cal.get(Calendar.SECOND))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        color = iosCardSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isDark) IosAmberAccent.copy(alpha = 0.28f) else IosAmberAccent.copy(alpha = 0.35f)
                        ),
                        shadowElevation = if (isDark) 6.dp else 4.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            IosAmberAccent.copy(alpha = if (isDark) 0.12f else 0.08f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(horizontal = 20.dp, vertical = 18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(IosAmberAccent.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = IosAmberAccent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "الوقت الحالي",
                                            color = iosSecondaryText,
                                            fontSize = 12.sp,
                                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                        )
                                        Text(
                                            text = if (nextAlarmPair != null) "المنبهات المفعلة: ${alarms.count { it.isEnabled }}" else "لا يوجد منبه مفعل",
                                            color = iosPrimaryText,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                        )
                                    }
                                }

                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = String.format(Locale.US, "%02d:%s", liveH12, liveMin),
                                            fontSize = 36.sp,
                                            fontWeight = FontWeight.Light,
                                            color = iosPrimaryText,
                                            letterSpacing = (-1).sp
                                        )
                                        Text(
                                            text = ":$liveSec",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = IosAmberAccent,
                                            modifier = Modifier.padding(bottom = 5.dp, start = 2.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = if (livePm) "م" else "ص",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = IosAmberAccent,
                                            modifier = Modifier.padding(bottom = 6.dp)
                                        )
                                    }
                                }
                            }

                            if (nextAlarmPair != null) {
                                val (nextAlarm, triggerAt) = nextAlarmPair
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = IosAmberAccent.copy(alpha = if (isDark) 0.16f else 0.12f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AlarmOn,
                                                contentDescription = null,
                                                tint = IosAmberAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "القادم: ${nextAlarm.linkedZikrTitle}",
                                                color = iosPrimaryText,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = formatRemainingTime(triggerAt),
                                            color = IosAmberAccent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section label
                if (alarms.isNotEmpty()) {
                    item {
                        Text(
                            text = "منبهاتي المجدولة",
                            color = iosSecondaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }

                // 3. iPhone-Style Alarm Cards
                items(alarms, key = { it.id }) { alarm ->
                    AlarmCard(
                        alarm = alarm,
                        onToggle = { isEnabled ->
                            AlarmRepository.updateAlarm(context, alarm.copy(isEnabled = isEnabled))
                        },
                        onClick = {
                            alarmToEdit = alarm
                            showCreateDialog = true
                        },
                        onDelete = {
                            AlarmRepository.deleteAlarm(context, alarm.id)
                            scope.launch {
                                snackbarHostState.showSnackbar("تم حذف المنبه")
                            }
                        },
                        onDuplicate = {
                            AlarmRepository.addAlarm(context, alarm.copy(id = System.currentTimeMillis().toInt()))
                            scope.launch {
                                snackbarHostState.showSnackbar("تم تكرار المنبه بنجاح")
                            }
                        }
                    )
                }

                // 4. Quick Action Row: Add Alarm + 10s Audio Test
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                alarmToEdit = null
                                showCreateDialog = true
                            },
                            modifier = Modifier
                                .weight(1.1f)
                                .height(50.dp)
                                .testTag("alarm_add_primary_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IosAmberAccent,
                                contentColor = Color.Black
                            )
                        ) {
                            Icon(Icons.Default.AddAlarm, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("منبه جديد", fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                        }

                        OutlinedButton(
                            onClick = {
                                val calendar = Calendar.getInstance().apply {
                                    add(Calendar.SECOND, 10)
                                }
                                val testAlarm = AlarmItem(
                                    id = System.currentTimeMillis().toInt(),
                                    isEnabled = true,
                                    hour = calendar.get(Calendar.HOUR_OF_DAY),
                                    minute = calendar.get(Calendar.MINUTE),
                                    days = setOf(),
                                    linkedZikrTitle = "تجربة المنبه",
                                    sound = AlarmSoundPlayer.KEY_ALARM_SOUND_1,
                                    vibration = true,
                                    volume = 1.0f,
                                    repeatMode = "TEST",
                                    autoOpen = false
                                )
                                AlarmRepository.addAlarm(context, testAlarm)
                                scope.launch {
                                    snackbarHostState.showSnackbar("سيتم تنبيهك وتجربة الصوت بعد 10 ثوانٍ")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, IosAmberAccent.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = IosAmberAccent)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تجربة (10 ث)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                        }
                    }
                }

                // Empty State
                if (alarms.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = iosCardSurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, iosSecondaryText.copy(alpha = 0.15f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 42.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(IosAmberAccent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Alarm,
                                        contentDescription = null,
                                        tint = IosAmberAccent,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "لا توجد منبهات أذكار حالياً",
                                    color = iosPrimaryText,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "اضغط على زر (+) بالأعلى لضبط منبه أنيق لمواقيت أذكارك اليومية",
                                    color = iosSecondaryText,
                                    fontSize = 13.sp,
                                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateAlarmDialog(
            initialAlarm = alarmToEdit,
            categories = categories,
            onDismiss = { showCreateDialog = false },
            onSave = { newAlarm ->
                if (alarmToEdit == null) {
                    AlarmRepository.addAlarm(context, newAlarm)
                    scope.launch {
                        snackbarHostState.showSnackbar("تم حفظ المنبه بنجاح")
                    }
                } else {
                    AlarmRepository.updateAlarm(context, newAlarm)
                    scope.launch {
                        snackbarHostState.showSnackbar("تم تحديث المنبه بنجاح")
                    }
                }
                showCreateDialog = false
            }
        )
    }
}

/**
 * Sleek iPhone Clock–inspired AlarmCard with large light/bold digital time,
 * Apple-green pill switch, linked Azkar badge, and discreet copy/delete controls.
 */
@Composable
fun AlarmCard(
    alarm: AlarmItem,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cardColor = if (isDark) {
        if (alarm.isEnabled) Color(0xFF1C1C1E) else Color(0xFF161618)
    } else {
        if (alarm.isEnabled) Color.White else Color(0xFFF3F2EE)
    }
    val primaryText = if (isDark) Color.White else Color(0xFF141416)
    val secondaryText = if (isDark) Color(0xFF98989F) else Color(0xFF6B6B72)

    val (displayHour, isPm) = from24Hour(alarm.hour)
    val amPm = if (isPm) "م" else "ص"
    val displayMinute = String.format(Locale.US, "%02d", alarm.minute)

    val remainingTime = remember(alarm.hour, alarm.minute, alarm.days, alarm.repeatMode, alarm.isEnabled) {
        if (alarm.isEnabled) {
            val triggerTime = AlarmScheduler.getNextTriggerTime(alarm)
            formatRemainingTime(triggerTime)
        } else ""
    }

    val soundDisplayName = remember(alarm.sound) {
        AlarmSoundPlayer.getDisplayName(context, alarm.sound)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = cardColor,
        border = BorderStroke(
            width = if (alarm.isEnabled) 1.dp else 0.6.dp,
            color = if (alarm.isEnabled) IosAmberAccent.copy(alpha = 0.30f) else secondaryText.copy(alpha = 0.14f)
        ),
        shadowElevation = if (alarm.isEnabled) 4.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // Row 1: Iconic iOS Large Time + Remaining Badge + Pill Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = String.format(Locale.US, "%02d:%s", displayHour, displayMinute),
                                fontSize = 44.sp,
                                fontWeight = FontWeight.Light,
                                letterSpacing = (-1.5).sp,
                                color = if (alarm.isEnabled) primaryText else primaryText.copy(alpha = 0.38f)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = amPm,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (alarm.isEnabled) IosAmberAccent else IosAmberAccent.copy(alpha = 0.42f),
                                modifier = Modifier.padding(bottom = 7.dp)
                            )
                        }
                    }

                    if (alarm.isEnabled && remainingTime.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = IosAmberAccent.copy(alpha = 0.14f),
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Text(
                                text = remainingTime,
                                color = IosAmberAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                IosPillSwitch(
                    checked = alarm.isEnabled,
                    onCheckedChange = onToggle
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = secondaryText.copy(alpha = 0.12f), thickness = 0.7.dp)
            Spacer(modifier = Modifier.height(8.dp))

            // Row 2: Linked Zikr Title, Schedule/Sound & Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoStories,
                            contentDescription = null,
                            tint = if (alarm.isEnabled) IosAmberAccent else secondaryText.copy(alpha = 0.5f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = alarm.linkedZikrTitle,
                            color = if (alarm.isEnabled) primaryText else secondaryText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${alarm.repeatMode}  •  $soundDisplayName",
                        color = secondaryText,
                        fontSize = 12.sp,
                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onDuplicate, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "تكرار المنبه",
                            tint = secondaryText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "حذف المنبه",
                            tint = IosRedDestructive.copy(alpha = 0.85f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAlarmDialog(
    initialAlarm: AlarmItem?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (AlarmItem) -> Unit
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val sheetBg = if (isDark) Color(0xFF141416) else Color(0xFFF3F2EE)
    val groupBg = if (isDark) Color(0xFF1F1F23) else Color.White
    val primaryText = if (isDark) Color.White else Color(0xFF141416)
    val secondaryText = if (isDark) Color(0xFF98989F) else Color(0xFF6B6B72)

    var hour by remember { mutableIntStateOf(initialAlarm?.hour ?: 6) }
    var minute by remember { mutableIntStateOf(initialAlarm?.minute ?: 0) }
    var selectedDays by remember { mutableStateOf(initialAlarm?.days ?: setOf(1, 2, 3, 4, 5, 6, 7)) }
    var linkedZikrTitle by remember { mutableStateOf(initialAlarm?.linkedZikrTitle ?: "أذكار الصباح") }
    var linkedZikrId by remember { mutableIntStateOf(initialAlarm?.linkedZikrId ?: -1) }
    var sound by remember {
        mutableStateOf(
            if (initialAlarm != null) AlarmSoundPlayer.normalizeLegacyAzkarSoundKey(initialAlarm.sound)
            else AlarmSoundPlayer.KEY_ALARM_SOUND_1
        )
    }
    var vibration by remember { mutableStateOf(initialAlarm?.vibration ?: true) }
    var volume by remember { mutableFloatStateOf(initialAlarm?.volume ?: 0.85f) }
    var repeatMode by remember { mutableStateOf(initialAlarm?.repeatMode ?: "كل يوم") }

    var showZikrSelectionDialog by remember { mutableStateOf(false) }
    var showSoundSelectionDialog by remember { mutableStateOf(false) }

    var previewPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var activePreviewKey by remember { mutableStateOf<String?>(null) }

    fun playOrStopPreview(targetKey: String) {
        if (activePreviewKey == targetKey) {
            try {
                previewPlayer?.stop()
                previewPlayer?.release()
            } catch (_: Exception) {}
            previewPlayer = null
            activePreviewKey = null
        } else {
            try {
                previewPlayer?.stop()
                previewPlayer?.release()
            } catch (_: Exception) {}
            previewPlayer = null
            activePreviewKey = null

            val player = AlarmSoundPlayer.createAndStartPlayer(
                context = context,
                soundKey = targetKey,
                volume = volume,
                looping = false
            )
            if (player != null) {
                previewPlayer = player
                activePreviewKey = targetKey
                player.setOnCompletionListener {
                    activePreviewKey = null
                    previewPlayer = null
                    try { it.release() } catch (_: Exception) {}
                }
            } else {
                android.widget.Toast.makeText(context, "تعذر تشغيل الصوت، يرجى التأكد من صلاحيات الصوت", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                previewPlayer?.stop()
                previewPlayer?.release()
            } catch (_: Exception) {}
            previewPlayer = null
            activePreviewKey = null
        }
    }

    var availableSounds by remember { mutableStateOf(AlarmSoundPlayer.getAvailableSounds(context)) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val copiedSound = AlarmSoundPlayer.copyCustomAudioFile(context, uri)
            if (copiedSound != null) {
                availableSounds = AlarmSoundPlayer.getAvailableSounds(context)
                sound = copiedSound.key
                android.widget.Toast.makeText(
                    context,
                    "تمت إضافة التسجيل الصوتي بنجاح: ${copiedSound.displayName}",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            } else {
                android.widget.Toast.makeText(
                    context,
                    "تعذر قراءة أو نسخ الملف الصوتي، يرجى المحاولة مرة أخرى",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(30.dp),
            color = sheetBg,
            border = BorderStroke(1.dp, IosAmberAccent.copy(alpha = 0.25f)),
            shadowElevation = 24.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // iOS Sheet Top Bar: Cancel | Title | Save
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("إلغاء", color = IosAmberAccent, fontSize = 15.sp, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                    }
                    Text(
                        text = if (initialAlarm == null) "منبه جديد" else "تعديل المنبه",
                        color = primaryText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                    )
                    TextButton(
                        onClick = {
                            val newAlarmItem = AlarmItem(
                                id = initialAlarm?.id ?: System.currentTimeMillis().toInt(),
                                isEnabled = true,
                                hour = hour,
                                minute = minute,
                                days = selectedDays,
                                linkedZikrTitle = linkedZikrTitle,
                                linkedZikrId = linkedZikrId,
                                sound = sound,
                                vibration = vibration,
                                volume = volume,
                                repeatMode = repeatMode,
                                autoOpen = false
                            )
                            onSave(newAlarmItem)
                        },
                        modifier = Modifier.testTag("alarm_save_button")
                    ) {
                        Text("حفظ", color = IosAmberAccent, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    // 1. Authentic iPhone 3-Drum Wheel Time Picker
                    item {
                        IosWheelTimePicker(
                            hour24 = hour,
                            minute = minute,
                            onTimeChanged = { newH, newM ->
                                hour = newH
                                minute = newM
                            }
                        )
                    }

                    // 2. Repeat Mode Chips + Optional Custom Days Circle Selector
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = groupBg
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "التكرار",
                                    color = secondaryText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                val repeatOptions = listOf("مرة واحدة", "كل يوم", "أيام العمل", "اختيار أيام")
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(repeatOptions) { option ->
                                        val isSelected = option == repeatMode
                                        Surface(
                                            onClick = {
                                                repeatMode = option
                                                when (option) {
                                                    "مرة واحدة" -> selectedDays = setOf(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
                                                    "كل يوم" -> selectedDays = setOf(1, 2, 3, 4, 5, 6, 7)
                                                    "أيام العمل" -> selectedDays = setOf(2, 3, 4, 5, 6)
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isSelected) IosAmberAccent else sheetBg
                                        ) {
                                            Text(
                                                text = option,
                                                color = if (isSelected) Color.Black else primaryText,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                                fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = repeatMode == "اختيار أيام") {
                                    val weekDays = listOf(
                                        Calendar.SATURDAY to "س",
                                        Calendar.SUNDAY to "ح",
                                        Calendar.MONDAY to "ن",
                                        Calendar.TUESDAY to "ث",
                                        Calendar.WEDNESDAY to "ر",
                                        Calendar.THURSDAY to "خ",
                                        Calendar.FRIDAY to "ج"
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        weekDays.forEach { (dayInt, label) ->
                                            val chosen = selectedDays.contains(dayInt)
                                            Surface(
                                                onClick = {
                                                    selectedDays = if (chosen && selectedDays.size > 1) {
                                                        selectedDays - dayInt
                                                    } else {
                                                        selectedDays + dayInt
                                                    }
                                                },
                                                shape = CircleShape,
                                                color = if (chosen) IosAmberAccent else sheetBg,
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = label,
                                                        color = if (chosen) Color.Black else primaryText,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. iOS Grouped Settings Card: Linked Zikr + Sound + Vibration + Volume
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = groupBg
                        ) {
                            Column {
                                // Linked Zikr Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showZikrSelectionDialog = true }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("باب الذكر", color = primaryText, fontSize = 15.sp, fontWeight = FontWeight.Medium, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                        Text(
                                            text = linkedZikrTitle,
                                            color = secondaryText,
                                            fontSize = 14.sp,
                                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(start = 12.dp)
                                        )
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = secondaryText)
                                    }
                                }

                                HorizontalDivider(color = secondaryText.copy(alpha = 0.14f), modifier = Modifier.padding(horizontal = 16.dp))

                                // Sound Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showSoundSelectionDialog = true }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("النغمة", color = primaryText, fontSize = 15.sp, fontWeight = FontWeight.Medium, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = AlarmSoundPlayer.getDisplayName(context, sound),
                                            color = secondaryText,
                                            fontSize = 13.sp,
                                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        IconButton(
                                            onClick = { playOrStopPreview(sound) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (activePreviewKey == sound) Icons.Default.StopCircle else Icons.Default.PlayCircle,
                                                contentDescription = "تجربة الصوت",
                                                tint = IosAmberAccent,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = secondaryText)
                                    }
                                }

                                HorizontalDivider(color = secondaryText.copy(alpha = 0.14f), modifier = Modifier.padding(horizontal = 16.dp))

                                // Vibration Row with iOS Switch
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("الاهتزاز", color = primaryText, fontSize = 15.sp, fontWeight = FontWeight.Medium, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                                    IosPillSwitch(
                                        checked = vibration,
                                        onCheckedChange = { vibration = it }
                                    )
                                }

                                HorizontalDivider(color = secondaryText.copy(alpha = 0.14f), modifier = Modifier.padding(horizontal = 16.dp))

                                // Volume Slider Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = IosAmberAccent, modifier = Modifier.size(19.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("مستوى الصوت", color = primaryText, fontSize = 14.sp, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                                    }
                                    Slider(
                                        value = volume,
                                        onValueChange = { volume = it },
                                        modifier = Modifier.width(138.dp),
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color.White,
                                            activeTrackColor = IosAmberAccent,
                                            inactiveTrackColor = secondaryText.copy(alpha = 0.25f)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Comprehensive Zikr Selection Dialog with Search & All Categories
    if (showZikrSelectionDialog) {
        var searchQuery by remember { mutableStateOf("") }
        var isCustomInput by remember { mutableStateOf(false) }
        var customZikrText by remember { mutableStateOf("") }

        val filteredCategories = remember(searchQuery, categories) {
            if (searchQuery.isBlank()) {
                categories
            } else {
                categories.filter { it.title.contains(searchQuery.trim(), ignoreCase = true) }
            }
        }

        Dialog(onDismissRequest = { showZikrSelectionDialog = false }) {
            Surface(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.85f),
                shape = RoundedCornerShape(26.dp),
                color = sheetBg,
                border = BorderStroke(1.dp, IosAmberAccent.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Text(
                        "اختر باب الذكر للمنبه",
                        color = IosAmberAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("ابحث في أبواب الأذكار...", color = secondaryText, fontSize = 13.sp, fontFamily = com.example.ui.theme.LocalAppFontFamily.current) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = IosAmberAccent) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = primaryText,
                            unfocusedTextColor = primaryText,
                            focusedBorderColor = IosAmberAccent,
                            unfocusedBorderColor = secondaryText.copy(alpha = 0.25f),
                            focusedContainerColor = groupBg,
                            unfocusedContainerColor = groupBg
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isCustomInput = !isCustomInput },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isCustomInput) IosAmberAccent.copy(alpha = 0.18f) else groupBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, tint = IosAmberAccent, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("كتابة ذكر أو دعاء مخصص...", color = primaryText, fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                                }
                            }
                        }

                        if (isCustomInput) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = customZikrText,
                                        onValueChange = { customZikrText = it },
                                        modifier = Modifier.weight(1f),
                                        placeholder = { Text("مثال: صلاة الوتر، الاستغفار...", color = secondaryText, fontSize = 13.sp) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = primaryText,
                                            unfocusedTextColor = primaryText,
                                            focusedBorderColor = IosAmberAccent,
                                            unfocusedBorderColor = secondaryText.copy(alpha = 0.3f),
                                            focusedContainerColor = groupBg,
                                            unfocusedContainerColor = groupBg
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = {
                                            if (customZikrText.isNotBlank()) {
                                                linkedZikrTitle = customZikrText.trim()
                                                linkedZikrId = -1
                                                showZikrSelectionDialog = false
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = IosAmberAccent, contentColor = Color.Black),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("تأكيد", fontWeight = FontWeight.Bold, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                                    }
                                }
                            }
                        }

                        items(filteredCategories) { category ->
                            val isSelected = linkedZikrTitle == category.title
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        linkedZikrTitle = category.title
                                        linkedZikrId = category.id
                                        showZikrSelectionDialog = false
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) IosAmberAccent.copy(alpha = 0.22f) else groupBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(
                                            Icons.Default.Bookmark,
                                            contentDescription = null,
                                            tint = if (isSelected) IosAmberAccent else secondaryText.copy(alpha = 0.5f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = category.title,
                                            color = if (isSelected) IosAmberAccent else primaryText,
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                        )
                                    }
                                    if (category.azkar.isNotEmpty()) {
                                        Text(
                                            text = "${category.azkar.size} ذكر",
                                            fontSize = 11.sp,
                                            color = secondaryText,
                                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showZikrSelectionDialog = false },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryText)
                    ) {
                        Text("إغلاق", fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                    }
                }
            }
        }
    }

    // Sound Selection Dialog (Adhan, Iqamah, built-in sounds, and Custom files from device)
    if (showSoundSelectionDialog) {
        Dialog(onDismissRequest = {
            try {
                previewPlayer?.stop()
                previewPlayer?.release()
            } catch (_: Exception) {}
            previewPlayer = null
            activePreviewKey = null
            showSoundSelectionDialog = false
        }) {
            Surface(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.85f),
                shape = RoundedCornerShape(26.dp),
                color = sheetBg,
                border = BorderStroke(1.dp, IosAmberAccent.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Text(
                        "اختر صوت المنبه",
                        color = IosAmberAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Text(
                        "يمكنك اختيار صوت الأذان أو الإقامة، نغمة الجهاز، أو ملف صوتي من هاتفك",
                        color = secondaryText,
                        fontSize = 12.sp,
                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Button(
                        onClick = { audioPickerLauncher.launch("audio/*") },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IosAmberAccent, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("اختيار ملف صوتي من الهاتف", fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(availableSounds, key = { it.key }) { soundOpt ->
                            val isSelected = sound == soundOpt.key
                            val isPlaying = activePreviewKey == soundOpt.key

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        sound = soundOpt.key
                                        playOrStopPreview(soundOpt.key)
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) IosAmberAccent.copy(alpha = 0.20f) else groupBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = {
                                                sound = soundOpt.key
                                                playOrStopPreview(soundOpt.key)
                                            },
                                            colors = RadioButtonDefaults.colors(
                                                selectedColor = IosAmberAccent,
                                                unselectedColor = secondaryText
                                            ),
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column {
                                            Text(
                                                text = soundOpt.displayName,
                                                color = if (isSelected) IosAmberAccent else primaryText,
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                                maxLines = 1
                                            )
                                            if (soundOpt.isCustom) {
                                                Text(
                                                    text = "ملف مخصص من ذاكرة الجهاز",
                                                    color = IosAmberAccent.copy(alpha = 0.75f),
                                                    fontSize = 10.sp,
                                                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                                )
                                            }
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (soundOpt.isCustom) {
                                            IconButton(
                                                onClick = {
                                                    if (isPlaying) {
                                                        try {
                                                            previewPlayer?.stop()
                                                            previewPlayer?.release()
                                                        } catch (_: Exception) {}
                                                        previewPlayer = null
                                                        activePreviewKey = null
                                                    }
                                                    AlarmSoundPlayer.deleteCustomAudioFile(context, soundOpt.key)
                                                    availableSounds = AlarmSoundPlayer.getAvailableSounds(context)
                                                    if (sound == soundOpt.key) {
                                                        sound = AlarmSoundPlayer.KEY_ALARM_SOUND_1
                                                    }
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "حذف التسجيل",
                                                    tint = IosRedDestructive,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = { playOrStopPreview(soundOpt.key) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                if (isPlaying) Icons.Default.StopCircle else Icons.Default.PlayCircle,
                                                contentDescription = "استماع",
                                                tint = if (isPlaying) IosAmberAccent else secondaryText,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            try {
                                previewPlayer?.stop()
                                previewPlayer?.release()
                            } catch (_: Exception) {}
                            previewPlayer = null
                            activePreviewKey = null
                            showSoundSelectionDialog = false
                        },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IosAmberAccent, contentColor = Color.Black)
                    ) {
                        Text("تم واختيار الصوت", fontWeight = FontWeight.Bold, fontSize = 14.sp, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                    }
                }
            }
        }
    }
}
