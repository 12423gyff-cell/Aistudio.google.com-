package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.prayer.CalculationProfileResolver
import com.example.prayer.PrayerViewModel

@Composable
fun PrayerAdjustmentsSettingsDialog(
    viewModel: PrayerViewModel,
    onDismiss: () -> Unit
) {
    val adhanAdjustments by viewModel.adhanAdjustments.collectAsState()
    val iqamahDurations by viewModel.iqamahDurations.collectAsState()

    var selectedMethod by remember { mutableIntStateOf(viewModel.getCurrentCalculationMethod()) }
    var selectedMadhhab by remember { mutableIntStateOf(viewModel.getCurrentAsrMadhhab()) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Method/Madhab, 1 = Adhan Adj, 2 = Iqamah

    val colors = MaterialTheme.colorScheme

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            contentColor = colors.onSurface,
            border = BorderStroke(1.dp, colors.outlineVariant),
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceContainerHigh)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryContainer,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = colors.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "إعدادات مواقيت الصلاة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                            Text(
                                text = "محرك Adhan الفلكي عالي الدقة",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("prayer_dialog_close_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إغلاق",
                            tint = colors.onSurfaceVariant
                        )
                    }
                }

                // Segmented Tab Bar
                val tabs = listOf("الحساب والمذهب", "تعديل الأذان", "مدة الإقامة")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceContainer)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEachIndexed { index, label ->
                        val selected = activeTab == index
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { activeTab = index }
                                .testTag("prayer_settings_tab_$index"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) colors.secondary else colors.surfaceContainer,
                            contentColor = if (selected) colors.onSecondary else colors.onSurfaceVariant
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Scrollable Tab Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (activeTab) {
                        0 -> {
                            // Asr Madhab Selector
                            Text(
                                text = "مذهب حساب وقت العصر",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.secondary,
                                modifier = Modifier.padding(top = 4.dp)
                            )

                            val madhabs = listOf(
                                Triple(-1, "تلقائي", "حسب البلد"),
                                Triple(0, "الجمهور", "الشافعي/المالكي/الحنبلي"),
                                Triple(1, "الحنفي", "ظل المثلين")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                madhabs.forEach { (id, title, sub) ->
                                    val isSelected = selectedMadhhab == id
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                selectedMadhhab = id
                                                viewModel.updateAsrMadhhab(id)
                                            }
                                            .testTag("madhab_option_$id"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) colors.secondaryContainer else colors.surfaceContainerLow,
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) colors.secondary else colors.outlineVariant
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) colors.secondary else colors.onSurface,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Calculation Methods List
                            Text(
                                text = "طريقة الحساب الفلكي",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.secondary
                            )

                            CalculationProfileResolver.availableMethods.forEach { method ->
                                val isSelected = selectedMethod == method.id
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            selectedMethod = method.id
                                            viewModel.updateCalculationMethod(method.id)
                                        }
                                        .testTag("calc_method_${method.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) colors.secondaryContainer else colors.surfaceContainerLow,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) colors.secondary else colors.outlineVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = method.titleAr,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (isSelected) colors.secondary else colors.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = method.subtitleAr,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceVariant
                                            )
                                        }
                                        if (isSelected) {
                                            Surface(
                                                shape = CircleShape,
                                                color = colors.secondary,
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "محدد",
                                                        tint = colors.onSecondary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            Text(
                                text = "تقديم أو تأخير وقت كل صلاة بالدقائق",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )

                            val prayers = listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")
                            prayers.forEach { prayer ->
                                val offset = adhanAdjustments[prayer] ?: 0
                                MinuteStepperRow(
                                    label = prayer,
                                    valueText = when {
                                        offset > 0 -> "+$offset د"
                                        offset < 0 -> "$offset د"
                                        else -> "0 د"
                                    },
                                    isHighlighted = offset != 0,
                                    onDecrease = {
                                        if (offset > -60) viewModel.updateAdhanAdjustment(prayer, offset - 1)
                                    },
                                    onIncrease = {
                                        if (offset < 60) viewModel.updateAdhanAdjustment(prayer, offset + 1)
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedButton(
                                onClick = { viewModel.resetAdhanAdjustments() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("reset_adhan_adjustments_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, colors.outline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = colors.onSurface
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "تصفير جميع تعديلات الدقائق",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        2 -> {
                            Text(
                                text = "مدة الانتظار بين الأذان والإقامة لكل فريضة",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )

                            val iqamahPrayers = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
                            iqamahPrayers.forEach { prayer ->
                                val minutes = iqamahDurations[prayer] ?: 15
                                MinuteStepperRow(
                                    label = "إقامة $prayer",
                                    valueText = "$minutes دقيقة",
                                    isHighlighted = true,
                                    onDecrease = {
                                        if (minutes > 5) viewModel.updateIqamahDuration(prayer, minutes - 1)
                                    },
                                    onIncrease = {
                                        if (minutes < 60) viewModel.updateIqamahDuration(prayer, minutes + 1)
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Footer
                HorizontalDivider(color = colors.outlineVariant)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("prayer_settings_close_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.secondary,
                            contentColor = colors.onSecondary
                        )
                    ) {
                        Text(
                            text = "حفظ وإغلاق",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MinuteStepperRow(
    label: String,
    valueText: String,
    isHighlighted: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalIconButton(
                    onClick = onDecrease,
                    modifier = Modifier.size(40.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colors.surfaceContainerHighest,
                        contentColor = colors.onSurface
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "إنقاص دقيقة",
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isHighlighted) colors.secondary else colors.onSurfaceVariant,
                    modifier = Modifier.widthIn(min = 66.dp),
                    textAlign = TextAlign.Center
                )

                FilledTonalIconButton(
                    onClick = onIncrease,
                    modifier = Modifier.size(40.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colors.secondaryContainer,
                        contentColor = colors.onSecondaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "زيادة دقيقة",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
