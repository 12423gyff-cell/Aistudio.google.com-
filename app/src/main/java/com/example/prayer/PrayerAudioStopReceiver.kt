package com.example.prayer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class PrayerAudioStopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Log.d("PrayerAudioStopReceiver", "Received stop audio action")
        PrayerAudioManager.getInstance(context).stopAudio()
    }
}
