package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.QuranFontFamily

/**
 * Authentic Holy Quran Surah / Ayah Banner using the v2 Light and Dark ornamental assets:
 * - Light mode: bg_surah_banner_light.png with deep black calligraphy (#141414)
 * - Dark mode : bg_surah_banner_dark.png with luminous gold calligraphy (#E6D2A2)
 */
@Composable
fun QuranSurahBanner(
    title: String,
    subtitle: String? = null,
    forceLightMode: Boolean? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val isDark = if (forceLightMode != null) !forceLightMode else MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val bannerRes = if (isDark) R.drawable.bg_surah_banner_dark else R.drawable.bg_surah_banner_light
    val titleColor = if (isDark) Color(0xFFE6D2A2) else Color(0xFF141414)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .then(
                if (onClick != null) Modifier.clickable { onClick() } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = bannerRes),
            contentDescription = title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                textAlign = TextAlign.Center,
                color = titleColor
            ),
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 56.dp)
        )
    }
}

/**
 * Calligraphic Basmalah rendered beneath the Surah Banner matching the v2 preview:
 * ـ ✧ بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ✧ ـ
 */
@Composable
fun QuranBasmalah(
    modifier: Modifier = Modifier,
    fontSize: Float = 21f,
    forceLightMode: Boolean? = null
) {
    val isDark = if (forceLightMode != null) !forceLightMode else MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val goldColor = if (isDark) Color(0xFFCBB279) else Color(0xFF8C6D32)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "ـ ✧ ",
            color = goldColor.copy(alpha = 0.85f),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize.sp,
                textAlign = TextAlign.Center,
                color = goldColor
            )
        )
        Text(
            text = " ✧ ـ",
            color = goldColor.copy(alpha = 0.85f),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
