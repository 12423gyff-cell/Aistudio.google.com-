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
import com.example.ui.MisbahaCurve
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
        return try {
            ResourcesCompat.getFont(context, R.font.arsenica_arabic_extrabold) ?: Typeface.DEFAULT_BOLD
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }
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

    /**
     * Renders the reference-accurate Mosque Clock Prayer Board for the Home Screen Widget
     * using the 7 high-resolution Mihrab arch backgrounds, Milan Titles Black (with salt),
     * golden diamond crown flourishes, oversized live clock + gradient AM/PM pill,
     * Quranic verse with rosettes, 3-stop gradient (الأذان | الصلاة | الإقامة) header pill,
     * golden hairline dividers, and bottom Dhikr + diamond ornament.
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
        nextPrayerStatus: String,
        rows: List<PrayerWidgetRow>
    ): Bitmap {
        val (w, h) = resolveSafeCanvasSize(widthDp, heightDp)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val tf = loadCalligraphyTypeface(context)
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
            alpha = 225
            style = Paint.Style.STROKE
            strokeWidth = max(3f, min(w, h) * 0.007f)
        }
        canvas.drawRoundRect(
            RectF(2f, 2f, w - 2f, h - 2f),
            cornerRadius, cornerRadius, borderPaint
        )

        // Top-left Mosque Silhouette Icon (matching reference)
        drawMosqueSilhouette(
            canvas = canvas,
            left = w * 0.045f,
            top = h * 0.028f,
            size = min(w, h) * 0.088f,
            color = Color.argb(235, 255, 255, 255)
        )

        val goldInt = theme.dividerGold.toArgb()
        val primaryInt = theme.primaryText.toArgb()
        val clockInt = theme.clockColor.toArgb()
        val accentInt = theme.timeAccent.toArgb()

        val isTall = h >= w * 1.15f
        val padX = w * 0.06f

        // 2. Crown inside the Mihrab Arch: Day of Week (flanked by golden diamond lines) + Hijri + Gregorian
        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(tf).apply {
            textAlign = Paint.Align.CENTER
        }

        val dayLabel = dayNameAr.ifBlank { cityName }
        val daySize = (min(w, h) * 0.056f).coerceIn(17f, 34f)
        val dayY = h * (if (isTall) 0.165f else 0.175f)
        centerPaint.color = accentInt
        centerPaint.textSize = daySize
        canvas.drawText(dayLabel.take(20), w * 0.5f, dayY, centerPaint)

        // Side golden diamond lines flanking day of week
        val dayW = centerPaint.measureText(dayLabel.take(20))
        val lineY = dayY - daySize * 0.30f
        val lineGap = w * 0.025f
        val lineLen = w * 0.10f
        val dRadius = max(3.5f, min(w, h) * 0.009f)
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
        if (leftLineEnd - lineLen > padX) {
            canvas.drawLine(leftLineEnd - lineLen, lineY, leftLineEnd, lineY, goldLinePaint)
            drawSmallDiamond(canvas, leftLineEnd - lineLen * 0.38f, lineY, dRadius, goldFillPaint)
            canvas.drawLine(rightLineStart, lineY, rightLineStart + lineLen, lineY, goldLinePaint)
            drawSmallDiamond(canvas, rightLineStart + lineLen * 0.38f, lineY, dRadius, goldFillPaint)
        }

        // Hijri & Gregorian dates
        val hijriSize = (min(w, h) * 0.045f).coerceIn(14f, 28f)
        val hijriY = dayY + hijriSize * 1.18f
        centerPaint.color = primaryInt
        centerPaint.textSize = hijriSize
        canvas.drawText(hijriDate.ifBlank { gregorianDate }.take(30), w * 0.5f, hijriY, centerPaint)

        val gregSize = (min(w, h) * 0.039f).coerceIn(13f, 24f)
        val gregY = hijriY + gregSize * 1.15f
        centerPaint.color = accentInt
        centerPaint.textSize = gregSize
        canvas.drawText(gregorianDate.take(30), w * 0.5f, gregY, centerPaint)

        // 3. Giant Digital Clock + Gradient AM/PM Pill (or Next Prayer Status)
        var currentBottomY = gregY + h * 0.015f
        if (clockTime12.isNotBlank()) {
            val clockSize = (min(w, h) * (if (isTall) 0.135f else 0.115f)).coerceIn(30f, 82f)
            val clockPaint = Paint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(tf).apply {
                color = clockInt
                textSize = clockSize
                textAlign = Paint.Align.CENTER
            }
            val clockW = clockPaint.measureText(clockTime12)
            val badgeW = if (amPmText.isNotBlank()) (w * 0.17f).coerceIn(52f, 108f) else 0f
            val badgeGap = if (amPmText.isNotBlank()) w * 0.025f else 0f
            val totalRowW = clockW + badgeGap + badgeW
            val clockCenterX = w * 0.5f - (badgeGap + badgeW) / 2f
            val clockBaseline = currentBottomY + clockSize * 0.92f
            canvas.drawText(clockTime12, clockCenterX, clockBaseline, clockPaint)

            if (amPmText.isNotBlank()) {
                val badgeLeft = clockCenterX + clockW / 2f + badgeGap
                val badgeH = (clockSize * 0.44f).coerceIn(22f, 44f)
                val badgeTop = clockBaseline - clockSize * 0.45f - badgeH * 0.25f
                val badgeRect = RectF(badgeLeft, badgeTop, badgeLeft + badgeW, badgeTop + badgeH)
                val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        badgeRect.left, badgeRect.top, badgeRect.left, badgeRect.bottom,
                        theme.amPmStart.toArgb(),
                        theme.amPmEnd.toArgb(),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(badgeRect, badgeH * 0.28f, badgeH * 0.28f, badgePaint)
                val amPaint = Paint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(tf).apply {
                    color = Color.WHITE
                    textAlign = Paint.Align.CENTER
                    textSize = (badgeH * 0.56f).coerceIn(11f, 22f)
                }
                val amFm = amPaint.fontMetrics
                canvas.drawText(
                    amPmText,
                    badgeRect.centerX(),
                    badgeRect.centerY() - (amFm.ascent + amFm.descent) / 2f,
                    amPaint
                )
            }
            currentBottomY = clockBaseline + h * 0.016f
        }

        // Quranic Verse / Next Prayer Strip with dual Islamic rosettes
        val verseText = if (isTall) "وَمَن يُؤْمِن بِاللَّهِ يَهْدِ قَلْبَهُ" else nextPrayerStatus.take(36)
        val verseSize = (min(w, h) * 0.042f).coerceIn(13f, 25f)
        centerPaint.color = primaryInt
        centerPaint.textSize = verseSize
        val verseY = currentBottomY + verseSize * 1.05f
        canvas.drawText(verseText, w * 0.5f, verseY, centerPaint)

        val verseW = centerPaint.measureText(verseText)
        val rosetteR = max(5f, min(w, h) * 0.014f)
        val rosGap = rosetteR * 2.0f
        if (w * 0.5f - verseW / 2f - rosGap > padX) {
            drawEightPointRosette(canvas, w * 0.5f - verseW / 2f - rosGap, verseY - verseSize * 0.30f, rosetteR, primaryInt)
            drawEightPointRosette(canvas, w * 0.5f + verseW / 2f + rosGap, verseY - verseSize * 0.30f, rosetteR, primaryInt)
        }
        currentBottomY = verseY + h * 0.018f

        // 4. Iconic 3-Stop Gradient Pill Header Bar (الأذان | الصلاة | الإقامة)
        val barH = (h * 0.052f).coerceIn(24f, 44f)
        val barRect = RectF(padX, currentBottomY, w - padX, currentBottomY + barH)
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

        val colHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(tf).apply {
            textAlign = Paint.Align.CENTER
            color = Color.WHITE
            textSize = (barH * 0.54f).coerceIn(12f, 22f)
        }
        val chFm = colHeaderPaint.fontMetrics
        val chBase = barRect.centerY() - (chFm.ascent + chFm.descent) / 2f
        canvas.drawText("الأذان", rightColX, chBase, colHeaderPaint)
        canvas.drawText("الصلاة", centerColX, chBase, colHeaderPaint)
        canvas.drawText("الإقامة", leftColX, chBase, colHeaderPaint)

        // 5. Six Prayer Rows evenly distributed with golden hairline dividers
        val footerReserve = h * 0.088f
        val rowsStart = barRect.bottom + h * 0.008f
        val rowsAvailH = (h - footerReserve - rowsStart).coerceAtLeast(110f)
        val rowCount = rows.size.coerceAtLeast(1)
        val rowH = rowsAvailH / rowCount

        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(tf).apply {
            textAlign = Paint.Align.CENTER
            textSize = min(rowH * 0.56f, min(w, h) * 0.062f).coerceIn(15f, 36f)
        }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(tf).apply {
            textAlign = Paint.Align.CENTER
            textSize = min(rowH * 0.58f, min(w, h) * 0.064f).coerceIn(15f, 38f)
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

            canvas.drawText(row.adhan12.replace(":", " : "), rightColX, tBase, timePaint)
            canvas.drawText(row.nameAr, centerColX, nBase, namePaint)
            canvas.drawText(row.iqamah12.replace(":", " : "), leftColX, tBase, timePaint)

            if (idx < rows.lastIndex) {
                canvas.drawLine(padX, rBottom, w - padX, rBottom, rowDivPaint)
            }
        }

        // 6. Bottom Dhikr Strip + Centered Golden Star/Diamond Ornament
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(tf).apply {
            textAlign = Paint.Align.CENTER
            color = primaryInt
            textSize = (min(w, h) * 0.036f).coerceIn(11.5f, 22f)
        }
        val footY = h - footerReserve * 0.44f
        canvas.drawText("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ سُبْحَانَ اللَّهِ الْعَظِيمِ", w * 0.5f, footY, footPaint)

        // Centered golden diamond flourish beneath bottom Dhikr
        val ornY = h - footerReserve * 0.18f
        val starR = max(5f, min(w, h) * 0.015f)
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

        // Subtle atmospheric veil
        val veil = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(Color.argb(65, 4, 11, 24), Color.argb(25, 4, 11, 24), Color.argb(55, 4, 11, 24)),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), veil)

        // 2. Curved Misbaha Bead String + Pure Golden Tassel
        drawWidgetMisbahaBeads(
            context = context,
            canvas = canvas,
            w = w.toFloat(),
            h = h.toFloat(),
            beadStyle = beadStyle,
            currentCount = currentCount
        )

        // 3. Content Axis (shifted slightly left of the right-hand bead column: centerX = w * 0.44f)
        val contentCenterX = w * 0.44f
        val goldColor = Color.parseColor("#E8BC66")
        val brightGoldColor = Color.parseColor("#FFD885")
        val ivoryColor = Color.parseColor("#FDF8EC")

        // Golden Islamic Arch Ornament + "ذكّرني"
        val archTopY = h * 0.045f
        val archW = w * 0.46f
        val archH = h * 0.055f
        val archPath = Path().apply {
            val left = contentCenterX - archW / 2f
            val right = contentCenterX + archW / 2f
            val base = archTopY + archH * 0.82f
            moveTo(left, base)
            lineTo(contentCenterX - archW * 0.22f, base)
            cubicTo(
                contentCenterX - archW * 0.12f, archTopY + archH * 0.78f,
                contentCenterX - archW * 0.05f, archTopY + archH * 0.34f,
                contentCenterX, archTopY
            )
            cubicTo(
                contentCenterX + archW * 0.05f, archTopY + archH * 0.34f,
                contentCenterX + archW * 0.12f, archTopY + archH * 0.78f,
                contentCenterX + archW * 0.22f, base
            )
            lineTo(right, base)
        }
        val archPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brightGoldColor
            style = Paint.Style.STROKE
            strokeWidth = max(2f, min(w, h) * 0.0045f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawPath(archPath, archPaint)
        drawEightPointRosette(canvas, contentCenterX, archTopY + archH * 0.65f, max(6f, min(w, h) * 0.016f), brightGoldColor)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(tf).apply {
            color = ivoryColor
            textAlign = Paint.Align.CENTER
            textSize = (min(w, h) * 0.062f).coerceIn(20f, 38f)
        }
        val titleBaseline = archTopY + archH + titlePaint.textSize * 0.95f
        canvas.drawText("ذكّرني", contentCenterX, titleBaseline, titlePaint)

        // 4. Central Frosted Navy-Gold Dhikr Glass Plaque
        val plaqueTop = titleBaseline + max(10f, h * 0.024f)
        val plaqueW = w * 0.76f
        val plaqueLeft = (contentCenterX - plaqueW / 2f).coerceAtLeast(w * 0.035f)
        val plaqueRight = plaqueLeft + plaqueW
        val plaqueH = (h * 0.255f).coerceIn(96f, 210f)
        val plaqueBottom = plaqueTop + plaqueH
        val plaqueRect = RectF(plaqueLeft, plaqueTop, plaqueRight, plaqueBottom)
        val plaqueRadius = min(w, h) * 0.048f

        val plaqueFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                plaqueLeft, plaqueTop, plaqueRight, plaqueBottom,
                intArrayOf(
                    Color.parseColor("#D4071327"),
                    Color.parseColor("#C20E203F"),
                    Color.parseColor("#D808152B")
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val plaqueStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            style = Paint.Style.STROKE
            strokeWidth = max(2.2f, min(w, h) * 0.005f)
        }
        canvas.drawRoundRect(plaqueRect, plaqueRadius, plaqueRadius, plaqueFill)
        canvas.drawRoundRect(plaqueRect, plaqueRadius, plaqueRadius, plaqueStroke)

        // Left & Right 8-point golden floral rosettes on the plaque border midpoints
        val rosetteR = max(7f, min(w, h) * 0.018f)
        drawEightPointRosette(canvas, plaqueRect.left, plaqueRect.centerY(), rosetteR, brightGoldColor)
        drawEightPointRosette(canvas, plaqueRect.right, plaqueRect.centerY(), rosetteR, brightGoldColor)

        // Vocalized Dhikr Text + Subtitle inside plaque
        val innerPadX = max(16f, plaqueW * 0.07f)
        val innerTextW = (plaqueW - innerPadX * 2f).toInt().coerceAtLeast(100)
        val dhikrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(tf).apply {
            color = ivoryColor
            textSize = when {
                item.text.length > 80 -> (min(w, h) * 0.042f).coerceIn(15f, 26f)
                item.text.length > 35 -> (min(w, h) * 0.050f).coerceIn(17f, 30f)
                else -> (min(w, h) * 0.064f).coerceIn(21f, 38f)
            }
        }
        val dhikrLayout = buildRtlLayout(item.text, dhikrPaint, innerTextW, maxLines = 2)

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(tf).apply {
            color = Color.parseColor("#E6FDF8EC")
            textSize = (min(w, h) * 0.036f).coerceIn(13f, 22f)
        }
        val subText = item.title.ifBlank { item.category }
        val subLayout = buildRtlLayout(subText, subPaint, innerTextW, maxLines = 1)

        val totalPlaqueTextH = dhikrLayout.height + 6f + subLayout.height
        val textStartY = plaqueRect.top + max(8f, (plaqueH - totalPlaqueTextH) / 2f)

        canvas.save()
        canvas.translate(plaqueLeft + innerPadX, textStartY)
        dhikrLayout.draw(canvas)
        canvas.translate(0f, dhikrLayout.height + 6f)
        subLayout.draw(canvas)
        canvas.restore()

        // 5. Glowing Circular Counter Ring + 3 Golden Diamonds
        val ringRadius = (min(w, h) * 0.145f).coerceIn(44f, 92f)
        val ringCenterY = plaqueBottom + max(14f, h * 0.038f) + ringRadius
        val ringCenter = PointF(contentCenterX, ringCenterY)

        val ringFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                ringCenter.x, ringCenter.y, ringRadius,
                Color.parseColor("#A80A1934"),
                Color.parseColor("#D8061124"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(ringCenter.x, ringCenter.y, ringRadius, ringFill)

        val ringTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(60, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = max(2f, ringRadius * 0.035f)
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
                color = Color.argb(90, 255, 216, 133)
                style = Paint.Style.STROKE
                strokeWidth = max(6f, ringRadius * 0.14f)
                strokeCap = Paint.Cap.ROUND
            }
            val arcStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = brightGoldColor
                style = Paint.Style.STROKE
                strokeWidth = max(3f, ringRadius * 0.065f)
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
            canvas.drawCircle(tipX, tipY, max(3.5f, ringRadius * 0.07f), tipPaint)
        }

        // Counter number & target label inside ring
        val countPaint = Paint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(tf).apply {
            color = ivoryColor
            textAlign = Paint.Align.CENTER
            textSize = (ringRadius * (if (currentCount >= 1000) 0.62f else 0.78f)).coerceIn(22f, 56f)
        }
        val modePaint = Paint(Paint.ANTI_ALIAS_FLAG).applyMilanSalt(tf).apply {
            color = if (targetCount != null) Color.parseColor("#DDFDF8EC") else brightGoldColor
            textAlign = Paint.Align.CENTER
            textSize = (ringRadius * 0.24f).coerceIn(12f, 20f)
        }
        canvas.drawText(currentCount.toString(), ringCenter.x, ringCenter.y + countPaint.textSize * 0.16f, countPaint)
        val modeLabel = targetCount?.let { "من $it" } ?: "عداد مفتوح"
        canvas.drawText(modeLabel, ringCenter.x, ringCenter.y + ringRadius * 0.56f, modePaint)

        // 3 Golden Diamonds below ring
        val litDiamonds = TasbeehRepository.computeDiamondLitCount(currentCount, targetCount)
        val diamondY = ringCenter.y + ringRadius + max(12f, h * 0.032f)
        val diamondR = max(5.5f, min(w, h) * 0.015f)
        val diamondGap = diamondR * 3.6f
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
            alpha = 175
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
        val tasselBmp = try { BitmapFactory.decodeResource(context.resources, R.drawable.tasbeeh_tassel) } catch (_: Exception) { null }

        val curve = MisbahaCurve(w, h)
        val beadSize = (w * 0.142f).coerceIn(36f, 84f)
        val spacerW = beadSize * 0.34f
        val spacerH = beadSize * 0.25f
        val pitch = beadSize + spacerH * 0.85f
        val angleOffset = if (beadStyle == BeadStyle.AMBER) -90f else 0f

        // 1. Braided crimson-gold cord path
        val cordPath = Path()
        var s = 0f
        var first = true
        while (s <= curve.totalLength) {
            val pt = curve.pointAt(s)
            if (first) {
                cordPath.moveTo(pt.x, pt.y)
                first = false
            } else {
                cordPath.lineTo(pt.x, pt.y)
            }
            s += 8f
        }
        val cordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9E2B25")
            style = Paint.Style.STROKE
            strokeWidth = max(4f, beadSize * 0.11f)
            strokeCap = Paint.Cap.ROUND
        }
        val cordHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#66FFD885")
            style = Paint.Style.STROKE
            strokeWidth = max(1.5f, beadSize * 0.04f)
        }
        canvas.drawPath(cordPath, cordPaint)
        canvas.drawPath(cordPath, cordHighlight)

        // 2. Pure golden chalice + silk tassel cropped from tasbeeh_tassel (bottom 50%)
        if (tasselBmp != null) {
            val tasselAnchor = curve.pointAt(curve.totalLength * 0.72f)
            val srcTopY = (tasselBmp.height * 0.504f).roundToInt().coerceIn(0, tasselBmp.height - 1)
            val srcCropH = (tasselBmp.height - srcTopY).coerceAtLeast(1)
            val tasselH = (h * 0.215f).coerceIn(72f, 220f)
            val tasselW = tasselH * (tasselBmp.width.toFloat() / srcCropH.toFloat())
            val srcRect = Rect(0, srcTopY, tasselBmp.width, tasselBmp.height)
            val dstRect = RectF(
                tasselAnchor.x - tasselW / 2f,
                tasselAnchor.y + beadSize * 0.34f,
                tasselAnchor.x + tasselW / 2f,
                tasselAnchor.y + beadSize * 0.34f + tasselH
            )
            canvas.drawBitmap(tasselBmp, srcRect, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        // 3. Draw beads along the J-curve with a subtle pull gap
        val gapStart = curve.totalLength * 0.44f
        val gapWidth = pitch * 0.92f
        val gapEnd = gapStart + gapWidth
        val phaseShift = ((currentCount % 4) * 0.22f) * pitch

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val aspect = beadBmp.width.toFloat() / beadBmp.height.toFloat().coerceAtLeast(1f)
        val drawW = if (aspect >= 1f) beadSize * aspect else beadSize
        val drawH = if (aspect >= 1f) beadSize else beadSize / aspect

        fun drawSingleBead(dist: Float, drawSpacer: Boolean) {
            val pt = curve.pointAt(dist)
            if (drawSpacer && spacerBmp != null) {
                val spDist = dist + beadSize * 0.54f
                if (spDist in 0f..curve.totalLength) {
                    val sp = curve.pointAt(spDist)
                    canvas.save()
                    canvas.rotate(sp.tangentDeg - 90f, sp.x, sp.y)
                    val sRect = RectF(sp.x - spacerW / 2f, sp.y - spacerH / 2f, sp.x + spacerW / 2f, sp.y + spacerH / 2f)
                    canvas.drawBitmap(spacerBmp, null, sRect, paint)
                    canvas.restore()
                }
            }
            canvas.save()
            canvas.rotate(pt.tangentDeg + angleOffset, pt.x, pt.y)
            val bRect = RectF(pt.x - drawW / 2f, pt.y - drawH / 2f, pt.x + drawW / 2f, pt.y + drawH / 2f)
            canvas.drawBitmap(beadBmp, null, bRect, paint)
            canvas.restore()
        }

        val upperCount = ((gapStart + pitch) / pitch).toInt().coerceAtLeast(5)
        for (i in upperCount downTo 1) {
            val d = gapStart - i * pitch + phaseShift * 0.25f
            if (d >= -beadSize && d <= gapStart) {
                drawSingleBead(d, drawSpacer = i > 1)
            }
        }

        val lowerCount = ((curve.totalLength - gapEnd + pitch * 2f) / pitch).toInt().coerceAtLeast(5)
        for (i in 0..lowerCount) {
            val d = gapEnd + i * pitch + phaseShift * 0.25f
            if (d >= gapEnd - pitch * 0.1f && d <= curve.totalLength + beadSize) {
                drawSingleBead(d, drawSpacer = true)
            }
        }

        // Active bead inside gap
        drawSingleBead(gapStart + gapWidth * 0.52f, drawSpacer = false)

        if (!beadBmp.isRecycled) beadBmp.recycle()
        if (spacerBmp != null && !spacerBmp.isRecycled) spacerBmp.recycle()
        if (tasselBmp != null && !tasselBmp.isRecycled) tasselBmp.recycle()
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
