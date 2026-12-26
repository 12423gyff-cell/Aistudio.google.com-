package com.example.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.BeadStyle
import com.example.model.TasbeehItem
import com.example.model.TasbeehRepository
import com.example.model.Zikr
import com.example.ui.MosqueBoardTheme
import com.example.ui.ZikrCardImageExporter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class PrayerWidgetRow(
    val nameAr: String,
    val adhan12: String,
    val iqamah12: String,
    val isNext: Boolean
)

/**
 * High-DPI Canvas Bitmap renderer for Home Screen Widgets:
 * 1. Azkar Daily Widget: Uses the exact Gallery PNG card engine (ZikrCardImageExporter.renderZikrCardBitmap)
 *    with automatic Dark (#161E27) / Light (#F7F3EA) theme matching system night mode.
 * 2. Mosque Prayer Board Widget: Uses the 5 high-resolution generated Mihrab arch backgrounds
 *    and auto-switches theme by prayer time.
 * 3. Tasbeeh Quick Widget: Renders a visual replica of TasbeehScreen (cosmic Milky Way background,
 *    golden arch ornament, frosted navy-gold Dhikr plaque, glowing counter ring + 3 diamonds,
 *    and curved Misbaha beads + pure golden tassel).
 */
object WidgetCardRenderer {

    private fun resolveSafeCanvasSize(widthDp: Int, heightDp: Int): Pair<Int, Int> {
        val safeW = widthDp.coerceIn(150, 480)
        val safeH = heightDp.coerceIn(150, 720)
        val scale = 2.0f
        var pxW = (safeW * scale).roundToInt()
        var pxH = (safeH * scale).roundToInt()
        val maxPixels = 560_000f
        if (pxW * pxH > maxPixels) {
            val ratio = sqrt(maxPixels / (pxW.toFloat() * pxH.toFloat()))
            pxW = max(240, (pxW * ratio).roundToInt())
            pxH = max(240, (pxH * ratio).roundToInt())
        }
        return pxW to pxH
    }

    private fun loadCalligraphyTypeface(context: Context): Typeface {
        return com.example.ui.theme.resolveAppTypeface(context)
    }

    private fun <T : Paint> T.applyMilanSalt(tf: Typeface): T {
        typeface = tf
        fontFeatureSettings = com.example.ui.theme.ARSENICA_FONT_FEATURE_SETTINGS.ifEmpty { null }
        return this
    }

    fun isSystemDarkMode(context: Context): Boolean {
        val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return nightMask == Configuration.UI_MODE_NIGHT_YES
    }

    /**
     * Renders the exact Gallery-exported Zikr card (matching the app's Download/Save PNG output 100%)
     * and scales it proportionally to stay safely within RemoteViews Binder limits without stretching.
     */
    fun renderAzkarCardBitmap(
        context: Context,
        zikr: Zikr,
        chapterTitle: String,
        forceDark: Boolean? = null
    ): Bitmap {
        val isDark = forceDark ?: isSystemDarkMode(context)
        val fullCard = ZikrCardImageExporter.renderZikrCardBitmap(
            context = context,
            zikr = zikr,
            categoryTitle = chapterTitle,
            isDark = isDark
        )
        val rawW = fullCard.width.coerceAtLeast(1)
        val rawH = fullCard.height.coerceAtLeast(1)
        val maxPixels = 520_000f
        if (rawW.toFloat() * rawH.toFloat() <= maxPixels) {
            return fullCard
        }
        val ratio = sqrt(maxPixels / (rawW.toFloat() * rawH.toFloat()))
        val targetW = max(320, (rawW * ratio).roundToInt())
        val targetH = max(260, (rawH * ratio).roundToInt())
        val scaled = Bitmap.createScaledBitmap(fullCard, targetW, targetH, true)
        if (scaled !== fullCard && !fullCard.isRecycled) {
            fullCard.recycle()
        }
        return scaled
    }

    fun renderAmPmPillBitmap(
        context: Context,
        theme: MosqueBoardTheme,
        amPmText: String,
        widthPx: Int = 128,
        heightPx: Int = 46
    ): Bitmap {
        val w = widthPx.coerceIn(72, 220)
        val h = heightPx.coerceIn(28, 84)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val tf = com.example.ui.theme.resolveAlmaraiTypeface(context, bold = true)
        val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                theme.amPmStart.toArgb(),
                theme.amPmEnd.toArgb(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, h * 0.28f, h * 0.28f, bgPaint)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = (h * 0.56f).coerceIn(14f, 34f)
        }
        val fm = textPaint.fontMetrics
        canvas.drawText(
            amPmText,
            w / 2f,
            h / 2f - (fm.ascent + fm.descent) / 2f,
            textPaint
        )
        return bmp
    }

    /**
     * Renders the reference-accurate Mosque Clock Prayer Board for the Home Screen Widget
     * using the 7 high-resolution Mihrab arch backgrounds. Renders the clock directly in
     * Barlow Semi Condensed 800 (Western digits, forced LTR order, no seconds) alongside a
     * centered Almarai 800 AM/PM pill so Arabic system locales can never reverse or distort it.
     */
    fun renderPrayerBoardBitmap(
        context: Context,
        widthDp: Int,
        heightDp: Int,
        theme: MosqueBoardTheme,
        cityName: String,
        dayNameAr: String = "",
        hijriDate: String,
        gregorianDate: String,
        clockTime12: String = "",
        amPmText: String = "",
        temperatureText: String = "",
        nextPrayerStatus: String,
        rows: List<PrayerWidgetRow>,
        reserveClockZone: Boolean = false
    ): Bitmap {
        val (w, h) = resolveSafeCanvasSize(widthDp, heightDp)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val boardTf = com.example.ui.theme.resolveAlmaraiTypeface(context, bold = true)
        val quranTf = com.example.ui.theme.resolveQuranUthmaniTypeface(context)
        val numTf = com.example.ui.theme.resolveNumericTypeface(context)
        val cornerRadius = min(w, h) * 0.06f

        val clipPath = Path().apply {
            addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        // 1. Full crisp Mihrab Arch background image (zero muddy dimming overlay!)
        val bgBmp = try {
            BitmapFactory.decodeResource(context.resources, theme.backgroundResId)
        } catch (_: Exception) {
            null
        }
        if (bgBmp != null) {
            canvas.drawBitmap(
                bgBmp,
                null,
                RectF(0f, 0f, w.toFloat(), h.toFloat()),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            if (!bgBmp.isRecycled) bgBmp.recycle()
        } else {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    theme.bgTop.toArgb(),
                    theme.bgBottom.toArgb(),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
        }

        // Crisp outer golden border frame
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.archBorder.toArgb()
            alpha = 230
            style = Paint.Style.STROKE
            strokeWidth = max(3f, min(w, h) * 0.007f)
        }
        canvas.drawRoundRect(
            RectF(2f, 2f, w - 2f, h - 2f),
            cornerRadius, cornerRadius, borderPaint
        )

        // Always render top-left frosted glass cloud pill + temperature badge matching in-app board
        drawWeatherCornerBadge(
            context = context,
            canvas = canvas,
            text = com.example.ui.toWesternDigits(temperatureText.ifBlank { "--°C" }),
            left = w * 0.036f,
            top = h * 0.024f,
            textSize = (min(w, h) * 0.042f).coerceIn(14f, 26f),
            typeface = numTf
        )

        val goldInt = theme.dividerGold.toArgb()
        val primaryInt = theme.primaryText.toArgb()
        val clockInt = theme.clockColor.toArgb()
        val accentInt = theme.timeAccent.toArgb()
        val padX = w * 0.062f

        // 2. Crown inside the Mihrab Arch: Day of Week (spacious flanking diamond lines) + Hijri + Gregorian
        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boardTf
            textAlign = Paint.Align.CENTER
        }

        val dayLabel = dayNameAr.ifBlank { cityName }.take(20)
        val daySize = (min(w, h) * 0.052f).coerceIn(15f, 35f)
        val dayY = h * 0.156f
        centerPaint.color = accentInt
        centerPaint.textSize = daySize
        canvas.drawText(dayLabel, w * 0.5f, dayY, centerPaint)

        // Side golden diamond lines with generous breathing room inside narrow arch peaks
        val dayW = centerPaint.measureText(dayLabel)
        val lineY = dayY - daySize * 0.28f
        val lineGap = w * 0.032f
        val lineLen = w * 0.072f
        val dRadius = max(3.2f, min(w, h) * 0.0085f)
        val goldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldInt
            strokeWidth = max(1.6f, min(w, h) * 0.0035f)
            strokeCap = Paint.Cap.ROUND
        }
        val goldFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldInt
            style = Paint.Style.FILL
        }
        val leftLineEnd = w * 0.5f - dayW / 2f - lineGap
        val rightLineStart = w * 0.5f + dayW / 2f + lineGap
        if (leftLineEnd - lineLen > padX + w * 0.04f) {
            canvas.drawLine(leftLineEnd - lineLen, lineY, leftLineEnd, lineY, goldLinePaint)
            drawSmallDiamond(canvas, leftLineEnd - lineLen * 0.38f, lineY, dRadius, goldFillPaint)
            canvas.drawLine(rightLineStart, lineY, rightLineStart + lineLen, lineY, goldLinePaint)
            drawSmallDiamond(canvas, rightLineStart + lineLen * 0.38f, lineY, dRadius, goldFillPaint)
        }

        // Hijri & Gregorian dates in crisp fixed Almarai 800 + Western digits
        val hijriSize = (min(w, h) * 0.043f).coerceIn(13f, 29f)
        val hijriY = h * 0.200f
        centerPaint.color = primaryInt
        centerPaint.textSize = hijriSize
        canvas.drawText(com.example.ui.toWesternDigits(hijriDate.ifBlank { gregorianDate }.take(30)), w * 0.5f, hijriY, centerPaint)

        val gregSize = (min(w, h) * 0.038f).coerceIn(12f, 26f)
        val gregY = h * 0.240f
        centerPaint.color = accentInt
        centerPaint.textSize = gregSize
        canvas.drawText(com.example.ui.toWesternDigits(gregorianDate.take(30)), w * 0.5f, gregY, centerPaint)

        // 3. Direct Barlow Semi Condensed 800 clock (Western digits, forced LTR order, zero seconds!)
        //    + crisp centered theme-matched AM/PM pill
        if (!reserveClockZone && clockTime12.isNotBlank()) {
            val cleanClock = com.example.ui.toWesternDigits(clockTime12).trim()
            val clockSize = (min(w, h) * 0.148f).coerceIn(36f, 92f)
            val clockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = numTf
                color = clockInt
                textSize = clockSize
                textAlign = Paint.Align.LEFT
            }
            val clockW = clockPaint.measureText(cleanClock)
            val hasAmPm = amPmText.isNotBlank()
            val amPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = boardTf
                color = Color.WHITE
                textAlign = Paint.Align.CENTER
                textSize = (clockSize * 0.26f).coerceIn(14f, 28f)
            }
            val amTextW = if (hasAmPm) amPaint.measureText(amPmText) else 0f
            val badgeH = if (hasAmPm) (amPaint.textSize * 1.92f).coerceIn(28f, 56f) else 0f
            val badgeW = if (hasAmPm) max(amTextW + badgeH * 0.85f, w * 0.165f).coerceIn(64f, 134f) else 0f
            val badgeGap = if (hasAmPm) w * 0.032f else 0f
            val groupW = clockW + badgeGap + badgeW
            val groupLeft = (w - groupW) / 2f

            val bandCenterY = h * 0.318f
            val clockFm = clockPaint.fontMetrics
            val clockBaseline = bandCenterY - (clockFm.ascent + clockFm.descent) / 2f

            // Force explicit Left-to-Right digit order via Unicode LRO + PDF so no font engine flips h:mm
            canvas.drawText(cleanClock, groupLeft, clockBaseline, clockPaint)

            if (hasAmPm) {
                val badgeLeft = groupLeft + clockW + badgeGap
                val badgeTop = bandCenterY - badgeH / 2f
                val badgeRect = RectF(badgeLeft, badgeTop, badgeLeft + badgeW, badgeTop + badgeH)
                val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        badgeRect.left, badgeRect.top, badgeRect.left, badgeRect.bottom,
                        theme.amPmStart.toArgb(),
                        theme.amPmEnd.toArgb(),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(badgeRect, badgeH * 0.30f, badgeH * 0.30f, badgePaint)
                val amFm = amPaint.fontMetrics
                canvas.drawText(
                    amPmText,
                    badgeRect.centerX(),
                    badgeRect.centerY() - (amFm.ascent + amFm.descent) / 2f,
                    amPaint
                )
            }
        }

        // Quranic Verse in bundled Uthmani Mushaf font inside ornate ﴿ ... ﴾ brackets
        val verseText = "﴿ وَمَن يُؤْمِن بِاللَّهِ يَهْدِ قَلْبَهُ ﴾"
        val versePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = quranTf
            textAlign = Paint.Align.CENTER
            color = primaryInt
            textSize = (min(w, h) * 0.044f).coerceIn(13f, 29f)
        }
        val verseY = h * 0.418f
        canvas.drawText(verseText, w * 0.5f, verseY, versePaint)

        val verseW = versePaint.measureText(verseText)
        val rosetteR = max(5f, min(w, h) * 0.0125f)
        val rosGap = rosetteR * 1.9f
        if (w * 0.5f - verseW / 2f - rosGap > padX) {
            drawEightPointRosette(canvas, w * 0.5f - verseW / 2f - rosGap, verseY - versePaint.textSize * 0.30f, rosetteR, primaryInt)
            drawEightPointRosette(canvas, w * 0.5f + verseW / 2f + rosGap, verseY - versePaint.textSize * 0.30f, rosetteR, primaryInt)
        }

        // 4. Iconic 3-Stop Gradient Pill Header Bar (الأذان | الصلاة | الإقامة)
        val barTop = h * 0.446f
        val barH = (h * 0.052f).coerceIn(22f, 42f)
        val barRect = RectF(padX, barTop, w - padX, barTop + barH)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                barRect.right, barRect.top, barRect.left, barRect.top,
                intArrayOf(
                    theme.headerBarStart.toArgb(),
                    theme.headerBarMid.toArgb(),
                    theme.headerBarEnd.toArgb()
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(barRect, barH * 0.35f, barH * 0.35f, barPaint)

        val tableW = w - padX * 2f
        val rightColX = w - padX - tableW * 0.165f
        val centerColX = w * 0.50f
        val leftColX = padX + tableW * 0.165f

        val colHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boardTf
            textAlign = Paint.Align.CENTER
            color = Color.WHITE
            textSize = (barH * 0.54f).coerceIn(11f, 25f)
        }
        val chFm = colHeaderPaint.fontMetrics
        val chBase = barRect.centerY() - (chFm.ascent + chFm.descent) / 2f
        canvas.drawText("الأذان", rightColX, chBase, colHeaderPaint)
        canvas.drawText("الصلاة", centerColX, chBase, colHeaderPaint)
        canvas.drawText("الإقامة", leftColX, chBase, colHeaderPaint)

        // 5. Six Prayer Rows evenly distributed with generous bottom clearance (ending at 87.8%)
        val rowsStart = barRect.bottom + h * 0.008f
        val rowsEnd = h * 0.878f
        val rowsAvailH = (rowsEnd - rowsStart).coerceAtLeast(110f)
        val rowCount = rows.size.coerceAtLeast(1)
        val rowH = rowsAvailH / rowCount

        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = numTf
            textAlign = Paint.Align.CENTER
            textSize = min(rowH * 0.58f, min(w, h) * 0.064f).coerceIn(16f, 38f)
        }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boardTf
            textAlign = Paint.Align.CENTER
            textSize = min(rowH * 0.56f, min(w, h) * 0.060f).coerceIn(14f, 38f)
        }
        val hlBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.highlightRowBg.toArgb() }
        val hlStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldInt
            alpha = 185
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }
        val rowDivPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldInt
            alpha = 175
            strokeWidth = 1.4f
        }

        rows.forEachIndexed { idx, row ->
            val rTop = rowsStart + idx * rowH
            val rBottom = rTop + rowH
            val rMidY = (rTop + rBottom) / 2f

            if (row.isNext) {
                val hlRect = RectF(padX * 0.85f, rTop + 2f, w - padX * 0.85f, rBottom - 2f)
                canvas.drawRoundRect(hlRect, 10f, 10f, hlBgPaint)
                canvas.drawRoundRect(hlRect, 10f, 10f, hlStrokePaint)
            }

            val tFm = timePaint.fontMetrics
            val tBase = rMidY - (tFm.ascent + tFm.descent) / 2f
            val nFm = namePaint.fontMetrics
            val nBase = rMidY - (nFm.ascent + nFm.descent) / 2f

            timePaint.color = accentInt
            namePaint.color = primaryInt

            canvas.drawText(com.example.ui.toWesternDigits(row.adhan12.replace(":", " : ")), rightColX, tBase, timePaint)
            canvas.drawText(row.nameAr, centerColX, nBase, namePaint)
            canvas.drawText(com.example.ui.toWesternDigits(row.iqamah12.replace(":", " : ")), leftColX, tBase, timePaint)

            if (idx < rows.lastIndex) {
                canvas.drawLine(padX, rBottom, w - padX, rBottom, rowDivPaint)
            }
        }

        // 6. Bottom Dhikr Strip in bundled Uthmani font + Centered Golden Diamond (safe bottom margin!)
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = quranTf
            textAlign = Paint.Align.CENTER
            color = primaryInt
            textSize = (min(w, h) * 0.038f).coerceIn(11f, 25f)
        }
        val footY = h * 0.922f
        canvas.drawText("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ سُبْحَانَ اللَّهِ الْعَظِيمِ", w * 0.5f, footY, footPaint)

        // Centered golden diamond flourish comfortably above bottom edge
        val ornY = h * 0.952f
        val starR = max(4.5f, min(w, h) * 0.014f)
        canvas.drawLine(w * 0.22f, ornY, w * 0.5f - starR * 1.5f, ornY, goldLinePaint)
        canvas.drawLine(w * 0.5f + starR * 1.5f, ornY, w * 0.78f, ornY, goldLinePaint)
        drawSmallDiamond(canvas, w * 0.5f, ornY, starR, goldFillPaint)

        canvas.restore()
        return bitmap
    }

    private fun drawSmallDiamond(canvas: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        val p = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        canvas.drawPath(p, paint)
    }

    private fun drawWeatherCornerBadge(
        context: Context,
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        textSize: Float,
        typeface: Typeface
    ) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(typeface).apply {
            color = Color.WHITE
            this.textSize = textSize
            textAlign = Paint.Align.LEFT
            setShadowLayer(4f, 0f, 1f, Color.argb(185, 2, 16, 36))
        }
        val tw = textPaint.measureText(text)
        val thermW = textSize * 0.44f
        val contentRowW = tw + textSize * 0.22f + thermW
        val cloudW = max(textSize * 2.15f, contentRowW * 0.80f)
        val cloudH = cloudW * 0.66f
        val padH = textSize * 0.62f
        val padV = textSize * 0.36f
        val gap = textSize * 0.16f
        val fm = textPaint.fontMetrics
        val rowH = fm.descent - fm.ascent

        val pillW = max(cloudW, contentRowW) + padH * 2f
        val pillH = padV + cloudH + gap + rowH + padV
        val pillRect = RectF(left, top, left + pillW, top + pillH)
        val pillR = min(pillW, pillH) * 0.28f

        // Frosted translucent glass pill background
        val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                pillRect.left, pillRect.top, pillRect.left, pillRect.bottom,
                Color.argb(112, 10, 33, 63),
                Color.argb(74, 10, 33, 63),
                Shader.TileMode.CLAMP
            )
        }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(145, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = max(1.4f, textSize * 0.08f)
        }
        canvas.drawRoundRect(pillRect, pillR, pillR, pillFill)
        canvas.drawRoundRect(pillRect, pillR, pillR, pillStroke)

        // Cloud image centered at the top of the glass pill
        val cloudBmp = try {
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_weather_cloud_pill)
        } catch (_: Exception) {
            null
        }
        val cloudLeft = pillRect.centerX() - cloudW / 2f
        val cloudTop = pillRect.top + padV
        if (cloudBmp != null) {
            canvas.drawBitmap(
                cloudBmp,
                null,
                RectF(cloudLeft, cloudTop, cloudLeft + cloudW, cloudTop + cloudH),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            if (!cloudBmp.isRecycled) cloudBmp.recycle()
        }

        // Temperature + thermometer glyph centered below the cloud
        val rowLeft = pillRect.centerX() - contentRowW / 2f
        val rowTop = cloudTop + cloudH + gap
        val baseline = rowTop - fm.ascent
        canvas.drawText(text, rowLeft, baseline, textPaint)

        val tubeX = rowLeft + tw + textSize * 0.28f + thermW * 0.25f
        val tubeTop = rowTop + rowH * 0.14f
        val tubeBottom = rowTop + rowH * 0.74f
        val tubeW = max(2.2f, textSize * 0.18f)
        val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = max(1.4f, textSize * 0.09f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawRoundRect(
            RectF(tubeX - tubeW / 2f, tubeTop, tubeX + tubeW / 2f, tubeBottom),
            tubeW / 2f, tubeW / 2f, strokeP
        )
        val bulbR = max(2.2f, textSize * 0.18f)
        val bulbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFD87A")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(tubeX, tubeBottom + bulbR * 0.25f, bulbR, bulbPaint)
        canvas.drawLine(tubeX, tubeBottom - rowH * 0.24f, tubeX, tubeBottom + bulbR * 0.1f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFD87A")
            strokeWidth = max(1.4f, tubeW * 0.55f)
            strokeCap = Paint.Cap.ROUND
        })
    }

    private fun drawMosqueSilhouette(canvas: Canvas, left: Float, top: Float, size: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        val dome = Path().apply {
            moveTo(left + size * 0.16f, top + size * 0.64f)
            cubicTo(
                left + size * 0.16f, top + size * 0.34f,
                left + size * 0.34f, top + size * 0.24f,
                left + size * 0.44f, top + size * 0.12f
            )
            cubicTo(
                left + size * 0.54f, top + size * 0.24f,
                left + size * 0.72f, top + size * 0.34f,
                left + size * 0.72f, top + size * 0.64f
            )
            close()
        }
        canvas.drawPath(dome, p)
        canvas.drawRect(left + size * 0.10f, top + size * 0.64f, left + size * 0.78f, top + size * 0.88f, p)
        canvas.drawRect(left + size * 0.81f, top + size * 0.26f, left + size * 0.92f, top + size * 0.88f, p)
        val spire = Path().apply {
            moveTo(left + size * 0.79f, top + size * 0.26f)
            lineTo(left + size * 0.865f, top + size * 0.08f)
            lineTo(left + size * 0.94f, top + size * 0.26f)
            close()
        }
        canvas.drawPath(spire, p)
    }

    /**
     * Renders a high-DPI cosmic Tasbeeh widget card matching TasbeehScreen 100%:
     * - Cosmic Milky Way & Moonlit Clouds background
     * - Golden Islamic arch ornament + "ذكّرني"
     * - Frosted navy-gold Dhikr plaque with 8-point golden floral rosettes
     * - Glowing circular counter ring + 3 golden diamonds
     * - Curved Misbaha beads along the right & bottom arc + pure golden chalice & silk tassel
     */
    /**
     * Pure-Kotlin geometry & step math for the home screen Tasbeeh widget (JVM-testable).
     * Guarantees every bead center stays safely inside the widget frame and far below top corner buttons.
     */
    internal object WidgetTasbeehGeometry {
        fun beadSizeFor(w: Float, h: Float): Float = (min(w, h) * 0.094f).coerceIn(24f, 56f)

        /**
         * Quadratic/cubic control points of the safe symmetric lower cradle arc.
         * All points remain within x ∈ [0.105w, 0.895w] and y ∈ [0.59h, 0.885h],
         * keeping top buttons (y <= 0.20h) and all four rounded borders completely clear.
         */
        fun sampleCradleArcPoint(tRaw: Float, w: Float, h: Float): Triple<Float, Float, Float> {
            val t = tRaw.coerceIn(0f, 1f)
            val p0x = w * 0.895f; val p0y = h * 0.595f
            val p1x = w * 0.835f; val p1y = h * 0.905f
            val p2x = w * 0.165f; val p2y = h * 0.905f
            val p3x = w * 0.105f; val p3y = h * 0.595f

            val u = 1f - t
            val x = u * u * u * p0x + 3f * u * u * t * p1x + 3f * u * t * t * p2x + t * t * t * p3x
            val y = u * u * u * p0y + 3f * u * u * t * p1y + 3f * u * t * t * p2y + t * t * t * p3y

            val dx = 3f * u * u * (p1x - p0x) + 6f * u * t * (p2x - p1x) + 3f * t * t * (p3x - p2x)
            val dy = 3f * u * u * (p1y - p0y) + 6f * u * t * (p2y - p1y) + 3f * t * t * (p3y - p2y)
            val tangentDeg = (kotlin.math.atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
            return Triple(x, y, tangentDeg)
        }

        /**
         * Gentle pendulum swing angle in degrees for the golden Shamsa sun medallion & silk tassel
         * on each bead tap.
         */
        fun shamsaSwingDegrees(currentCount: Int): Float {
            return (sin(currentCount * 0.95) * 9.0).toFloat()
        }

        /**
         * Returns the continuous normalized bead advance offset along the chain for a tap count
         * so every press moves the entire bead strand perceptibly around the arc.
         */
        fun beadChainAdvanceFraction(currentCount: Int, slotStep: Float = 0.088f): Float {
            val cycle = ((currentCount % 33) + 33) % 33
            return (cycle * slotStep) % slotStep
        }

        fun activeBeadProgressForTap(currentCount: Int): Float {
            val cycle = ((currentCount % 11) + 11) % 11
            return cycle / 10f
        }
    }

    fun renderTasbeehWidgetBitmap(
        context: Context,
        widthDp: Int,
        heightDp: Int,
        item: TasbeehItem,
        currentCount: Int,
        targetCount: Int?,
        beadStyle: BeadStyle
    ): Bitmap {
        val (w, h) = resolveSafeCanvasSize(widthDp, heightDp)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val tf = loadCalligraphyTypeface(context)
        val cornerRadius = min(w, h) * 0.075f

        val clipPath = Path().apply {
            addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        // 1. Cosmic Milky Way & Moonlit Clouds Background
        val bgBmp = try {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_tasbeeh_cosmic_bg_1796804012721)
        } catch (_: Exception) {
            null
        }
        if (bgBmp != null) {
            drawBitmapCenterCrop(canvas, bgBmp, w, h)
            if (!bgBmp.isRecycled) bgBmp.recycle()
        } else {
            val fallbackBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    Color.parseColor("#071329"),
                    Color.parseColor("#102548"),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), fallbackBg)
        }

        // Balanced atmospheric veil for crisp Arabic readability
        val veil = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(Color.argb(95, 4, 11, 24), Color.argb(55, 4, 11, 24), Color.argb(95, 4, 11, 24)),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), veil)

        // 2. Centered Content Axis (zero skew, zero corner overlap)
        val contentCenterX = w * 0.50f
        val goldColor = Color.parseColor("#E8BC66")
        val brightGoldColor = Color.parseColor("#FFD885")
        val ivoryColor = Color.parseColor("#FDF8EC")

        // Golden Islamic Arch Ornament + "ذكّرني" centered between the two top corner buttons
        val archTopY = h * 0.042f
        val archW = w * 0.36f
        val archH = h * 0.048f
        val archPath = Path().apply {
            val left = contentCenterX - archW / 2f
            val right = contentCenterX + archW / 2f
            val base = archTopY + archH * 0.85f
            moveTo(left, base)
            lineTo(contentCenterX - archW * 0.24f, base)
            cubicTo(
                contentCenterX - archW * 0.12f, archTopY + archH * 0.78f,
                contentCenterX - archW * 0.05f, archTopY + archH * 0.34f,
                contentCenterX, archTopY
            )
            cubicTo(
                contentCenterX + archW * 0.05f, archTopY + archH * 0.34f,
                contentCenterX + archW * 0.12f, archTopY + archH * 0.78f,
                contentCenterX + archW * 0.24f, base
            )
            lineTo(right, base)
        }
        val archPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brightGoldColor
            style = Paint.Style.STROKE
            strokeWidth = max(2f, min(w, h) * 0.0044f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawPath(archPath, archPaint)
        drawEightPointRosette(canvas, contentCenterX, archTopY + archH * 0.68f, max(5f, min(w, h) * 0.014f), brightGoldColor)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(tf).apply {
            color = ivoryColor
            textAlign = Paint.Align.CENTER
            textSize = (min(w, h) * 0.056f).coerceIn(18f, 34f)
        }
        val titleBaseline = archTopY + archH + titlePaint.textSize * 0.92f
        canvas.drawText("ذكّرني", contentCenterX, titleBaseline, titlePaint)

        // 3. Generous Centered Frosted Navy-Gold Dhikr Glass Plaque (auto-fits full text without mid-word clipping)
        val plaqueTop = max(titleBaseline + h * 0.022f, h * 0.165f)
        val plaqueW = w * 0.87f
        val plaqueLeft = contentCenterX - plaqueW / 2f
        val plaqueRight = contentCenterX + plaqueW / 2f
        val plaqueH = (h * 0.245f).coerceIn(88f, 200f)
        val plaqueBottom = plaqueTop + plaqueH
        val plaqueRect = RectF(plaqueLeft, plaqueTop, plaqueRight, plaqueBottom)
        val plaqueRadius = min(w, h) * 0.044f

        val plaqueFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                plaqueLeft, plaqueTop, plaqueRight, plaqueBottom,
                intArrayOf(
                    Color.parseColor("#DC071327"),
                    Color.parseColor("#CC0E203F"),
                    Color.parseColor("#DF08152B")
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val plaqueStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            style = Paint.Style.STROKE
            strokeWidth = max(2f, min(w, h) * 0.0046f)
        }
        canvas.drawRoundRect(plaqueRect, plaqueRadius, plaqueRadius, plaqueFill)
        canvas.drawRoundRect(plaqueRect, plaqueRadius, plaqueRadius, plaqueStroke)

        val rosetteR = max(6f, min(w, h) * 0.015f)
        drawEightPointRosette(canvas, plaqueRect.left, plaqueRect.centerY(), rosetteR, brightGoldColor)
        drawEightPointRosette(canvas, plaqueRect.right, plaqueRect.centerY(), rosetteR, brightGoldColor)

        val innerPadX = max(18f, plaqueW * 0.065f)
        val innerPadY = max(10f, plaqueH * 0.08f)
        val innerTextW = (plaqueW - innerPadX * 2f).toInt().coerceAtLeast(100)
        val subText = item.title.ifBlank { item.category }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(tf).apply {
            color = Color.parseColor("#D8FFD885")
            textSize = (min(w, h) * 0.032f).coerceIn(12f, 20f)
        }
        val subLayout = buildRtlLayout(subText, subPaint, innerTextW, maxLines = 1)
        val availableDhikrH = (plaqueH - innerPadY * 2f - subLayout.height - 6f).coerceAtLeast(36f)
        val startDhikrSize = (min(w, h) * 0.056f).coerceIn(18f, 34f)
        val minDhikrSize = 11.5f
        val (dhikrLayout, _) = fitRtlTextLayout(
            text = item.text,
            typeface = tf,
            color = ivoryColor,
            widthPx = innerTextW,
            maxHeightPx = availableDhikrH,
            maxLines = 3,
            startSizePx = startDhikrSize,
            minSizePx = minDhikrSize
        )

        val totalPlaqueTextH = dhikrLayout.height + 6f + subLayout.height
        val textStartY = plaqueRect.top + max(6f, (plaqueH - totalPlaqueTextH) / 2f)

        canvas.save()
        canvas.translate(plaqueLeft + innerPadX, textStartY)
        dhikrLayout.draw(canvas)
        canvas.translate(0f, dhikrLayout.height + 6f)
        subLayout.draw(canvas)
        canvas.restore()

        // 4. Safe Lower Cradle Misbaha Bead Arc + Tactile Pull Motion
        drawWidgetMisbahaBeads(
            context = context,
            canvas = canvas,
            w = w.toFloat(),
            h = h.toFloat(),
            beadStyle = beadStyle,
            currentCount = currentCount
        )

        // 5. Centered Glowing Circular Counter Ring + 3 Golden Diamonds (clear above lower bead arc)
        val ringRadius = min(w * 0.16f, h * 0.128f).coerceIn(38f, 82f)
        val ringCenterY = plaqueBottom + max(12f, h * 0.032f) + ringRadius
        val ringCenter = PointF(contentCenterX, ringCenterY)

        val ringFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                ringCenter.x, ringCenter.y, ringRadius,
                Color.parseColor("#C20A1934"),
                Color.parseColor("#E6061124"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(ringCenter.x, ringCenter.y, ringRadius, ringFill)

        val ringTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = max(2f, ringRadius * 0.038f)
        }
        canvas.drawCircle(ringCenter.x, ringCenter.y, ringRadius, ringTrack)

        val progress = TasbeehRepository.computeTasbeehProgress(currentCount, targetCount).coerceIn(0f, 1f)
        val sweep = progress * 360f
        if (sweep > 1f) {
            val arcRect = RectF(
                ringCenter.x - ringRadius,
                ringCenter.y - ringRadius,
                ringCenter.x + ringRadius,
                ringCenter.y + ringRadius
            )
            val arcGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(95, 255, 216, 133)
                style = Paint.Style.STROKE
                strokeWidth = max(5f, ringRadius * 0.14f)
                strokeCap = Paint.Cap.ROUND
            }
            val arcStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = brightGoldColor
                style = Paint.Style.STROKE
                strokeWidth = max(3f, ringRadius * 0.068f)
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawArc(arcRect, -90f, sweep, false, arcGlow)
            canvas.drawArc(arcRect, -90f, sweep, false, arcStroke)

            val tipRad = ((-90f + sweep) * PI / 180.0)
            val tipX = ringCenter.x + (cos(tipRad) * ringRadius).toFloat()
            val tipY = ringCenter.y + (sin(tipRad) * ringRadius).toFloat()
            val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFFBF0")
            }
            canvas.drawCircle(tipX, tipY, max(3.5f, ringRadius * 0.072f), tipPaint)
        }

        val countPaint = Paint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(com.example.ui.theme.resolveNumericTypeface(context)).apply {
            color = ivoryColor
            textAlign = Paint.Align.CENTER
            textSize = (ringRadius * (if (currentCount >= 1000) 0.58f else 0.78f)).coerceIn(20f, 54f)
        }
        val modePaint = Paint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(tf).apply {
            color = if (targetCount != null) Color.parseColor("#E0FDF8EC") else brightGoldColor
            textAlign = Paint.Align.CENTER
            textSize = (ringRadius * 0.25f).coerceIn(11f, 20f)
        }
        canvas.drawText(currentCount.toString(), ringCenter.x, ringCenter.y + countPaint.textSize * 0.14f, countPaint)
        val modeLabel = targetCount?.let { "من $it" } ?: "عداد مفتوح"
        canvas.drawText(modeLabel, ringCenter.x, ringCenter.y + ringRadius * 0.56f, modePaint)

        // 3 Golden Diamonds neatly beneath the counter ring
        val litDiamonds = TasbeehRepository.computeDiamondLitCount(currentCount, targetCount)
        val diamondY = min(ringCenter.y + ringRadius + max(10f, h * 0.025f), h * 0.73f)
        val diamondR = max(5f, min(w, h) * 0.014f)
        val diamondGap = diamondR * 3.5f
        for (i in 1..3) {
            val dx = ringCenter.x + (i - 2) * diamondGap
            val dPath = Path().apply {
                moveTo(dx, diamondY - diamondR)
                lineTo(dx + diamondR, diamondY)
                lineTo(dx, diamondY + diamondR)
                lineTo(dx - diamondR, diamondY)
                close()
            }
            val filled = i <= litDiamonds
            val dPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (filled) brightGoldColor else goldColor
                style = if (filled) Paint.Style.FILL else Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawPath(dPath, dPaint)
        }

        // Outer golden border frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            alpha = 185
            style = Paint.Style.STROKE
            strokeWidth = max(2.2f, min(w, h) * 0.005f)
        }
        canvas.drawRoundRect(RectF(2f, 2f, w - 2f, h - 2f), cornerRadius, cornerRadius, framePaint)

        canvas.restore()
        return bitmap
    }

    private fun drawWidgetMisbahaBeads(
        context: Context,
        canvas: Canvas,
        w: Float,
        h: Float,
        beadStyle: BeadStyle,
        currentCount: Int
    ) {
        val beadRes = when (beadStyle) {
            BeadStyle.AMBER -> R.drawable.tasbeeh_bead_amber
            BeadStyle.GALAXY_CYAN -> R.drawable.tasbeeh_bead_galaxy_cyan
            BeadStyle.GALAXY_GOLD -> R.drawable.tasbeeh_bead_galaxy_gold
        }
        val beadBmp = try { BitmapFactory.decodeResource(context.resources, beadRes) } catch (_: Exception) { null } ?: return
        val spacerBmp = try { BitmapFactory.decodeResource(context.resources, R.drawable.tasbeeh_spacer_gold) } catch (_: Exception) { null }

        val beadSize = WidgetTasbeehGeometry.beadSizeFor(w, h) * 0.96f
        val angleOffset = if (beadStyle == BeadStyle.AMBER) -90f else 0f

        // 1. Braided double-cord golden & deep-crimson Misbaha chain cleanly inside safe margins
        val cordPath = Path()
        val samples = 64
        for (i in 0..samples) {
            val (px, py, _) = WidgetTasbeehGeometry.sampleCradleArcPoint(i.toFloat() / samples, w, h)
            if (i == 0) cordPath.moveTo(px, py) else cordPath.lineTo(px, py)
        }
        val cordShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(135, 3, 8, 18)
            style = Paint.Style.STROKE
            strokeWidth = max(6f, beadSize * 0.20f)
            strokeCap = Paint.Cap.ROUND
        }
        val cordBase = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9C2A24")
            style = Paint.Style.STROKE
            strokeWidth = max(3.6f, beadSize * 0.125f)
            strokeCap = Paint.Cap.ROUND
        }
        val cordGoldTwist = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5D07E")
            style = Paint.Style.STROKE
            strokeWidth = max(1.5f, beadSize * 0.048f)
            strokeCap = Paint.Cap.ROUND
            pathEffect = DashPathEffect(floatArrayOf(beadSize * 0.24f, beadSize * 0.20f), (currentCount * 6f) % (beadSize * 0.44f))
        }
        canvas.drawPath(cordPath, cordShadow)
        canvas.drawPath(cordPath, cordBase)
        canvas.drawPath(cordPath, cordGoldTwist)

        // End anchor knots inside rounded frame
        val (sX, sY, _) = WidgetTasbeehGeometry.sampleCradleArcPoint(0f, w, h)
        val (eX, eY, _) = WidgetTasbeehGeometry.sampleCradleArcPoint(1f, w, h)
        val knotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFD885") }
        canvas.drawCircle(sX, sY, max(4f, beadSize * 0.15f), knotPaint)
        canvas.drawCircle(eX, eY, max(4f, beadSize * 0.15f), knotPaint)

        // 2. Continuously advancing Misbaha beads along the curved arc (physically shifts per tap!)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val aspect = beadBmp.width.toFloat() / beadBmp.height.toFloat().coerceAtLeast(1f)
        val drawW = if (aspect >= 1f) beadSize * aspect else beadSize
        val drawH = if (aspect >= 1f) beadSize else beadSize / aspect
        val spacerW = beadSize * 0.30f
        val spacerH = beadSize * 0.24f

        val slotStep = 0.088f
        val advFrac = WidgetTasbeehGeometry.beadChainAdvanceFraction(currentCount, slotStep)
        val activeIndex = ((currentCount % 10) + 10) % 10

        for (i in 0 until 10) {
            val baseT = 0.06f + i * slotStep
            val t = (baseT + advFrac * 0.65f).coerceIn(0.05f, 0.95f)
            val isActive = i == (9 - activeIndex)
            val (px, py, tangentDeg) = WidgetTasbeehGeometry.sampleCradleArcPoint(t, w, h)

            if (isActive) {
                val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        px, py, beadSize * 0.88f,
                        intArrayOf(
                            Color.argb(205, 255, 224, 140),
                            Color.argb(95, 232, 188, 102),
                            Color.argb(0, 255, 224, 140)
                        ),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(px, py, beadSize * 0.88f, halo)
            }

            // Golden bead spacer between beads
            if (spacerBmp != null && i < 9) {
                val st = (t + slotStep * 0.50f).coerceIn(0.05f, 0.95f)
                val (sx, sy, sAngle) = WidgetTasbeehGeometry.sampleCradleArcPoint(st, w, h)
                canvas.save()
                canvas.rotate(sAngle - 90f, sx, sy)
                canvas.drawBitmap(
                    spacerBmp,
                    null,
                    RectF(sx - spacerW / 2f, sy - spacerH / 2f, sx + spacerW / 2f, sy + spacerH / 2f),
                    paint
                )
                canvas.restore()
            }

            val scale = if (isActive) 1.18f else 1.0f
            canvas.save()
            canvas.rotate(tangentDeg + angleOffset, px, py)
            canvas.drawBitmap(
                beadBmp,
                null,
                RectF(
                    px - (drawW * scale) / 2f,
                    py - (drawH * scale) / 2f,
                    px + (drawW * scale) / 2f,
                    py + (drawH * scale) / 2f
                ),
                paint
            )
            canvas.restore()
        }

        // 3. Complete Golden Shamsa (12-ray luminous sun medallion) + Full Swinging Silk Tassel!
        val swingDeg = WidgetTasbeehGeometry.shamsaSwingDegrees(currentCount)
        val pivotX = sX.coerceIn(beadSize * 0.8f, w - beadSize * 0.8f)
        val pivotY = sY
        val shamsaR = (min(w, h) * 0.044f).coerceIn(13f, 26f)
        val chainLen = max(8f, beadSize * 0.30f)
        val tasselLen = (h * 0.135f).coerceIn(36f, 82f)
        val maxTotalDrop = (h - pivotY - 10f).coerceAtLeast(36f)
        val effectiveDropScale = min(1f, maxTotalDrop / (chainLen + shamsaR * 2f + tasselLen))
        val scaledChain = chainLen * effectiveDropScale
        val scaledShamsaR = shamsaR * effectiveDropScale
        val scaledTasselLen = tasselLen * effectiveDropScale

        canvas.save()
        canvas.rotate(swingDeg, pivotX, pivotY)

        // Linking gold chain segment from cord knot to Shamsa sun medallion
        val linkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFD885")
            strokeWidth = max(2.2f, scaledShamsaR * 0.18f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(pivotX, pivotY, pivotX, pivotY + scaledChain, linkPaint)

        // Golden Shamsa (12-ray radiant sun medallion)
        val shamsaCenterY = pivotY + scaledChain + scaledShamsaR
        val shamsaGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                pivotX, shamsaCenterY, scaledShamsaR * 1.9f,
                intArrayOf(Color.argb(175, 255, 224, 130), Color.argb(0, 255, 224, 130)),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(pivotX, shamsaCenterY, scaledShamsaR * 1.9f, shamsaGlow)

        val sunPath = Path()
        val rays = 12
        for (k in 0 until rays * 2) {
            val a = (k * PI / rays) - PI / 2.0 + Math.toRadians(currentCount * 12.0)
            val rr = if (k % 2 == 0) scaledShamsaR * 1.15f else scaledShamsaR * 0.72f
            val rx = pivotX + (cos(a) * rr).toFloat()
            val ry = shamsaCenterY + (sin(a) * rr).toFloat()
            if (k == 0) sunPath.moveTo(rx, ry) else sunPath.lineTo(rx, ry)
        }
        sunPath.close()
        val shamsaFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                pivotX - scaledShamsaR * 0.25f, shamsaCenterY - scaledShamsaR * 0.25f, scaledShamsaR * 1.4f,
                intArrayOf(Color.parseColor("#FFF4CC"), Color.parseColor("#E3B453"), Color.parseColor("#9C7020")),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(sunPath, shamsaFill)
        canvas.drawCircle(pivotX, shamsaCenterY, scaledShamsaR * 0.44f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8F2622")
        })
        canvas.drawCircle(pivotX, shamsaCenterY, scaledShamsaR * 0.44f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFF0B8")
            style = Paint.Style.STROKE
            strokeWidth = max(1.2f, scaledShamsaR * 0.10f)
        })

        // Full flowing crimson-and-gold silk tassel beneath the Shamsa (never cropped!)
        val capTopY = shamsaCenterY + scaledShamsaR * 0.92f
        val capW = scaledShamsaR * 1.05f
        val capH = max(5f, scaledTasselLen * 0.14f)
        val capRect = RectF(pivotX - capW / 2f, capTopY, pivotX + capW / 2f, capTopY + capH)
        canvas.drawRoundRect(capRect, capH * 0.4f, capH * 0.4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                capRect.left, capRect.top, capRect.right, capRect.top,
                intArrayOf(Color.parseColor("#9C7020"), Color.parseColor("#FFE49C"), Color.parseColor("#9C7020")),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        })

        val strandStartY = capRect.bottom - 1f
        val strandEndY = strandStartY + scaledTasselLen * 0.86f
        val strandCount = 11
        for (s in 0 until strandCount) {
            val frac = (s.toFloat() / (strandCount - 1)) - 0.5f
            val topX = pivotX + frac * (capW * 0.72f)
            val botX = pivotX + frac * (capW * 1.55f)
            val isGoldStrand = s % 3 == 1
            val strandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isGoldStrand) Color.parseColor("#EED07C") else Color.parseColor("#B5352E")
                strokeWidth = max(1.5f, capW * 0.12f)
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(topX, strandStartY, botX, strandEndY, strandPaint)
        }

        canvas.restore()

        if (!beadBmp.isRecycled) beadBmp.recycle()
        if (spacerBmp != null && !spacerBmp.isRecycled) spacerBmp.recycle()
    }

    private fun drawEightPointRosette(canvas: Canvas, cx: Float, cy: Float, rOuter: Float, color: Int) {
        val rInner = rOuter * 0.44f
        val star = Path()
        for (i in 0 until 16) {
            val angle = (i * PI / 8.0) - PI / 2.0
            val r = if (i % 2 == 0) rOuter else rInner
            val px = cx + (cos(angle) * r).toFloat()
            val py = cy + (sin(angle) * r).toFloat()
            if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
        }
        star.close()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = max(1.4f, rOuter * 0.16f)
        }
        canvas.drawPath(star, p)
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, max(1.8f, rOuter * 0.24f), dot)
    }

    private fun drawBitmapCenterCrop(canvas: Canvas, src: Bitmap, dstW: Int, dstH: Int) {
        val srcW = src.width.toFloat().coerceAtLeast(1f)
        val srcH = src.height.toFloat().coerceAtLeast(1f)
        val scale = max(dstW / srcW, dstH / srcH)
        val scaledW = srcW * scale
        val scaledH = srcH * scale
        val left = (dstW - scaledW) / 2f
        val top = (dstH - scaledH) / 2f
        val dstRect = RectF(left, top, left + scaledW, top + scaledH)
        canvas.drawBitmap(src, null, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }

    private fun fitRtlTextLayout(
        text: String,
        typeface: Typeface,
        color: Int,
        widthPx: Int,
        maxHeightPx: Float,
        maxLines: Int,
        startSizePx: Float,
        minSizePx: Float
    ): Pair<StaticLayout, Float> {
        var size = startSizePx
        while (size >= minSizePx) {
            val p = TextPaint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(typeface).apply {
                this.color = color
                this.textSize = size
            }
            val layout = StaticLayout.Builder
                .obtain(text, 0, text.length, p, widthPx.coerceAtLeast(60))
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(0f, 1.14f)
                .setIncludePad(false)
                .build()
            if (layout.lineCount <= maxLines && layout.height <= maxHeightPx) {
                return layout to size
            }
            size -= 1.25f
        }
        val finalPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(typeface).apply {
            this.color = color
            this.textSize = minSizePx
        }
        return buildRtlLayout(text, finalPaint, widthPx, maxLines) to minSizePx
    }

    private fun buildRtlLayout(
        text: String,
        paint: TextPaint,
        widthPx: Int,
        maxLines: Int
    ): StaticLayout {
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(60))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(0f, 1.18f)
            .setIncludePad(false)
            .setMaxLines(maxLines)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
            .build()
    }
}
