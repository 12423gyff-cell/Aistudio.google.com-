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
import com.example.model.TasbeehRepository

/**
 * Widget 3: Resizable Cosmic Misbaha & Tasbeeh Home Screen Widget.
 * Renders a high-DPI visual replica of TasbeehScreen (cosmic Milky Way background, golden arch,
 * frosted navy-gold Dhikr plaque, glowing counter circle + 3 diamonds, and curved Misbaha beads + golden tassel),
 * supporting direct +1 tap on the card, top-left reset, and top-right deep-link to TasbeehScreen.
 */
class TasbeehQuickWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        TasbeehRepository.loadIfNeeded(context)
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        TasbeehRepository.loadIfNeeded(context)
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TASBEEH_INCREMENT -> {
                TasbeehRepository.loadIfNeeded(context)
                TasbeehRepository.increment(context)
                refreshAll(context)
            }
            ACTION_TASBEEH_RESET -> {
                TasbeehRepository.loadIfNeeded(context)
                TasbeehRepository.resetCurrentCount(context)
                refreshAll(context)
            }
            ACTION_TASBEEH_SYNC -> {
                TasbeehRepository.loadIfNeeded(context)
                refreshAll(context)
            }
        }
    }

    companion object {
        const val ACTION_TASBEEH_INCREMENT = "com.example.widget.ACTION_TASBEEH_INCREMENT"
        const val ACTION_TASBEEH_RESET = "com.example.widget.ACTION_TASBEEH_RESET"
        const val ACTION_TASBEEH_SYNC = "com.example.widget.ACTION_TASBEEH_SYNC"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TasbeehQuickWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            TasbeehRepository.loadIfNeeded(context)
            val state = TasbeehRepository.state.value
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 220).coerceAtLeast(150)
            val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, minW).coerceAtLeast(minW)
            val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 240).coerceAtLeast(160)
            val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, minH).coerceAtLeast(minH)
            val widthDp = ((minW + maxW) / 2).coerceAtLeast(160)
            val heightDp = ((minH + maxH) / 2).coerceAtLeast(170)

            val bitmap = WidgetCardRenderer.renderTasbeehWidgetBitmap(
                context = context,
                widthDp = widthDp,
                heightDp = heightDp,
                item = state.selectedItem,
                currentCount = state.currentCount,
                targetCount = state.targetCount,
                beadStyle = state.beadStyle
            )

            val views = RemoteViews(context.packageName, R.layout.widget_tasbeeh_quick)
            views.setImageViewBitmap(R.id.widget_tasbeeh_card_image, bitmap)

            // Tap anywhere on the cosmic Tasbeeh card -> +1 increment
            val incIntent = Intent(context, TasbeehQuickWidgetProvider::class.java).apply {
                action = ACTION_TASBEEH_INCREMENT
            }
            val incPending = PendingIntent.getBroadcast(
                context,
                6000 + appWidgetId,
                incIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_tasbeeh_card_image, incPending)

            // Top-left Reset button
            val resetIntent = Intent(context, TasbeehQuickWidgetProvider::class.java).apply {
                action = ACTION_TASBEEH_RESET
            }
            val resetPending = PendingIntent.getBroadcast(
                context,
                6200 + appWidgetId,
                resetIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_tasbeeh_reset_btn, resetPending)

            // Top-right Open Full TasbeehScreen button
            val openIntent = Intent(context, MainActivity::class.java).apply {
                data = Uri.parse("hisn://tasbeeh")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                6400 + appWidgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_tasbeeh_open_btn, openPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
