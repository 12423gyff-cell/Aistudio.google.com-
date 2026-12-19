package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.model.Zikr
import com.example.model.ZikrNarrativeParser
import com.example.ui.resolveCleanCategoryLabel
import org.json.JSONArray
import java.io.InputStreamReader
import kotlin.random.Random

/**
 * Widget 1: Resizable Gallery-Style Daily Azkar Card Widget.
 * Renders the exact same luxury Zikr card as the app's Gallery PNG export (ZikrCardImageExporter),
 * automatically following system Dark (#161E27) and Light (#F7F3EA) modes, with clean
 * previous/next navigation arrows (› / ‹) to browse Azkar directly on the home screen.
 */
class AzkarDailyWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId, stepDirection = 0)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidget(context, appWidgetManager, appWidgetId, stepDirection = 0)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val step = when (intent.action) {
            ACTION_NEXT_RANDOM_ZIKR -> 1
            ACTION_PREV_ZIKR -> -1
            else -> return
        }
        val manager = AppWidgetManager.getInstance(context)
        val specificId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (specificId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            updateWidget(context, manager, specificId, stepDirection = step)
        } else {
            val ids = manager.getAppWidgetIds(ComponentName(context, AzkarDailyWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it, stepDirection = step) }
        }
    }

    companion object {
        const val ACTION_NEXT_RANDOM_ZIKR = "com.example.widget.ACTION_NEXT_RANDOM_ZIKR"
        const val ACTION_PREV_ZIKR = "com.example.widget.ACTION_PREV_ZIKR"
        private const val PREFS_NAME = "hisn_azkar_widget_prefs"

        private data class WidgetZikrEntry(
            val categoryId: Int,
            val chapterTitle: String,
            val zikr: Zikr
        )

        @Volatile
        private var cachedPool: List<WidgetZikrEntry>? = null

        private fun loadWidgetZikrPool(context: Context): List<WidgetZikrEntry> {
            cachedPool?.let { if (it.isNotEmpty()) return it }
            val result = mutableListOf<WidgetZikrEntry>()
            try {
                context.assets.open("hisn.json").use { stream ->
                    val jsonStr = InputStreamReader(stream, Charsets.UTF_8).readText()
                    val arr = JSONArray(jsonStr)
                    for (c in 0 until arr.length()) {
                        val catObj = arr.getJSONObject(c)
                        val rawTitle = catObj.optString("title", "أذكار المسلم")
                        val cleanTitle = resolveCleanCategoryLabel(rawTitle)
                        val catId = c + 1
                        val azkar = catObj.optJSONArray("azkar") ?: continue
                        for (z in 0 until azkar.length()) {
                            val item = azkar.getJSONObject(z)
                            // hisn.json stores dhikr text under "zekr"
                            val rawText = item.optString("zekr", "").ifBlank { item.optString("text", "") }.trim()
                            if (rawText.length in 14..320) {
                                val countVal = item.optString("count", "1").toIntOrNull() ?: item.optInt("count", 1)
                                val baseZikr = Zikr(
                                    id = item.optInt("Id", z + 1),
                                    text = rawText,
                                    count = countVal.coerceAtLeast(1),
                                    instructions = item.optString("reference", "").takeIf { it.isNotBlank() },
                                    hadithSource = item.optString("hadith_source", "").takeIf { it.isNotBlank() },
                                    hadithGrading = item.optString("hadith_grading", "").takeIf { it.isNotBlank() },
                                    hadithContext = item.optString("hadith_context", "").takeIf { it.isNotBlank() },
                                    hadithPreamble = item.optString("hadith_preamble", "").takeIf { it.isNotBlank() }
                                )
                                val parsedZikr = try {
                                    ZikrNarrativeParser.parse(baseZikr, rawTitle)
                                } catch (_: Exception) {
                                    baseZikr
                                }
                                result.add(
                                    WidgetZikrEntry(
                                        categoryId = catId,
                                        chapterTitle = cleanTitle,
                                        zikr = parsedZikr
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
            if (result.isEmpty()) {
                result.add(
                    WidgetZikrEntry(
                        categoryId = 1,
                        chapterTitle = "أذكار الصباح والمساء",
                        zikr = Zikr(
                            id = 1,
                            text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
                            count = 100,
                            hadithContext = "«كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ»",
                            hadithSource = "متفق عليه - رواه البخاري ومسلم",
                            hadithGrading = "صحيح"
                        )
                    )
                )
            }
            cachedPool = result
            return result
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            stepDirection: Int
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val pool = loadWidgetZikrPool(context)
            val savedIdx = prefs.getInt("zikr_idx_$appWidgetId", -1)
            val chosenIdx = when {
                savedIdx !in pool.indices -> {
                    val initialIdx = Random.nextInt(pool.size)
                    prefs.edit().putInt("zikr_idx_$appWidgetId", initialIdx).apply()
                    initialIdx
                }
                stepDirection > 0 -> {
                    val nextIdx = (savedIdx + 1) % pool.size
                    prefs.edit().putInt("zikr_idx_$appWidgetId", nextIdx).apply()
                    nextIdx
                }
                stepDirection < 0 -> {
                    val prevIdx = (savedIdx - 1 + pool.size) % pool.size
                    prefs.edit().putInt("zikr_idx_$appWidgetId", prevIdx).apply()
                    prevIdx
                }
                else -> savedIdx
            }

            val entry = pool[chosenIdx]
            val cardBitmap = WidgetCardRenderer.renderAzkarCardBitmap(
                context = context,
                zikr = entry.zikr,
                chapterTitle = entry.chapterTitle
            )

            val views = RemoteViews(context.packageName, R.layout.widget_azkar_daily)
            views.setImageViewBitmap(R.id.widget_azkar_card_image, cardBitmap)

            // Tap card -> open exact Hisn Al-Muslim chapter inside app
            val openIntent = Intent(context, MainActivity::class.java).apply {
                data = Uri.parse("hisn://category/${entry.categoryId}?fromAlarm=false")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                4000 + appWidgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_azkar_card_image, openPending)

            // Tap left arrow (‹) -> next Zikr
            val nextIntent = Intent(context, AzkarDailyWidgetProvider::class.java).apply {
                action = ACTION_NEXT_RANDOM_ZIKR
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val nextPending = PendingIntent.getBroadcast(
                context,
                4500 + appWidgetId,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_azkar_refresh_btn, nextPending)

            // Tap right arrow (›) -> previous Zikr
            val prevIntent = Intent(context, AzkarDailyWidgetProvider::class.java).apply {
                action = ACTION_PREV_ZIKR
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val prevPending = PendingIntent.getBroadcast(
                context,
                4700 + appWidgetId,
                prevIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_azkar_prev_btn, prevPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
