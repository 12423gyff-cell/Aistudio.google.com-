package com.example

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.example.model.SettingsManager
import com.example.ui.HisnAlMuslimApp
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private var crashDump by mutableStateOf<String?>(null)
    private var currentIntent by mutableStateOf<android.content.Intent?>(null)

    private fun enforceDisableForceDark() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window?.decorView?.isForceDarkAllowed = false
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentIntent = intent
    }

    override fun onResume() {
        super.onResume()
        enforceDisableForceDark()
        SettingsManager.getInstance(this).syncFromPrefs()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enforceDisableForceDark()
        currentIntent = intent

        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                com.example.model.ZikrData.loadData(applicationContext)
            } catch (e: Throwable) {
                e.printStackTrace()
            }
            try {
                com.example.prayer.PrayerAlarmScheduler.scheduleAll(applicationContext)
                com.example.prayer.SmartAzkarReminderScheduler.scheduleNext(applicationContext)
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }

        enableEdgeToEdge()

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, exception ->
            android.util.Log.e("MainActivity", "Uncaught exception on thread ${thread.name}", exception)
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                previousHandler?.uncaughtException(thread, exception)
            } else {
                val stackTrace = exception.stackTraceToString()
                runOnUiThread {
                    crashDump = stackTrace
                }
            }
        }

        val settingsManager = SettingsManager.getInstance(this)

        setContent {
            val themeMode by settingsManager.themeMode.collectAsState()
            val textSizeMultiplier by settingsManager.textSizeMultiplier.collectAsState()
            val accentColorIndex by settingsManager.appAccentColorIndex.collectAsState()
            val appFontChoice by settingsManager.appFontChoice.collectAsState()
            val prayerNumeralStyle by settingsManager.prayerNumeralStyle.collectAsState()

            // Strictly driven by saved app preference — completely isolated from OS dark mode / Force Dark
            val isDark = themeMode != 1
            val view = LocalView.current

            SideEffect {
                enforceDisableForceDark()
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !isDark
                insetsController.isAppearanceLightNavigationBars = !isDark
            }

            MyApplicationTheme(
                darkTheme = isDark,
                textSizeMultiplier = textSizeMultiplier,
                accentColorIndex = accentColorIndex,
                fontChoice = appFontChoice,
                prayerNumeralStyle = prayerNumeralStyle
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.onBackground
                    ) {
                        if (crashDump != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF7F1D1D))
                                    .verticalScroll(rememberScrollState())
                                    .padding(24.dp)
                            ) {
                                Text("CRASH DETECTED", color = Color.White)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(crashDump ?: "", color = Color.White)
                            }
                        } else {
                            HisnAlMuslimApp(intent = currentIntent, onIntentHandled = {
                                intent?.data = null
                                currentIntent = null
                            })
                        }
                    }
                }
            }
        }
    }
}
