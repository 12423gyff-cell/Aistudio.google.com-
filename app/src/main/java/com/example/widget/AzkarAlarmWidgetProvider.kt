package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.alarm.AlarmItem
import com.example.alarm.AlarmRepository
import java.util.Locale

/**
 * Widget 4: Resizable Azkar Alarm Quick Control Widget.
 * Displays a sleek iOS-style live clock + up to 3 saved Azkar alarms with direct one-tap ON/OFF
 * toggling (rescheduling AlarmScheduler immediately) and a '+' shortcut into AzkarAlarmScreen.
 */
class AzkarAlarmWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (AlarmRepository.alarmsFlow.value.isEmpty()) {
            AlarmRepository.load(context)
        }
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE_ALARM -> {
                val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
                if (alarmId != -1) {
                    if (AlarmRepository.alarmsFlow.value.isEmpty()) {
                        AlarmRepository.load(context)
                    }
                    val target = AlarmRepository.alarmsFlow.value.find { it.id == alarmId }
                    if (target != null) {
                        AlarmRepository.updateAlarm(context, target.copy(isEnabled = !target.isEnabled))
                    }
                }
                refreshAll(context)
            }
            ACTION_ALARM_SYNC -> {
                refreshAll(context)
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_ALARM = "com.example.widget.ACTION_TOGGLE_ALARM"
        const val ACTION_ALARM_SYNC = "com.example.widget.ACTION_ALARM_SYNC"
        const val EXTRA_ALARM_ID = "extra_alarm_id"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, AzkarAlarmWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun formatAlarmTimeAr(hour24: Int, minute: Int): String {
            val isPm = hour24 >= 12
            val h12 = if (hour24 % 12 == 0) 12 else hour24 % 12
            val suffix = if (isPm) "م" else "ص"
            return String.format(Locale.US, "%02d:%02d %s", h12, minute, suffix)
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            if (AlarmRepository.alarmsFlow.value.isEmpty()) {
                AlarmRepository.load(context)
            }
            val alarms: List<AlarmItem> = AlarmRepository.alarmsFlow.value
                .sortedWith(compareByDescending<AlarmItem> { it.isEnabled }.thenBy { it.hour * 60 + it.minute })
                .take(3)

            val views = RemoteViews(context.packageName, R.layout.widget_azkar_alarm)

            // Open Alarm screen on header or + button tap
            val openIntent = Intent(context, MainActivity::class.java).apply {
                data = Uri.parse("hisn://alarm")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                7000 + appWidgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_alarm_header, openPending)
            views.setOnClickPendingIntent(R.id.widget_alarm_add_btn, openPending)
            views.setOnClickPendingIntent(R.id.widget_alarm_empty, openPending)

            val rowSpecs = listOf(
                Triple(R.id.widget_alarm_row_1, R.id.widget_alarm_time_1, Pair(R.id.widget_alarm_label_1, R.id.widget_alarm_toggle_1)),
                Triple(R.id.widget_alarm_row_2, R.id.widget_alarm_time_2, Pair(R.id.widget_alarm_label_2, R.id.widget_alarm_toggle_2)),
                Triple(R.id.widget_alarm_row_3, R.id.widget_alarm_time_3, Pair(R.id.widget_alarm_label_3, R.id.widget_alarm_toggle_3))
            )

            if (alarms.isEmpty()) {
                views.setViewVisibility(R.id.widget_alarm_empty, View.VISIBLE)
                rowSpecs.forEach { (rowId, _, _) -> views.setViewVisibility(rowId, View.GONE) }
            } else {
                views.setViewVisibility(R.id.widget_alarm_empty, View.GONE)
                rowSpecs.forEachIndexed { index, (rowId, timeId, labelAndToggle) ->
                    val (labelId, toggleId) = labelAndToggle
                    val alarm = alarms.getOrNull(index)
                    if (alarm == null) {
                        views.setViewVisibility(rowId, View.GONE)
                    } else {
                        views.setViewVisibility(rowId, View.VISIBLE)
                        views.setTextViewText(timeId, formatAlarmTimeAr(alarm.hour, alarm.minute))
                        views.setTextViewText(labelId, alarm.linkedZikrTitle.ifBlank { "تذكير بالأذكار" })

                        if (alarm.isEnabled) {
                            views.setTextViewText(toggleId, "مفعّل")
                            views.setInt(toggleId, "setBackgroundResource", R.drawable.widget_btn_gold_pill)
                            views.setTextColor(toggleId, Color.parseColor("#1A1204"))
                            views.setTextColor(timeId, Color.WHITE)
                        } else {
                            views.setTextViewText(toggleId, "متوقف")
                            views.setInt(toggleId, "setBackgroundResource", R.drawable.widget_btn_surface_pill)
                            views.setTextColor(toggleId, Color.parseColor("#CCFFFFFF"))
                            views.setTextColor(timeId, Color.parseColor("#88FFFFFF"))
                        }

                        // Direct one-tap toggle broadcast
                        val toggleIntent = Intent(context, AzkarAlarmWidgetProvider::class.java).apply {
                            action = ACTION_TOGGLE_ALARM
                            data = Uri.parse("hisn-widget-alarm://${alarm.id}/$index")
                            putExtra(EXTRA_ALARM_ID, alarm.id)
                        }
                        val togglePending = PendingIntent.getBroadcast(
                            context,
                            7200 + appWidgetId * 10 + index,
                            toggleIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(toggleId, togglePending)
                        views.setOnClickPendingIntent(rowId, openPending)
                    }
                }
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
