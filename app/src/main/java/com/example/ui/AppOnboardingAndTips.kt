package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalAppFontFamily
import com.example.ui.theme.LocalNumericFontFamily
import kotlinx.coroutines.launch

private data class OnboardingPageData(
    val icon: ImageVector,
    val badge: String,
    val title: String,
    val description: String,
    val highlightPill: String
)

private val onboardingPages = listOf(
    OnboardingPageData(
        icon = Icons.Rounded.AutoAwesome,
        badge = "٠١",
        title = "مرحباً بك في حِصْنُ الْمُؤْمِنِ وَرَفِيقُهُ",
        description = "رفيقك اليومي الهادئ للأذكار الصحيحة ومواقيت الصلاة والأدعية النبوية، مصمم بروح كلاسيكية راقية تبعث على السكينة.",
        highlightPill = "تجربة متكاملة للذكر والعبادة"
    ),
    OnboardingPageData(
        icon = Icons.Rounded.Schedule,
        badge = "٠٢",
        title = "لوحة مواقيت الصلاة والطقس الحي",
        description = "تابع الأذان والإقامة والعدّ التنازلي والطقس لحظة بلحظة داخل التطبيق وعلى ويدجت الشاشة الرئيسية، مع خيار الأرقام العربية أو الإنجليزية.",
        highlightPill = "تحديث تلقائي وويدجت حي بالثواني"
    ),
    OnboardingPageData(
        icon = Icons.Rounded.SwipeVertical,
        badge = "٠٣",
        title = "قراءة مريحة وشريط تحكّم قابل للسحب",
        description = "اسحب الشريط الجانبي الطولي لليمين أو اليسار ولأي ارتفاع تفضّله، واستخدم القفز الدقيق للانتقال بين بطاقات الأذكار و٥ سرعات تمرير انسيابية.",
        highlightPill = "قفز دقيق من ذكر لآخر دون تشتيت"
    ),
    OnboardingPageData(
        icon = Icons.Rounded.Palette,
        badge = "٠٤",
        title = "تخصيص أنيق يليق بذوقك",
        description = "اختَر من بين ٢٠ خلفية عالية الدقة و٤ خطوط عربية متقنة، بينما يحافظ خط الأرقام المميز على تناسق الساعات والمواقيت والعدادات وأرقام الآيات.",
        highlightPill = "موازنة ذكية لحجم الخطوط"
    ),
    OnboardingPageData(
        icon = Icons.Rounded.Explore,
        badge = "٠٥",
        title = "مسبحة تفاعلية، قبلة ومنبهات ذكية",
        description = "استفد من المسبحة الكونية وويدجت الشاشة الرئيسية المتحرك بالشمسة والخرز، بوصلة القبلة الدقيقة، موسوعة الأدعية، وتذكيرات الأذكار الذكية.",
        highlightPill = "كل ما تحتاجه في مكان واحد"
    )
)

/**
 * First-launch native glass onboarding experience styled directly from Hisn Al-Mumin's
 * live wallpaper, frosted cards, antique gold borders, and Lateef/Arsenica typography.
 */
@Composable
fun FirstLaunchOnboardingOverlay(
    wallpaperResId: Int,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.surface.luminance() < 0.5f
    val activeFont = LocalAppFontFamily.current
    val numericFont = LocalNumericFontFamily.current
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == onboardingPages.lastIndex

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("onboarding_overlay")
    ) {
        // Serene translucent glass veil over the already-rendered live wallpaper behind this overlay
        // (avoids decoding a second full-resolution wallpaper bitmap on startup).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        if (isDark) {
                            listOf(
                                Color(0xCC0A111A),
                                Color(0xB80E1621),
                                Color(0xE0080D14)
                            )
                        } else {
                            listOf(
                                colors.surface.copy(alpha = 0.80f),
                                colors.surface.copy(alpha = 0.72f),
                                colors.surfaceContainer.copy(alpha = 0.90f)
                            )
                        }
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: brand label + subtle Skip action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo_1782755246317),
                        contentDescription = "شعار التطبيق",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Text(
                        text = "حِصْنُ الْمُؤْمِنِ وَرَفِيقُهُ",
                        fontFamily = activeFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = colors.secondary
                    )
                }

                TextButton(
                    onClick = onFinish,
                    modifier = Modifier.testTag("onboarding_skip_btn")
                ) {
                    Text(
                        text = "تخطّي",
                        fontFamily = activeFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = colors.onSurface.copy(alpha = 0.78f)
                    )
                }
            }

            // Center Swipeable Frosted Glass Cards
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { pageIndex ->
                val page = onboardingPages[pageIndex]
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp, vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(30.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = colors.surface.copy(alpha = if (isDark) 0.88f else 0.92f)
                        ),
                        border = BorderStroke(1.3.dp, colors.secondary.copy(alpha = 0.55f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 26.dp, vertical = 30.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Top step pill in Arsenica numerals + gold medallion icon
                            Surface(
                                shape = CircleShape,
                                color = colors.secondary.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.52f))
                            ) {
                                Text(
                                    text = "${pageIndex + 1} / ${onboardingPages.size}",
                                    fontFamily = numericFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = colors.secondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                colors.secondary.copy(alpha = 0.30f),
                                                colors.secondary.copy(alpha = 0.08f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.secondaryContainer.copy(alpha = 0.85f),
                                    border = BorderStroke(1.2.dp, colors.secondary.copy(alpha = 0.65f)),
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = page.icon,
                                            contentDescription = null,
                                            tint = colors.secondary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = page.title,
                                fontFamily = activeFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp,
                                lineHeight = 36.sp,
                                color = colors.onSurface,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = page.description,
                                fontFamily = activeFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 17.sp,
                                lineHeight = 29.sp,
                                color = colors.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.secondary.copy(alpha = 0.13f),
                                border = BorderStroke(0.8.dp, colors.secondary.copy(alpha = 0.38f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = colors.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = page.highlightPill,
                                        fontFamily = activeFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = colors.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom indicator dots + primary golden CTA
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(onboardingPages.size) { index ->
                        val active = index == pagerState.currentPage
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 24.dp else 8.dp,
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            label = "onboarding_dot_w"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(
                                    if (active) colors.secondary else colors.onSurface.copy(alpha = 0.28f)
                                )
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                }
                        )
                    }
                }

                Button(
                    onClick = {
                        if (isLastPage) {
                            onFinish()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.secondary,
                        contentColor = colors.onSecondary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_primary_btn")
                ) {
                    Text(
                        text = if (isLastPage) "ابدأ رحلتك الآن" else "التالي",
                        fontFamily = activeFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                }
            }
        }
    }
}

/**
 * Compact, native frosted-glass smart tip banner shown once per key screen
 * to explain an unobvious power feature (e.g., draggable edge rail, prayer numerals, widget beads).
 */
@Composable
fun SmartContextualTipBanner(
    visible: Boolean,
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.surface.luminance() < 0.5f
    val activeFont = LocalAppFontFamily.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)) + slideInVertically { it / 2 },
        exit = fadeOut(tween(180)) + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surface.copy(alpha = if (isDark) 0.94f else 0.96f),
            border = BorderStroke(1.1.dp, colors.secondary.copy(alpha = 0.62f)),
            shadowElevation = if (isDark) 10.dp else 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .testTag("smart_tip_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.secondary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TipsAndUpdates,
                        contentDescription = null,
                        tint = colors.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = message,
                    fontFamily = activeFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("smart_tip_dismiss_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "فهمت",
                        tint = colors.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
