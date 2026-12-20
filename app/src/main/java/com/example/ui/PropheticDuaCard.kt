package com.example.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PropheticDuaItem
import com.example.model.PropheticDuasRepository
import com.example.ui.theme.BushraFontFamily
import com.example.ui.theme.HadithFontFamily
import com.example.ui.theme.QuranFontFamily

@Composable
fun PropheticDuaCard(
    dua: PropheticDuaItem,
    itemIndex: Int,
    totalItems: Int,
    textSizeMultiplier: Float,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val colors = MaterialTheme.colorScheme
    val imageRes = PropheticDuasRepository.resolveDrawableRes(dua.imageKey)

    // Explicit photographic overlay colors strictly on top of the dark image gradient scrim
    val overlayTextWhite = Color(0xFFFDFBF7)
    val overlayGold = Color(0xFFF3CA6C)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("prophetic_dua_card_${dua.id}"),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface.copy(alpha = 0.96f),
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.30f)),
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Cinematic 16:9 Scenic Image Header (Strictly Zero People/Prophets)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            ) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = dua.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF060E16).copy(alpha = 0.38f),
                                    Color(0xFF060E16).copy(alpha = 0.18f),
                                    Color(0xFF060E16).copy(alpha = 0.86f)
                                )
                            )
                        )
                )

                // Top Row: Ordinal badge + Favorite toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF091420).copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, overlayGold.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "$itemIndex / $totalItems",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = overlayGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF091420).copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, overlayGold.copy(alpha = 0.35f))
                    ) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("dua_fav_icon_${dua.id}")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                                tint = if (isFavorite) Color(0xFFF87171) else overlayTextWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Bottom Overlay: Prophet / Topic badge + Card Title
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (dua.prophetOrTopic.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = overlayGold.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, overlayGold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = dua.prophetOrTopic,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = overlayGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = dua.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = overlayTextWhite
                    )
                }
            }

            // 2. Card Body Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Sacred Dua Text Container (Khalid Art Bold)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.2.dp, colors.secondary.copy(alpha = 0.40f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val formattedDua = if (dua.isQuran && !dua.duaText.contains("•")) {
                            "﴿ ${dua.duaText} ﴾"
                        } else {
                            dua.duaText
                        }
                        Text(
                            text = formattedDua,
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                            fontSize = (21.5f * textSizeMultiplier).sp,
                            lineHeight = (36f * textSizeMultiplier).sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            textAlign = if (dua.duaText.contains("•")) TextAlign.Start else TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 3. Full Authentic Story Section (Displayed directly in card)
                if (dua.story.isNotBlank()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoStories,
                                contentDescription = null,
                                tint = colors.secondary,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "قصة الدعاء وسياقه",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.secondary
                            )
                        }
                        Text(
                            text = dua.story,
                            fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                            fontSize = (15f * textSizeMultiplier).sp,
                            lineHeight = (25f * textSizeMultiplier).sp,
                            color = colors.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 4. Quranic Verse or Hadith Evidence & Reference Box
                if (dua.evidenceVerseOrHadith.isNotBlank() || dua.sourceReference.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.tertiaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, colors.tertiary.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = colors.onTertiaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (dua.isQuran) "الآية الدالة والتوثيق" else "الحديث الشريف والتوثيق",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onTertiaryContainer
                                )
                            }

                            if (dua.evidenceVerseOrHadith.isNotBlank()) {
                                Text(
                                    text = dua.evidenceVerseOrHadith,
                                    fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                    fontSize = (15.5f * textSizeMultiplier).sp,
                                    lineHeight = (26f * textSizeMultiplier).sp,
                                    color = colors.onTertiaryContainer
                                )
                            }

                            if (dua.sourceReference.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surface.copy(alpha = 0.72f)
                                ) {
                                    Text(
                                        text = "المصدر: ${dua.sourceReference}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Spiritual Meaning & Practical Benefit
                if (dua.meaningAndBenefit.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceContainer,
                        border = BorderStroke(1.dp, colors.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = colors.secondary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "المعنى والفائدة",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.secondary
                                )
                            }
                            Text(
                                text = dua.meaningAndBenefit,
                                fontFamily = com.example.ui.theme.LocalAppFontFamily.current,
                                fontSize = (14.5f * textSizeMultiplier).sp,
                                lineHeight = (23f * textSizeMultiplier).sp,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }

                // Optional Scholarly Note from the Reference Document
                if (dua.scholarlyNote.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colors.secondaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = colors.secondary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = dua.scholarlyNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurface
                            )
                        }
                    }
                }

                // 6. Action Row (Copy, Share, Favorite) with >= 48dp touch targets
                HorizontalDivider(color = colors.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(
                                AnnotatedString(PropheticDuasRepository.formatForShareOrCopy(dua))
                            )
                            Toast.makeText(context, "تم نسخ الدعاء وقصته وتوثيقه", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dua_copy_${dua.id}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "نسخ",
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "نسخ",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, PropheticDuasRepository.formatForShareOrCopy(dua))
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "مشاركة الدعاء"))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dua_share_${dua.id}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "مشاركة",
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "مشاركة",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FilledTonalButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dua_favorite_${dua.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (isFavorite) colors.secondary else colors.surfaceContainerHigh,
                            contentColor = if (isFavorite) colors.onSecondary else colors.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "مفضلة",
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isFavorite) "محفوظ" else "حفظ",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
