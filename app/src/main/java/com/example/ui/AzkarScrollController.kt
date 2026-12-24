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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppFontFamily
import com.example.ui.theme.LocalNumericFontFamily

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

/**
 * Luxurious frosted-glass floating auto-scroll & exact Zikr-to-Zikr jump control capsule.
 * Adapts seamlessly to Light and Dark Material 3 themes, keeps 48.dp touch targets on every
 * control, uses Lateef/active font for Arabic labels and Arsenica exclusively for numerals,
 * and reveals a collapsible 5-speed drawer directly above the capsule when toggled.
 */
@Composable
fun AzkarSmartScrollBar(
    isExpanded: Boolean,
    isSpeedRowVisible: Boolean,
    isAutoScrolling: Boolean,
    selectedSpeed: AzkarScrollSpeed,
    currentZikrIndex: Int,
    totalAzkar: Int,
    canJumpPrevious: Boolean,
    canJumpNext: Boolean,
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

    val glassTop = if (isDark) {
        colors.surfaceContainerHigh.copy(alpha = 0.88f)
    } else {
        colors.surface.copy(alpha = 0.88f)
    }
    val glassBottom = if (isDark) {
        colors.surfaceContainerLow.copy(alpha = 0.94f)
    } else {
        colors.surfaceContainer.copy(alpha = 0.94f)
    }
    val goldBorder = colors.secondary.copy(alpha = if (isDark) 0.58f else 0.52f)
    val glassBrush = Brush.verticalGradient(listOf(glassTop, glassBottom))

    // Subtle breathing glow ring on the active Play/Pause control while auto-scrolling
    val pulseTransition = rememberInfiniteTransition(label = "scroll_active_pulse")
    val activePulse by pulseTransition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scroll_pulse_alpha"
    )

    val readingProgress by animateFloatAsState(
        targetValue = (currentZikrIndex.toFloat() / totalAzkar.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "zikr_reading_progress"
    )

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 4.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedContent(
            targetState = isExpanded,
            transitionSpec = {
                (fadeIn(tween(210)) + scaleIn(initialScale = 0.86f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f)))
                    .togetherWith(fadeOut(tween(150)) + scaleOut(targetScale = 0.86f, animationSpec = tween(160)))
            },
            label = "azkar_smart_scroll_morph"
        ) { expanded ->
            if (!expanded) {
                // Collapsed floating glass medallion showing active speed & position or calm prompt
                Surface(
                    onClick = { onExpandChange(true) },
                    shape = RoundedCornerShape(30.dp),
                    color = Color.Transparent,
                    shadowElevation = if (isDark) 12.dp else 8.dp,
                    border = BorderStroke(
                        width = if (isAutoScrolling) 1.6.dp else 1.2.dp,
                        color = if (isAutoScrolling) {
                            colors.secondary.copy(alpha = activePulse)
                        } else {
                            goldBorder
                        }
                    ),
                    modifier = Modifier
                        .testTag("azkar_scroll_collapsed_btn")
                        .semantics {
                            contentDescription = if (isAutoScrolling) {
                                "التحكم في حركة الأذكار يعمل بسرعة ${selectedSpeed.multiplierLabel}"
                            } else {
                                "فتح شريط التحكم في حركة وقفزات الأذكار"
                            }
                        }
                ) {
                    Box(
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
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isAutoScrolling) Icons.Rounded.Pause else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (isAutoScrolling) colors.onSecondary else colors.secondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer {
                                        alpha = if (isAutoScrolling) activePulse else 1f
                                    }
                            )
                            if (isAutoScrolling) {
                                Text(
                                    text = selectedSpeed.multiplierLabel,
                                    fontFamily = numericFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = colors.onSecondary
                                )
                                Text(
                                    text = "$currentZikrIndex / $totalAzkar",
                                    fontFamily = numericFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = colors.onSecondary.copy(alpha = 0.86f)
                                )
                            } else {
                                Text(
                                    text = "تحكّم",
                                    fontFamily = activeFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "$currentZikrIndex/$totalAzkar",
                                    fontFamily = numericFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = colors.secondary
                                )
                            }
                        }
                    }
                }
            } else {
                // Expanded Smart Capsule + Collapsible Speed Drawer above it
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .widthIn(max = 396.dp)
                        .padding(horizontal = 8.dp)
                ) {
                    // 1. Collapsible 5-Speed Selector Drawer
                    AnimatedVisibility(
                        visible = isSpeedRowVisible,
                        enter = fadeIn(tween(180)) + expandVertically(expandFrom = Alignment.Bottom) + slideInVertically { it / 2 },
                        exit = fadeOut(tween(140)) + shrinkVertically(shrinkTowards = Alignment.Bottom) + slideOutVertically { it / 2 }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Transparent,
                            shadowElevation = if (isDark) 10.dp else 6.dp,
                            border = BorderStroke(1.dp, goldBorder),
                            modifier = Modifier.testTag("azkar_speed_drawer")
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(glassBrush)
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AzkarScrollSpeed.entries.forEach { preset ->
                                    val isSelected = preset == selectedSpeed
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(
                                                if (isSelected) {
                                                    colors.secondary
                                                } else {
                                                    colors.onSurface.copy(alpha = if (isDark) 0.08f else 0.05f)
                                                }
                                            )
                                            .testTag("azkar_speed_${preset.name.lowercase()}")
                                            .clickable(role = Role.Button) { onSelectSpeed(preset) }
                                            .padding(horizontal = 7.dp, vertical = 6.dp),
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
                                                color = if (isSelected) {
                                                    colors.onSecondary.copy(alpha = 0.90f)
                                                } else {
                                                    colors.onSurfaceVariant
                                                },
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Main Smart Glass Capsule (Play/Pause, Exact Next/Prev Jump, Index + Speed Toggle, Collapse)
                    Surface(
                        shape = RoundedCornerShape(30.dp),
                        color = Color.Transparent,
                        shadowElevation = if (isDark) 14.dp else 10.dp,
                        border = BorderStroke(1.25.dp, goldBorder),
                        modifier = Modifier
                            .wrapContentWidth()
                            .testTag("azkar_scroll_capsule")
                    ) {
                        Column(
                            modifier = Modifier.background(glassBrush)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                // Play / Pause prominent circular/pill gold button
                                Surface(
                                    onClick = onToggleAutoScroll,
                                    shape = CircleShape,
                                    color = if (isAutoScrolling) colors.secondary else colors.secondaryContainer.copy(alpha = 0.9f),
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
                                                .graphicsLayer {
                                                    alpha = if (isAutoScrolling) activePulse else 1f
                                                }
                                        )
                                    }
                                }

                                // Jump to Next Zikr card (skips counter & hadith precisely)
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

                                // Center Smart Pill: Current Zikr Index (Arsenica) + Speed Toggle Drawer Trigger
                                Surface(
                                    onClick = onToggleSpeedRow,
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isSpeedRowVisible) {
                                        colors.secondary.copy(alpha = if (isDark) 0.24f else 0.18f)
                                    } else {
                                        colors.onSurface.copy(alpha = if (isDark) 0.08f else 0.05f)
                                    },
                                    border = BorderStroke(
                                        0.9.dp,
                                        if (isSpeedRowVisible) colors.secondary.copy(alpha = 0.7f) else colors.outlineVariant.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("azkar_speed_toggle_btn")
                                        .semantics {
                                            contentDescription = "الذكر $currentZikrIndex من $totalAzkar، السرعة ${selectedSpeed.multiplierLabel}، اضغط لتغيير السرعة"
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = "$currentZikrIndex / $totalAzkar",
                                            fontFamily = numericFont,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            color = colors.onSurface,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Speed,
                                                contentDescription = null,
                                                tint = colors.secondary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = selectedSpeed.multiplierLabel,
                                                fontFamily = numericFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = colors.secondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                // Jump to Previous Zikr card (snaps to top of current card first if mid-card)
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

                                // Collapse back to compact floating medallion
                                IconButton(
                                    onClick = { onExpandChange(false) },
                                    modifier = Modifier.testTag("azkar_scroll_collapse_btn")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(colors.onSurface.copy(alpha = if (isDark) 0.08f else 0.04f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.UnfoldLess,
                                            contentDescription = "طي شريط التحكم",
                                            tint = colors.secondary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }

                            // Thin golden progress hairline showing progress through the category
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(colors.onSurface.copy(alpha = 0.08f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(readingProgress)
                                        .height(2.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    colors.secondary.copy(alpha = 0.65f),
                                                    colors.secondary
                                                )
                                            )
                                        )
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                        }
                    }
                }
            }
        }
    }
}
