package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppFontFamily
import com.example.ui.theme.LocalNumericFontFamily
import kotlin.math.roundToInt

/**
 * Calibrated density-independent reading speeds (in dp/second) for the frame-synced
 * Azkar auto-scroll engine. Consistent across 60Hz, 90Hz, and 120Hz displays.
 */
enum class AzkarScrollSpeed(
    val multiplierLabel: String,
    val labelAr: String,
    val dpPerSecond: Float
) {
    CONTEMPLATIVE("0.5×", "تأمل", 22f),
    CALM("1×", "هادئ", 38f),
    BALANCED("1.5×", "متوازن", 58f),
    FAST("2×", "سريع", 84f),
    SWIFT("3×", "حدر", 126f);

    companion object {
        val DEFAULT = BALANCED
    }
}

/**
 * Computes the scroll step in pixels for a single frame using elapsed nanoseconds,
 * clamping spikes above 50ms so backgrounding or GC pauses never cause jarring jumps.
 */
internal fun computeFrameScrollDeltaPx(
    speedDpPerSec: Float,
    density: Float,
    frameDeltaNanos: Long
): Float {
    if (speedDpPerSec <= 0f || density <= 0f || frameDeltaNanos <= 0L) return 0f
    val deltaSeconds = (frameDeltaNanos / 1_000_000_000f).coerceIn(0f, 0.05f)
    return speedDpPerSec * density * deltaSeconds
}

/**
 * Maps LazyColumn's first visible item index (where item 0 is the CategoryHeroBanner)
 * into a 1-based Zikr index clamped to [1, totalAzkar].
 */
internal fun computeActiveZikrIndex(
    firstVisibleItemIndex: Int,
    totalAzkar: Int
): Int {
    if (totalAzkar <= 0) return 0
    return firstVisibleItemIndex.coerceIn(1, totalAzkar)
}

/**
 * Computes the exact LazyColumn index to land on when jumping to the NEXT Zikr card.
 * Item 0 is the CategoryHeroBanner; Zikr cards occupy indices 1..totalAzkar.
 */
internal fun computeNextZikrLazyIndex(
    firstVisibleItemIndex: Int,
    totalAzkar: Int
): Int {
    if (totalAzkar <= 0) return 0
    return (firstVisibleItemIndex + 1).coerceIn(1, totalAzkar)
}

/**
 * Computes the exact LazyColumn index to land on when jumping to the PREVIOUS Zikr card.
 * If the reader is scrolled meaningfully down into the current Zikr card, the first tap
 * cleanly snaps back to the start of that Zikr card before stepping to the previous card.
 */
internal fun computePreviousZikrLazyIndex(
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    totalAzkar: Int,
    topThresholdPx: Int = 72
): Int {
    if (totalAzkar <= 0) return 0
    val clampedCurrent = firstVisibleItemIndex.coerceIn(1, totalAzkar)
    return if (firstVisibleItemIndex >= 1 && firstVisibleItemScrollOffset > topThresholdPx) {
        clampedCurrent
    } else {
        (clampedCurrent - 1).coerceAtLeast(1)
    }
}

/** Pure magnetic edge-snap decision helper (true = Right edge, false = Left edge). */
internal fun computeRailSnapRight(centerX: Float, containerWidth: Float): Boolean {
    if (containerWidth <= 0f) return true
    return centerX >= containerWidth / 2f
}

/** Pure clamped vertical anchor ratio so the draggable rail never clips under top/bottom bars. */
internal fun clampRailVerticalFraction(fraction: Float): Float = fraction.coerceIn(0.14f, 0.84f)

/**
 * Sleek vertical draggable frosted-glass Azkar auto-scroll & exact Zikr-to-Zikr jump rail.
 * - Starts docked on the RIGHT edge; freely draggable vertically AND horizontally to snap
 *   magnetically to either edge, saving its preferred spot.
 * - Keeps the bottom of every Zikr card 100% clear with zero overlapping buttons.
 * - Expands vertically into Play/Pause, Prev Zikr, Index + Speed drawer trigger, Next Zikr,
 *   and Collapse controls — all with ≥48.dp touch targets.
 */
@Composable
fun AzkarDraggableVerticalRail(
    isExpanded: Boolean,
    isSpeedRowVisible: Boolean,
    isAutoScrolling: Boolean,
    selectedSpeed: AzkarScrollSpeed,
    currentZikrIndex: Int,
    totalAzkar: Int,
    canJumpPrevious: Boolean,
    canJumpNext: Boolean,
    dockedOnRight: Boolean,
    verticalFraction: Float,
    onPositionChanged: (onRight: Boolean, verticalFraction: Float) -> Unit,
    onExpandChange: (Boolean) -> Unit,
    onToggleSpeedRow: () -> Unit,
    onToggleAutoScroll: () -> Unit,
    onSelectSpeed: (AzkarScrollSpeed) -> Unit,
    onJumpPrevious: () -> Unit,
    onJumpNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (totalAzkar <= 0) return

    val colors = MaterialTheme.colorScheme
    val isDark = colors.surface.luminance() < 0.5f
    val activeFont = LocalAppFontFamily.current
    val numericFont = LocalNumericFontFamily.current
    val density = LocalDensity.current

    val glassTop = if (isDark) {
        colors.surfaceContainerHigh.copy(alpha = 0.90f)
    } else {
        colors.surface.copy(alpha = 0.90f)
    }
    val glassBottom = if (isDark) {
        colors.surfaceContainerLow.copy(alpha = 0.95f)
    } else {
        colors.surfaceContainer.copy(alpha = 0.95f)
    }
    val goldBorder = colors.secondary.copy(alpha = if (isDark) 0.58f else 0.54f)
    val glassBrush = Brush.verticalGradient(listOf(glassTop, glassBottom))

    val pulseTransition = rememberInfiniteTransition(label = "rail_active_pulse")
    val activePulse by pulseTransition.animateFloat(
        initialValue = 0.80f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rail_pulse_alpha"
    )

    val readingProgress by animateFloatAsState(
        targetValue = (currentZikrIndex.toFloat() / totalAzkar.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "rail_reading_progress"
    )

    // Physical LTR coordinates make Left/Right magnetic edge dragging intuitive on RTL locales too.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val containerW = with(density) { maxWidth.toPx() }
            val containerH = with(density) { maxHeight.toPx() }
            val edgeMarginPx = with(density) { 8.dp.toPx() }
            val topSafePx = with(density) { 86.dp.toPx() }
            val bottomSafePx = with(density) { 28.dp.toPx() }

            var measuredW by remember { mutableFloatStateOf(with(density) { 58.dp.toPx() }) }
            var measuredH by remember { mutableFloatStateOf(with(density) { 124.dp.toPx() }) }
            var isDragging by remember { mutableStateOf(false) }
            var dragX by remember { mutableFloatStateOf(0f) }
            var dragY by remember { mutableFloatStateOf(0f) }

            val targetX = if (dockedOnRight) {
                (containerW - measuredW - edgeMarginPx).coerceAtLeast(edgeMarginPx)
            } else {
                edgeMarginPx
            }
            val usableH = (containerH - topSafePx - bottomSafePx - measuredH).coerceAtLeast(0f)
            val targetY = topSafePx + usableH * clampRailVerticalFraction(verticalFraction)

            val animX by animateFloatAsState(
                targetValue = if (isDragging) dragX else targetX,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f),
                label = "rail_snap_x"
            )
            val animY by animateFloatAsState(
                targetValue = if (isDragging) dragY else targetY,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                label = "rail_snap_y"
            )

            val activeX = if (isDragging) dragX else animX
            val activeY = if (isDragging) dragY else animY

            val dragModifier = Modifier.pointerInput(containerW, containerH, measuredW, measuredH, dockedOnRight, verticalFraction) {
                detectDragGestures(
                    onDragStart = {
                        isDragging = true
                        dragX = targetX
                        dragY = targetY
                    },
                    onDragCancel = {
                        isDragging = false
                    },
                    onDragEnd = {
                        val centerX = dragX + measuredW / 2f
                        val snapRight = computeRailSnapRight(centerX, containerW)
                        val availH = (containerH - topSafePx - bottomSafePx - measuredH).coerceAtLeast(1f)
                        val newFrac = clampRailVerticalFraction((dragY - topSafePx) / availH)
                        isDragging = false
                        onPositionChanged(snapRight, newFrac)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragX = (dragX + dragAmount.x).coerceIn(edgeMarginPx, (containerW - measuredW - edgeMarginPx).coerceAtLeast(edgeMarginPx))
                        dragY = (dragY + dragAmount.y).coerceIn(topSafePx, (containerH - bottomSafePx - measuredH).coerceAtLeast(topSafePx))
                    }
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .offset { IntOffset(activeX.roundToInt(), activeY.roundToInt()) }
                    .onSizeChanged { sz ->
                        measuredW = sz.width.toFloat()
                        measuredH = sz.height.toFloat()
                    }
            ) {
                // Collapsible Speed Drawer pops INWARD (left of rail when docked right)
                if (dockedOnRight) {
                    SpeedDrawerColumn(
                        visible = isExpanded && isSpeedRowVisible,
                        selectedSpeed = selectedSpeed,
                        isDark = isDark,
                        glassBrush = glassBrush,
                        goldBorder = goldBorder,
                        activeFont = activeFont,
                        numericFont = numericFont,
                        onSelectSpeed = onSelectSpeed
                    )
                }

                // Main Vertical Dock Rail (Collapsed or Expanded)
                AnimatedContent(
                    targetState = isExpanded,
                    transitionSpec = {
                        (fadeIn(tween(190)) + scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f)))
                            .togetherWith(fadeOut(tween(130)) + scaleOut(targetScale = 0.88f, animationSpec = tween(140)))
                    },
                    label = "azkar_vertical_rail_morph"
                ) { expanded ->
                    if (!expanded) {
                        // Compact vertical edge tab (draggable + tap to expand)
                        Surface(
                            onClick = { onExpandChange(true) },
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Transparent,
                            shadowElevation = if (isDark) 12.dp else 8.dp,
                            border = BorderStroke(
                                width = if (isAutoScrolling) 1.6.dp else 1.2.dp,
                                color = if (isAutoScrolling) colors.secondary.copy(alpha = activePulse) else goldBorder
                            ),
                            modifier = Modifier
                                .width(50.dp)
                                .then(dragModifier)
                                .spotlightTarget(SpotlightTargetId.AZKAR_RAIL)
                                .testTag("azkar_scroll_collapsed_btn")
                                .semantics {
                                    contentDescription = if (isAutoScrolling) {
                                        "شريط التحكم يعمل بسرعة ${selectedSpeed.multiplierLabel}، اضغط للفتح أو اسحب لتغيير المكان"
                                    } else {
                                        "فتح شريط التحكم الطولي بالأذكار أو سحبه لليمين أو اليسار"
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(
                                        brush = if (isAutoScrolling) {
                                            Brush.verticalGradient(
                                                listOf(
                                                    colors.secondary.copy(alpha = 0.94f),
                                                    colors.secondary.copy(alpha = 0.84f)
                                                )
                                            )
                                        } else {
                                            glassBrush
                                        }
                                    )
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragHandle,
                                    contentDescription = null,
                                    tint = if (isAutoScrolling) colors.onSecondary.copy(alpha = 0.65f) else colors.secondary.copy(alpha = 0.65f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Icon(
                                    imageVector = if (isAutoScrolling) Icons.Rounded.Pause else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isAutoScrolling) colors.onSecondary else colors.secondary,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer { alpha = if (isAutoScrolling) activePulse else 1f }
                                )
                                Text(
                                    text = if (isAutoScrolling) selectedSpeed.multiplierLabel else "تحكّم",
                                    fontFamily = if (isAutoScrolling) numericFont else activeFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (isAutoScrolling) 11.5.sp else 12.sp,
                                    color = if (isAutoScrolling) colors.onSecondary else colors.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = "$currentZikrIndex/$totalAzkar",
                                    fontFamily = numericFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = if (isAutoScrolling) colors.onSecondary.copy(alpha = 0.88f) else colors.secondary,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        // Expanded Sleek Vertical Frosted Glass Rail
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = Color.Transparent,
                            shadowElevation = if (isDark) 14.dp else 10.dp,
                            border = BorderStroke(1.25.dp, goldBorder),
                            modifier = Modifier
                                .width(58.dp)
                                .spotlightTarget(SpotlightTargetId.AZKAR_RAIL)
                                .testTag("azkar_scroll_capsule")
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(glassBrush)
                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                // Drag grip handle at top (drag up/down or left/right to re-dock!)
                                Box(
                                    modifier = Modifier
                                        .size(width = 48.dp, height = 28.dp)
                                        .then(dragModifier)
                                        .testTag("azkar_rail_drag_handle")
                                        .semantics { contentDescription = "اسحب لتحريك الشريط أعلى أو أسفل أو نقله لليمين واليسار" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = null,
                                        tint = colors.secondary.copy(alpha = 0.72f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                // Collapse button
                                IconButton(
                                    onClick = { onExpandChange(false) },
                                    modifier = Modifier.testTag("azkar_scroll_collapse_btn")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(colors.onSurface.copy(alpha = if (isDark) 0.08f else 0.05f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.UnfoldLess,
                                            contentDescription = "طي الشريط الجانبي",
                                            tint = colors.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                // Prominent Play / Pause button
                                Surface(
                                    onClick = onToggleAutoScroll,
                                    shape = CircleShape,
                                    color = if (isAutoScrolling) colors.secondary else colors.secondaryContainer.copy(alpha = 0.92f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isAutoScrolling) colors.onSecondary.copy(alpha = 0.35f) else colors.secondary.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("azkar_scroll_play_pause_btn")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isAutoScrolling) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isAutoScrolling) "إيقاف التمرير التلقائي" else "تشغيل التمرير التلقائي",
                                            tint = if (isAutoScrolling) colors.onSecondary else colors.onSecondaryContainer,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .graphicsLayer { alpha = if (isAutoScrolling) activePulse else 1f }
                                        )
                                    }
                                }

                                // Jump to Previous Zikr
                                IconButton(
                                    onClick = onJumpPrevious,
                                    enabled = canJumpPrevious,
                                    modifier = Modifier
                                        .testTag("azkar_jump_prev_btn")
                                        .alpha(if (canJumpPrevious) 1f else 0.35f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(colors.onSurface.copy(alpha = if (isDark) 0.10f else 0.06f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowUp,
                                            contentDescription = "القفز للذكر السابق",
                                            tint = colors.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                // Index + Speed drawer trigger pill
                                Surface(
                                    onClick = onToggleSpeedRow,
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSpeedRowVisible) {
                                        colors.secondary.copy(alpha = if (isDark) 0.24f else 0.18f)
                                    } else {
                                        colors.onSurface.copy(alpha = if (isDark) 0.08f else 0.05f)
                                    },
                                    border = BorderStroke(
                                        0.9.dp,
                                        if (isSpeedRowVisible) colors.secondary.copy(alpha = 0.72f) else colors.outlineVariant.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("azkar_speed_toggle_btn")
                                        .semantics {
                                            contentDescription = "الذكر $currentZikrIndex من $totalAzkar، السرعة ${selectedSpeed.multiplierLabel}، اضغط لتغيير السرعة"
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "$currentZikrIndex",
                                            fontFamily = numericFont,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            color = colors.onSurface,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(22.dp)
                                                .height(1.dp)
                                                .background(colors.secondary.copy(alpha = 0.55f))
                                        )
                                        Text(
                                            text = "$totalAzkar",
                                            fontFamily = numericFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                            color = colors.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Speed,
                                                contentDescription = null,
                                                tint = colors.secondary,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Text(
                                                text = selectedSpeed.multiplierLabel,
                                                fontFamily = numericFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                color = colors.secondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                // Jump to Next Zikr
                                IconButton(
                                    onClick = onJumpNext,
                                    enabled = canJumpNext,
                                    modifier = Modifier
                                        .testTag("azkar_jump_next_btn")
                                        .alpha(if (canJumpNext) 1f else 0.35f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(colors.onSurface.copy(alpha = if (isDark) 0.10f else 0.06f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "القفز للذكر التالي",
                                            tint = colors.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                // Subtle horizontal progress bar tucked neatly at rail base
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .width(34.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(colors.onSurface.copy(alpha = 0.10f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width((34f * readingProgress).dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(colors.secondary)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    }
                }

                // Collapsible Speed Drawer pops INWARD (right of rail when docked left)
                if (!dockedOnRight) {
                    SpeedDrawerColumn(
                        visible = isExpanded && isSpeedRowVisible,
                        selectedSpeed = selectedSpeed,
                        isDark = isDark,
                        glassBrush = glassBrush,
                        goldBorder = goldBorder,
                        activeFont = activeFont,
                        numericFont = numericFont,
                        onSelectSpeed = onSelectSpeed
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedDrawerColumn(
    visible: Boolean,
    selectedSpeed: AzkarScrollSpeed,
    isDark: Boolean,
    glassBrush: Brush,
    goldBorder: Color,
    activeFont: androidx.compose.ui.text.font.FontFamily,
    numericFont: androidx.compose.ui.text.font.FontFamily,
    onSelectSpeed: (AzkarScrollSpeed) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + expandHorizontally(),
        exit = fadeOut(tween(140)) + shrinkHorizontally()
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            shadowElevation = if (isDark) 10.dp else 6.dp,
            border = BorderStroke(1.dp, goldBorder),
            modifier = Modifier.testTag("azkar_speed_drawer")
        ) {
            Column(
                modifier = Modifier
                    .background(glassBrush)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AzkarScrollSpeed.entries.forEach { preset ->
                    val isSelected = preset == selectedSpeed
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .width(66.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) colors.secondary
                                else colors.onSurface.copy(alpha = if (isDark) 0.08f else 0.05f)
                            )
                            .testTag("azkar_speed_${preset.name.lowercase()}")
                            .clickable(role = Role.Button) { onSelectSpeed(preset) }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            Text(
                                text = preset.multiplierLabel,
                                fontFamily = numericFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = if (isSelected) colors.onSecondary else colors.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = preset.labelAr,
                                fontFamily = activeFont,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.5.sp,
                                color = if (isSelected) colors.onSecondary.copy(alpha = 0.90f) else colors.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
