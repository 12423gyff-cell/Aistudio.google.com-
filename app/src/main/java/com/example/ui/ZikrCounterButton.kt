package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalNumericFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private enum class CounterVisualStage {
    RESTING_PILL,      // Step 1: 0 taps ("٣٣ / ٣٣" pill with ornate side flourishes)
    FIRST_TAP_FRAME,   // Step 2: 1 tap on multi-count (rounded-square frame with ripples & flourishes)
    CIRCULAR_DIAL,     // Steps 3-7: Circular progress dial with clockwise arrow-tipped golden arc
    COMPLETED_SEAL     // Step 8: Dark emerald green medallion with golden glow & octagonal seal check
}

/**
 * 8-step luxury Islamic tap counter button matching the user's reference design:
 *  1) Resting wide pill showing remaining/target ("٣٣ / ٣٣") with ornate golden side flourishes
 *  2) First-tap rounded-square ornate frame with radiating ripple rings
 *  3-7) Circular metallic dial with clockwise golden arrow-tipped progress arc & tap ripples
 *  8) Dark emerald green completed medallion with golden radial halo & ornate octagonal seal checkmark
 */
@Composable
fun OrnateZikrCounterButton(
    zikrId: Int,
    currentCount: Int,
    targetCount: Int,
    isDark: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTarget = targetCount.coerceAtLeast(1)
    val clampedCurrent = currentCount.coerceIn(0, safeTarget)
    val isCompleted = clampedCurrent >= safeTarget
    val remaining = (safeTarget - clampedCurrent).coerceAtLeast(0)
    val isLastTap = !isCompleted && remaining == 1 && safeTarget > 1

    val stage = when {
        isCompleted -> CounterVisualStage.COMPLETED_SEAL
        clampedCurrent == 0 -> CounterVisualStage.RESTING_PILL
        clampedCurrent == 1 && safeTarget > 2 -> CounterVisualStage.FIRST_TAP_FRAME
        else -> CounterVisualStage.CIRCULAR_DIAL
    }

    // Smooth morphing dimensions between pill -> rounded-square -> circle
    val targetWidth = when (stage) {
        CounterVisualStage.RESTING_PILL -> 166.dp
        CounterVisualStage.FIRST_TAP_FRAME -> 118.dp
        CounterVisualStage.CIRCULAR_DIAL -> 108.dp
        CounterVisualStage.COMPLETED_SEAL -> 110.dp
    }
    val targetHeight = when (stage) {
        CounterVisualStage.RESTING_PILL -> 72.dp
        CounterVisualStage.FIRST_TAP_FRAME -> 92.dp
        CounterVisualStage.CIRCULAR_DIAL -> 108.dp
        CounterVisualStage.COMPLETED_SEAL -> 110.dp
    }
    val targetCorner = when (stage) {
        CounterVisualStage.RESTING_PILL -> 36.dp
        CounterVisualStage.FIRST_TAP_FRAME -> 32.dp
        CounterVisualStage.CIRCULAR_DIAL -> 54.dp
        CounterVisualStage.COMPLETED_SEAL -> 55.dp
    }

    val morphWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "counter_morph_w"
    )
    val morphHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "counter_morph_h"
    )
    val morphCorner by animateDpAsState(
        targetValue = targetCorner,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "counter_morph_r"
    )

    val progressTarget = computeCounterProgress(clampedCurrent, safeTarget)
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "counter_arc_progress"
    )

    // Tap pulse ripple + tactile micro-bounce on every count change
    val tapRipple = remember { Animatable(0f) }
    val tapScale = remember { Animatable(1f) }
    LaunchedEffect(clampedCurrent) {
        if (clampedCurrent > 0) {
            tapScale.snapTo(0.92f)
            tapScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 520f)
            )
        }
    }
    LaunchedEffect(clampedCurrent) {
        if (clampedCurrent > 0 && !isCompleted) {
            tapRipple.snapTo(0f)
            tapRipple.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
            )
        }
    }

    // Subtle ambient pulse for Step 7 (last remaining tap) & Step 8 (completed golden glow)
    val infiniteTransition = rememberInfiniteTransition(label = "counter_ambient")
    val ambientPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counter_ambient_pulse"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "counter_glow_pulse"
    )

    // Harmonized dual-theme luxury metallic palette:
    //  • Dark Mode: smoky obsidian slate ceramic & luminous brushed gold (matches dark cards seamlessly)
    //  • Light Mode: warm ivory parchment ceramic & antique brushed gold (matches light cards seamlessly)
    val goldDeep = if (isDark) Color(0xFF9C762B) else Color(0xFF936D24)
    val goldMid = if (isDark) Color(0xFFD5B15E) else Color(0xFFC9A14B)
    val goldBright = if (isDark) Color(0xFFF6DE94) else Color(0xFFF3D98C)
    val goldSpec = if (isDark) Color(0xFFFFF2C4) else Color(0xFFFFF4CC)
    val outerFaceTop = if (isDark) Color(0xFF232E3B) else Color(0xFFFFFDF8)
    val outerFaceBottom = if (isDark) Color(0xFF101720) else Color(0xFFECE3D0)
    val innerPlateTop = if (isDark) Color(0xFF2B3746) else Color(0xFFFFFFFF)
    val innerPlateBottom = if (isDark) Color(0xFF17202B) else Color(0xFFF3ECDD)
    val trackColor = if (isDark) Color(0xFF0A1017) else Color(0xFFE1D7C0)
    val numberColor = if (isDark) Color(0xFFF6DF9E) else Color(0xFF7D5A20)
    val plateHighlightColor = if (isDark) Color(0xFF5D7085).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.72f)
    val flourishColor = if (isDark) goldBright.copy(alpha = 0.88f) else goldDeep.copy(alpha = 0.88f)
    val emeraldLight = Color(0xFF177B59)
    val emeraldMid = Color(0xFF0B4E37)
    val emeraldDark = Color(0xFF032218)

    val a11yDescription = if (isCompleted) {
        "تم إتمام الذكر"
    } else {
        "عداد الذكر، المتبقي ${convertToArabicNumerals("$remaining")} من ${convertToArabicNumerals("$safeTarget")}"
    }

    val outerCanvasWidth = morphWidth + 46.dp
    val outerCanvasHeight = morphHeight + 44.dp

    Box(
        modifier = modifier
            .width(outerCanvasWidth)
            .height(outerCanvasHeight)
            .semantics { contentDescription = a11yDescription },
        contentAlignment = Alignment.Center
    ) {
        // Layer 1: Background Glow, Radiating Ripples, Metallic Bevel Frame, Flourishes, Arrow Arc & Emerald Seal
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = tapScale.value
                    scaleY = tapScale.value
                }
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val btnW = morphWidth.toPx()
            val btnH = morphHeight.toPx()
            val left = cx - btnW / 2f
            val top = cy - btnH / 2f
            val cr = morphCorner.toPx().coerceAtMost(min(btnW, btnH) / 2f)

            val goldBrush = Brush.linearGradient(
                colors = listOf(goldBright, goldMid, goldDeep, goldMid, goldBright),
                start = Offset(left, top),
                end = Offset(left + btnW, top + btnH)
            )

            // Soft golden halo around completed emerald medallion (Step 8),
            // plus a delicate warm elevation rim in Dark mode so the ivory-gold jewel lifts gracefully.
            if (stage == CounterVisualStage.COMPLETED_SEAL) {
                val glowRadius = (min(btnW, btnH) * 0.78f) * glowPulse
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            goldBright.copy(alpha = if (isDark) 0.62f else 0.68f),
                            goldMid.copy(alpha = if (isDark) 0.28f else 0.30f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(cx, cy)
                )
            } else if (isDark) {
                val auraPad = 7.dp.toPx()
                drawRoundRect(
                    color = goldMid.copy(alpha = 0.14f),
                    topLeft = Offset(left - auraPad, top - auraPad),
                    size = Size(btnW + auraPad * 2f, btnH + auraPad * 2f),
                    cornerRadius = CornerRadius(cr + auraPad, cr + auraPad)
                )
            }

            // Radiating Ripple Rings for Step 2 (first tap), active tap feedback, and Step 7 (last tap)
            if (stage == CounterVisualStage.FIRST_TAP_FRAME || (stage == CounterVisualStage.CIRCULAR_DIAL && tapRipple.value in 0.01f..0.99f)) {
                val rProg = if (stage == CounterVisualStage.FIRST_TAP_FRAME && tapRipple.value >= 0.99f) 0.55f else tapRipple.value
                for (i in 0..1) {
                    val spread = (6.dp.toPx() + i * 8.dp.toPx()) + rProg * 10.dp.toPx()
                    val alpha = ((if (stage == CounterVisualStage.FIRST_TAP_FRAME) 0.44f else 0.58f) * (1f - rProg * 0.65f) - i * 0.14f).coerceIn(0f, 0.58f)
                    if (alpha > 0.02f) {
                        drawRoundRect(
                            color = goldMid.copy(alpha = alpha),
                            topLeft = Offset(left - spread, top - spread),
                            size = Size(btnW + spread * 2f, btnH + spread * 2f),
                            cornerRadius = CornerRadius(cr + spread, cr + spread),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }
                }
            }
            if (isLastTap && stage == CounterVisualStage.CIRCULAR_DIAL) {
                for (i in 0..1) {
                    val phase = (ambientPulse + i * 0.5f) % 1f
                    val spread = 5.dp.toPx() + phase * 18.dp.toPx()
                    val alpha = (1f - phase) * 0.52f
                    drawCircle(
                        color = goldBright.copy(alpha = alpha),
                        radius = (btnW / 2f) + spread,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
            }

            // Dual-layer soft ground shadow beneath button frame for tactile depth
            drawRoundRect(
                color = Color.Black.copy(alpha = if (isDark) 0.52f else 0.16f),
                topLeft = Offset(left + 0.5.dp.toPx(), top + 4.5.dp.toPx()),
                size = Size(btnW, btnH),
                cornerRadius = CornerRadius(cr, cr)
            )
            drawRoundRect(
                color = goldDeep.copy(alpha = if (isDark) 0.16f else 0.12f),
                topLeft = Offset(left, top + 2.dp.toPx()),
                size = Size(btnW, btnH),
                cornerRadius = CornerRadius(cr, cr)
            )

            if (stage == CounterVisualStage.COMPLETED_SEAL) {
                val radius = min(btnW, btnH) / 2f

                // Outer metallic gold ring
                drawCircle(
                    brush = goldBrush,
                    radius = radius,
                    center = Offset(cx, cy)
                )

                // Outer dark emerald bevel groove
                drawCircle(
                    color = emeraldDark,
                    radius = radius - 3.dp.toPx(),
                    center = Offset(cx, cy)
                )

                // Second thin bright gold ring
                drawCircle(
                    brush = goldBrush,
                    radius = radius - 5.2.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx())
                )

                // Deep emerald green glossy medallion body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(emeraldLight, emeraldMid, emeraldDark),
                        center = Offset(cx - radius * 0.22f, cy - radius * 0.28f),
                        radius = radius * 1.15f
                    ),
                    radius = radius - 7.5.dp.toPx(),
                    center = Offset(cx, cy)
                )

                // Subtle top inner glass crescent highlight
                drawArc(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
                        startY = cy - radius,
                        endY = cy
                    ),
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - radius + 11.dp.toPx(), cy - radius + 11.dp.toPx()),
                    size = Size((radius - 11.dp.toPx()) * 2f, (radius - 11.dp.toPx()) * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Ornate octagonal double-layered golden seal emblem + crisp checkmark
                drawOrnateGoldSealWithCheck(
                    center = Offset(cx, cy),
                    sealRadius = radius * 0.56f,
                    goldBright = goldBright,
                    goldMid = goldMid,
                    goldDeep = goldDeep,
                    emeraldDark = emeraldDark,
                    emeraldLight = emeraldLight
                )
            } else {
                // Steps 1..7: Double metallic gold rim + specular highlight + beveled warm ivory body
                drawRoundRect(
                    brush = goldBrush,
                    topLeft = Offset(left, top),
                    size = Size(btnW, btnH),
                    cornerRadius = CornerRadius(cr, cr)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(goldSpec.copy(alpha = 0.78f), goldDeep.copy(alpha = 0.36f)),
                        startY = top,
                        endY = top + btnH
                    ),
                    topLeft = Offset(left + 0.8.dp.toPx(), top + 0.8.dp.toPx()),
                    size = Size(btnW - 1.6.dp.toPx(), btnH - 1.6.dp.toPx()),
                    cornerRadius = CornerRadius((cr - 0.8.dp.toPx()).coerceAtLeast(0f), (cr - 0.8.dp.toPx()).coerceAtLeast(0f)),
                    style = Stroke(width = 0.9.dp.toPx())
                )

                val bodyInset = 3.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(outerFaceTop, outerFaceBottom),
                        startY = top,
                        endY = top + btnH
                    ),
                    topLeft = Offset(left + bodyInset, top + bodyInset),
                    size = Size(btnW - bodyInset * 2f, btnH - bodyInset * 2f),
                    cornerRadius = CornerRadius((cr - bodyInset).coerceAtLeast(0f), (cr - bodyInset).coerceAtLeast(0f))
                )

                // Delicate inner golden pinstripe border
                val pinInset = 5.6.dp.toPx()
                drawRoundRect(
                    color = goldMid.copy(alpha = 0.68f),
                    topLeft = Offset(left + pinInset, top + pinInset),
                    size = Size(btnW - pinInset * 2f, btnH - pinInset * 2f),
                    cornerRadius = CornerRadius((cr - pinInset).coerceAtLeast(0f), (cr - pinInset).coerceAtLeast(0f)),
                    style = Stroke(width = 1.dp.toPx())
                )

                when (stage) {
                    CounterVisualStage.RESTING_PILL,
                    CounterVisualStage.FIRST_TAP_FRAME -> {
                        // Symmetrical ornate golden scrollwork flourishes inside left & right wings
                        val wingPad = 13.5.dp.toPx()
                        val wingHeight = btnH * 0.64f
                        drawSideScrollFlourish(
                            anchorX = left + wingPad,
                            centerY = cy,
                            halfHeight = wingHeight / 2f,
                            flipRight = false,
                            color = flourishColor
                        )
                        drawSideScrollFlourish(
                            anchorX = left + btnW - wingPad,
                            centerY = cy,
                            halfHeight = wingHeight / 2f,
                            flipRight = true,
                            color = flourishColor
                        )

                        // Raised center porcelain plate for crisp numeral legibility
                        val plateW = if (stage == CounterVisualStage.RESTING_PILL) btnW - 56.dp.toPx() else btnW - 44.dp.toPx()
                        val plateH = if (stage == CounterVisualStage.RESTING_PILL) btnH - 21.dp.toPx() else btnH - 25.dp.toPx()
                        val plateLeft = cx - plateW / 2f
                        val plateTop = cy - plateH / 2f
                        val plateR = plateH / 2f

                        drawRoundRect(
                            color = goldDeep.copy(alpha = 0.14f),
                            topLeft = Offset(plateLeft, plateTop + 2.2.dp.toPx()),
                            size = Size(plateW, plateH),
                            cornerRadius = CornerRadius(plateR, plateR)
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(innerPlateTop, innerPlateBottom),
                                startY = plateTop,
                                endY = plateTop + plateH
                            ),
                            topLeft = Offset(plateLeft, plateTop),
                            size = Size(plateW, plateH),
                            cornerRadius = CornerRadius(plateR, plateR)
                        )
                        drawRoundRect(
                            color = goldMid.copy(alpha = 0.42f),
                            topLeft = Offset(plateLeft, plateTop),
                            size = Size(plateW, plateH),
                            cornerRadius = CornerRadius(plateR, plateR),
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawRoundRect(
                            color = plateHighlightColor,
                            topLeft = Offset(plateLeft + 1.dp.toPx(), plateTop + 1.dp.toPx()),
                            size = Size(plateW - 2.dp.toPx(), plateH - 2.dp.toPx()),
                            cornerRadius = CornerRadius((plateR - 1.dp.toPx()).coerceAtLeast(0f), (plateR - 1.dp.toPx()).coerceAtLeast(0f)),
                            style = Stroke(width = 0.8.dp.toPx())
                        )
                    }

                    CounterVisualStage.CIRCULAR_DIAL -> {
                        val dialRadius = (min(btnW, btnH) / 2f) - 11.dp.toPx()
                        val arcStroke = 7.4.dp.toPx()
                        val arcTopLeft = Offset(cx - dialRadius, cy - dialRadius)
                        val arcSize = Size(dialRadius * 2f, dialRadius * 2f)

                        // Recessed warm track groove circle with hairline outer border
                        drawCircle(
                            color = trackColor,
                            radius = dialRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = arcStroke + 1.6.dp.toPx())
                        )
                        drawCircle(
                            color = goldDeep.copy(alpha = 0.16f),
                            radius = dialRadius + arcStroke * 0.55f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 0.7.dp.toPx())
                        )

                        // Inner raised circular porcelain medallion plate
                        val innerRadius = dialRadius - arcStroke * 0.90f
                        drawCircle(
                            color = goldDeep.copy(alpha = 0.16f),
                            radius = innerRadius,
                            center = Offset(cx, cy + 2.2.dp.toPx())
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(innerPlateTop, innerPlateBottom),
                                center = Offset(cx - innerRadius * 0.25f, cy - innerRadius * 0.30f),
                                radius = innerRadius * 1.25f
                            ),
                            radius = innerRadius,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = goldMid.copy(alpha = 0.36f),
                            radius = innerRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawCircle(
                            color = plateHighlightColor,
                            radius = innerRadius - 1.2.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 0.75.dp.toPx())
                        )

                        // 3D Beveled Golden Clockwise Progress Arc with Arrowhead Tip!
                        val sweep = (animatedProgress * 360f).coerceIn(0f, 360f)
                        if (sweep > 1.5f) {
                            // Subtle dark rim shadow under arc
                            drawArc(
                                color = goldDeep.copy(alpha = 0.55f),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(arcTopLeft.x, arcTopLeft.y + 1.2.dp.toPx()),
                                size = arcSize,
                                style = Stroke(width = arcStroke + 1.dp.toPx(), cap = StrokeCap.Butt)
                            )

                            // Main embossed metallic gold arc
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(goldMid, goldBright, goldMid, goldDeep, goldMid),
                                    center = Offset(cx, cy)
                                ),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = arcStroke, cap = StrokeCap.Butt)
                            )

                            // Crisp thin specular highlight line along center of gold arc
                            drawArc(
                                color = goldBright.copy(alpha = 0.72f),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Butt)
                            )

                            // Sharp golden clockwise arrowhead at leading edge of the arc
                            if (sweep < 355f) {
                                val endAngleDeg = -90f + sweep
                                val endRad = Math.toRadians(endAngleDeg.toDouble())
                                val tipCenter = Offset(
                                    x = cx + (dialRadius * cos(endRad)).toFloat(),
                                    y = cy + (dialRadius * sin(endRad)).toFloat()
                                )
                                val arrowLen = 9.5.dp.toPx()
                                val arrowHalfW = 7.2.dp.toPx()
                                rotate(degrees = endAngleDeg + 90f, pivot = tipCenter) {
                                    val arrowPath = Path().apply {
                                        moveTo(tipCenter.x + arrowLen, tipCenter.y)
                                        lineTo(tipCenter.x - 1.5.dp.toPx(), tipCenter.y - arrowHalfW)
                                        lineTo(tipCenter.x + 1.dp.toPx(), tipCenter.y)
                                        lineTo(tipCenter.x - 1.5.dp.toPx(), tipCenter.y + arrowHalfW)
                                        close()
                                    }
                                    drawPath(
                                        path = arrowPath,
                                        color = goldDeep
                                    )
                                    drawPath(
                                        path = arrowPath,
                                        brush = Brush.linearGradient(
                                            colors = listOf(goldBright, goldMid),
                                            start = Offset(tipCenter.x, tipCenter.y - arrowHalfW),
                                            end = Offset(tipCenter.x, tipCenter.y + arrowHalfW)
                                        )
                                    )
                                    drawPath(
                                        path = arrowPath,
                                        color = goldDeep.copy(alpha = 0.7f),
                                        style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round)
                                    )
                                }
                            }
                        }
                    }

                    CounterVisualStage.COMPLETED_SEAL -> Unit
                }
            }
        }

        // Layer 2: Interactive Hit Surface + Animated Arabic Numeral Label (Step 8 check is rendered in Canvas)
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .width(morphWidth)
                .height(morphHeight)
                .clip(RoundedCornerShape(morphCorner))
                .testTag("zikr_counter_$zikrId")
                .clickable(
                    enabled = !isCompleted,
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = goldMid),
                    onClick = onTap
                ),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = Triple(stage, remaining, safeTarget),
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(tween(200), initialScale = 0.85f)) togetherWith
                        (fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 1.08f))
                },
                label = "counter_digit_transition"
            ) { (curStage, curRemaining, curTarget) ->
                when (curStage) {
                    CounterVisualStage.COMPLETED_SEAL -> {
                        // Rendered sharply inside the ornate octagonal golden seal on Canvas
                        Box(modifier = Modifier.size(1.dp))
                    }
                    CounterVisualStage.RESTING_PILL -> {
                        val restText = "${convertToArabicNumerals("$curTarget")} / ${convertToArabicNumerals("$curTarget")}"
                        Text(
                            text = restText,
                            fontFamily = LocalNumericFontFamily.current,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 23.sp,
                            letterSpacing = 0.4.sp,
                            color = numberColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                    CounterVisualStage.FIRST_TAP_FRAME,
                    CounterVisualStage.CIRCULAR_DIAL -> {
                        val digitSize = when {
                            curRemaining >= 100 -> 26.sp
                            curRemaining >= 10 -> 32.sp
                            else -> 37.sp
                        }
                        Text(
                            text = convertToArabicNumerals("$curRemaining"),
                            fontFamily = LocalNumericFontFamily.current,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = digitSize,
                            color = numberColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Draws a symmetrical golden Islamic scrollwork flourish on the left or right wing of Steps 1 & 2.
 */
private fun DrawScope.drawSideScrollFlourish(
    anchorX: Float,
    centerY: Float,
    halfHeight: Float,
    flipRight: Boolean,
    color: Color
) {
    val dir = if (flipRight) -1f else 1f
    val w = halfHeight * 0.52f

    // Central tiny diamond tip
    val tipPath = Path().apply {
        moveTo(anchorX + dir * (w * 0.25f), centerY - 2.2.dp.toPx())
        lineTo(anchorX + dir * (w * 0.65f), centerY)
        lineTo(anchorX + dir * (w * 0.25f), centerY + 2.2.dp.toPx())
        lineTo(anchorX - dir * (w * 0.10f), centerY)
        close()
    }
    drawPath(tipPath, color = color)

    // Upper & lower mirrored arabesque scrolls
    for (sign in listOf(-1f, 1f)) {
        val scrollPath = Path().apply {
            moveTo(anchorX - dir * 1.dp.toPx(), centerY + sign * (halfHeight * 0.20f))
            cubicTo(
                anchorX + dir * (w * 0.95f), centerY + sign * (halfHeight * 0.14f),
                anchorX + dir * (w * 1.05f), centerY + sign * (halfHeight * 0.78f),
                anchorX + dir * (w * 0.22f), centerY + sign * (halfHeight * 0.88f)
            )
            cubicTo(
                anchorX - dir * (w * 0.25f), centerY + sign * (halfHeight * 0.92f),
                anchorX - dir * (w * 0.22f), centerY + sign * (halfHeight * 0.48f),
                anchorX + dir * (w * 0.25f), centerY + sign * (halfHeight * 0.52f)
            )
        }
        drawPath(
            path = scrollPath,
            color = color,
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Small outer accent dot
        drawCircle(
            color = color,
            radius = 1.4.dp.toPx(),
            center = Offset(anchorX + dir * (w * 0.58f), centerY + sign * (halfHeight * 0.55f))
        )
    }
}

/**
 * Draws the ornate 12-point octagonal golden completion seal with dark emerald interior
 * and embossed golden checkmark (matching Step 8 of the user's reference guide).
 */
private fun DrawScope.drawOrnateGoldSealWithCheck(
    center: Offset,
    sealRadius: Float,
    goldBright: Color,
    goldMid: Color,
    goldDeep: Color,
    emeraldDark: Color,
    emeraldLight: Color
) {
    // 1. Star-scalloped golden outer seal (12 soft points)
    val points = 12
    val outerStar = Path().apply {
        for (i in 0 until points * 2) {
            val angle = (i * PI / points) - PI / 2.0
            val r = if (i % 2 == 0) sealRadius * 1.08f else sealRadius * 0.90f
            val px = center.x + (r * cos(angle)).toFloat()
            val py = center.y + (r * sin(angle)).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(
        path = outerStar,
        color = goldDeep.copy(alpha = 0.65f),
        style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
    )
    drawPath(
        path = outerStar,
        brush = Brush.linearGradient(
            colors = listOf(goldBright, goldMid, goldDeep, goldBright),
            start = Offset(center.x - sealRadius, center.y - sealRadius),
            end = Offset(center.x + sealRadius, center.y + sealRadius)
        )
    )

    // 2. Engraved dark ring separating outer scalloped edge from inner seal core
    val midR = sealRadius * 0.78f
    drawCircle(
        color = goldDeep.copy(alpha = 0.85f),
        radius = midR,
        center = center,
        style = Stroke(width = 1.6.dp.toPx())
    )
    drawCircle(
        color = goldBright.copy(alpha = 0.85f),
        radius = midR - 2.dp.toPx(),
        center = center,
        style = Stroke(width = 1.dp.toPx())
    )

    // 3. Tiny embossed pearl beads around the seal rim
    val beadR = 1.15.dp.toPx()
    for (i in 0 until 16) {
        val angle = i * (2.0 * PI / 16.0)
        val bx = center.x + ((midR + 3.2.dp.toPx()) * cos(angle)).toFloat()
        val by = center.y + ((midR + 3.2.dp.toPx()) * sin(angle)).toFloat()
        drawCircle(color = goldBright, radius = beadR, center = Offset(bx, by))
    }

    // 4. Inner deep emerald core circle
    val coreR = sealRadius * 0.62f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(emeraldLight, emeraldDark),
            center = Offset(center.x - coreR * 0.2f, center.y - coreR * 0.25f),
            radius = coreR * 1.25f
        ),
        radius = coreR,
        center = center
    )
    drawCircle(
        color = goldMid,
        radius = coreR,
        center = center,
        style = Stroke(width = 1.4.dp.toPx())
    )

    // 5. Bold embossed golden checkmark (✓)
    val checkPath = Path().apply {
        moveTo(center.x - coreR * 0.42f, center.y + coreR * 0.02f)
        lineTo(center.x - coreR * 0.10f, center.y + coreR * 0.34f)
        lineTo(center.x + coreR * 0.46f, center.y - coreR * 0.28f)
    }
    // Check shadow for depth
    drawPath(
        path = checkPath,
        color = Color.Black.copy(alpha = 0.45f),
        style = Stroke(width = 4.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Bright gold foreground check
    drawPath(
        path = checkPath,
        brush = Brush.linearGradient(
            colors = listOf(goldBright, goldMid),
            start = Offset(center.x - coreR * 0.4f, center.y - coreR * 0.3f),
            end = Offset(center.x + coreR * 0.4f, center.y + coreR * 0.3f)
        ),
        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
