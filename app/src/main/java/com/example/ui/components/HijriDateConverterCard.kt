package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.service.GregorianDate
import com.example.service.HijriCalendarHelper
import com.example.service.HijriDate
import com.example.ui.PrayerTimesUiState
import com.example.ui.theme.IslamicGold
import java.util.Calendar

private val GREGORIAN_MONTHS_AR = listOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HijriDateConverterCard(
    prayerState: PrayerTimesUiState,
    apiHijriDate: String? = null,
    onAdjustHijri: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboardManager: ClipboardManager = LocalClipboardManager.current
    var isExpanded by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Greg -> Hijri, 1: Hijri -> Greg
    var copySnackbarVisible by remember { mutableStateOf(false) }

    val currentCal = remember { Calendar.getInstance() }
    val todayGYear = currentCal.get(Calendar.YEAR)
    val todayGMonth = currentCal.get(Calendar.MONTH) + 1
    val todayGDay = currentCal.get(Calendar.DAY_OF_MONTH)

    // Current Hijri date object (accurate offline Umm Al-Qura calculation)
    val currentHijri = prayerState.hijriDate
    val displayHijriHeader = currentHijri?.fullFormattedArabic
        ?: apiHijriDate?.ifBlank { null }
        ?: "1 رمضان 1448 هـ"

    // --- State for Greg -> Hijri Conversion ---
    var convGYear by remember { mutableIntStateOf(todayGYear) }
    var convGMonth by remember { mutableIntStateOf(todayGMonth) }
    var convGDay by remember { mutableIntStateOf(todayGDay) }

    val convertedHijriResult = remember(convGYear, convGMonth, convGDay, prayerState.hijriAdjustment) {
        HijriCalendarHelper.convertGregorianToHijri(
            gYear = convGYear,
            gMonth = convGMonth,
            gDay = convGDay,
            adjustmentDays = prayerState.hijriAdjustment
        )
    }

    // --- State for Hijri -> Greg Conversion ---
    var convHYear by remember { mutableIntStateOf(currentHijri?.year ?: 1448) }
    var convHMonth by remember { mutableIntStateOf(currentHijri?.monthNumber ?: 9) }
    var convHDay by remember { mutableIntStateOf(currentHijri?.day ?: 1) }

    val convertedGregResult = remember(convHYear, convHMonth, convHDay) {
        HijriCalendarHelper.convertHijriToGregorian(
            hYear = convHYear,
            hMonth = convHMonth,
            hDay = convHDay
        )
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.linearGradient(
                listOf(IslamicGold.copy(alpha = 0.35f), MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("hijri_date_converter_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // --- 1. Top Section: Current Islamic Date Display ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = "التقويم الهجري",
                            tint = IslamicGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${currentHijri?.dayOfWeekAr ?: "اليوم"}، ${currentHijri?.gregorianFormatted ?: ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    HijriDateRow(
                        hijriDate = currentHijri,
                        textStyle = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 0.5.sp
                        )
                    )
                }

                // Moon Sighting Adjustment Controls (-1 / +1 day)
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "رؤية الهلال",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { onAdjustHijri(-1) },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("btn_adjust_hijri_minus")
                        ) {
                            Text(
                                text = "-1",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 13.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (prayerState.hijriAdjustment > 0) "+${prayerState.hijriAdjustment}" else "${prayerState.hijriAdjustment}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }

                        IconButton(
                            onClick = { onAdjustHijri(1) },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("btn_adjust_hijri_plus")
                        ) {
                            Text(
                                text = "+1",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // Occasion Banner (if today has an Islamic event)
            currentHijri?.specialIslamicOccasion?.let { occasion ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(IslamicGold.copy(alpha = 0.15f))
                        .border(1.dp, IslamicGold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "مناسبة إسلامية",
                        tint = IslamicGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = occasion,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }

            // --- 2. Expand/Collapse Button for Interactive Converter ---
            FilledTonalButton(
                onClick = { isExpanded = !isExpanded },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("btn_toggle_date_converter"),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (isExpanded) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.SwapHoriz,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isExpanded) "إغلاق محوّل التاريخ" else "محوّل التاريخ الهجري والميلادي",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }

            // --- 3. Interactive Converter Body (Animated) ---
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Conversion Mode Tabs
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            modifier = Modifier.testTag("tab_greg_to_hijri"),
                            text = {
                                Text(
                                    text = "ميلادي ➔ هجري",
                                    fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            modifier = Modifier.testTag("tab_hijri_to_greg"),
                            text = {
                                Text(
                                    text = "هجري ➔ ميلادي",
                                    fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        )
                    }

                    when (selectedTab) {
                        0 -> {
                            // --- TAB 0: Gregorian to Hijri ---
                            GregorianToHijriPanel(
                                day = convGDay,
                                month = convGMonth,
                                year = convGYear,
                                onDayChange = { convGDay = it.coerceIn(1, 31) },
                                onMonthChange = { convGMonth = it.coerceIn(1, 12) },
                                onYearChange = { convGYear = it.coerceIn(1900, 2100) },
                                onResetToday = {
                                    convGYear = todayGYear
                                    convGMonth = todayGMonth
                                    convGDay = todayGDay
                                },
                                result = convertedHijriResult,
                                onCopy = {
                                    clipboardManager.setText(AnnotatedString(convertedHijriResult.fullFormattedArabic))
                                    copySnackbarVisible = true
                                }
                            )
                        }
                        1 -> {
                            // --- TAB 1: Hijri to Gregorian ---
                            HijriToGregorianPanel(
                                day = convHDay,
                                month = convHMonth,
                                year = convHYear,
                                onDayChange = { convHDay = it.coerceIn(1, 30) },
                                onMonthChange = { convHMonth = it.coerceIn(1, 12) },
                                onYearChange = { convHYear = it.coerceIn(1300, 1550) },
                                onResetToday = {
                                    convHYear = currentHijri?.year ?: 1448
                                    convHMonth = currentHijri?.monthNumber ?: 9
                                    convHDay = currentHijri?.day ?: 1
                                },
                                result = convertedGregResult,
                                occasion = HijriCalendarHelper.getIslamicOccasion(convHDay, convHMonth),
                                onCopy = {
                                    clipboardManager.setText(AnnotatedString(convertedGregResult.formattedAr))
                                    copySnackbarVisible = true
                                }
                            )
                        }
                    }

                    if (copySnackbarVisible) {
                        Text(
                            text = "تم نسخ التاريخ بنجاح للحافظة ✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

/**
 * Gregorian -> Hijri Inputs & Result display
 */
@Composable
private fun GregorianToHijriPanel(
    day: Int,
    month: Int,
    year: Int,
    onDayChange: (Int) -> Unit,
    onMonthChange: (Int) -> Unit,
    onYearChange: (Int) -> Unit,
    onResetToday: () -> Unit,
    result: HijriDate,
    onCopy: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Input selectors row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Day Stepper
            NumberStepper(
                label = "اليوم",
                value = day,
                range = 1..31,
                onValueChange = onDayChange,
                modifier = Modifier.weight(1f)
            )

            // Month Stepper
            NumberStepper(
                label = GREGORIAN_MONTHS_AR.getOrElse(month - 1) { "شهر" },
                value = month,
                range = 1..12,
                onValueChange = onMonthChange,
                modifier = Modifier.weight(1.3f)
            )

            // Year Stepper
            NumberStepper(
                label = "السنة",
                value = year,
                range = 1920..2080,
                onValueChange = onYearChange,
                modifier = Modifier.weight(1.2f)
            )
        }

        // Quick Reset Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onResetToday,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Today,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("تاريخ اليوم", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Result Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("converted_hijri_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "التاريخ الهجري المقابل:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "نسخ التاريخ",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${result.dayOfWeekAr}،",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    HijriDateRow(
                        hijriDate = result,
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        textColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                result.specialIslamicOccasion?.let { occasion ->
                    Text(
                        text = "★ $occasion",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = IslamicGold,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

/**
 * Hijri -> Gregorian Inputs & Result display
 */
@Composable
private fun HijriToGregorianPanel(
    day: Int,
    month: Int,
    year: Int,
    onDayChange: (Int) -> Unit,
    onMonthChange: (Int) -> Unit,
    onYearChange: (Int) -> Unit,
    onResetToday: () -> Unit,
    result: GregorianDate,
    occasion: String?,
    onCopy: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Input selectors row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Hijri Day Stepper
            NumberStepper(
                label = "اليوم",
                value = day,
                range = 1..30,
                onValueChange = onDayChange,
                modifier = Modifier.weight(1f)
            )

            // Hijri Month Stepper with Arabic Month Name
            val currentMonthName = HijriCalendarHelper.HIJRI_MONTHS_AR.getOrElse(month - 1) { "شهر" }
            NumberStepper(
                label = currentMonthName,
                value = month,
                range = 1..12,
                onValueChange = onMonthChange,
                modifier = Modifier.weight(1.4f)
            )

            // Hijri Year Stepper
            NumberStepper(
                label = "السنة هـ",
                value = year,
                range = 1350..1520,
                onValueChange = onYearChange,
                modifier = Modifier.weight(1.2f)
            )
        }

        // Quick Reset Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onResetToday,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Today,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("اليوم بالهجري", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Result Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("converted_greg_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "التاريخ الميلادي المقابل:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "نسخ التاريخ",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    text = "${result.dayOfWeekAr}، ${result.formattedAr}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                )

                occasion?.let { occ ->
                    Text(
                        text = "★ $occ",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = IslamicGold,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

/**
 * Compact numeric stepper for interactive date picking with 48dp touch targets
 */
@Composable
private fun NumberStepper(
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Label
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                textAlign = TextAlign.Center
            )

            // Value text
            Text(
                text = "$value",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )

            // Decrement / Increment buttons with standard touch targets
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = { if (value > range.first) onValueChange(value - 1) },
                    modifier = Modifier.size(32.dp),
                    enabled = value > range.first
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "إنقاص",
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = { if (value < range.last) onValueChange(value + 1) },
                    modifier = Modifier.size(32.dp),
                    enabled = value < range.last
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "زيادة",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
