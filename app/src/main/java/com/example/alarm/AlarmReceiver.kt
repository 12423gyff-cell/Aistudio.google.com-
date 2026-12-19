package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra("alarm_id", -1)
        val currentTime = System.currentTimeMillis()
        
        Log.d("HISN_ALARM", "AlarmReceiver received alarm: $alarmId at $currentTime")

        if (alarmId != -1) {
            val lastFired = AlarmState.getLastFiredTime(context, alarmId)
            // Prevent duplicate firing within 10 seconds (10,000 ms)
            if (currentTime - lastFired < 10_000L) {
                Log.d("HISN_ALARM", "Duplicate alarm prevented for $alarmId (fired recently)")
                return
            }
            AlarmState.setLastFiredTime(context, alarmId, currentTime)
        }

        // Start Foreground AlarmAudioService to reliably ring and vibrate even when phone is locked or app is closed
        val serviceIntent = Intent(context, AlarmAudioService::class.java).apply {
            action = AlarmAudioService.ACTION_START_ALARM
            putExtras(intent)
        }
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
            Log.d("HISN_ALARM", "Started AlarmAudioService from AlarmReceiver")
        } catch (e: Exception) {
            Log.e("HISN_ALARM", "Failed to start AlarmAudioService: ${e.message}", e)
        }

        // Re-schedule or disable alarm
        if (alarmId != -1) {
            AlarmRepository.load(context)
            val alarm = AlarmRepository.alarmsFlow.value.find { it.id == alarmId }
            if (alarm != null) {
                val updatedAlarm = alarm.copy(lastFiredTime = currentTime)
                
                if (alarm.repeatMode == "مرة واحدة" || alarm.repeatMode == "Once" || alarm.repeatMode == "TEST") {
                    Log.d("HISN_ALARM", "Alarm is one-time, disabling alarmId: $alarmId")
                    AlarmRepository.updateAlarm(context, updatedAlarm.copy(isEnabled = false))
                } else {
                    Log.d("HISN_ALARM", "Alarm rescheduled for repeating alarmId: $alarmId")
                    AlarmRepository.updateAlarm(context, updatedAlarm)
                }
            } else {
                Log.e("HISN_ALARM", "Could not find alarm $alarmId in database to reschedule")
            }
        }
    }
}
