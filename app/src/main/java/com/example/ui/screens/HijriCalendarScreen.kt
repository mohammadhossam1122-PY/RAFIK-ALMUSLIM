package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.toArabicDigits
import com.example.service.*
import com.example.ui.PrayerTimesUiState
import com.example.ui.components.HijriDateConverterCard
import com.example.ui.theme.IslamicGold
import java.util.Calendar

private val WEEKDAY_HEADERS = listOf(
    "السبت" to "سبت",
    "الأحد" to "أحد",
    "الإثنين" to "إثنين",
    "الثلاثاء" to "ثلاثاء",
    "الأربعاء" to "أربعاء",
    "الخميس" to "خميس",
    "الجمعة" to "جمعة"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HijriCalendarScreen(
    prayerState: PrayerTimesUiState,
    onAdjustHijri: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Intercept system back button to return to dashboard
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    // Current real-time Hijri date for "Today" baseline
    val todayCal = remember { Calendar.getInstance() }
    val initialTodayHijri = remember(prayerState.hijriDate, prayerState.hijriAdjustment) {
        prayerState.hijriDate ?: HijriCalendarHelper.getHijriDate(todayCal, prayerState.hijriAdjustment)
    }

    // Interactive browsing state (Year and Month)
    var browsingYear by remember { mutableIntStateOf(initialTodayHijri.year) }
    var browsingMonth by remember { mutableIntStateOf(initialTodayHijri.monthNumber) }

    // Dialog state for jumping to arbitrary year/month
    var showJumpDialog by remember { mutableStateOf(false) }

    // Calculation of grid for current browsing month
    val monthGrid = remember(browsingYear, browsingMonth, prayerState.hijriAdjustment) {
        HijriCalendarHelper.getHijriMonthGrid(
            hYear = browsingYear,
            hMonth = browsingMonth,
            adjustmentDays = prayerState.hijriAdjustment
        )
    }

    // Selected day in the grid (defaults to today if in current month, or 1st day)
    var selectedDayNumber by remember(browsingYear, browsingMonth) {
        val todayMatch = monthGrid.days.find { it.isToday }
        mutableIntStateOf(todayMatch?.hijriDay ?: 1)
    }

    val selectedDay = remember(selectedDayNumber, monthGrid) {
        monthGrid.days.find { it.hijriDay == selectedDayNumber } ?: monthGrid.days.firstOrNull()
    }

    // Calculated prayer times for the selected day in user's city
    val selectedDayPrayerTimes = remember(selectedDay, prayerState.currentLatitude, prayerState.currentLongitude, prayerState.calculationMethod) {
        selectedDay?.let { day ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, day.gregorianYear)
                set(Calendar.MONTH, day.gregorianMonth - 1)
                set(Calendar.DAY_OF_MONTH, day.gregorianDay)
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
            }
            PrayerTimesCalculator.calculate(
                latitude = prayerState.currentLatitude,
                longitude = prayerState.currentLongitude,
                date = cal,
                method = prayerState.calculationMethod
            )
        }
    }

    // Active bottom utility tab
    var activeUtilityTab by remember { mutableIntStateOf(0) } // 0: Occasions, 1: Calibration, 2: Converter

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // --- Dedicated Top Navigation Bar ---
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع للمواقيت",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column {
                        Text(
                            text = "التقويم الهجري الشريف",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "تقويم أم القرى • ${if (prayerState.isGpsLocation) prayerState.gpsLocationName ?: "موقعي الحالي" else prayerState.currentCity.nameAr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // "Today" snap button
                    FilledTonalButton(
                        onClick = {
                            val todayFresh = HijriCalendarHelper.getHijriDate(Calendar.getInstance(), prayerState.hijriAdjustment)
                            browsingYear = todayFresh.year
                            browsingMonth = todayFresh.monthNumber
                            selectedDayNumber = todayFresh.day
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Today,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "اليوم",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    IconButton(onClick = { showJumpDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.DateRange,
                            contentDescription = "انتقال إلى شهر/سنة",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
            thickness = 1.dp
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- 1. Month Navigation Header Card ---
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Previous Month button (In RTL, forward arrow moves to previous chronologically)
                        IconButton(
                            onClick = {
                                if (browsingMonth == 1) {
                                    browsingMonth = 12
                                    browsingYear -= 1
                                } else {
                                    browsingMonth -= 1
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "الشهر السابق",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Month & Year Display
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${monthGrid.hijriMonthNameAr} ${monthGrid.hijriYear.toArabicDigits()} هـ",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                            if (monthGrid.gregorianSpanAr.isNotBlank()) {
                                Text(
                                    text = monthGrid.gregorianSpanAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Next Month button
                        IconButton(
                            onClick = {
                                if (browsingMonth == 12) {
                                    browsingMonth = 1
                                    browsingYear += 1
                                } else {
                                    browsingMonth += 1
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "الشهر التالي",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // --- 2. Complete Monthly Calendar Grid ---
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Weekday Headers (سبت، أحد، إثنين، ثلاثاء، أربعاء، خميس، جمعة)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            WEEKDAY_HEADERS.forEachIndexed { index, pair ->
                                val isFriday = index == 6
                                Text(
                                    text = pair.second,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isFriday) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isFriday) IslamicGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                            thickness = 1.dp
                        )

                        // 7-Column Day Grid (Full phone calendar style)
                        val totalCells = monthGrid.startDayOfWeekIndex + monthGrid.daysCount
                        val totalRows = (totalCells + 6) / 7

                        for (row in 0 until totalRows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                for (col in 0..6) {
                                    val cellIndex = row * 7 + col
                                    val dayIndex = cellIndex - monthGrid.startDayOfWeekIndex

                                    if (dayIndex in 0 until monthGrid.daysCount) {
                                        val day = monthGrid.days[dayIndex]
                                        val isSelected = (day.hijriDay == selectedDayNumber)

                                        CalendarDayCell(
                                            day = day,
                                            isSelected = isSelected,
                                            onClick = { selectedDayNumber = day.hijriDay },
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(2.dp)
                                        )
                                    } else {
                                        // Empty cell for alignment
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(2.dp)
                                                .height(52.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // --- 3. Selected Day Inspector Card (تفاصيل اليوم المحدد) ---
            selectedDay?.let { day ->
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (day.isToday) IslamicGold.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Date Banner
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${day.dayOfWeekAr}، ${day.hijriDay.toArabicDigits()} ${monthGrid.hijriMonthNameAr} ${day.hijriYear.toArabicDigits()} هـ",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (day.isToday) {
                                            Surface(
                                                color = IslamicGold.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "اليوم",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = IslamicGold
                                                    ),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${day.gregorianFormatted} م",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // Quick Share / Copy actions
                                Row {
                                    IconButton(
                                        onClick = {
                                            val textToCopy = "${day.dayOfWeekAr} ${day.hijriDay} ${monthGrid.hijriMonthNameAr} ${day.hijriYear} هـ الموافق ${day.gregorianFormatted} م"
                                            clipboardManager.setText(AnnotatedString(textToCopy))
                                            Toast.makeText(context, "تم نسخ التاريخ", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "نسخ",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            val textToShare = "${day.dayOfWeekAr} ${day.hijriDay} ${monthGrid.hijriMonthNameAr} ${day.hijriYear} هـ الموافق ${day.gregorianFormatted} م - تطبيق رفيق المسلم"
                                            val sendIntent = Intent().apply {
                                                action = Intent.ACTION_SEND
                                                putExtra(Intent.EXTRA_TEXT, textToShare)
                                                type = "text/plain"
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "مشاركة التاريخ"))
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = "مشاركة",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            // Islamic Occasion Banner (if any)
                            day.occasion?.let { occasion ->
                                Surface(
                                    color = IslamicGold.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, IslamicGold.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = IslamicGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = occasion,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            // Sunnah & Virtues Notice (White Days / Monday / Thursday / Friday)
                            when {
                                day.isWhiteDay -> {
                                    SpiritualTipRow(
                                        icon = Icons.Outlined.Brightness2,
                                        title = "الأيام البيض (١٣، ١٤، ١٥)",
                                        subtitle = "يُستحب صيامها تأسياً بسنة النبي ﷺ وصيامها يعدل صيام الدهر."
                                    )
                                }
                                day.isMondayOrThursday -> {
                                    SpiritualTipRow(
                                        icon = Icons.Outlined.Spa,
                                        title = "سنة صيام ${day.dayOfWeekAr}",
                                        subtitle = "«تُعرض الأعمال يوم الإثنين والخميس، فأحب أن يُعرض عملي وأنا صائم»"
                                    )
                                }
                                day.isFriday -> {
                                    SpiritualTipRow(
                                        icon = Icons.Outlined.Mosque,
                                        title = "يوم الجمعة المبارك",
                                        subtitle = "خير يوم طلعت عليه الشمس، أكثروا فيه من الصلاة على النبي ﷺ وقراءة سورة الكهف."
                                    )
                                }
                            }

                            // Daily Prayer Times for this date
                            selectedDayPrayerTimes?.let { times ->
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "مواقيت الصلوات لهذا اليوم (${if (prayerState.isGpsLocation) prayerState.gpsLocationName ?: "موقعي الحالي" else prayerState.currentCity.nameAr}):",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = prayerState.calculationMethod.titleAr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        PrayerPill(name = "الفجر", time = times.fajr, isSunrise = false, modifier = Modifier.weight(1f))
                                        PrayerPill(name = "الشروق", time = times.sunrise, isSunrise = true, modifier = Modifier.weight(1f))
                                        PrayerPill(name = "الظهر", time = times.dhuhr, isSunrise = false, modifier = Modifier.weight(1f))
                                        PrayerPill(name = "العصر", time = times.asr, isSunrise = false, modifier = Modifier.weight(1f))
                                        PrayerPill(name = "المغرب", time = times.maghrib, isSunrise = false, modifier = Modifier.weight(1f))
                                        PrayerPill(name = "العشاء", time = times.isha, isSunrise = false, modifier = Modifier.weight(1f))
                                    }

                                    Text(
                                        text = "* الشروق علامة فلكية لانتهاء وقت الفجر وليست صلاة.",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // --- 4. Interactive Utilities (المناسبات الإسلامية، معايرة الهلال، تحويل التواريخ) ---
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Utility Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = activeUtilityTab == 0,
                            onClick = { activeUtilityTab = 0 },
                            label = { Text("المناسبات السنوية", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Filled.Stars, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = activeUtilityTab == 1,
                            onClick = { activeUtilityTab = 1 },
                            label = { Text("معايرة الهلال", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = activeUtilityTab == 2,
                            onClick = { activeUtilityTab = 2 },
                            label = { Text("محول التواريخ", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    when (activeUtilityTab) {
                        0 -> {
                            // Annual Islamic Occasions List
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "أهم الأعياد والمناسبات الإسلامية لعام ${browsingYear.toArabicDigits()} هـ",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    HijriCalendarHelper.MAJOR_OCCASIONS.forEach { occ ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    browsingMonth = occ.hijriMonth
                                                    selectedDayNumber = occ.hijriDay
                                                }
                                                .padding(vertical = 8.dp, horizontal = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(IslamicGold)
                                                )
                                                Column {
                                                    Text(
                                                        text = occ.title,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                    Text(
                                                        text = occ.description,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "${occ.hijriDay.toArabicDigits()} ${occ.hijriMonthNameAr}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                    }
                                }
                            }
                        }
                        1 -> {
                            // Moon Sighting Calibration Card
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "معايرة رؤية الهلال للبلدان (ضبط التاريخ الهجري)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "يمكنك تقديم أو تأخير التاريخ الهجري يوماً أو يومين ليتوافق تماماً مع ثبوت رؤية الهلال في بلدك، دون أي تأثير على التقويم الميلادي أو أيام الأسبوع.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceAround,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilledTonalIconButton(
                                            onClick = { onAdjustHijri(prayerState.hijriAdjustment - 1) },
                                            enabled = prayerState.hijriAdjustment > -2
                                        ) {
                                            Icon(Icons.Filled.Remove, contentDescription = "إنقاص يوم")
                                        }

                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = when {
                                                    prayerState.hijriAdjustment > 0 -> "+${prayerState.hijriAdjustment.toArabicDigits()} يوم"
                                                    prayerState.hijriAdjustment < 0 -> "${prayerState.hijriAdjustment.toArabicDigits()} يوم"
                                                    else -> "تطابق تام (٠ يوم)"
                                                },
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "الفارق الحالي مع أم القرى",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        FilledTonalIconButton(
                                            onClick = { onAdjustHijri(prayerState.hijriAdjustment + 1) },
                                            enabled = prayerState.hijriAdjustment < 2
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = "زيادة يوم")
                                        }
                                    }

                                    if (prayerState.hijriAdjustment != 0) {
                                        TextButton(
                                            onClick = { onAdjustHijri(0) },
                                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                        ) {
                                            Text("إعادة ضبط للتاريخ الافتراضي")
                                        }
                                    }
                                }
                            }
                        }
                        2 -> {
                            // Date Converter Card
                            HijriDateConverterCard(
                                prayerState = prayerState,
                                apiHijriDate = null,
                                onAdjustHijri = onAdjustHijri,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Jump to Year & Month Dialog
    if (showJumpDialog) {
        var tempYear by remember { mutableIntStateOf(browsingYear) }
        var tempMonth by remember { mutableIntStateOf(browsingMonth) }

        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = {
                Text(
                    text = "انتقال إلى شهر وسنة محددة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "اختر العام الهجري والشهر للانتقال الفوري:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Year Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { tempYear -= 1 }) {
                            Icon(Icons.Filled.Remove, contentDescription = "السنة السابقة")
                        }
                        Text(
                            text = "${tempYear.toArabicDigits()} هـ",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = { tempYear += 1 }) {
                            Icon(Icons.Filled.Add, contentDescription = "السنة التالية")
                        }
                    }

                    // Month Selector Dropdown / Grid
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.height(180.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(HijriCalendarHelper.HIJRI_MONTHS_AR.size) { mIndex ->
                            val mNum = mIndex + 1
                            val isSel = (mNum == tempMonth)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { tempMonth = mNum }
                            ) {
                                Text(
                                    text = HijriCalendarHelper.HIJRI_MONTHS_AR[mIndex],
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 11.sp
                                    ),
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        browsingYear = tempYear
                        browsingMonth = tempMonth
                        selectedDayNumber = 1
                        showJumpDialog = false
                    }
                ) {
                    Text("عرض الشهر")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun CalendarDayCell(
    day: HijriCalendarDay,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cellShape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .height(54.dp)
            .clip(cellShape)
            .background(
                when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    day.isToday -> IslamicGold.copy(alpha = 0.16f)
                    day.isFriday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                    else -> Color.Transparent
                }
            )
            .border(
                width = if (day.isToday || isSelected) 1.5.dp else 0.dp,
                color = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    day.isToday -> IslamicGold
                    else -> Color.Transparent
                },
                shape = cellShape
            )
            .clickable { onClick() }
            .padding(horizontal = 2.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxHeight()
        ) {
            // Hijri Day Number in large bold Arabic digits
            Text(
                text = day.hijriDay.toArabicDigits(),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (isSelected || day.isToday) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 15.sp
                ),
                color = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    day.isToday -> IslamicGold
                    day.isFriday -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )

            // Gregorian Day Number (secondary muted)
            Text(
                text = "${day.gregorianDay}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                }
            )

            // Indicators dot row (Occasion, White day)
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (day.occasion != null) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else IslamicGold)
                    )
                }
                if (day.isWhiteDay) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else Color(0xFF38BDF8))
                    )
                }
            }
        }
    }
}

@Composable
private fun SpiritualTipRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PrayerPill(
    name: String,
    time: String,
    isSunrise: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isSunrise) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        modifier = modifier.padding(horizontal = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (isSunrise) FontWeight.Normal else FontWeight.Bold
                ),
                color = if (isSunrise) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = time,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
