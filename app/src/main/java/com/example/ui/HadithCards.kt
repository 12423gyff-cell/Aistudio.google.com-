package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BushraFontFamily
import com.example.ui.theme.HadithFontFamily
import com.example.ui.theme.MILAN_SALT_FEATURE_SETTINGS

/**
 * Extracts a concise narrator / collection tag (e.g. "الترمذي", "متفق عليه", "مسلم")
 * from the full Hadith source citation to display in the badge above the counter button.
 */
fun extractShortNarratorBadge(sourceText: String?, grading: String?): String? {
    val src = sourceText?.trim().orEmpty()
    if (src.isEmpty() && grading.isNullOrBlank()) return null

    return when {
        src.contains("متفق عليه") || (src.contains("البخاري") && src.contains("مسلم")) -> "متفق عليه"
        src.contains("البخاري") -> "البخاري"
        src.contains("مسلم") -> "مسلم"
        src.contains("الترمذي") -> "الترمذي"
        src.contains("أبو داود") || src.contains("أبي داود") -> "أبو داود"
        src.contains("النسائي") -> "النسائي"
        src.contains("ابن ماجه") || src.contains("ابن ماجة") -> "ابن ماجه"
        src.contains("أحمد") -> "أحمد"
        src.contains("الحاكم") -> "الحاكم"
        src.contains("الدارمي") -> "الدارمي"
        src.contains("ابن حبان") -> "ابن حبان"
        src.contains("ابن السني") -> "ابن السني"
        src.contains("الطبراني") -> "الطبراني"
        src.contains("البيهقي") -> "البيهقي"
        src.contains("مالك") || src.contains("الموطأ") -> "الموطأ"
        !grading.isNullOrBlank() -> grading.trim()
        else -> null
    }
}

/**
 * Draws a precision vector double-line Islamic manuscript frame with inward-curved corner
 * flourishes that NEVER stretches or distorts regardless of how tall the Hadith text is.
 */
private fun DrawScope.drawOrnateIslamicHadithFrame(isDark: Boolean) {
    val bgFill = if (isDark) Color(0xFF141C25) else Color(0xFFF6F1E6)
    val outerGold = if (isDark) Color(0xFFC8AA6E) else Color(0xFFB89B62)
    val innerGold = if (isDark) Color(0x99C8AA6E) else Color(0x99B89B62)

    val outerInset = 1.5.dp.toPx()
    val outerRadius = 18.dp.toPx()

    // 1. Background fill
    drawRoundRect(
        color = bgFill,
        topLeft = Offset(outerInset, outerInset),
        size = Size(size.width - outerInset * 2f, size.height - outerInset * 2f),
        cornerRadius = CornerRadius(outerRadius, outerRadius)
    )

    // 2. Outer golden rounded frame
    drawRoundRect(
        color = outerGold,
        topLeft = Offset(outerInset, outerInset),
        size = Size(size.width - outerInset * 2f, size.height - outerInset * 2f),
        cornerRadius = CornerRadius(outerRadius, outerRadius),
        style = Stroke(width = 1.8.dp.toPx())
    )

    // 3. Inner golden manuscript frame with concave quarter-circle corner notches
    val inset = 7.dp.toPx()
    val notchR = 11.dp.toPx()
    val left = inset
    val top = inset
    val right = size.width - inset
    val bottom = size.height - inset

    if (right - left > notchR * 3f && bottom - top > notchR * 3f) {
        val innerPath = Path().apply {
            moveTo(left + notchR, top)
            lineTo(right - notchR, top)
            arcTo(
                rect = Rect(right - notchR, top - notchR, right + notchR, top + notchR),
                startAngleDegrees = 180f,
                sweepAngleDegrees = -90f,
                forceMoveTo = false
            )
            lineTo(right, bottom - notchR)
            arcTo(
                rect = Rect(right - notchR, bottom - notchR, right + notchR, bottom + notchR),
                startAngleDegrees = 270f,
                sweepAngleDegrees = -90f,
                forceMoveTo = false
            )
            lineTo(left + notchR, bottom)
            arcTo(
                rect = Rect(left - notchR, bottom - notchR, left + notchR, bottom + notchR),
                startAngleDegrees = 0f,
                sweepAngleDegrees = -90f,
                forceMoveTo = false
            )
            lineTo(left, top + notchR)
            arcTo(
                rect = Rect(left - notchR, top - notchR, left + notchR, top + notchR),
                startAngleDegrees = 90f,
                sweepAngleDegrees = -90f,
                forceMoveTo = false
            )
            close()
        }
        drawPath(
            path = innerPath,
            color = innerGold,
            style = Stroke(width = 1.1.dp.toPx())
        )
    }
}

/**
 * Renders the introductory Hadith narrative / preamble above the core Dhikr/Dua
 * inside a non-distorting ornate Islamic frame with generous safe margins.
 * Adapts automatically: short preambles are flanked by rosettes; longer preambles
 * receive full horizontal width with a centered golden rosette accent above.
 */
@Composable
fun HadithPreambleCard(
    preamble: String,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val goldColor = if (isDark) Color(0xFFD6BA7B) else Color(0xFF7A5C2E)
    val cleanPreamble = preamble.trim()
    val isLongPreamble = cleanPreamble.length > 42

    val preambleStyle = MaterialTheme.typography.bodyMedium.copy(
        fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
        fontWeight = FontWeight.Bold,
        fontSize = 17.5.sp,
        lineHeight = 30.sp,
        color = goldColor,
        textAlign = TextAlign.Center,
        fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
    )

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawOrnateIslamicHadithFrame(isDark = isDark)
        }

        if (isLongPreamble) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(1.dp)
                            .background(goldColor.copy(alpha = 0.45f))
                    )
                    Image(
                        painter = painterResource(id = R.drawable.ic_hadith_ornament),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(1.dp)
                            .background(goldColor.copy(alpha = 0.45f))
                    )
                }
                Text(
                    text = cleanPreamble,
                    style = preambleStyle,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_hadith_ornament),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = cleanPreamble,
                    style = preambleStyle,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(horizontal = 2.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Image(
                    painter = painterResource(id = R.drawable.ic_hadith_ornament),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Renders the Hadith narrative / context box inside a precision vector double-line Islamic frame
 * that never stretches or clips long Hadiths (such as Istikharah) at the corners or top/bottom borders.
 */
@Composable
fun HadithContextCard(
    contextText: String,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val headerGold = if (isDark) Color(0xFFD6BA7B) else Color(0xFF7A5C2E)
    val bodyColor = if (isDark) Color(0xFFF7F4EE) else Color(0xFF141414)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawOrnateIslamicHadithFrame(isDark = isDark)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Header row with golden Islamic rosettes on both sides
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_hadith_ornament),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "نَصُّ الْحَدِيثِ الشَّرِيفِ وَسِيَاقُ الرِّوَايَةِ",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 23.sp,
                        color = headerGold,
                        textAlign = TextAlign.Center,
                        fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
                    ),
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Image(
                    painter = painterResource(id = R.drawable.ic_hadith_ornament),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Hadith / narrative body text with generous safe padding away from all 4 corners
            Text(
                text = contextText.trim(),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    lineHeight = 33.sp,
                    textAlign = TextAlign.Center,
                    color = bodyColor,
                    fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

/**
 * Renders the Hadith Takhrīj (source citation) and authentication badge (صحيح / متفق عليه / حسن).
 * Uses real TextMeasurer metrics inside BoxWithConstraints so the citation NEVER gets squeezed
 * into a narrow vertical word-per-line column beside a wide grading pill.
 */
@Composable
fun HadithSourceCard(
    sourceText: String,
    grading: String? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val containerBg = if (isDark) Color(0xFF1A222D).copy(alpha = 0.78f) else Color(0xFFF3ECE0).copy(alpha = 0.84f)
    val borderColor = if (isDark) Color(0xFFC5A870).copy(alpha = 0.45f) else Color(0xFFC9B386).copy(alpha = 0.65f)
    val sourceTextColor = if (isDark) Color(0xFFF2EFE9) else Color(0xFF1A1A1A)
    val gradingTextColor = if (isDark) Color(0xFFD6BA7B) else Color(0xFF7A5C2E)
    val gradingPillBg = if (isDark) Color(0xFF282B29).copy(alpha = 0.88f) else Color(0xFFEBE1CD).copy(alpha = 0.92f)
    val gradingPillBorder = if (isDark) Color(0xFFC5A870).copy(alpha = 0.68f) else Color(0xFFB5965B).copy(alpha = 0.72f)
    val dividerTint = if (isDark) Color(0xFFC5A870).copy(alpha = 0.22f) else Color(0xFFB5965B).copy(alpha = 0.28f)

    val cleanSource = sourceText.trim().replace(Regex("\\s+"), " ")
    val cleanGrading = grading?.trim().orEmpty()

    val sourceStyle = MaterialTheme.typography.bodyMedium.copy(
        fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
        fontSize = 14.5.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Bold,
        color = sourceTextColor,
        fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
    )
    val gradingStyle = MaterialTheme.typography.labelMedium.copy(
        fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = gradingTextColor,
        textAlign = TextAlign.Center,
        fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
    )

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerBg)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        val innerWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val bookAndGapPx = with(density) { (24.dp + 10.dp).toPx() }
        val pillPaddingAndGapPx = with(density) { (28.dp + 12.dp).toPx() }
        val minComfortableSourcePx = with(density) { 165.dp.toPx() }

        val useSingleRow = if (cleanGrading.isEmpty()) {
            true
        } else {
            val gradingNaturalPx = textMeasurer.measure(
                text = cleanGrading,
                style = gradingStyle,
                maxLines = 1
            ).size.width.toFloat() + pillPaddingAndGapPx

            val availableForSourcePx = innerWidthPx - bookAndGapPx - gradingNaturalPx

            if (availableForSourcePx < minComfortableSourcePx ||
                availableForSourcePx < innerWidthPx * 0.54f ||
                gradingNaturalPx > innerWidthPx * 0.42f
            ) {
                false
            } else {
                val measuredSource = textMeasurer.measure(
                    text = cleanSource,
                    style = sourceStyle,
                    constraints = Constraints(maxWidth = availableForSourcePx.toInt().coerceAtLeast(1))
                )
                measuredSource.lineCount <= 2
            }
        }

        if (useSingleRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_open_book),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = cleanSource,
                        style = sourceStyle,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (cleanGrading.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        color = gradingPillBg,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, gradingPillBorder)
                    ) {
                        Text(
                            text = cleanGrading,
                            style = gradingStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        } else {
            // Smart 2-row reflow: full-width source text on top, gold-bordered grading pill cleanly below
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_open_book),
                        contentDescription = null,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(24.dp)
                    )
                    Text(
                        text = cleanSource,
                        style = sourceStyle,
                        modifier = Modifier.weight(1f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(dividerTint)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = gradingPillBg,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, gradingPillBorder)
                    ) {
                        Text(
                            text = cleanGrading,
                            style = gradingStyle,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

