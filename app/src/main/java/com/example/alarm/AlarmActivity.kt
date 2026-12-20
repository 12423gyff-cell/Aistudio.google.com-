package com.example.alarm

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.rounded.NotificationsActive
import com.example.MainActivity
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.icu.util.IslamicCalendar

@Suppress("DEPRECATION")
class AlarmActivity : ComponentActivity() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

        @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        android.util.Log.d("HISN_ALARM", "8. AlarmActivity launched for alarmId: ${intent.getIntExtra("alarm_id", -1)}")
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.decorView.isForceDarkAllowed = false
        }

        val isPrayerAlarm = intent.getBooleanExtra("is_prayer_alarm", false)
        val prayerName = intent.getStringExtra("prayer_name") ?: ""
        val audioType = intent.getStringExtra("audio_type") ?: "ADHAN" // "ADHAN" or "IQAMAH"
        val zikrTitle = intent.getStringExtra("zikr_title") ?: (if (isPrayerAlarm) {
            if (audioType == "ADHAN") "أذان صلاة $prayerName" else "إقامة صلاة $prayerName"
        } else "أذكار الصباح")
        
        val linkedZikrId = intent.getIntExtra("linked_zikr_id", -1)
        val displayZikrTitle = when {
            isPrayerAlarm && audioType == "ADHAN" -> "🕌 أذان صلاة $prayerName"
            isPrayerAlarm && audioType == "IQAMAH" -> "📢 إقامة صلاة $prayerName"
            zikrTitle == "أذكار الصباح" -> "☀️ أذكار الصباح"
            zikrTitle == "أذكار المساء" -> "🌙 أذكار المساء"
            zikrTitle == "أذكار النوم" -> "🛏 أذكار النوم"
            zikrTitle == "أذكار الصلاة" -> "🕌 أذكار الصلاة"
            else -> zikrTitle
        }
        val defaultSound = if (isPrayerAlarm) {
            if (audioType == "ADHAN") "raw:adhan" else "raw:iqamah"
        } else AlarmSoundPlayer.KEY_ALARM_SOUND_1
        val rawSoundExtra = intent.getStringExtra("sound") ?: defaultSound
        val sound = if (isPrayerAlarm) rawSoundExtra else AlarmSoundPlayer.normalizeLegacyAzkarSoundKey(rawSoundExtra)
        val useVibration = intent.getBooleanExtra("vibration", true)
        val volume = intent.getFloatExtra("volume", 0.8f)
        val autoOpen = intent.getBooleanExtra("auto_open", false)
        val isLooping = if (isPrayerAlarm) false else true

        if (!AlarmAudioService.isRinging && !com.example.prayer.PrayerAudioService.isPlaying) {
            if (useVibration) {
                vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vibratorManager.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 1000, 1000), 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(longArrayOf(0, 1000, 1000), 0)
                }
            }

            mediaPlayer = AlarmSoundPlayer.createAndStartPlayer(
                context = this,
                soundKey = sound,
                volume = volume,
                looping = isLooping,
                allowPrayerAudio = isPrayerAlarm
            )
            mediaPlayer?.setOnCompletionListener {
                if (isPrayerAlarm) {
                    // Adhan or Iqamah finishes playing once
                    android.util.Log.d("HISN_ALARM", "Prayer sound finished playing naturally.")
                }
            }
        }

        setContent {
            var currentTime by remember { mutableStateOf("") }
            var amPm by remember { mutableStateOf("") }
            var dayStr by remember { mutableStateOf("") }
            var hijriDateStr by remember { mutableStateOf("") }
            var gregDateStr by remember { mutableStateOf("") }
            
            LaunchedEffect(Unit) {
                val gregorianFormat = SimpleDateFormat("d MMMM yyyy", java.util.Locale.forLanguageTag("ar"))
                val dayFormat = SimpleDateFormat("EEEE", java.util.Locale.forLanguageTag("ar"))
                
                while (true) {
                    val date = Date()
                    val cal = java.util.Calendar.getInstance()
                    val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
                    val minute = cal.get(java.util.Calendar.MINUTE)
                    val displayHour = if (hour % 12 == 0) 12 else hour % 12
                    val displayMinute = String.format(java.util.Locale.US, "%02d", minute)
                    currentTime = "$displayHour:$displayMinute"
                    amPm = if (hour < 12) "صباحاً" else "مساءً"
                    
                    gregDateStr = gregorianFormat.format(date)
                    dayStr = dayFormat.format(date)
                    
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        val islamicCal = IslamicCalendar()
                        val day = islamicCal.get(IslamicCalendar.DAY_OF_MONTH)
                        val month = islamicCal.get(IslamicCalendar.MONTH)
                        val year = islamicCal.get(IslamicCalendar.YEAR)
                        val hijriMonths = arrayOf("محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة")
                        val monthName = if (month in 0..11) hijriMonths[month] else ""
                        hijriDateStr = "$day $monthName $year"
                    }
                    
                    delay(1000)
                }
            }

            val alarmSettingsManager = remember { com.example.model.SettingsManager.getInstance(this@AlarmActivity) }
            val alarmFontChoice by alarmSettingsManager.appFontChoice.collectAsState()
            MyApplicationTheme(fontChoice = alarmFontChoice) {
                var isVisible by remember { mutableStateOf(false) }
                var isDismissing by remember { mutableStateOf(false) }
                val coroutineScope = rememberCoroutineScope()
                
                LaunchedEffect(Unit) {
                    isVisible = true
                }
                
                val alphaAnim by animateFloatAsState(
                    targetValue = if (isVisible && !isDismissing) 1f else 0f,
                    animationSpec = tween(durationMillis = 400, easing = LinearOutSlowInEasing),
                    label = "alpha"
                )
                
                val scaleAnim by animateFloatAsState(
                    targetValue = if (isVisible) (if (isDismissing) 0.9f else 1f) else 0.8f,
                    animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
                    label = "scale"
                )
                
                val cardOffsetAnim by animateDpAsState(
                    targetValue = if (isVisible && !isDismissing) 0.dp else 40.dp,
                    animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                    label = "cardOffset"
                )
                
                val buttonsOffsetAnim by animateDpAsState(
                    targetValue = if (isVisible && !isDismissing) 0.dp else 60.dp,
                    animationSpec = tween(durationMillis = 450, delayMillis = 50, easing = FastOutSlowInEasing),
                    label = "buttonsOffset"
                )

                val infiniteTransition = rememberInfiniteTransition(label = "bg_anim")
                val translationY by infiniteTransition.animateFloat(
                    initialValue = -50f, targetValue = 50f,
                    animationSpec = infiniteRepeatable(tween(6000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                    label = "light_anim"
                )
                
                val DeepBlack = Color(0xFF050505)
                val DarkNavy = Color(0xFF0A1128)
                val SoftGold = Color(0xFFD4AF37)
                
                var isHandled by remember { mutableStateOf(false) }
                
                val subtitleText = when {
                    isPrayerAlarm && audioType == "ADHAN" -> "حي على الصلاة • حي على الفلاح"
                    isPrayerAlarm && audioType == "IQAMAH" -> "قد قامت الصلاة • استووا واعتدلوا"
                    else -> "حان وقت هذا الذكر"
                }

                fun onAction(open: Boolean) {
                    if (isHandled) return
                    isHandled = true
                    isDismissing = true
                    coroutineScope.launch {
                        delay(350)
                        stopAlarm()
                        if (open) {
                            val targetUri = if (isPrayerAlarm) {
                                "hisn://prayer"
                            } else {
                                "hisn://category/$linkedZikrId?fromAlarm=true"
                            }
                            val mainIntent = Intent(this@AlarmActivity, MainActivity::class.java).apply {
                                action = Intent.ACTION_VIEW
                                data = android.net.Uri.parse(targetUri)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            }
                            startActivity(mainIntent)
                        }
                        finish()
                        overridePendingTransition(0, 0)
                    }
                }

                Box(modifier = Modifier.fillMaxSize().background(DeepBlack)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(DarkNavy, DeepBlack),
                                center = Offset(size.width / 2, size.height / 3),
                                radius = size.height * 0.8f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(SoftGold.copy(alpha = 0.08f), Color.Transparent),
                                radius = size.width * 0.8f
                            ),
                            center = Offset(size.width * 0.2f, size.height * 0.1f + translationY)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF1E3A8A).copy(alpha = 0.15f), Color.Transparent),
                                radius = size.width * 0.9f
                            ),
                            center = Offset(size.width * 0.8f, size.height * 0.8f - translationY)
                        )
                    }
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.1f)))
                    
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (isPrayerAlarm) {
                            // Dedicated Islamic Prayer Presentation
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.graphicsLayer {
                                    alpha = alphaAnim
                                    scaleX = scaleAnim
                                    scaleY = scaleAnim
                                }
                            ) {
                                // Islamic Dome / Crescent Icon with Gold Ring
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .background(SoftGold.copy(alpha = 0.12f))
                                        .border(1.5.dp, SoftGold.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Mosque,
                                        contentDescription = null,
                                        tint = SoftGold,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Status Badge
                                Surface(
                                    color = SoftGold.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(1.dp, SoftGold.copy(alpha = 0.3f))
                                ) {
                                    Text(
                                        text = if (audioType == "ADHAN") "🕌 حَانَ الآنَ مَوْعِدُ الصَّلَاةِ" else "📢 حَانَ الآنَ مَوْعِدُ الإِقَامَةِ",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SoftGold,
                                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                // Hero Calligraphy Prayer Title
                                val prayerHeroTitle = if (audioType == "ADHAN") "أَذَانُ صَلَاةِ $prayerName" else "إِقَامَةُ صَلَاةِ $prayerName"
                                Text(
                                    text = prayerHeroTitle,
                                    fontSize = 42.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFFFDF5),
                                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                    textAlign = TextAlign.Center,
                                    style = androidx.compose.ui.text.TextStyle(
                                        shadow = androidx.compose.ui.graphics.Shadow(
                                            color = SoftGold.copy(alpha = 0.6f),
                                            blurRadius = 35f
                                        )
                                    )
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Sacred Subtitle
                                Text(
                                    text = subtitleText,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SoftGold,
                                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Spacer(modifier = Modifier.height(36.dp))

                            // Prayer Info Card
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset(y = cardOffsetAnim)
                                    .graphicsLayer {
                                        alpha = if (isDismissing) 0f else alphaAnim
                                    },
                                shape = RoundedCornerShape(28.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.35f)),
                                border = BorderStroke(1.dp, SoftGold.copy(alpha = 0.25f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Brush.linearGradient(
                                            colors = listOf(SoftGold.copy(alpha = 0.08f), Color.Transparent)
                                        ))
                                        .padding(vertical = 24.dp, horizontal = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    // Time Chip
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "$currentTime $amPm",
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFF8FAFC),
                                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "• $dayStr",
                                            fontSize = 18.sp,
                                            color = SoftGold.copy(alpha = 0.9f),
                                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                        )
                                    }

                                    if (hijriDateStr.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = hijriDateStr,
                                            fontSize = 14.sp,
                                            color = Color(0xFF9CA3AF),
                                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))
                                    HorizontalDivider(color = SoftGold.copy(alpha = 0.15f), thickness = 1.dp)
                                    Spacer(modifier = Modifier.height(14.dp))

                                    Text(
                                        text = if (audioType == "ADHAN") "صوت الأذان الخاشع 🕌" else "صوت إقامة الصلاة 📢",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SoftGold,
                                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "يتم تشغيل الصوت تلقائياً لمرة واحدة فقط وينتهي ذاتياً",
                                        fontSize = 13.sp,
                                        color = Color(0xFF94A3B8),
                                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                    )
                                }
                            }
                        } else {
                            // Standard Zikr Alarm presentation
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.graphicsLayer {
                                    alpha = alphaAnim
                                    scaleX = scaleAnim
                                    scaleY = scaleAnim
                                }
                            ) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = currentTime,
                                        fontSize = 100.sp,
                                        fontWeight = FontWeight.Light,
                                        color = Color(0xFFF8FAFC),
                                        style = androidx.compose.ui.text.TextStyle(
                                            shadow = androidx.compose.ui.graphics.Shadow(
                                                color = Color.White.copy(alpha = 0.15f),
                                                blurRadius = 40f
                                            )
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = amPm,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SoftGold,
                                        modifier = Modifier.padding(bottom = 20.dp),
                                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                    )
                                }
                                
                                Spacer(modifier = Modifier.height(8.dp))
                                
                                val dateText = buildString {
                                    append(dayStr)
                                    if (hijriDateStr.isNotEmpty()) {
                                        append(" • ")
                                        append(hijriDateStr)
                                    }
                                    append(" • ")
                                    append(gregDateStr)
                                }
                                
                                Text(
                                    text = dateText,
                                    fontSize = 16.sp,
                                    color = Color(0xFF9CA3AF),
                                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                    textAlign = TextAlign.Center
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(64.dp))
                            
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset(y = cardOffsetAnim)
                                    .graphicsLayer {
                                        alpha = if (isDismissing) 0f else alphaAnim
                                    },
                                shape = RoundedCornerShape(28.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.3f)),
                                border = BorderStroke(1.dp, SoftGold.copy(alpha = 0.15f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Brush.linearGradient(
                                            colors = listOf(Color.White.copy(alpha = 0.05f), Color.Transparent)
                                        ))
                                        .padding(vertical = 32.dp, horizontal = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = SoftGold,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = displayZikrTitle,
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFF8FAFC),
                                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = subtitleText,
                                        fontSize = 16.sp,
                                        color = SoftGold.copy(alpha = 0.9f),
                                        fontFamily = com.example.ui.theme.LocalAppFontFamily.current
                                    )
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(48.dp))
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = buttonsOffsetAnim)
                                .graphicsLayer {
                                    alpha = alphaAnim
                                },
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onAction(false) },
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.15f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White.copy(alpha = 0.9f),
                                    containerColor = Color.White.copy(alpha = 0.03f)
                                ),
                                modifier = Modifier.weight(1f).height(64.dp)
                            ) {
                                Text(
                                    text = if (isPrayerAlarm) "إيقاف الصوت ✕" else "إيقاف",
                                    fontSize = if (isPrayerAlarm) 17.sp else 20.sp,
                                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            
                            val confirmButtonText = if (isPrayerAlarm) "مواقيت الصلاة 🕌" else "فتح الذكر"
                            Button(
                                onClick = { onAction(true) },
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SoftGold,
                                    contentColor = DeepBlack
                                ),
                                elevation = ButtonDefaults.buttonElevation(
                                    defaultElevation = 8.dp,
                                    pressedElevation = 2.dp
                                ),
                                modifier = Modifier.weight(1f).height(64.dp)
                            ) {
                                Text(confirmButtonText, fontSize = if (isPrayerAlarm) 17.sp else 20.sp, fontWeight = FontWeight.Bold, fontFamily = com.example.ui.theme.LocalAppFontFamily.current)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun stopAlarm() {
        val alarmId = intent.getIntExtra("alarm_id", 0)
        android.util.Log.d("HISN_ALARM", "Alarm stopped for alarmId: $alarmId")
        AlarmAudioService.stopAlarm(this)
        com.example.prayer.PrayerAudioService.stopPrayerAudio(this)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.cancel(alarmId)
        notificationManager.cancel(9999)
        notificationManager.cancel(com.example.prayer.PrayerAudioService.NOTIFICATION_ID)
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        vibrator?.cancel()
        vibrator = null
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAlarm()
    }
}
