package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.Locale

internal val IosAmberAccent = Color(0xFFFF9F0A)
internal val IosGreenActive = Color(0xFF30D158)
internal val IosRedDestructive = Color(0xFFFF453A)

/**
 * Pure helper converting 12-hour drum wheel state into 24-hour clock [0..23].
 */
fun to24Hour(hour12: Int, isPm: Boolean): Int {
    val clamped = hour12.coerceIn(1, 12)
    return when {
        !isPm && clamped == 12 -> 0
        !isPm -> clamped
        isPm && clamped == 12 -> 12
        else -> clamped + 12
    }
}

/**
 * Pure helper converting 24-hour [0..23] into (hour12 [1..12], isPm).
 */
fun from24Hour(hour24: Int): Pair<Int, Boolean> {
    val safe = ((hour24 % 24) + 24) % 24
    val isPm = safe >= 12
    val h12 = if (safe % 12 == 0) 12 else safe % 12
    return h12 to isPm
}

/**
 * Authentic iPhone Clock pill switch with spring sliding thumb & Apple green active state.
 */
@Composable
fun IosPillSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val trackColor by animateColorAsState(
        targetValue = if (checked) IosGreenActive else if (isDark) Color(0xFF39393D) else Color(0xFFD1D1D6),
        label = "ios_switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 21.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "ios_switch_thumb"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .size(width = 51.dp, height = 31.dp)
                .clip(CircleShape)
                .background(trackColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onCheckedChange(!checked) }
                .padding(vertical = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(27.dp)
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

/**
 * Iconic iPhone Clock 3-drum snapping wheel time picker (Hour | Minute | AM/PM).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IosWheelTimePicker(
    hour24: Int,
    minute: Int,
    onTimeChanged: (hour24: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cardBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF6F5F0)
    val bandColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE7E3D8)
    val primaryText = if (isDark) Color.White else Color(0xFF1A1A1A)

    val (initH12, initPm) = remember(hour24) { from24Hour(hour24) }
    var currentHour12 by remember { mutableIntStateOf(initH12) }
    var currentMinute by remember { mutableIntStateOf(minute.coerceIn(0, 59)) }
    var currentIsPm by remember { mutableStateOf(initPm) }

    LaunchedEffect(currentHour12, currentMinute, currentIsPm) {
        onTimeChanged(to24Hour(currentHour12, currentIsPm), currentMinute)
    }

    val hours = remember { (1..12).toList() }
    val minutes = remember { (0..59).toList() }
    val periods = remember { listOf("ص", "م") }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        border = BorderStroke(1.dp, IosAmberAccent.copy(alpha = if (isDark) 0.25f else 0.32f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            // Central iOS selection pill band
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bandColor)
                    .border(0.8.dp, IosAmberAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            )

            // Force LTR order for standard digital clock reading (Hour : Minute  AM/PM)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    WheelColumn(
                        items = hours,
                        initialIndex = (currentHour12 - 1).coerceIn(0, 11),
                        labelProvider = { String.format(Locale.US, "%02d", it) },
                        onSelected = { currentHour12 = it },
                        primaryText = primaryText,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = ":",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = IosAmberAccent,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )

                    WheelColumn(
                        items = minutes,
                        initialIndex = currentMinute.coerceIn(0, 59),
                        labelProvider = { String.format(Locale.US, "%02d", it) },
                        onSelected = { currentMinute = it },
                        primaryText = primaryText,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    WheelColumn(
                        items = periods,
                        initialIndex = if (currentIsPm) 1 else 0,
                        labelProvider = { if (it == "ص") "صباحاً" else "مساءً" },
                        onSelected = { currentIsPm = (it == "م") },
                        primaryText = IosAmberAccent,
                        fontSizeSp = 19,
                        modifier = Modifier.weight(1.1f)
                    )
                }
            }

            // Top & bottom subtle glass fade masks
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(Brush.verticalGradient(listOf(cardBg, cardBg.copy(alpha = 0f))))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(Brush.verticalGradient(listOf(cardBg.copy(alpha = 0f), cardBg)))
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun <T> WheelColumn(
    items: List<T>,
    initialIndex: Int,
    labelProvider: (T) -> String,
    onSelected: (T) -> Unit,
    primaryText: Color,
    fontSizeSp: Int = 26,
    modifier: Modifier = Modifier
) {
    val itemHeight = 44.dp
    // One blank spacer above & below so every item can align cleanly into the central slot
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex.coerceIn(0, items.lastIndex))
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val centerItemIndex by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            val closest = layout.visibleItemsInfo.minByOrNull { info ->
                kotlin.math.abs((info.offset + info.size / 2) - viewportCenter)
            }
            // Account for the top padding spacer item (index 0)
            ((closest?.index ?: (initialIndex + 1)) - 1).coerceIn(0, items.lastIndex)
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { centerItemIndex }
            .distinctUntilChanged()
            .map { items[it] }
            .collect { onSelected(it) }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        modifier = modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "pad_top") { Spacer(modifier = Modifier.height(66.dp)) }
        items(count = items.size, key = { "wheel_$it" }) { idx ->
            val isCentered = idx == centerItemIndex
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelProvider(items[idx]),
                    fontSize = if (isCentered) fontSizeSp.sp else (fontSizeSp - 6).sp,
                    fontWeight = if (isCentered) FontWeight.Bold else FontWeight.Normal,
                    color = if (isCentered) primaryText else primaryText.copy(alpha = 0.35f),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
        item(key = "pad_bottom") { Spacer(modifier = Modifier.height(66.dp)) }
    }
}
