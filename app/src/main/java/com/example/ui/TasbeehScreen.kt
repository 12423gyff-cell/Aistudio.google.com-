package com.example.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.model.BeadStyle
import com.example.model.TasbeehCategory
import com.example.model.TasbeehItem
import com.example.model.TasbeehRepository
import com.example.ui.theme.KhalidArtFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

private val CosmicNavyGlass = Color(0xBD09162D)
private val CosmicDeepPanel = Color(0xF50B172F)
private val CosmicGold = Color(0xFFE8BC66)
private val CosmicGoldBright = Color(0xFFFFD885)
private val CosmicIvory = Color(0xFFFDF8EC)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasbeehScreen(onBackClick: () -> Unit) {
    BackHandler(onBack = onBackClick)

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val soundPlayer = remember { BeadSoundPlayer() }

    LaunchedEffect(Unit) {
        TasbeehRepository.loadIfNeeded(context, forceReload = true)
    }

    val uiState by TasbeehRepository.state.collectAsState()

    var tapSequence by remember { mutableIntStateOf(uiState.currentCount) }
    LaunchedEffect(uiState.currentCount) {
        if (uiState.currentCount == 0) {
            tapSequence = 0
        } else if (uiState.currentCount > tapSequence) {
            tapSequence = uiState.currentCount
        }
    }

    var showDhikrSelector by remember { mutableStateOf(false) }
    var showTargetDialog by remember { mutableStateOf(false) }
    var showBeadPicker by remember { mutableStateOf(false) }
    var showCompletionBanner by remember { mutableStateOf(false) }

    var lastTapOffset by remember { mutableStateOf<Offset?>(null) }
    val rippleProgress = remember { Animatable(1f) }
    val counterPulse = remember { Animatable(1f) }

    val rawProgress = remember(uiState.currentCount, uiState.targetCount) {
        TasbeehRepository.computeTasbeehProgress(uiState.currentCount, uiState.targetCount)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "tasbeeh_ring_progress"
    )
    val litDiamonds = remember(uiState.currentCount, uiState.targetCount) {
        TasbeehRepository.computeDiamondLitCount(uiState.currentCount, uiState.targetCount)
    }

    fun triggerCompletionVibration(ctx: Context) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(longArrayOf(0, 65, 70, 110), intArrayOf(0, 180, 0, 240), -1)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 65, 70, 110), -1)
                }
            }
        } catch (_: Exception) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    fun handleTasbeehTap(tapPos: Offset) {
        if (showCompletionBanner) {
            showCompletionBanner = false
        }
        val reachedTarget = TasbeehRepository.increment(context)
        tapSequence += 1
        lastTapOffset = tapPos

        if (uiState.hapticEnabled) {
            if (reachedTarget) {
                triggerCompletionVibration(context)
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
        if (uiState.soundEnabled) {
            scope.launch {
                if (reachedTarget) {
                    soundPlayer.playCompletionChime()
                } else {
                    soundPlayer.playBeadClick()
                }
            }
        }
        if (reachedTarget) {
            showCompletionBanner = true
        }
        scope.launch {
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
        scope.launch {
            counterPulse.snapTo(1.09f)
            counterPulse.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tasbeeh_tap_surface")
            .pointerInput(uiState.soundEnabled, uiState.hapticEnabled, showCompletionBanner) {
                detectTapGestures { offset ->
                    handleTasbeehTap(offset)
                }
            }
    ) {
        // 1. Full-bleed Cosmic Milky Way & Moonlit Clouds Background
        Image(
            painter = painterResource(id = R.drawable.img_tasbeeh_cosmic_bg_1796804012721),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x42040B18),
                        0.45f to Color(0x16040B18),
                        1f to Color(0x30040B18)
                    )
                )
        )

        // 2. Touch Ripple Glow where the user tapped
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tap = lastTapOffset
            val p = rippleProgress.value
            if (tap != null && p < 0.99f) {
                val radius = (18.dp.toPx() + p * 74.dp.toPx())
                val alpha = (1f - p) * 0.42f
                drawCircle(
                    color = CosmicGoldBright.copy(alpha = alpha),
                    radius = radius,
                    center = tap,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CosmicGoldBright.copy(alpha = alpha * 0.45f), Color.Transparent),
                        center = tap,
                        radius = radius
                    ),
                    radius = radius,
                    center = tap
                )
            }
        }

        // 3. Interactive Dynamic Curved Misbaha Bead String + Tassel
        InteractiveMisbahaCanvas(
            tapSequence = tapSequence,
            beadStyle = uiState.beadStyle,
            modifier = Modifier.fillMaxSize()
        )

        // 4. Foreground Luxury Content Layout (Safe Area Inset Aware)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Utility Bar (compact translucent controls — do NOT increment count)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, start = 42.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBackClick,
                    shape = CircleShape,
                    color = Color(0x58081428),
                    border = BorderStroke(0.9.dp, CosmicGold.copy(alpha = 0.42f)),
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("tasbeeh_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = CosmicIvory,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Compact Reset Button in Top Bar (keeps bottom tassel area 100% clean)
                    Surface(
                        onClick = {
                            TasbeehRepository.resetCurrentCount(context)
                            showCompletionBanner = false
                        },
                        shape = CircleShape,
                        color = Color(0x58081428),
                        border = BorderStroke(0.9.dp, CosmicGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("tasbeeh_reset_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "تصفير العداد",
                                tint = CosmicGoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Compact Bead Style Button
                    Surface(
                        onClick = { showBeadPicker = true },
                        shape = CircleShape,
                        color = Color(0x58081428),
                        border = BorderStroke(0.9.dp, CosmicGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("tasbeeh_bead_style_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "تغيير شكل الخرز",
                                tint = CosmicGoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Compact Sound Toggle
                    Surface(
                        onClick = { TasbeehRepository.toggleSound(context) },
                        shape = CircleShape,
                        color = Color(0x58081428),
                        border = BorderStroke(
                            0.9.dp,
                            if (uiState.soundEnabled) CosmicGold.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.18f)
                        ),
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("tasbeeh_sound_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (uiState.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = if (uiState.soundEnabled) "كتم صوت الخرز" else "تفعيل صوت الخرز",
                                tint = if (uiState.soundEnabled) CosmicGoldBright else Color.White.copy(alpha = 0.42f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Compact Haptic Toggle
                    Surface(
                        onClick = { TasbeehRepository.toggleHaptic(context) },
                        shape = CircleShape,
                        color = Color(0x58081428),
                        border = BorderStroke(
                            0.9.dp,
                            if (uiState.hapticEnabled) CosmicGold.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.18f)
                        ),
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("tasbeeh_haptic_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Vibration,
                                contentDescription = if (uiState.hapticEnabled) "إيقاف الاهتزاز" else "تفعيل الاهتزاز",
                                tint = if (uiState.hapticEnabled) CosmicGoldBright else Color.White.copy(alpha = 0.42f),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            // Main Open-Sky Column shifted slightly left of the right-hand bead chain (in RTL, start = right side)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 46.dp, end = 6.dp, top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 5. Golden Islamic Arch Ornament + Title ("ذكّرني")
                IslamicGoldArchOrnament(modifier = Modifier.width(215.dp).height(34.dp))
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "ذكّرني",
                    color = CosmicIvory,
                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 6. Central Frosted Dhikr Plaque (tappable to open the full 9-category Tasbeeh Library!)
                DhikrGlassPlaque(
                    item = uiState.selectedItem,
                    onClick = { showDhikrSelector = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasbeeh_dhikr_plaque")
                )

                Spacer(modifier = Modifier.height(26.dp))

                // 7. Glowing Circular Counter Ring (Open Count by default; tap to set custom target or Sunnah count!)
                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .clip(CircleShape)
                        .testTag("tasbeeh_counter_circle")
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { showTargetDialog = true }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    GlowingCounterRingCanvas(
                        progress = animatedProgress,
                        modifier = Modifier
                            .fillMaxSize()
                            .spotlightTarget(SpotlightTargetId.TASBEEH_RING)
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = uiState.currentCount.toString(),
                            color = CosmicIvory,
                            fontSize = (if (uiState.currentCount >= 10000) 32f else if (uiState.currentCount >= 1000) 38f else 46f).sp * counterPulse.value,
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.example.ui.theme.LocalNumericFontFamily.current,
                            lineHeight = 46.sp
                        )
                        Text(
                            text = uiState.targetCount?.let { "من $it" } ?: "عداد مفتوح",
                            color = if (uiState.targetCount != null) CosmicIvory.copy(alpha = 0.86f) else CosmicGoldBright.copy(alpha = 0.90f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 8. Three Glowing Golden Diamonds
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..3) {
                        GoldenDiamondIndicator(filled = i <= litDiamonds)
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            val settingsManager = remember { com.example.model.SettingsManager.getInstance(context) }
            val dismissedTips by settingsManager.dismissedTips.collectAsState()
            SmartContextualTipBanner(
                visible = !showCompletionBanner && "tasbeeh_widget" !in dismissedTips,
                message = "يمكنك إضافة ويدجت المسبحة إلى الشاشة الرئيسية لتسبيح سريع مع خرز متحرك وشمسة ذهبية متأرجحة.",
                onDismiss = { settingsManager.markTipDismissed("tasbeeh_widget") },
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        // 10. Gentle Target Reached Celebration Overlay
        AnimatedVisibility(
            visible = showCompletionBanner,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.92f),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.95f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CosmicDeepPanel,
                border = BorderStroke(1.4.dp, CosmicGoldBright),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = CosmicGoldBright,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "تقبّل الله ذكرك! أتممت ${uiState.targetCount ?: uiState.currentCount} تسبيحة",
                            color = CosmicIvory,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showCompletionBanner = false },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CosmicGold.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Text("استمرار", color = CosmicIvory, fontSize = 13.sp, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                        }
                        Button(
                            onClick = {
                                TasbeehRepository.resetCurrentCount(context)
                                showCompletionBanner = false
                            },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CosmicGold,
                                contentColor = Color(0xFF0A1428)
                            ),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Text("تصفير", fontWeight = FontWeight.Bold, fontSize = 13.sp, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                        }
                        OutlinedButton(
                            onClick = {
                                TasbeehRepository.selectNextTasbeeh(context)
                                showCompletionBanner = false
                            },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CosmicGoldBright),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Text("التالي", color = CosmicGoldBright, fontSize = 13.sp, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                        }
                    }
                }
            }
        }
    }

    // Dialog: Set Custom Target Count / Switch to Open Count / Apply Sunnah Count
    if (showTargetDialog) {
        TargetCountDialog(
            currentTarget = uiState.targetCount,
            currentCount = uiState.currentCount,
            selectedItem = uiState.selectedItem,
            onDismiss = { showTargetDialog = false },
            onConfirmTarget = { newTarget ->
                TasbeehRepository.setTargetCount(context, newTarget)
                showTargetDialog = false
            },
            onResetCount = {
                TasbeehRepository.resetCurrentCount(context)
                showCompletionBanner = false
                showTargetDialog = false
            }
        )
    }

    // Dialog: Switch Bead Style (Amber / Cyan Galaxy / Golden Nebula)
    if (showBeadPicker) {
        BeadStylePickerDialog(
            selectedStyle = uiState.beadStyle,
            onSelect = { style ->
                TasbeehRepository.setBeadStyle(context, style)
                showBeadPicker = false
            },
            onDismiss = { showBeadPicker = false }
        )
    }

    // Categorized Scholarly Tasbeeh Library Sheet
    if (showDhikrSelector) {
        TasbeehLibrarySelectorSheet(
            categories = uiState.categories,
            items = uiState.items,
            selectedId = uiState.selectedItem.id,
            onSelect = { item, explicitTarget ->
                TasbeehRepository.selectTasbeeh(context, item, explicitTarget = explicitTarget)
                showCompletionBanner = false
                showDhikrSelector = false
            },
            onAddCustom = { text, virtue, optionalTarget ->
                TasbeehRepository.addCustomTasbeeh(context, text, virtue, optionalTarget)
                showCompletionBanner = false
                showDhikrSelector = false
            },
            onDeleteCustom = { id ->
                TasbeehRepository.deleteCustomTasbeeh(context, id)
            },
            onDismiss = { showDhikrSelector = false }
        )
    }
}

@Composable
private fun IslamicGoldArchOrnament(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        val archPath = Path().apply {
            moveTo(0f, h * 0.78f)
            lineTo(w * 0.28f, h * 0.78f)
            cubicTo(w * 0.38f, h * 0.76f, w * 0.45f, h * 0.36f, cx, h * 0.08f)
            cubicTo(w * 0.55f, h * 0.36f, w * 0.62f, h * 0.76f, w * 0.72f, h * 0.78f)
            lineTo(w, h * 0.78f)
        }
        drawPath(
            path = archPath,
            brush = Brush.horizontalGradient(
                0f to Color.Transparent,
                0.22f to CosmicGold,
                0.5f to CosmicGoldBright,
                0.78f to CosmicGold,
                1f to Color.Transparent
            ),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
        )

        val rOuter = 8.dp.toPx()
        val rInner = 3.5.dp.toPx()
        val cy = h * 0.64f
        val starPath = Path()
        for (i in 0 until 16) {
            val angle = (i * PI / 8.0) - PI / 2.0
            val r = if (i % 2 == 0) rOuter else rInner
            val px = cx + (cos(angle) * r).toFloat()
            val py = cy + (sin(angle) * r).toFloat()
            if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
        }
        starPath.close()
        drawPath(
            path = starPath,
            color = CosmicGoldBright,
            style = Stroke(width = 1.1.dp.toPx())
        )
        drawCircle(color = CosmicGoldBright, radius = 2.dp.toPx(), center = Offset(cx, cy))
    }
}

@Composable
private fun DhikrGlassPlaque(
    item: TasbeehItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xCC071327),
                        Color(0xB80E203F),
                        Color(0xD008152B)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        CosmicGold.copy(alpha = 0.88f),
                        CosmicGoldBright.copy(alpha = 0.55f),
                        CosmicGold.copy(alpha = 0.88f)
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Ornate 8-point golden floral rosettes on left & right frame midpoints (matching reference design)
        Canvas(modifier = Modifier.matchParentSize()) {
            val cy = size.height / 2f
            val rOuter = 6.5.dp.toPx()
            val rInner = 2.8.dp.toPx()
            for (xPos in listOf(0f, size.width)) {
                val star = Path()
                for (i in 0 until 16) {
                    val angle = (i * PI / 8.0) - PI / 2.0
                    val r = if (i % 2 == 0) rOuter else rInner
                    val px = xPos + (cos(angle) * r).toFloat()
                    val py = cy + (sin(angle) * r).toFloat()
                    if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                }
                star.close()
                drawPath(star, color = CosmicGoldBright.copy(alpha = 0.92f), style = Stroke(width = 1.1.dp.toPx()))
                drawCircle(color = CosmicGoldBright, radius = 1.8.dp.toPx(), center = Offset(xPos, cy))
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Primary vocalized Arabic Dhikr text
            Text(
                text = item.text,
                color = CosmicIvory,
                fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                fontSize = when {
                    item.text.length > 110 -> 16.5.sp
                    item.text.length > 55 -> 19.5.sp
                    item.text.length > 26 -> 23.sp
                    else -> 29.sp
                },
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                lineHeight = when {
                    item.text.length > 110 -> 26.sp
                    item.text.length > 55 -> 30.sp
                    else -> 38.sp
                },
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )

            // 2. Concise Title directly below (analogous to the bold secondary line in the reference card)
            if (item.title.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.title,
                    color = CosmicIvory.copy(alpha = 0.95f),
                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 3. Virtue / Subtitle below that
            val subtitleText = item.virtue.ifBlank { item.category }
            if (subtitleText.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitleText,
                    color = CosmicIvory.copy(alpha = 0.78f),
                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GlowingCounterRingCanvas(
    progress: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val diameter = size.minDimension
        val strokeW = 4.2.dp.toPx()
        val inset = 10.dp.toPx()
        val arcSize = Size(diameter - inset * 2f, diameter - inset * 2f)
        val topLeft = Offset(inset, inset)
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = arcSize.width / 2f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x9C0A1934), Color(0xCC061124)),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        drawCircle(
            color = Color.White.copy(alpha = 0.22f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.6.dp.toPx())
        )

        val sweep = (progress.coerceIn(0f, 1f)) * 360f
        if (sweep > 0.5f) {
            drawArc(
                color = CosmicGoldBright.copy(alpha = 0.34f),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW * 2.8f, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    0f to CosmicGold,
                    0.5f to CosmicGoldBright,
                    1f to Color(0xFFFFF0C2)
                ),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            val tipRad = ((-90f + sweep) * PI / 180.0)
            val tipX = center.x + (cos(tipRad) * radius).toFloat()
            val tipY = center.y + (sin(tipRad) * radius).toFloat()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF7DB), CosmicGoldBright.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(tipX, tipY),
                    radius = 12.dp.toPx()
                ),
                radius = 12.dp.toPx(),
                center = Offset(tipX, tipY)
            )
            drawCircle(
                color = Color(0xFFFFFBF0),
                radius = 3.2.dp.toPx(),
                center = Offset(tipX, tipY)
            )
        }
    }
}

@Composable
private fun GoldenDiamondIndicator(filled: Boolean) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = 6.2.dp.toPx()
        val path = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        if (filled) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CosmicGoldBright.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 1.9f
                ),
                radius = r * 1.9f,
                center = Offset(cx, cy)
            )
            drawPath(
                path = path,
                brush = Brush.verticalGradient(listOf(Color(0xFFFFEAB0), CosmicGold))
            )
        } else {
            drawPath(
                path = path,
                color = CosmicGold.copy(alpha = 0.72f),
                style = Stroke(width = 1.3.dp.toPx())
            )
        }
    }
}

@Composable
private fun TargetCountDialog(
    currentTarget: Int?,
    currentCount: Int,
    selectedItem: TasbeehItem,
    onDismiss: () -> Unit,
    onConfirmTarget: (Int?) -> Unit,
    onResetCount: () -> Unit
) {
    var inputText by remember { mutableStateOf(currentTarget?.toString() ?: "") }
    var hasError by remember { mutableStateOf(false) }
    val sunnahNum = selectedItem.sunnahSuggestedTarget

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = CosmicDeepPanel,
            border = BorderStroke(1.2.dp, CosmicGold.copy(alpha = 0.65f)),
            shadowElevation = 20.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "إعداد العداد والهدف",
                    color = CosmicGoldBright,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "يمكنك إبقاء العداد مفتوحاً بلا حد، أو كتابة أي رقم مستهدف تريده (مثل 1000)",
                    color = CosmicIvory.copy(alpha = 0.78f),
                    fontSize = 12.sp,
                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Open-Count + Optional Sunnah Count chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { onConfirmTarget(null) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (currentTarget == null) CosmicGold else Color(0xFF132544),
                        border = BorderStroke(1.dp, CosmicGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("tasbeeh_open_count_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "عداد مفتوح ∞",
                                color = if (currentTarget == null) Color(0xFF0A1428) else CosmicIvory,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                            )
                        }
                    }

                    if (sunnahNum != null) {
                        Surface(
                            onClick = { onConfirmTarget(sunnahNum) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (currentTarget == sunnahNum) Color(0xFF28B463) else Color(0xFF133128),
                            border = BorderStroke(1.dp, Color(0xFF30D158).copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("tasbeeh_sunnah_count_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "المسنون ($sunnahNum)",
                                    color = CosmicIvory,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = inputText,
                    onValueChange = {
                        inputText = it
                        hasError = false
                    },
                    singleLine = true,
                    isError = hasError,
                    label = { Text("أو اكتب رقماً مخصصاً (مثلاً 1000)", fontFamily = com.example.ui.theme.LocalAppFontFamily.current) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (inputText.isBlank()) {
                                onConfirmTarget(null)
                            } else {
                                val parsed = TasbeehRepository.sanitizeTargetCount(inputText)
                                if (parsed != null) onConfirmTarget(parsed) else hasError = true
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = CosmicIvory,
                        unfocusedTextColor = CosmicIvory,
                        focusedBorderColor = CosmicGoldBright,
                        unfocusedBorderColor = CosmicGold.copy(alpha = 0.45f),
                        focusedLabelColor = CosmicGoldBright,
                        unfocusedLabelColor = CosmicIvory.copy(alpha = 0.65f),
                        cursorColor = CosmicGoldBright
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasbeeh_target_input")
                )

                if (hasError) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "يرجى إدخال رقم صحيح أكبر من صفر",
                        color = Color(0xFFFF7A7A),
                        fontSize = 12.sp,
                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick numeric presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(33, 99, 100, 1000).forEach { preset ->
                        val isSelected = inputText.trim() == preset.toString()
                        Surface(
                            onClick = {
                                inputText = preset.toString()
                                hasError = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) CosmicGold else Color(0xFF132544),
                            border = BorderStroke(1.dp, CosmicGold.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f).height(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = preset.toString(),
                                    color = if (isSelected) Color(0xFF0A1428) else CosmicIvory,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                if (currentCount > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = onResetCount) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = CosmicGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تصفير العداد الحالي ($currentCount)", color = CosmicGold, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        Text("إلغاء", color = CosmicIvory, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                    }
                    Button(
                        onClick = {
                            if (inputText.isBlank()) {
                                onConfirmTarget(null)
                            } else {
                                val parsed = TasbeehRepository.sanitizeTargetCount(inputText)
                                if (parsed != null) onConfirmTarget(parsed) else hasError = true
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("tasbeeh_target_confirm"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CosmicGold,
                            contentColor = Color(0xFF0A1428)
                        )
                    ) {
                        Text("اعتماد", fontWeight = FontWeight.Bold, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                    }
                }
            }
        }
    }
}

@Composable
private fun BeadStylePickerDialog(
    selectedStyle: BeadStyle,
    onSelect: (BeadStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val entries = listOf(
        Triple(BeadStyle.AMBER, R.drawable.tasbeeh_bead_amber, "الكهرمان العسلي المتوهج"),
        Triple(BeadStyle.GALAXY_CYAN, R.drawable.tasbeeh_bead_galaxy_cyan, "المجرة السماوية الكونية"),
        Triple(BeadStyle.GALAXY_GOLD, R.drawable.tasbeeh_bead_galaxy_gold, "المجرة الذهبية المضيئة")
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = CosmicDeepPanel,
            border = BorderStroke(1.2.dp, CosmicGold.copy(alpha = 0.65f)),
            shadowElevation = 20.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "اختر شكل خرز المسبحة",
                    color = CosmicGoldBright,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                )
                Spacer(modifier = Modifier.height(14.dp))

                entries.forEach { (style, resId, subtitle) ->
                    val isSelected = style == selectedStyle
                    Surface(
                        onClick = { onSelect(style) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) CosmicGold.copy(alpha = 0.18f) else Color(0xFF10213E),
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = if (isSelected) CosmicGoldBright else Color.White.copy(alpha = 0.12f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .testTag("bead_style_${style.key}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Image(
                                painter = painterResource(id = resId),
                                contentDescription = style.displayName,
                                modifier = Modifier.size(50.dp),
                                contentScale = ContentScale.Fit
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.displayName,
                                    color = CosmicIvory,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                )
                                Text(
                                    text = subtitle,
                                    color = CosmicIvory.copy(alpha = 0.68f),
                                    fontSize = 12.sp,
                                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = CosmicGoldBright,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TasbeehLibrarySelectorSheet(
    categories: List<TasbeehCategory>,
    items: List<TasbeehItem>,
    selectedId: String,
    onSelect: (item: TasbeehItem, explicitTarget: Int?) -> Unit,
    onAddCustom: (text: String, virtue: String, optionalTarget: Int?) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf("all") }
    var showAddForm by remember { mutableStateOf(false) }
    var customText by remember { mutableStateOf("") }
    var customVirtue by remember { mutableStateOf("") }
    var customCount by remember { mutableStateOf("") }

    val filteredItems = remember(items, selectedCategoryId, searchQuery) {
        val byCat = when (selectedCategoryId) {
            "all" -> items.filter { it.sourceType != "disputed" }
            "custom" -> items.filter { it.isCustom }
            else -> items.filter { it.categoryId == selectedCategoryId }
        }
        val q = searchQuery.normalizeArabic().trim()
        if (q.isEmpty()) {
            byCat
        } else {
            byCat.filter { item ->
                item.text.normalizeArabic().contains(q, ignoreCase = true) ||
                    item.title.normalizeArabic().contains(q, ignoreCase = true) ||
                    item.category.normalizeArabic().contains(q, ignoreCase = true) ||
                    item.tags.any { it.normalizeArabic().contains(q, ignoreCase = true) }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CosmicDeepPanel,
        contentColor = CosmicIvory,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(CosmicGold.copy(alpha = 0.55f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
        ) {
            // Header + Add Custom button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مكتبة التسابيح والأذكار",
                        color = CosmicGoldBright,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                    )
                    Text(
                        text = "العداد مفتوح افتراضياً مع بيان الصحيح والمسنون",
                        color = CosmicIvory.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                    )
                }
                FilledTonalButton(
                    onClick = { showAddForm = !showAddForm },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = CosmicGold.copy(alpha = 0.22f),
                        contentColor = CosmicGoldBright
                    )
                ) {
                    Icon(
                        imageVector = if (showAddForm) Icons.Default.Close else Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (showAddForm) "إغلاق" else "إضافة",
                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Optional Add Custom Form
            AnimatedVisibility(visible = showAddForm) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF112242),
                    border = BorderStroke(1.dp, CosmicGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customText,
                            onValueChange = { customText = it },
                            label = { Text("نص الذكر أو التسبيح", fontFamily = com.example.ui.theme.LocalAppFontFamily.current) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = CosmicIvory,
                                unfocusedTextColor = CosmicIvory,
                                focusedBorderColor = CosmicGoldBright,
                                unfocusedBorderColor = CosmicGold.copy(alpha = 0.35f)
                            ),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customVirtue,
                                onValueChange = { customVirtue = it },
                                label = { Text("ملاحظة أو فضل", fontFamily = com.example.ui.theme.LocalAppFontFamily.current) },
                                modifier = Modifier.weight(1.5f),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = CosmicIvory,
                                    unfocusedTextColor = CosmicIvory,
                                    focusedBorderColor = CosmicGoldBright,
                                    unfocusedBorderColor = CosmicGold.copy(alpha = 0.35f)
                                ),
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = customCount,
                                onValueChange = { customCount = it },
                                label = { Text("الهدف (اختياري)", fontFamily = com.example.ui.theme.LocalAppFontFamily.current) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = CosmicIvory,
                                    unfocusedTextColor = CosmicIvory,
                                    focusedBorderColor = CosmicGoldBright,
                                    unfocusedBorderColor = CosmicGold.copy(alpha = 0.35f)
                                ),
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                        Button(
                            onClick = {
                                if (customText.isNotBlank()) {
                                    val c = TasbeehRepository.sanitizeTargetCount(customCount)
                                    onAddCustom(customText, customVirtue, c)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CosmicGold,
                                contentColor = Color(0xFF0A1428)
                            )
                        ) {
                            Text("حفظ واختيار", fontWeight = FontWeight.Bold, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("ابحث في التسابيح والاستغفار والأدعية...", color = CosmicIvory.copy(alpha = 0.5f), fontSize = 13.sp, fontFamily = com.example.ui.theme.LocalAppFontFamily.current) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CosmicGold) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "مسح", tint = CosmicIvory.copy(alpha = 0.6f))
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = CosmicIvory,
                    unfocusedTextColor = CosmicIvory,
                    focusedBorderColor = CosmicGoldBright,
                    unfocusedBorderColor = CosmicGold.copy(alpha = 0.30f),
                    focusedContainerColor = Color(0xFF0F1E3A),
                    unfocusedContainerColor = Color(0xFF0F1E3A)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 9-Category Filter Chips Strip (All + 9 scholarly categories + Custom)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    CategoryFilterPill(
                        label = "الكل المأثور",
                        selected = selectedCategoryId == "all",
                        isWarning = false,
                        onClick = { selectedCategoryId = "all" }
                    )
                }
                items(categories, key = { it.id }) { cat ->
                    CategoryFilterPill(
                        label = cat.name,
                        selected = selectedCategoryId == cat.id,
                        isWarning = cat.isDisputed,
                        onClick = { selectedCategoryId = cat.id }
                    )
                }
                if (items.any { it.isCustom }) {
                    item {
                        CategoryFilterPill(
                            label = "تسبيحاتي",
                            selected = selectedCategoryId == "custom",
                            isWarning = false,
                            onClick = { selectedCategoryId = "custom" }
                        )
                    }
                }
            }

            // Scholarly disclaimer banner when viewing the "disputed" category
            if (selectedCategoryId == "disputed") {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x33FF9800),
                    border = BorderStroke(1.dp, Color(0xFFFFB74D).copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFFFCC80), modifier = Modifier.size(18.dp))
                        Text(
                            text = "هذا القسم منفصل للصيغ المختلف فيها بين أهل العلم، ولا يُنسب كسنة نبوية ثابتة.",
                            color = Color(0xFFFFE0B2),
                            fontSize = 11.5.sp,
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Entries list
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    val isSelected = item.id == selectedId
                    val isDisputed = item.sourceType == "disputed"
                    val badgeColor = when (item.sourceType) {
                        "quran" -> Color(0xFF34D399)
                        "hadith" -> CosmicGoldBright
                        "disputed" -> Color(0xFFFFB74D)
                        else -> Color(0xFF7DD3FC)
                    }

                    Surface(
                        onClick = { onSelect(item, null) }, // Default: Open Count Mode
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) CosmicGold.copy(alpha = 0.16f) else Color(0xFF10203D),
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = if (isSelected) CosmicGoldBright else if (isDisputed) Color(0x66FFB74D) else Color.White.copy(alpha = 0.10f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            // Top row: Title + Source Type Badge + Delete for custom
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.title,
                                    color = CosmicGoldBright,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = badgeColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = item.sourceTypeLabel,
                                        color = badgeColor,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                if (item.isCustom) {
                                    IconButton(
                                        onClick = { onDeleteCustom(item.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "حذف",
                                            tint = Color(0xFFFF7A7A),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Vocalized Arabic Dhikr text
                            Text(
                                text = item.text,
                                color = CosmicIvory,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                lineHeight = 28.sp
                            )

                            // Sequence breakdown if present (e.g., After-Salah 33/33/33/1)
                            if (item.sequence.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(item.sequence) { step ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = CosmicGold.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "${step.text.take(18)} (${step.count})",
                                                color = CosmicGoldBright,
                                                fontSize = 11.sp,
                                                fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Context / Note
                            if (item.virtue.isNotBlank()) {
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = item.virtue,
                                    color = CosmicIvory.copy(alpha = 0.74f),
                                    fontSize = 12.sp,
                                    lineHeight = 19.sp,
                                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                )
                            }

                            // Source reference + Optional Sunnah count quick-apply chip
                            val firstRef = item.sourceReferences.firstOrNull()
                            val sunnahNum = item.sunnahSuggestedTarget
                            if (firstRef != null || sunnahNum != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (firstRef != null) {
                                        Text(
                                            text = firstRef,
                                            color = CosmicGold.copy(alpha = 0.78f),
                                            fontSize = 10.5.sp,
                                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }

                                    if (sunnahNum != null) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            onClick = { onSelect(item, sunnahNum) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0x2A30D158),
                                            border = BorderStroke(0.8.dp, Color(0xFF30D158).copy(alpha = 0.6f))
                                        ) {
                                            Text(
                                                text = "تطبيق العدد ($sunnahNum)",
                                                color = Color(0xFFA7F3D0),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterPill(
    label: String,
    selected: Boolean,
    isWarning: Boolean,
    onClick: () -> Unit
) {
    val activeBg = if (isWarning) Color(0xFFFFB74D) else CosmicGold
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) activeBg else Color(0xFF132544),
        border = BorderStroke(
            1.dp,
            if (selected) activeBg else if (isWarning) Color(0x88FFB74D) else CosmicGold.copy(alpha = 0.35f)
        )
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF0A1428) else CosmicIvory,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}
