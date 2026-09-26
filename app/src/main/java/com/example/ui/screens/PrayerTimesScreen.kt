package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.PrayerTimesData
import com.example.service.CalculationMethod
import com.example.service.PrayerTimesCalculator
import com.example.ui.NoorUiState
import com.example.ui.NoorViewModel
import com.example.ui.PrayerTimesViewModel
import com.example.ui.components.GeminiIslamicAssistantDialog
import com.example.ui.components.HijriDateConverterCard
import com.example.ui.components.HijriDateRow
import com.example.ui.components.IslamicAiAssistantHomeCard
import com.example.ui.theme.IslamicGold
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerTimesScreen(
    uiState: NoorUiState,
    viewModel: NoorViewModel,
    prayerTimesViewModel: PrayerTimesViewModel = viewModel(
        factory = PrayerTimesViewModel.provideFactory(LocalContext.current.applicationContext as android.app.Application)
    ),
    modifier: Modifier = Modifier
) {
    val prayerState by prayerTimesViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showCityDialog by remember { mutableStateOf(false) }
    var showMethodDialog by remember { mutableStateOf(false) }
    var showAiAssistantDialog by remember { mutableStateOf(false) }
    var initialAiPrompt by remember { mutableStateOf<String?>(null) }

    // Launcher for GPS location permissions (Fine & Coarse)
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            prayerTimesViewModel.fetchPrayerTimesByGps(context)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- 1. Hijri-Gregorian Calendar & Date Converter Header ---
        item {
            HijriDateConverterCard(
                uiState = uiState,
                apiHijriDate = prayerState.prayerTimes?.hijriDate,
                onAdjustHijri = { viewModel.adjustHijri(it) }
            )
        }

        // --- 2. Location & Next Prayer Hero Card (Direct Location, GPS & Refresh) ---
        val displayCityName = if (prayerState.isGpsLocation) {
            prayerState.gpsLocationName ?: "موقعي الحالي"
        } else {
            prayerState.currentCity.nameAr
        }

        item {
            NextPrayerHeroCard(
                uiState = uiState,
                prayerTimesData = prayerState.prayerTimes,
                cityName = displayCityName,
                isGps = prayerState.isGpsLocation,
                isLoading = prayerState.isLoading || prayerState.isLocationLoading,
                onSelectCityClick = { showCityDialog = true },
                onGpsClick = {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                },
                onRefreshClick = { prayerTimesViewModel.refresh() },
                onSelectMethodClick = { showMethodDialog = true }
            )
        }

        // --- 2b. Islamic AI Smart Assistant Home Card ---
        item {
            IslamicAiAssistantHomeCard(
                onOpenAssistant = { prompt ->
                    initialAiPrompt = prompt
                    showAiAssistantDialog = true
                }
            )
        }

        // --- 3. Prayer Times List ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "مواقيت الصلوات الخمس اليوم",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Text(
                    text = displayCityName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val apiData = prayerState.prayerTimes
        val localTimes = uiState.prayerTimes

        val fajrTime = apiData?.fajr?.ifBlank { localTimes?.fajr } ?: localTimes?.fajr ?: "--:--"
        val sunriseTime = apiData?.sunrise?.ifBlank { localTimes?.sunrise } ?: localTimes?.sunrise ?: "--:--"
        val dhuhrTime = apiData?.dhuhr?.ifBlank { localTimes?.dhuhr } ?: localTimes?.dhuhr ?: "--:--"
        val asrTime = apiData?.asr?.ifBlank { localTimes?.asr } ?: localTimes?.asr ?: "--:--"
        val maghribTime = apiData?.maghrib?.ifBlank { localTimes?.maghrib } ?: localTimes?.maghrib ?: "--:--"
        val ishaTime = apiData?.isha?.ifBlank { localTimes?.isha } ?: localTimes?.isha ?: "--:--"

        val nextName = apiData?.nextPrayerName ?: localTimes?.nextPrayerName ?: ""

        val prayerItems = listOf(
            PrayerDisplayItem("الفجر", PrayerTimesData.cleanTimeString(fajrTime), Icons.Outlined.WbTwilight, "الفجر"),
            PrayerDisplayItem("الشروق", PrayerTimesData.cleanTimeString(sunriseTime), Icons.Outlined.WbSunny, "الشروق"),
            PrayerDisplayItem("الظهر", PrayerTimesData.cleanTimeString(dhuhrTime), Icons.Filled.WbSunny, "الظهر"),
            PrayerDisplayItem("العصر", PrayerTimesData.cleanTimeString(asrTime), Icons.Outlined.FilterDrama, "العصر"),
            PrayerDisplayItem("المغرب", PrayerTimesData.cleanTimeString(maghribTime), Icons.Filled.WbTwilight, "المغرب"),
            PrayerDisplayItem("العشاء", PrayerTimesData.cleanTimeString(ishaTime), Icons.Filled.NightsStay, "العشاء")
        )

        items(prayerItems.size) { index ->
            val item = prayerItems[index]
            val isNext = nextName.contains(item.name)

            PrayerTimeRowCard(
                item = item,
                isNext = isNext,
                modifier = Modifier.testTag("prayer_row_${item.name}")
            )
        }

        // --- 3b. Additional Timings (Imsak & Midnight) from API ---
        if (apiData != null) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "الإمساك (السحور)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = PrayerTimesData.cleanTimeString(apiData.imsak),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Divider(
                            modifier = Modifier
                                .height(28.dp)
                                .width(1.dp)
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "منتصف الليل (قيام الليل)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = PrayerTimesData.cleanTimeString(apiData.midnight),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        // --- 4. Interactive Qibla Compass Card ---
        val curLat = prayerState.currentLatitude
        val curLng = prayerState.currentLongitude

        item {
            com.example.ui.components.QiblaCompassCard(
                latitude = curLat,
                longitude = curLng,
                cityName = displayCityName
            )
        }
    }

    // City Selection Dialog
    if (showCityDialog) {
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = {
                Text(
                    text = "اختر مدينتك لمواقيت دقيقة",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 350.dp)) {
                    items(PrayerTimesCalculator.POPULAR_CITIES.size) { i ->
                        val city = PrayerTimesCalculator.POPULAR_CITIES[i]
                        val isSelected = !prayerState.isGpsLocation && city.nameAr == prayerState.currentCity.nameAr
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .clickable {
                                    viewModel.selectCity(city)
                                    prayerTimesViewModel.selectCity(city)
                                    showCityDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = city.nameAr,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "تم التحديد",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityDialog = false }) {
                    Text("إغلاق")
                }
            }
        )
    }

    // Calculation Method Dialog
    if (showMethodDialog) {
        AlertDialog(
            onDismissRequest = { showMethodDialog = false },
            title = {
                Text(
                    text = "طريقة الحساب الفلكي",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CalculationMethod.entries.forEach { method ->
                        val isSelected = method == prayerState.calculationMethod
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .clickable {
                                    viewModel.setCalculationMethod(method)
                                    prayerTimesViewModel.setCalculationMethod(method)
                                    showMethodDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = method.titleAr,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "تم الاختيار",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMethodDialog = false }) {
                    Text("إغلاق")
                }
            }
        )
    }

    // Islamic AI Devotion & Spiritual Assistant Dialog
    if (showAiAssistantDialog) {
        GeminiIslamicAssistantDialog(
            initialPrompt = initialAiPrompt,
            onDismiss = {
                showAiAssistantDialog = false
                initialAiPrompt = null
            }
        )
    }
}

@Composable
fun HijriHeaderCard(
    uiState: NoorUiState,
    apiHijriDate: String? = null,
    onAdjustHijri: (Int) -> Unit
) {
    val hijri = uiState.hijriDate
    val displayHijriStr = hijri?.fullFormattedArabic
        ?: apiHijriDate?.ifBlank { null }
        ?: "1 رمضان 1448 هـ"

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${hijri?.dayOfWeekAr ?: "اليوم"}، ${hijri?.gregorianFormatted ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HijriDateRow(
                        hijriDate = hijri,
                        textStyle = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                // Hijri Date Adjustment Controls (+/- 1 day for regional moon sighting)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onAdjustHijri(-1) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Text("-1", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        text = if (uiState.hijriAdjustment > 0) "+${uiState.hijriAdjustment}" else "${uiState.hijriAdjustment}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    IconButton(
                        onClick = { onAdjustHijri(1) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Text("+1", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Special Islamic Occasion Banner
            hijri?.specialIslamicOccasion?.let { occasion ->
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
        }
    }
}

@Composable
fun NextPrayerHeroCard(
    uiState: NoorUiState,
    prayerTimesData: PrayerTimesData? = null,
    cityName: String = uiState.cityName,
    isGps: Boolean = false,
    isLoading: Boolean = false,
    onSelectCityClick: () -> Unit,
    onGpsClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onSelectMethodClick: () -> Unit
) {
    val times = uiState.prayerTimes
    val remainingMillis = prayerTimesData?.timeRemainingMillis ?: times?.timeRemainingMillis ?: 0L

    val hours = (remainingMillis / (1000 * 60 * 60)) % 24
    val minutes = (remainingMillis / (1000 * 60)) % 60
    val seconds = (remainingMillis / 1000) % 60
    val localCountdownFormatted = String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
    val displayCountdown = prayerTimesData?.timeRemainingFormatted?.ifBlank { localCountdownFormatted } ?: localCountdownFormatted

    val nextName = prayerTimesData?.nextPrayerName?.ifBlank { times?.nextPrayerName } ?: times?.nextPrayerName ?: "الفجر"
    val nextTime = prayerTimesData?.nextPrayerTime?.ifBlank { times?.nextPrayerTime } ?: times?.nextPrayerTime ?: "--:--"

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.tertiary
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Location, GPS, Refresh & Method selector bar directly on the widget
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Location & GPS selection
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // City selector button
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.18f))
                            .clickable { onSelectCityClick() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isGps) Icons.Filled.MyLocation else Icons.Filled.LocationOn,
                            contentDescription = "تغيير المدينة",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = cityName,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    // GPS instant location button
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isGps) IslamicGold.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.18f))
                            .clickable { onGpsClick() }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("btn_gps_location"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = "تحديد موقعي GPS",
                            tint = if (isGps) IslamicGold else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "GPS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isGps) IslamicGold else Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    // Refresh Button
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .clickable { onRefreshClick() }
                            .testTag("btn_refresh_prayers"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "تحديث المواقيت",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                // Calculation method button
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .clickable { onSelectMethodClick() }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "طريقة الحساب",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = (prayerTimesData?.calculationMethod ?: uiState.calculationMethod.titleAr).take(10) + "...",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White)
                    )
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = IslamicGold,
                    trackColor = Color.White.copy(alpha = 0.2f)
                )
            }

            // Next Prayer info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "الصلاة القادمة",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.8f))
                    )
                    Text(
                        text = "صلاة $nextName",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "في تمام الساعة $nextTime",
                        style = MaterialTheme.typography.bodyMedium.copy(color = IslamicGold)
                    )
                }

                // Glowing countdown circle badge
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.15f))
                        .border(2.dp, IslamicGold.copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "متبقي",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.8f))
                        )
                        Text(
                            text = displayCountdown,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

data class PrayerDisplayItem(
    val name: String,
    val time: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val identifier: String
)

@Composable
fun PrayerTimeRowCard(
    item: PrayerDisplayItem,
    isNext: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isNext) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        ),
        border = if (isNext) CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(listOf(IslamicGold, MaterialTheme.colorScheme.primary)))
        else null,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isNext) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.name,
                        tint = if (isNext) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium
                        )
                    )
                    if (isNext) {
                        Text(
                            text = "الصلاة القادمة",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }

            Text(
                text = item.time,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }
}

@Composable
fun QiblaCompassCard(
    qiblaAngle: Double,
    cityName: String
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "اتجاه القبلة المشرفة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "من مدينة $cityName باتجاه الكعبة المشرفة بمكة المكرمة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${String.format(Locale.getDefault(), "%.1f", qiblaAngle)}° من الشمال الحقيقي",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
            }

            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                    .border(1.5.dp, IslamicGold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Navigation,
                    contentDescription = "مؤشر اتجاه القبلة",
                    tint = IslamicGold,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
