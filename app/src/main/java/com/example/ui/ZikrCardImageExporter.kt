package com.example.ui

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.ReplacementSpan
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.ChapterTitleHelper
import com.example.model.Zikr
import com.example.ui.theme.MILAN_SALT_FEATURE_SETTINGS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Formats Arabic repetition counts naturally for copying and card export.
 */
fun formatArabicRepetitionPhrase(count: Int): String {
    return when (count) {
        0, 1 -> "يُقرأ مرة واحدة"
        2 -> "يُقرأ مرتين"
        3 -> "يُقرأ ثلاث مرات"
        4 -> "يُقرأ أربع مرات"
        5 -> "يُقرأ خمس مرات"
        6 -> "يُقرأ ست مرات"
        7 -> "يُقرأ سبع مرات"
        10 -> "يُقرأ عشر مرات"
        33 -> "يُقرأ ثلاثاً وثلاثين مرة"
        34 -> "يُقرأ أربعاً وثلاثين مرة"
        100 -> "يُقرأ مائة مرة"
        else -> "يُقرأ ${convertToArabicNumerals(count.toString())} مرات"
    }
}

/**
 * Resolves a clean, prominent Arabic chapter title for Copy/Share and Card Export headers,
 * with special prominence for Morning & Evening Azkar.
 */
fun resolveCleanCategoryLabel(categoryTitle: String): String {
    val raw = categoryTitle.trim()
    return when {
        raw.contains("الصباح") && raw.contains("المساء") -> "أذكار الصباح والمساء"
        raw.contains("الصباح") -> "أذكار الصباح"
        raw.contains("المساء") -> "أذكار المساء"
        else -> ChapterTitleHelper.getShortTitle(0, raw).ifBlank { raw }
    }
}

/**
 * Builds a beautifully structured, comprehensive Arabic text block for Copying & Sharing:
 * 1. Chapter title at the top (highlighted for Morning/Evening Azkar and all Hisn chapters)
 * 2. Full diacritized Dhikr / Quranic text
 * 3. Repetition guidance (when count > 1)
 * 4. Hadith narrative / virtue below the Dhikr
 * 5. Takhrīj source citation & authenticity grading
 */
fun formatZikrForCopyAndShare(zikr: Zikr, categoryTitle: String): String {
    val cleanCategory = resolveCleanCategoryLabel(categoryTitle)
    val categoryIcon = when {
        cleanCategory.contains("الصباح") && cleanCategory.contains("المساء") -> "☀️🌙"
        cleanCategory.contains("الصباح") -> "☀️"
        cleanCategory.contains("المساء") -> "🌙"
        else -> "❁"
    }

    val sb = StringBuilder()
    sb.appendLine("══════ $categoryIcon $cleanCategory $categoryIcon ══════")
    sb.appendLine()

    val formattedBody = formatQuranicText(zikr.text ?: "").trim()
    if (zikr.isQuran && !zikr.surahName.isNullOrBlank()) {
        sb.appendLine("﴿ ${zikr.surahName.trim()} ﴾")
    }
    sb.appendLine(formattedBody)

    if (zikr.count > 1) {
        sb.appendLine()
        sb.appendLine("🔁 التكرار: ${formatArabicRepetitionPhrase(zikr.count)}")
    }

    val hadithParts = buildList {
        val preamble = zikr.hadithPreamble?.trim().orEmpty()
        val context = zikr.hadithContext?.trim().orEmpty()
        if (preamble.isNotEmpty() && preamble != context) add(preamble)
        if (context.isNotEmpty()) add(context)
    }
    if (hadithParts.isNotEmpty()) {
        sb.appendLine()
        sb.appendLine("📜 الحديث والفضل:")
        sb.appendLine(hadithParts.joinToString("\n"))
    }

    val source = zikr.hadithSource?.trim().orEmpty()
    val grading = zikr.hadithGrading?.trim().orEmpty()
    if (source.isNotEmpty()) {
        sb.appendLine()
        val gradingSuffix = if (grading.isNotEmpty()) " ($grading)" else ""
        sb.appendLine("📖 التخريج: $source$gradingSuffix")
    }

    sb.appendLine()
    sb.append("────────────────────\nتطبيق حصن المسلم")
    return sb.toString().trim()
}

/**
 * Custom ReplacementSpan that draws the ornate golden Ayah frame (ic_ayah_frame.png)
 * with the centered Arabic-Indic verse number right inside StaticLayout lines.
 */
private class AyahMedalSpan(
    private val frameBitmap: Bitmap,
    private val arabicNumber: String,
    private val medalSizePx: Int,
    private val numberColor: Int,
    private val numberTypeface: Typeface?
) : ReplacementSpan() {

    override fun getSize(
        paint: Paint,
        text: CharSequence?,
        start: Int,
        end: Int,
        fm: Paint.FontMetricsInt?
    ): Int {
        return medalSizePx + 14
    }

    override fun draw(
        canvas: Canvas,
        text: CharSequence?,
        start: Int,
        end: Int,
        x: Float,
        top: Int,
        y: Int,
        bottom: Int,
        paint: Paint
    ) {
        val centerY = (top + bottom) / 2f
        val left = x + 7f
        val rectTop = centerY - medalSizePx / 2f
        val dstRect = RectF(left, rectTop, left + medalSizePx, rectTop + medalSizePx)
        canvas.drawBitmap(frameBitmap, null, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = numberColor
            typeface = Typeface.create(numberTypeface, Typeface.BOLD)
            textSize = medalSizePx * 0.36f
            textAlign = Paint.Align.CENTER
            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
        }
        val fm = numPaint.fontMetrics
        val textBaseline = centerY - (fm.ascent + fm.descent) / 2f
        canvas.drawText(arabicNumber, left + medalSizePx / 2f, textBaseline, numPaint)
    }
}

/**
 * Renders a crisp, high-resolution (1080px wide) PNG image of the Zikr card itself
 * (zero outer screen margins, zero click counter, app logo + "حِصْنُ المُسْلِمِ" header)
 * matching the exact v2 Light & Dark card design, and saves it directly into the device
 * Download folder / Gallery as a PNG.
 */
object ZikrCardImageExporter {

    private const val CARD_WIDTH = 1080
    private const val HORIZONTAL_PAD = 56
    private const val CONTENT_WIDTH = CARD_WIDTH - HORIZONTAL_PAD * 2
    private const val CARD_RADIUS = 64f

    suspend fun exportAndSaveToDownloads(
        context: Context,
        zikr: Zikr,
        categoryTitle: String,
        isDark: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bitmap = renderZikrCardBitmap(context, zikr, categoryTitle, isDark)
            val fileName = "hisn_zikr_${zikr.id}_${System.currentTimeMillis()}.png"
            val savedPath = savePngToDownloadsAndGallery(context, bitmap, fileName)
            bitmap.recycle()
            Result.success(savedPath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun renderZikrCardBitmap(
        context: Context,
        zikr: Zikr,
        categoryTitle: String,
        isDark: Boolean
    ): Bitmap {
        val milanTypeface = ResourcesCompat.getFont(context, R.font.arsenica_arabic_extrabold) ?: Typeface.SERIF
        val khalidTypeface = milanTypeface
        val bushraTypeface = milanTypeface

        val bannerBmp = decodeScaledBitmap(
            context,
            if (isDark) R.drawable.bg_surah_banner_dark else R.drawable.bg_surah_banner_light,
            CONTENT_WIDTH
        )
        val ayahFrameBmp = decodeScaledBitmap(context, R.drawable.ic_ayah_frame, 96)
        val ornamentBmp = decodeScaledBitmap(context, R.drawable.ic_hadith_ornament, 64)
        val openBookBmp = decodeScaledBitmap(context, R.drawable.ic_open_book, 72)
        val appLogoBmp = decodeScaledBitmap(context, R.drawable.app_logo_1782755246317, 132)

        // Exact v2 colors matching ZikrLuxuryCard
        val cardBgColor = if (isDark) Color.parseColor("#161E27") else Color.parseColor("#F7F3EA")
        val cardBorderColor = if (isDark) Color.parseColor("#C5A870") else Color.parseColor("#CBB486")
        val mainTextColor = if (isDark) Color.WHITE else Color.parseColor("#141414")
        val goldAccentColor = if (isDark) Color(0xFFD6BA7B) else Color(0xFF7A5C2E)
        val bannerTitleColor = if (isDark) Color.parseColor("#E6D2A2") else Color.parseColor("#141414")
        val basmalahColor = if (isDark) Color.parseColor("#CBB279") else Color.parseColor("#8C6D32")
        val hadithHeaderColor = if (isDark) Color.parseColor("#D6BA7B") else Color.parseColor("#7A5C2E")
        val hadithBodyColor = if (isDark) Color.parseColor("#F7F4EE") else Color.parseColor("#141414")
        val pillBgColor = if (isDark) Color.parseColor("#232B34") else Color.parseColor("#EFE8DA")
        val pillBorderColor = if (isDark) Color.parseColor("#C5A870") else Color.parseColor("#C6AE7E")
        val pillTextColor = if (isDark) Color.parseColor("#E6D2A2") else Color.parseColor("#5B4522")
        val sourceBgColor = if (isDark) Color.parseColor("#1C2530") else Color.parseColor("#EFE8DA")
        val sourceTextColor = if (isDark) Color.parseColor("#F2EFE9") else Color.parseColor("#1A1A1A")
        val gradingBgColor = if (isDark) Color.parseColor("#2E312B") else Color.parseColor("#E7DCC6")

        // TextPaints with Milan Titles + OpenType Stylistic Alternates (salt)
        val appNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldAccentColor
            typeface = Typeface.create(khalidTypeface, Typeface.BOLD)
            textSize = 46f
            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
        }
        val categoryPillPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pillTextColor
            typeface = Typeface.create(bushraTypeface, Typeface.BOLD)
            textSize = 31f
            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
        }
        val surahBannerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bannerTitleColor
            typeface = Typeface.create(khalidTypeface, Typeface.BOLD)
            textSize = 54f
            textAlign = Paint.Align.CENTER
            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
        }
        val basmalahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = basmalahColor
            typeface = Typeface.create(khalidTypeface, Typeface.BOLD)
            textSize = 46f
            textAlign = Paint.Align.CENTER
            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
        }
        val quranTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mainTextColor
            typeface = Typeface.create(khalidTypeface, Typeface.NORMAL)
            textSize = 56f
            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
        }
        val zikrTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mainTextColor
            typeface = Typeface.create(khalidTypeface, Typeface.BOLD)
            textSize = 56f
            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
        }
        val hadithHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = hadithHeaderColor
            typeface = Typeface.create(khalidTypeface, Typeface.BOLD)
            textSize = 35f
            textAlign = Paint.Align.CENTER
            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
        }
        val hadithBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = hadithBodyColor
            typeface = Typeface.create(khalidTypeface, Typeface.BOLD)
            textSize = 42f
            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
        }
        val sourcePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sourceTextColor
            typeface = Typeface.create(bushraTypeface, Typeface.BOLD)
            textSize = 32f
            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
        }
        val gradingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = hadithHeaderColor
            typeface = Typeface.create(bushraTypeface, Typeface.BOLD)
            textSize = 30f
            fontFeatureSettings = MILAN_SALT_FEATURE_SETTINGS
        }

        // Prepare draw blocks to measure exact dynamic height first
        val drawSteps = mutableListOf<(Canvas, Float) -> Float>()

        // 1. Header: App Logo + "حِصْنُ المُسْلِمِ" on right, Category + optional repeat pill on left
        val cleanCategory = resolveCleanCategoryLabel(categoryTitle)
        val showRepeatHint = zikr.count > 1
        drawSteps.add { canvas, y ->
            val headerHeight = 116f
            val centerY = y + headerHeight / 2f

            // Right side: Circular gold-bordered app logo
            val logoSize = 96f
            val logoRight = (CARD_WIDTH - HORIZONTAL_PAD).toFloat()
            val logoLeft = logoRight - logoSize
            val logoTop = centerY - logoSize / 2f
            drawCircularLogo(canvas, appLogoBmp, logoLeft, logoTop, logoSize, goldAccentColor)

            // App name beside logo (to the left of logo in RTL)
            val appName = "حِصْنُ المُسْلِمِ"
            val nameWidth = appNamePaint.measureText(appName)
            val nameX = logoLeft - 24f - nameWidth
            val nameFm = appNamePaint.fontMetrics
            val nameBaseline = centerY - (nameFm.ascent + nameFm.descent) / 2f
            canvas.drawText(appName, nameX, nameBaseline, appNamePaint)

            // Left side: Category pill (and subtle repetition count if > 1)
            val pillLabel = if (showRepeatHint) {
                "$cleanCategory  •  ${formatArabicRepetitionPhrase(zikr.count)}"
            } else {
                cleanCategory
            }
            val maxPillWidth = max(240f, nameX - HORIZONTAL_PAD - 24f)
            val truncatedLabel = ellipsizeToWidth(pillLabel, categoryPillPaint, maxPillWidth - 44f)
            val labelWidth = categoryPillPaint.measureText(truncatedLabel)
            val pillW = labelWidth + 44f
            val pillH = 60f
            val pillLeft = HORIZONTAL_PAD.toFloat()
            val pillTop = centerY - pillH / 2f
            val pillRect = RectF(pillLeft, pillTop, pillLeft + pillW, pillTop + pillH)

            val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pillBgColor }
            val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pillBorderColor
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            canvas.drawRoundRect(pillRect, 30f, 30f, pillFill)
            canvas.drawRoundRect(pillRect, 30f, 30f, pillStroke)

            val pillFm = categoryPillPaint.fontMetrics
            val pillBaseline = centerY - (pillFm.ascent + pillFm.descent) / 2f
            canvas.drawText(truncatedLabel, pillLeft + (pillW - labelWidth) / 2f, pillBaseline, categoryPillPaint)

            // Delicate horizontal golden divider under header
            val dividerY = y + headerHeight + 18f
            val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pillBorderColor
                alpha = if (isDark) 90 else 120
                strokeWidth = 2f
            }
            canvas.drawLine(HORIZONTAL_PAD.toFloat(), dividerY, (CARD_WIDTH - HORIZONTAL_PAD).toFloat(), dividerY, divPaint)

            dividerY + 34f
        }

        val formattedText = formatQuranicText(zikr.text ?: "")
        val isQuran = zikr.isQuran
        val isTripleMuawwidhat = zikr.surahName == "المُعَوِّذَاتُ الثَّلَاثُ" ||
            (formattedText.contains("قُلْ هُوَ اللَّهُ أَحَدٌ") &&
                formattedText.contains("قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ") &&
                formattedText.contains("قُلْ أَعُوذُ بِرَبِّ النَّاسِ"))

        fun addSurahBlock(surahTitle: String, versesText: String, showBasmalah: Boolean) {
            val bannerHeight = 166f
            drawSteps.add { canvas, y ->
                val rect = RectF(HORIZONTAL_PAD.toFloat(), y, (CARD_WIDTH - HORIZONTAL_PAD).toFloat(), y + bannerHeight)
                canvas.drawBitmap(bannerBmp, null, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                val fm = surahBannerPaint.fontMetrics
                val baseline = y + bannerHeight / 2f - (fm.ascent + fm.descent) / 2f
                canvas.drawText(surahTitle, CARD_WIDTH / 2f, baseline, surahBannerPaint)
                y + bannerHeight + 22f
            }

            if (showBasmalah) {
                drawSteps.add { canvas, y ->
                    val basmalah = "ـ ✧  بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ  ✧ ـ"
                    val fm = basmalahPaint.fontMetrics
                    val h = fm.descent - fm.ascent
                    canvas.drawText(basmalah, CARD_WIDTH / 2f, y - fm.ascent, basmalahPaint)
                    y + h + 24f
                }
            }

            val spannable = buildQuranSpannableWithMedals(
                text = versesText,
                frameBitmap = ayahFrameBmp,
                medalSizePx = 68,
                numberColor = goldAccentColor,
                typeface = khalidTypeface
            )
            val layout = buildRtlStaticLayout(spannable, quranTextPaint, CONTENT_WIDTH - 16, 1.55f)
            drawSteps.add { canvas, y ->
                canvas.save()
                canvas.translate(HORIZONTAL_PAD + 8f, y)
                layout.draw(canvas)
                canvas.restore()
                y + layout.height + 34f
            }
        }

        fun addHadithBoxBlock(titleText: String?, bodyText: String) {
            val boxPadH = 68
            val boxPadV = 54
            val innerW = CONTENT_WIDTH - boxPadH * 2
            val bodyLayout = buildRtlStaticLayout(bodyText, hadithBodyPaint, innerW, 1.48f)
            val headerRowH = if (titleText != null) 66f else 0f
            val totalBoxH = boxPadV * 2 + headerRowH + bodyLayout.height

            drawSteps.add { canvas, y ->
                val rect = RectF(HORIZONTAL_PAD.toFloat(), y, (CARD_WIDTH - HORIZONTAL_PAD).toFloat(), y + totalBoxH)
                drawCrispHadithFrame(canvas, rect, isDark)

                var curY = y + boxPadV
                if (titleText != null) {
                    val headerTextW = hadithHeaderPaint.measureText(titleText)
                    val ornSize = 40f
                    val centerY = curY + 22f
                    val fm = hadithHeaderPaint.fontMetrics
                    val baseline = centerY - (fm.ascent + fm.descent) / 2f
                    canvas.drawText(titleText, CARD_WIDTH / 2f, baseline, hadithHeaderPaint)

                    val rightOrnX = CARD_WIDTH / 2f + headerTextW / 2f + 16f
                    val leftOrnX = CARD_WIDTH / 2f - headerTextW / 2f - 16f - ornSize
                    val ornPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawBitmap(ornamentBmp, null, RectF(rightOrnX, centerY - ornSize / 2f, rightOrnX + ornSize, centerY + ornSize / 2f), ornPaint)
                    canvas.drawBitmap(ornamentBmp, null, RectF(leftOrnX, centerY - ornSize / 2f, leftOrnX + ornSize, centerY + ornSize / 2f), ornPaint)
                    curY += headerRowH
                }

                canvas.save()
                canvas.translate(HORIZONTAL_PAD + boxPadH.toFloat(), curY)
                bodyLayout.draw(canvas)
                canvas.restore()

                y + totalBoxH + 34f
            }
        }

        // 2. Main Sacred Content
        if (isQuran) {
            if (isTripleMuawwidhat) {
                addSurahBlock(
                    "سُورَةُ الإِخْلَاصِ",
                    "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾ اللَّهُ الصَّمَدُ ﴿٢﴾ لَمْ يَلِدْ وَلَمْ يُولَدْ ﴿٣﴾ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ ﴿٤﴾",
                    true
                )
                addSurahBlock(
                    "سُورَةُ الفَلَقِ",
                    "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ﴿١﴾ مِن شَرِّ مَا خَلَقَ ﴿٢﴾ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ﴿٣﴾ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ﴿٤﴾ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ ﴿٥﴾",
                    true
                )
                addSurahBlock(
                    "سُورَةُ النَّاسِ",
                    "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ﴿١﴾ مَلِكِ النَّاسِ ﴿٢﴾ إِلَهِ النَّاسِ ﴿٣﴾ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ﴿٤﴾ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ﴿٥﴾ مِنَ الْجِنَّةِ وَالنَّاسِ ﴿٦﴾",
                    true
                )
            } else {
                val surahTitle = zikr.surahName ?: "آيَةٌ قُرْآنِيَّةٌ كَرِيمَةٌ"
                val hasBasmalah = (surahTitle.contains("الإخلاص") || surahTitle.contains("الإِخْلَاصِ") ||
                    surahTitle.contains("الفلق") || surahTitle.contains("الفَلَقِ") ||
                    surahTitle.contains("الناس") || surahTitle.contains("النَّاسِ") ||
                    surahTitle.contains("الملك") || surahTitle.contains("المُلْكِ") ||
                    surahTitle.contains("الكافرون") || surahTitle.contains("الكَافِرُونَ") ||
                    surahTitle.contains("الفاتحة") || surahTitle.contains("الفَاتِحَةِ")) &&
                    !surahTitle.contains("البَقَرَةِ") && !surahTitle.contains("آلِ عِمْرَانَ")
                addSurahBlock(surahTitle, formattedText, hasBasmalah)
            }

            if (!zikr.hadithContext.isNullOrBlank()) {
                addHadithBoxBlock("نَصُّ الْحَدِيثِ الشَّرِيفِ وَسِيَاقُ الرِّوَايَةِ", zikr.hadithContext)
            }
        } else {
            if (!zikr.hadithPreamble.isNullOrBlank() && zikr.hadithPreamble != zikr.hadithContext) {
                addHadithBoxBlock(null, zikr.hadithPreamble)
            }
            if (!zikr.hadithContext.isNullOrBlank()) {
                addHadithBoxBlock("نَصُّ الْحَدِيثِ الشَّرِيفِ وَسِيَاقُ الرِّوَايَةِ", zikr.hadithContext)
            }

            val zikrLayout = buildRtlStaticLayout(formattedText, zikrTextPaint, CONTENT_WIDTH - 24, 1.55f)
            drawSteps.add { canvas, y ->
                canvas.save()
                canvas.translate(HORIZONTAL_PAD + 12f, y)
                zikrLayout.draw(canvas)
                canvas.restore()
                y + zikrLayout.height + 38f
            }
        }

        // 3. Hadith Source Citation & Grading Bar (Smart 1-row vs 2-row anti-squishing reflow)
        if (!zikr.hadithSource.isNullOrBlank()) {
            val cleanSource = zikr.hadithSource.trim().replace(Regex("\\s+"), " ")
            val gradingText = zikr.hadithGrading?.trim().orEmpty()
            val gradingW = if (gradingText.isNotEmpty()) {
                (gradingPaint.measureText(gradingText) + 56f).coerceAtMost(CONTENT_WIDTH - 48f)
            } else {
                0f
            }
            val bookSize = 52f
            val fullTextW = (CONTENT_WIDTH - 76 - bookSize.toInt()).coerceAtLeast(360)
            val singleRowTextW = (fullTextW - (if (gradingW > 0f) gradingW.toInt() + 28 else 0))

            val singleRowCandidate = if (gradingText.isEmpty() ||
                (singleRowTextW >= (CONTENT_WIDTH * 0.54f).toInt() && gradingW <= CONTENT_WIDTH * 0.40f)
            ) {
                buildRtlStaticLayout(
                    cleanSource,
                    sourcePaint,
                    singleRowTextW.coerceAtLeast(320),
                    1.32f,
                    Layout.Alignment.ALIGN_NORMAL
                )
            } else {
                null
            }

            val useSingleRow = gradingText.isEmpty() ||
                (singleRowCandidate != null && singleRowCandidate.lineCount <= 2)

            val srcLayout = if (useSingleRow && singleRowCandidate != null) {
                singleRowCandidate
            } else {
                buildRtlStaticLayout(
                    cleanSource,
                    sourcePaint,
                    fullTextW,
                    1.34f,
                    Layout.Alignment.ALIGN_NORMAL
                )
            }

            val gH = 54f
            val barH = if (useSingleRow) {
                max(92f, srcLayout.height + 44f)
            } else {
                val topRowH = max(bookSize, srcLayout.height.toFloat())
                24f + topRowH + 22f + gH + 24f
            }

            drawSteps.add { canvas, y ->
                val rect = RectF(HORIZONTAL_PAD.toFloat(), y, (CARD_WIDTH - HORIZONTAL_PAD).toFloat(), y + barH)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sourceBgColor }
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = pillBorderColor
                    alpha = if (isDark) 130 else 170
                    style = Paint.Style.STROKE
                    strokeWidth = 2.5f
                }
                canvas.drawRoundRect(rect, 32f, 32f, bgPaint)
                canvas.drawRoundRect(rect, 32f, 32f, borderPaint)

                val bookRight = rect.right - 28f
                val bookLeft = bookRight - bookSize

                if (useSingleRow) {
                    val centerY = y + barH / 2f
                    val bookRect = RectF(bookLeft, centerY - bookSize / 2f, bookRight, centerY + bookSize / 2f)
                    canvas.drawBitmap(openBookBmp, null, bookRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

                    val textLeft = bookLeft - 20f - srcLayout.width
                    val textTop = centerY - srcLayout.height / 2f
                    canvas.save()
                    canvas.translate(textLeft, textTop)
                    srcLayout.draw(canvas)
                    canvas.restore()

                    if (gradingText.isNotEmpty()) {
                        val gRect = RectF(rect.left + 24f, centerY - gH / 2f, rect.left + 24f + gradingW, centerY + gH / 2f)
                        val gFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gradingBgColor }
                        val gStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = pillBorderColor
                            style = Paint.Style.STROKE
                            strokeWidth = 2.2f
                        }
                        canvas.drawRoundRect(gRect, 27f, 27f, gFill)
                        canvas.drawRoundRect(gRect, 27f, 27f, gStroke)

                        val gFm = gradingPaint.fontMetrics
                        val gTextW = gradingPaint.measureText(gradingText)
                        val gBaseline = centerY - (gFm.ascent + gFm.descent) / 2f
                        canvas.drawText(gradingText, gRect.left + (gradingW - gTextW) / 2f, gBaseline, gradingPaint)
                    }
                } else {
                    // Clean 2-row stacked layout: Row 1 full-width source, Row 2 end-aligned grading pill
                    val topPad = y + 24f
                    val topRowH = max(bookSize, srcLayout.height.toFloat())
                    val bookRect = RectF(bookLeft, topPad + 2f, bookRight, topPad + 2f + bookSize)
                    canvas.drawBitmap(openBookBmp, null, bookRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

                    val textLeft = bookLeft - 20f - srcLayout.width
                    canvas.save()
                    canvas.translate(textLeft, topPad)
                    srcLayout.draw(canvas)
                    canvas.restore()

                    val divY = topPad + topRowH + 11f
                    val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = pillBorderColor
                        alpha = if (isDark) 65 else 85
                        strokeWidth = 1.6f
                    }
                    canvas.drawLine(rect.left + 28f, divY, rect.right - 28f, divY, divPaint)

                    val pillTop = topPad + topRowH + 22f
                    val pillCenterY = pillTop + gH / 2f
                    val gRect = RectF(rect.left + 24f, pillTop, rect.left + 24f + gradingW, pillTop + gH)
                    val gFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gradingBgColor }
                    val gStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = pillBorderColor
                        style = Paint.Style.STROKE
                        strokeWidth = 2.2f
                    }
                    canvas.drawRoundRect(gRect, 27f, 27f, gFill)
                    canvas.drawRoundRect(gRect, 27f, 27f, gStroke)

                    val gFm = gradingPaint.fontMetrics
                    val safeLabel = ellipsizeToWidth(gradingText, gradingPaint, gradingW - 32f)
                    val gTextW = gradingPaint.measureText(safeLabel)
                    val gBaseline = pillCenterY - (gFm.ascent + gFm.descent) / 2f
                    canvas.drawText(safeLabel, gRect.left + (gradingW - gTextW) / 2f, gBaseline, gradingPaint)
                }

                y + barH + 20f
            }
        }

        // Dry-run measurement pass to calculate exact card height (zero clipping, zero extra padding)
        val dummyCanvas = Canvas(Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888))
        var measuredY = 48f
        for (step in drawSteps) {
            measuredY = step(dummyCanvas, measuredY)
        }
        val totalHeight = (measuredY + 28f).roundToInt().coerceAtLeast(420)

        // Final crisp rendering pass directly onto the edge-to-edge card bitmap
        val outBitmap = Bitmap.createBitmap(CARD_WIDTH, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)
        canvas.drawColor(Color.TRANSPARENT)

        val cardRect = RectF(2f, 2f, CARD_WIDTH - 2f, totalHeight - 2f)
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBgColor }
        val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cardBorderColor
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(cardRect, CARD_RADIUS, CARD_RADIUS, cardFillPaint)
        canvas.drawRoundRect(cardRect, CARD_RADIUS, CARD_RADIUS, cardStrokePaint)

        var currentY = 48f
        for (step in drawSteps) {
            currentY = step(canvas, currentY)
        }

        // Clean up intermediate decoded bitmaps
        listOf(bannerBmp, ayahFrameBmp, ornamentBmp, openBookBmp, appLogoBmp).forEach {
            if (!it.isRecycled) it.recycle()
        }

        return outBitmap
    }

    private fun drawCrispHadithFrame(canvas: Canvas, rect: RectF, isDark: Boolean) {
        val bgFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) Color.parseColor("#141C25") else Color.parseColor("#F6F1E6")
            style = Paint.Style.FILL
        }
        val outerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) Color.parseColor("#C8AA6E") else Color.parseColor("#B89B62")
            style = Paint.Style.STROKE
            strokeWidth = 4.2f
        }
        val innerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) Color.parseColor("#99C8AA6E") else Color.parseColor("#99B89B62")
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
        }

        canvas.drawRoundRect(rect, 38f, 38f, bgFill)
        canvas.drawRoundRect(rect, 38f, 38f, outerStroke)

        val inset = 16f
        val notchR = 24f
        val l = rect.left + inset
        val t = rect.top + inset
        val r = rect.right - inset
        val b = rect.bottom - inset
        val innerPath = Path().apply {
            moveTo(l + notchR, t)
            lineTo(r - notchR, t)
            arcTo(RectF(r - notchR, t - notchR, r + notchR, t + notchR), 180f, -90f, false)
            lineTo(r, b - notchR)
            arcTo(RectF(r - notchR, b - notchR, r + notchR, b + notchR), 270f, -90f, false)
            lineTo(l + notchR, b)
            arcTo(RectF(l - notchR, b - notchR, l + notchR, b + notchR), 0f, -90f, false)
            lineTo(l, t + notchR)
            arcTo(RectF(l - notchR, t - notchR, l + notchR, t + notchR), 90f, -90f, false)
            close()
        }
        canvas.drawPath(innerPath, innerStroke)
    }

    private fun Color(hex: Long): Int = hex.toInt()

    private fun decodeScaledBitmap(context: Context, resId: Int, targetWidth: Int): Bitmap {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        var sample = 1
        while (opts.outWidth / (sample * 2) >= targetWidth) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
    }

    private fun drawCircularLogo(
        canvas: Canvas,
        logoBmp: Bitmap,
        left: Float,
        top: Float,
        size: Float,
        borderColor: Int
    ) {
        val radius = size / 2f
        val cx = left + radius
        val cy = top + radius
        val saveCount = canvas.save()
        val clipPath = Path().apply { addCircle(cx, cy, radius - 3f, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        canvas.drawBitmap(logoBmp, null, RectF(left, top, left + size, top + size), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restoreToCount(saveCount)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
        }
        canvas.drawCircle(cx, cy, radius - 2.5f, ringPaint)
    }

    private fun ellipsizeToWidth(text: String, paint: TextPaint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var trimmed = text
        while (trimmed.length > 3 && paint.measureText("$trimmed…") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        return "$trimmed…"
    }

    private fun buildQuranSpannableWithMedals(
        text: String,
        frameBitmap: Bitmap,
        medalSizePx: Int,
        numberColor: Int,
        typeface: Typeface?
    ): SpannableStringBuilder {
        val builder = SpannableStringBuilder()
        val regex = Regex("[﴿\\(\\[]\\s*([0-9٠-٩]+)\\s*[﴾\\)\\]]")
        var lastIndex = 0
        for (match in regex.findAll(text)) {
            if (match.range.first > lastIndex) {
                builder.append(text.substring(lastIndex, match.range.first))
            }
            val rawNum = match.groupValues[1].trim()
            val arabicNum = convertToArabicNumerals(rawNum)
            val spanStart = builder.length
            builder.append(" $arabicNum ")
            builder.setSpan(
                AyahMedalSpan(frameBitmap, arabicNum, medalSizePx, numberColor, typeface),
                spanStart,
                builder.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            lastIndex = match.range.last + 1
        }
        if (lastIndex < text.length) {
            builder.append(text.substring(lastIndex))
        }
        return builder
    }

    private fun buildRtlStaticLayout(
        text: CharSequence,
        paint: TextPaint,
        width: Int,
        lineSpacingMult: Float,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_CENTER
    ): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(alignment)
            .setLineSpacing(0f, lineSpacingMult)
            .setIncludePad(true)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .build()
    }

    private fun savePngToDownloadsAndGallery(
        context: Context,
        bitmap: Bitmap,
        fileName: String
    ): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/HisnAlMuslim")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("تعذر إنشاء ملف الصورة في مجلد التنزيلات")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        throw IllegalStateException("تعذر ضغط الصورة بصيغة PNG")
                    }
                } ?: throw IllegalStateException("تعذر فتح مسار الحفظ")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            return "Download/HisnAlMuslim/$fileName"
        } else {
            @Suppress("DEPRECATION")
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val targetDir = File(downloadsDir, "HisnAlMuslim").apply { if (!exists()) mkdirs() }
            val outFile = File(targetDir, fileName)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("image/png"), null)
            return outFile.absolutePath
        }
    }
}
