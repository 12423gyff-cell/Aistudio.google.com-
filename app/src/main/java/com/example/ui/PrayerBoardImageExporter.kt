package com.example.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.theme.resolveAlmaraiTypeface
import com.example.ui.theme.resolveNumericTypeface
import com.example.ui.theme.resolveQuranUthmaniTypeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class PrayerBoardExportRow(
    val nameAr: String,
    val adhan12: String,
    val iqamah12: String,
    val isHighlighted: Boolean = false
)

data class PrayerBoardExportPayload(
    val theme: MosqueBoardTheme,
    val cityNameAr: String,
    val dayNameAr: String,
    val hijriDate: String,
    val gregorianDate: String,
    val clockTime12: String,
    val clockSeconds: String,
    val amPmText: String,
    val temperatureText: String,
    val quranVerse: String,
    val rows: List<PrayerBoardExportRow>
)

data class PrayerBoardExportResult(
    val uri: Uri?,
    val displayLocation: String
)

/**
 * Generates high-resolution, gift-quality portrait PNG posters of the live Mosque Prayer Times
 * Board using the exact bundled fonts (Almarai 800, Barlow Semi Condensed 800, Uthmani Quran font)
 * and finishes with a dignified branded footer featuring the app logo and full Arabic name.
 */
object PrayerBoardImageExporter {

    private const val CANVAS_WIDTH = 1080
    private const val CANVAS_HEIGHT = 1780
    private const val APP_TITLE_FULL = "حِصْنُ الْمُؤْمِنِ وَرَفِيقُهُ"

    fun renderPosterBitmap(context: Context, payload: PrayerBoardExportPayload): Bitmap {
        val w = CANVAS_WIDTH
        val h = CANVAS_HEIGHT
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val almaraiBold = resolveAlmaraiTypeface(context, bold = true)
        val numericTf = resolveNumericTypeface(context)
        val quranTf = resolveQuranUthmaniTypeface(context)

        val theme = payload.theme
        val goldInt = theme.dividerGold.toArgb()
        val primaryInt = theme.primaryText.toArgb()
        val clockInt = theme.clockColor.toArgb()
        val accentInt = theme.timeAccent.toArgb()

        // 1. Harmonious full-bleed poster backdrop matching the active Mihrab theme
        val backdropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(theme.bgTop.toArgb(), theme.bgBottom.toArgb()),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), backdropPaint)

        // Outer subtle golden poster frame
        val posterBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldInt
            alpha = 110
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(22f, 22f, w - 22f, h - 22f), 42f, 42f, posterBorder)

        // 2. Inner Mosque Prayer Board Card (Mihrab Arch artwork at top + razor-sharp typography)
        val cardLeft = 44f
        val cardTop = 44f
        val cardRight = w - 44f
        val cardBottom = h - 196f
        val cardW = cardRight - cardLeft
        val cardH = cardBottom - cardTop
        val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)
        val cardRadius = 46f

        val cardClip = Path().apply {
            addRoundRect(cardRect, cardRadius, cardRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(cardClip)

        val bgBmp = try {
            BitmapFactory.decodeResource(context.resources, theme.backgroundResId)
        } catch (_: Exception) {
            null
        }
        if (bgBmp != null) {
            canvas.drawBitmap(bgBmp, null, cardRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            if (!bgBmp.isRecycled) bgBmp.recycle()
        } else {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (theme.isLightInterior) Color.WHITE else theme.bgBottom.toArgb()
            }
            canvas.drawRect(cardRect, fillPaint)
        }

        // Top-left Weather Pill (`25°C` + thermometer glyph)
        val tempText = toWesternDigits(payload.temperatureText.ifBlank { "--°C" })
        drawWeatherPill(
            canvas = canvas,
            context = context,
            text = tempText,
            left = cardLeft + 34f,
            top = cardTop + 34f,
            numTf = numericTf
        )

        // Top-right subtle city chip
        if (payload.cityNameAr.isNotBlank()) {
            drawCityChip(
                canvas = canvas,
                city = payload.cityNameAr,
                right = cardRight - 34f,
                top = cardTop + 34f,
                textTf = almaraiBold,
                goldInt = goldInt
            )
        }

        val cx = cardRect.centerX()
        val padX = cardLeft + 54f
        val innerW = cardW - 108f

        // 3. Crown: Day of Week flanked by golden diamond flourishes + Hijri + Gregorian
        val crownPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = almaraiBold
            textAlign = Paint.Align.CENTER
            color = accentInt
            textSize = 54f
        }
        val dayY = cardTop + cardH * 0.140f
        canvas.drawText(payload.dayNameAr, cx, dayY, crownPaint)

        val dayW = crownPaint.measureText(payload.dayNameAr)
        val flY = dayY - 17f
        val flGap = 24f
        val flLen = 96f
        val goldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldInt
            strokeWidth = 3.6f
            strokeCap = Paint.Cap.ROUND
        }
        val goldFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldInt
            style = Paint.Style.FILL
        }
        if (cx - dayW / 2f - flGap - flLen > padX) {
            val lEnd = cx - dayW / 2f - flGap
            canvas.drawLine(lEnd - flLen, flY, lEnd, flY, goldLinePaint)
            drawDiamond(canvas, lEnd - flLen * 0.32f, flY, 9f, goldFillPaint)
            val rStart = cx + dayW / 2f + flGap
            canvas.drawLine(rStart, flY, rStart + flLen, flY, goldLinePaint)
            drawDiamond(canvas, rStart + flLen * 0.32f, flY, 9f, goldFillPaint)
        }

        // Hijri date
        val hijriClean = toWesternDigits(payload.hijriDate)
        if (hijriClean.isNotBlank()) {
            val hijriPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = almaraiBold
                textAlign = Paint.Align.CENTER
                color = primaryInt
                textSize = 44f
            }
            canvas.drawText(hijriClean, cx, cardTop + cardH * 0.194f, hijriPaint)
        }

        // Gregorian date
        val gregPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = almaraiBold
            textAlign = Paint.Align.CENTER
            color = accentInt
            textSize = 39f
        }
        canvas.drawText(toWesternDigits(payload.gregorianDate), cx, cardTop + cardH * 0.240f, gregPaint)

        // 4. Giant Barlow Semi Condensed 800 Clock (`1 : 24`) + stacked Seconds (`48`) + `صباحاً/مساءً` Pill
        val clockStr = toWesternDigits(payload.clockTime12)
        val clockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = numericTf
            textAlign = Paint.Align.CENTER
            color = clockInt
            textSize = 166f
        }
        val clockW = clockPaint.measureText(clockStr)
        val sideColW = 132f
        val sideGap = 32f
        val clockCenterX = cx - (sideColW + sideGap) / 2f
        val clockBaseY = cardTop + cardH * 0.362f
        canvas.drawText(clockStr, clockCenterX, clockBaseY, clockPaint)

        val sideCenterX = clockCenterX + clockW / 2f + sideGap + sideColW / 2f
        val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = numericTf
            textAlign = Paint.Align.CENTER
            color = clockInt
            textSize = 58f
        }
        canvas.drawText(toWesternDigits(payload.clockSeconds), sideCenterX, clockBaseY - 76f, secPaint)

        val pillRect = RectF(sideCenterX - 60f, clockBaseY - 56f, sideCenterX + 60f, clockBaseY + 2f)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                pillRect.left, pillRect.top, pillRect.left, pillRect.bottom,
                theme.amPmStart.toArgb(), theme.amPmEnd.toArgb(), Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(pillRect, 18f, 18f, pillPaint)
        val amPmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = almaraiBold
            textAlign = Paint.Align.CENTER
            color = Color.WHITE
            textSize = 31f
        }
        val amFm = amPmPaint.fontMetrics
        canvas.drawText(
            payload.amPmText,
            pillRect.centerX(),
            pillRect.centerY() - (amFm.ascent + amFm.descent) / 2f,
            amPmPaint
        )

        // 5. Quranic Verse in bundled Uthmani Mushaf font inside ornate `﴿ ... ﴾` brackets + rosettes
        val verseText = "﴿ ${payload.quranVerse.trim()} ﴾"
        val versePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = quranTf
            textAlign = Paint.Align.CENTER
            color = primaryInt
            textSize = 46f
        }
        val maxVerseW = innerW - 96f
        while (versePaint.measureText(verseText) > maxVerseW && versePaint.textSize > 28f) {
            versePaint.textSize -= 2f
        }
        val verseY = cardTop + cardH * 0.438f
        canvas.drawText(verseText, cx, verseY, versePaint)

        val vWidth = versePaint.measureText(verseText)
        val rosR = 16f
        val rosGap = 28f
        if (cx - vWidth / 2f - rosGap - rosR > padX) {
            drawRosette(canvas, cx - vWidth / 2f - rosGap, verseY - 14f, rosR, primaryInt)
            drawRosette(canvas, cx + vWidth / 2f + rosGap, verseY - 14f, rosR, primaryInt)
        }

        // 6. Iconic 3-Stop Gradient Pill Header Bar: الأذان | الصلاة | الإقامة
        val barTop = cardTop + cardH * 0.474f
        val barH = 74f
        val barRect = RectF(padX, barTop, cardRight - 54f, barTop + barH)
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
        canvas.drawRoundRect(barRect, 24f, 24f, barPaint)

        val colRightX = barRect.right - barRect.width() * 0.165f
        val colMidX = barRect.centerX()
        val colLeftX = barRect.left + barRect.width() * 0.165f

        val colHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = almaraiBold
            textAlign = Paint.Align.CENTER
            color = Color.WHITE
            textSize = 35f
        }
        val chFm = colHeaderPaint.fontMetrics
        val chBaseY = barRect.centerY() - (chFm.ascent + chFm.descent) / 2f
        canvas.drawText("الأذان", colRightX, chBaseY, colHeaderPaint)
        canvas.drawText("الصلاة", colMidX, chBaseY, colHeaderPaint)
        canvas.drawText("الإقامة", colLeftX, chBaseY, colHeaderPaint)

        // 7. Six Prayer Rows with Golden Hairline Dividers
        val rowsStart = barRect.bottom + 14f
        val rowsEnd = cardTop + cardH * 0.896f
        val rowCount = payload.rows.size.coerceAtLeast(1)
        val rowH = (rowsEnd - rowsStart) / rowCount

        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = numericTf
            textAlign = Paint.Align.CENTER
            color = accentInt
            textSize = 62f
        }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = almaraiBold
            textAlign = Paint.Align.CENTER
            color = primaryInt
            textSize = 54f
        }
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldInt
            alpha = 185
            strokeWidth = 2.6f
        }
        val hlBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.highlightRowBg.toArgb() }
        val hlStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldInt
            alpha = 200
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }

        payload.rows.forEachIndexed { idx, row ->
            val rTop = rowsStart + idx * rowH
            val rBot = rTop + rowH
            val midY = (rTop + rBot) / 2f

            if (row.isHighlighted) {
                val hlRect = RectF(padX - 6f, rTop + 6f, cardRight - 48f, rBot - 6f)
                canvas.drawRoundRect(hlRect, 20f, 20f, hlBgPaint)
                canvas.drawRoundRect(hlRect, 20f, 20f, hlStrokePaint)
            }

            val tFm = timePaint.fontMetrics
            val tBase = midY - (tFm.ascent + tFm.descent) / 2f
            val nFm = namePaint.fontMetrics
            val nBase = midY - (nFm.ascent + nFm.descent) / 2f

            canvas.drawText(toWesternDigits(row.adhan12), colRightX, tBase, timePaint)
            canvas.drawText(row.nameAr, colMidX, nBase, namePaint)
            canvas.drawText(toWesternDigits(row.iqamah12), colLeftX, tBase, timePaint)

            if (idx < payload.rows.lastIndex) {
                canvas.drawLine(padX, rBot, cardRight - 54f, rBot, divPaint)
            }
        }

        // 8. Bottom Dhikr + Centered 4-Petal Golden Star Flourish inside Mihrab card
        val dhikrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = quranTf
            textAlign = Paint.Align.CENTER
            color = primaryInt
            textSize = 42f
        }
        val dhikrY = cardTop + cardH * 0.942f
        canvas.drawText("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ سُبْحَانَ اللَّهِ الْعَظِيمِ", cx, dhikrY, dhikrPaint)

        val ornY = cardTop + cardH * 0.973f
        val starR = 16f
        canvas.drawLine(cx - 290f, ornY, cx - starR - 14f, ornY, goldLinePaint)
        canvas.drawLine(cx + starR + 14f, ornY, cx + 290f, ornY, goldLinePaint)
        drawFourPetalStar(canvas, cx, ornY, starR, goldFillPaint)

        canvas.restore()

        // Golden rounded frame enclosing the Mosque Board card
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldInt
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardBorderPaint)

        // 9. Branded Gift Footer Strip below the card: Circular App Logo + Full Name
        val footerCenterY = (cardBottom + h - 22f) / 2f
        drawBrandedFooter(
            context = context,
            canvas = canvas,
            centerX = w / 2f,
            centerY = footerCenterY,
            goldInt = goldInt,
            almaraiBold = almaraiBold
        )

        return bitmap
    }

    private fun drawWeatherPill(
        canvas: Canvas,
        context: Context,
        text: String,
        left: Float,
        top: Float,
        numTf: Typeface
    ) {
        val pillW = 166f
        val pillH = 66f
        val rect = RectF(left, top, left + pillW, top + pillH)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(115, 6, 20, 42) }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(165, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        canvas.drawRoundRect(rect, 22f, 22f, bg)
        canvas.drawRoundRect(rect, 22f, 22f, stroke)

        val tempPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = numTf
            color = Color.WHITE
            textSize = 36f
            textAlign = Paint.Align.LEFT
        }
        val fm = tempPaint.fontMetrics
        canvas.drawText(text, left + 22f, rect.centerY() - (fm.ascent + fm.descent) / 2f, tempPaint)

        // Minimal crisp thermometer icon on right edge of pill
        val thX = rect.right - 34f
        val thTop = rect.top + 14f
        val bulbY = rect.bottom - 20f
        val thStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 3f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawRoundRect(RectF(thX - 5f, thTop, thX + 5f, bulbY - 2f), 5f, 5f, thStroke)
        canvas.drawCircle(thX, bulbY, 9f, thStroke)
        val merc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 216, 122)
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 4.5f
        }
        canvas.drawCircle(thX, bulbY, 5.5f, merc)
        canvas.drawLine(thX, bulbY - 4f, thX, thTop + 14f, merc)
    }

    private fun drawCityChip(
        canvas: Canvas,
        city: String,
        right: Float,
        top: Float,
        textTf: Typeface,
        goldInt: Int
    ) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = textTf
            color = Color.WHITE
            textSize = 27f
            textAlign = Paint.Align.CENTER
        }
        val label = city.take(22)
        val w = (textPaint.measureText(label) + 46f).coerceAtLeast(130f)
        val rect = RectF(right - w, top, right, top + 58f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(120, 6, 20, 42) }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldInt
            alpha = 185
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        canvas.drawRoundRect(rect, 22f, 22f, bg)
        canvas.drawRoundRect(rect, 22f, 22f, stroke)
        val fm = textPaint.fontMetrics
        canvas.drawText(label, rect.centerX(), rect.centerY() - (fm.ascent + fm.descent) / 2f, textPaint)
    }

    private fun drawBrandedFooter(
        context: Context,
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        goldInt: Int,
        almaraiBold: Typeface
    ) {
        val logoSize = 94f
        val gap = 22f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = almaraiBold
            color = Color.rgb(255, 250, 236)
            textSize = 40f
            textAlign = Paint.Align.RIGHT
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ResourcesCompat.getFont(context, R.font.almarai_regular) ?: almaraiBold
            color = goldInt
            textSize = 24f
            textAlign = Paint.Align.RIGHT
        }

        val textW = max(titlePaint.measureText(APP_TITLE_FULL), subPaint.measureText("رفيقك اليومي للذكر ومواقيت الصلاة"))
        val totalW = logoSize + gap + textW
        val groupRight = centerX + totalW / 2f

        // Circular clipped app logo with golden halo border (positioned on RTL right side)
        val logoCx = groupRight - logoSize / 2f
        val logoBmp = try {
            BitmapFactory.decodeResource(context.resources, R.drawable.app_logo_1782755246317)
        } catch (_: Exception) {
            null
        }
        val logoRect = RectF(
            logoCx - logoSize / 2f,
            centerY - logoSize / 2f,
            logoCx + logoSize / 2f,
            centerY + logoSize / 2f
        )
        canvas.save()
        val circlePath = Path().apply {
            addCircle(logoCx, centerY, logoSize / 2f, Path.Direction.CW)
        }
        canvas.clipPath(circlePath)
        if (logoBmp != null) {
            canvas.drawBitmap(logoBmp, null, logoRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            if (!logoBmp.isRecycled) logoBmp.recycle()
        } else {
            canvas.drawColor(goldInt)
        }
        canvas.restore()

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldInt
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawCircle(logoCx, centerY, logoSize / 2f + 2f, ringPaint)

        val textRight = logoRect.left - gap
        canvas.drawText(APP_TITLE_FULL, textRight, centerY - 2f, titlePaint)
        canvas.drawText("رفيقك اليومي للذكر ومواقيت الصلاة", textRight, centerY + 34f, subPaint)
    }

    private fun drawDiamond(canvas: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        val p = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        canvas.drawPath(p, paint)
    }

    private fun drawFourPetalStar(canvas: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        val p = Path().apply {
            moveTo(cx, cy - r)
            quadTo(cx + r * 0.24f, cy - r * 0.24f, cx + r, cy)
            quadTo(cx + r * 0.24f, cy + r * 0.24f, cx, cy + r)
            quadTo(cx - r * 0.24f, cy + r * 0.24f, cx - r, cy)
            quadTo(cx - r * 0.24f, cy - r * 0.24f, cx, cy - r)
            close()
        }
        canvas.drawPath(p, paint)
    }

    private fun drawRosette(canvas: Canvas, cx: Float, cy: Float, rOuter: Float, color: Int) {
        val rInner = rOuter * 0.52f
        val path = Path()
        for (i in 0 until 16) {
            val angle = (i * PI / 8.0) - PI / 2.0
            val r = if (i % 2 == 0) rOuter else rInner
            val x = cx + (cos(angle) * r).toFloat()
            val y = cy + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, stroke)
        canvas.drawCircle(cx, cy, rOuter * 0.22f, fill)
    }

    suspend fun saveToGallery(
        context: Context,
        payload: PrayerBoardExportPayload
    ): PrayerBoardExportResult = withContext(Dispatchers.IO) {
        val bitmap = renderPosterBitmap(context, payload)
        try {
            val fileName = "hisn_prayer_times_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/HisnAlMuslim")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("تعذر إنشاء ملف صورة المواقيت")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                            throw IllegalStateException("تعذر حفظ صورة المواقيت")
                        }
                    } ?: throw IllegalStateException("تعذر فتح مسار الحفظ")
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    throw e
                }
                PrayerBoardExportResult(uri = uri, displayLocation = "Pictures/HisnAlMuslim/$fileName")
            } else {
                @Suppress("DEPRECATION")
                val picsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val targetDir = File(picsDir, "HisnAlMuslim").apply { if (!exists()) mkdirs() }
                val outFile = File(targetDir, fileName)
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("image/png"), null)
                val uri = Uri.fromFile(outFile)
                PrayerBoardExportResult(uri = uri, displayLocation = outFile.absolutePath)
            }
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    suspend fun saveAndLaunchShare(
        context: Context,
        payload: PrayerBoardExportPayload
    ): PrayerBoardExportResult {
        val result = saveToGallery(context, payload)
        withContext(Dispatchers.Main) {
            val uri = result.uri
            if (uri != null) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "مواقيت الصلاة في ${payload.cityNameAr} — عبر تطبيق $APP_TITLE_FULL"
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, "مشاركة لوحة مواقيت الصلاة").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
        }
        return result
    }
}
