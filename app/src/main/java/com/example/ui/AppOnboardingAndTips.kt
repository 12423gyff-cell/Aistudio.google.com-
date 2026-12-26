package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AlmaraiFontFamily
import com.example.ui.theme.BarlowSemiCondensedFontFamily

enum class SpotlightTargetId {
    HOME_SHORTCUTS,
    PRAYER_BOARD,
    AZKAR_RAIL,
    TASBEEH_RING,
    SETTINGS_FONTS
}

/**
 * Shared registry of live screen coordinates reported by real Compose elements so the
 * interactive Spotlight Coach-Mark Tour frames actual UI controls across real app screens.
 */
class SpotlightTargetRegistry {
    private val _bounds = mutableStateMapOf<SpotlightTargetId, Rect>()

    fun report(id: SpotlightTargetId, rect: Rect) {
        if (rect.width > 8f && rect.height > 8f) {
            _bounds[id] = rect
        }
    }

    fun get(id: SpotlightTargetId): Rect? = _bounds[id]

    fun clear() {
        _bounds.clear()
    }
}

val LocalSpotlightRegistry = staticCompositionLocalOf<SpotlightTargetRegistry?> { null }

fun Modifier.spotlightTarget(id: SpotlightTargetId): Modifier = composed {
    val registry = LocalSpotlightRegistry.current
    if (registry == null) {
        this
    } else {
        onGloballyPositioned { coords ->
            if (coords.isAttached) {
                registry.report(id, coords.boundsInRoot())
            }
        }
    }
}

data class SpotlightTourStep(
    val id: SpotlightTargetId,
    val routeForNavigation: String,
    val icon: ImageVector,
    val title: String,
    val description: String,
    val accentHint: String,
    val preferCardAtTop: Boolean = false
)

val defaultSpotlightTourSteps: List<SpotlightTourStep> = listOf(
    SpotlightTourStep(
        id = SpotlightTargetId.HOME_SHORTCUTS,
        routeForNavigation = "categories",
        icon = Icons.Rounded.MenuBook,
        title = "أبواب الأذكار والوصول السريع",
        description = "تصفّح أبواب الأذكار اليومية والمناسبات من القائمة، وافتح مواقيت الصلاة والمفضلة أو المسبحة مباشرةً من الأعلى.",
        accentHint = "البداية السريعة لكل ورد يومي",
        preferCardAtTop = false
    ),
    SpotlightTourStep(
        id = SpotlightTargetId.PRAYER_BOARD,
        routeForNavigation = "prayer",
        icon = Icons.Rounded.Schedule,
        title = "لوحة مواقيت الصلاة الحيّة",
        description = "ساعة حيّة ومواقيت دقيقة والطقس الحالي مع آيات قرآنية متحركة بين الأقواس. يمكنك حفظ أو مشاركة صورة اللوحة بشعار التطبيق واسمه.",
        accentHint = "مطابقة دقيقة + تصدير صورة جاهزة",
        preferCardAtTop = false
    ),
    SpotlightTourStep(
        id = SpotlightTargetId.AZKAR_RAIL,
        routeForNavigation = "category/1?fromAlarm=false",
        icon = Icons.Rounded.SwipeVertical,
        title = "شريط التحكّم الطولي والقراءة",
        description = "اسحب هذا الشريط الجانبي لأي ارتفاع أو انقله بين اليمين واليسار؛ شغّل التمرير الذكي بالسرعة المناسبة أو اقفز بين الأذكار مباشرة.",
        accentHint = "مريح لليد اليمنى واليسرى",
        preferCardAtTop = true
    ),
    SpotlightTourStep(
        id = SpotlightTargetId.TASBEEH_RING,
        routeForNavigation = "tasbeeh",
        icon = Icons.Rounded.Explore,
        title = "المسبحة التفاعلية والويدجت",
        description = "المس حلقة العدّ للتسبيح مع حركة الخرز والشمسة الذهبية، وأضف ويدجت المسبحة إلى الشاشة الرئيسية للتسبيح السريع خارج التطبيق.",
        accentHint = "تجربة تسبيح هادئة ومتصلة",
        preferCardAtTop = false
    ),
    SpotlightTourStep(
        id = SpotlightTargetId.SETTINGS_FONTS,
        routeForNavigation = "settings",
        icon = Icons.Rounded.Palette,
        title = "الخطوط والخلفيات والتخصيص",
        description = "اختَر خط القراءة المفضل (مع بقاء لوحة المواقيت بخط Almarai 800 والأرقام بـ Barlow 800)، وبدّل بين ٢٠ خلفية عالية الدقة أو أعد الجولة من هنا.",
        accentHint = "تحكّم كامل بمظهر التطبيق",
        preferCardAtTop = false
    )
)

/**
 * Pure helper computing a sensible clamped spotlight cutout rectangle given real bounds
 * (or a natural zone fallback when navigating before layout settles).
 */
fun computeSpotlightCutoutRect(
    stepId: SpotlightTargetId,
    reportedRect: Rect?,
    viewportWidthPx: Float,
    viewportHeightPx: Float,
    paddingPx: Float
): Rect {
    val safeW = viewportWidthPx.coerceAtLeast(320f)
    val safeH = viewportHeightPx.coerceAtLeast(480f)
    val raw = reportedRect?.takeIf { it.width > 12f && it.height > 12f }
        ?: when (stepId) {
            SpotlightTargetId.HOME_SHORTCUTS -> Rect(
                left = safeW * 0.04f,
                top = safeH * 0.14f,
                right = safeW * 0.96f,
                bottom = safeH * 0.30f
            )
            SpotlightTargetId.PRAYER_BOARD -> Rect(
                left = safeW * 0.04f,
                top = safeH * 0.16f,
                right = safeW * 0.96f,
                bottom = safeH * 0.64f
            )
            SpotlightTargetId.AZKAR_RAIL -> Rect(
                left = safeW * 0.78f,
                top = safeH * 0.36f,
                right = safeW * 0.98f,
                bottom = safeH * 0.72f
            )
            SpotlightTargetId.TASBEEH_RING -> Rect(
                left = safeW * 0.22f,
                top = safeH * 0.34f,
                right = safeW * 0.78f,
                bottom = safeH * 0.64f
            )
            SpotlightTargetId.SETTINGS_FONTS -> Rect(
                left = safeW * 0.04f,
                top = safeH * 0.26f,
                right = safeW * 0.96f,
                bottom = safeH * 0.62f
            )
        }

    // Clamp overly tall cards so the user always sees the highlighted area AND the tooltip cleanly
    val maxCutoutH = safeH * 0.50f
    val clampedBottom = minOf(raw.bottom + paddingPx, raw.top - paddingPx + maxCutoutH, safeH - 12f)
    val clampedTop = (raw.top - paddingPx).coerceAtLeast(12f)
    val clampedLeft = (raw.left - paddingPx).coerceAtLeast(8f)
    val clampedRight = (raw.right + paddingPx).coerceAtMost(safeW - 8f)

    return Rect(
        left = clampedLeft,
        top = clampedTop,
        right = clampedRight.coerceAtLeast(clampedLeft + 60f),
        bottom = clampedBottom.coerceAtLeast(clampedTop + 60f)
    )
}

/**
 * Live interactive multi-screen Spotlight Coach-Mark Tour navigating real app destinations
 * and illuminating real UI elements with a crisp animated gold cutout and glass tooltip card.
 */
@Composable
fun LiveSpotlightTourOverlay(
    steps: List<SpotlightTourStep>,
    currentStepIndex: Int,
    registry: SpotlightTargetRegistry,
    onStepChange: (Int) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (steps.isEmpty()) return
    val clampedIndex = currentStepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[clampedIndex]
    val isFirst = clampedIndex == 0
    val isLast = clampedIndex == steps.lastIndex

    val density = LocalDensity.current
    val cutoutPadPx = with(density) { 8.dp.toPx() }
    val cornerRadiusPx = with(density) { 20.dp.toPx() }
    val borderStrokePx = with(density) { 2.4.dp.toPx() }

    val goldColor = Color(0xFFF3C86A)
    val obsidianCard = Color(0xF5101A28)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("live_spotlight_tour_overlay")
    ) {
        val vpW = constraints.maxWidth.toFloat()
        val vpH = constraints.maxHeight.toFloat()

        val targetCutout = computeSpotlightCutoutRect(
            stepId = step.id,
            reportedRect = registry.get(step.id),
            viewportWidthPx = vpW,
            viewportHeightPx = vpH,
            paddingPx = cutoutPadPx
        )

        val animatedRect by animateRectAsState(
            targetValue = targetCutout,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            label = "spotlight_cutout_rect"
        )

        // Position tooltip intelligently on the opposite half with more breathing room
        val spaceAbove = animatedRect.top
        val spaceBelow = vpH - animatedRect.bottom
        val placeCardAtTop = when {
            step.preferCardAtTop && spaceAbove > with(density) { 230.dp.toPx() } -> true
            spaceBelow < with(density) { 245.dp.toPx() } && spaceAbove > spaceBelow -> true
            else -> false
        }

        // Translucent dark scrim with real punched-out spotlight hole + glowing golden frame
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            drawRect(color = Color(0xB8050B14))
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(animatedRect.left, animatedRect.top),
                size = Size(animatedRect.width, animatedRect.height),
                cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                blendMode = BlendMode.Clear
            )
            // Soft outer golden halo around highlighted real UI control
            drawRoundRect(
                color = goldColor.copy(alpha = 0.28f),
                topLeft = Offset(animatedRect.left - 4f, animatedRect.top - 4f),
                size = Size(animatedRect.width + 8f, animatedRect.height + 8f),
                cornerRadius = CornerRadius(cornerRadiusPx + 4f, cornerRadiusPx + 4f),
                style = Stroke(width = borderStrokePx * 2.5f)
            )
            drawRoundRect(
                color = goldColor,
                topLeft = Offset(animatedRect.left, animatedRect.top),
                size = Size(animatedRect.width, animatedRect.height),
                cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                style = Stroke(width = borderStrokePx)
            )
        }

        // Floating sleek Coach-Mark Card anchored safely above or below the spotlight cutout
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .align(if (placeCardAtTop) Alignment.TopCenter else Alignment.BottomCenter),
                shape = RoundedCornerShape(24.dp),
                color = obsidianCard,
                border = BorderStroke(1.3.dp, goldColor.copy(alpha = 0.72f)),
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header row: Logo + Step number pill + Skip button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.app_logo_1782755246317),
                                contentDescription = "شعار التطبيق",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = goldColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, goldColor.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "${clampedIndex + 1} / ${steps.size}",
                                    fontFamily = BarlowSemiCondensedFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = goldColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                )
                            }
                        }

                        TextButton(
                            onClick = onFinish,
                            modifier = Modifier.testTag("tour_skip_button")
                        ) {
                            Text(
                                text = "تخطّي الجولة",
                                fontFamily = AlmaraiFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                    }

                    // Step Body with crisp transition
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 6 })
                                .togetherWith(fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 6 })
                        },
                        label = "spotlight_step_content"
                    ) { current ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = goldColor.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, goldColor.copy(alpha = 0.6f)),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = current.icon,
                                            contentDescription = null,
                                            tint = goldColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = current.title,
                                        fontFamily = AlmaraiFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.5.sp,
                                        color = Color(0xFFFFFBF0)
                                    )
                                    Text(
                                        text = current.accentHint,
                                        fontFamily = AlmaraiFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = goldColor
                                    )
                                }
                            }
                            Text(
                                text = current.description,
                                fontFamily = AlmaraiFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 13.5.sp,
                                lineHeight = 22.sp,
                                color = Color(0xFFE2E8F0),
                                textAlign = TextAlign.Start
                            )
                        }
                    }

                    // Progress dots
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        steps.forEachIndexed { idx, _ ->
                            val isActive = idx == clampedIndex
                            val barWidth by animateFloatAsState(
                                targetValue = if (isActive) 22f else 7f,
                                animationSpec = tween(220),
                                label = "tour_dot_w"
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .height(6.dp)
                                    .width(barWidth.dp)
                                    .clip(CircleShape)
                                    .background(if (isActive) goldColor else Color.White.copy(alpha = 0.25f))
                            )
                        }
                    }

                    // Navigation buttons (≥48dp touch targets)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isFirst) {
                            OutlinedButton(
                                onClick = { onStepChange(clampedIndex - 1) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, goldColor.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFFBF0)),
                                modifier = Modifier
                                    .weight(0.85f)
                                    .heightIn(min = 48.dp)
                                    .testTag("tour_prev_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "السابق",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "السابق",
                                    fontFamily = AlmaraiFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (isLast) onFinish() else onStepChange(clampedIndex + 1)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = goldColor,
                                contentColor = Color(0xFF101A28)
                            ),
                            modifier = Modifier
                                .weight(1.25f)
                                .heightIn(min = 48.dp)
                                .testTag("tour_next_button")
                        ) {
                            Text(
                                text = if (isLast) "ابدأ الاستخدام" else "التالي",
                                fontFamily = AlmaraiFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (isLast) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = if (isLast) "إنهاء" else "التالي",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact one-time glass contextual tip banner styled natively to match the app's identity.
 */
@Composable
fun SmartContextualTipBanner(
    visible: Boolean,
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.surface.luminance() < 0.5f

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 2 },
        exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { it / 2 },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isDark) Color(0xEC111A27) else Color(0xF5FFFDF8),
            border = BorderStroke(1.2.dp, colors.secondary.copy(alpha = 0.65f)),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("smart_contextual_tip")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.secondary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.48f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.TipsAndUpdates,
                            contentDescription = "تلميح سريع",
                            tint = colors.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = message,
                    fontFamily = AlmaraiFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("smart_tip_dismiss_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "فهمت",
                        tint = colors.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
