package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.PrayerTimesData
import com.example.service.CalculationMethod
import com.example.service.PrayerTimesCalculator
import com.example.ui.NavigationTab
import com.example.ui.RafiqUiState
import com.example.ui.RafiqViewModel
import com.example.ui.PrayerTimesViewModel
import com.example.ui.components.IslamicSmartAssistantSheet
import com.example.ui.components.KhatmaTrackerCard
import com.example.ui.components.QiblaBottomSheet
import com.example.ui.components.SmartAssistantHeroCard
import com.example.ui.components.CustomThemeStudioBottomSheet
import com.example.ui.theme.IslamicGold
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerTimesScreen(
    uiState: RafiqUiState,
    viewModel: RafiqViewModel,
    prayerTimesViewModel: PrayerTimesViewModel = viewModel(
        factory = PrayerTimesViewModel.provideFactory(LocalContext.current.applicationContext as android.app.Application)
    ),
    modifier: Modifier = Modifier
) {
    val prayerState by prayerTimesViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showCityDialog by remember { mutableStateOf(false) }
    var showMethodDialog by remember { mutableStateOf(false) }
    var showQiblaSheet by remember { mutableStateOf(false) }
    var showFullHijriCalendar by rememberSaveable { mutableStateOf(false) }
    var showAssistantSheet by remember { mutableStateOf(false) }
    var assistantInitialPrompt by remember { mutableStateOf<String?>(null) }
    var showCustomThemeStudio by remember { mutableStateOf(false) }
    val customThemeSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    if (showFullHijriCalendar) {
        HijriCalendarScreen(
            uiState = uiState,
            prayerTimesViewModel = prayerTimesViewModel,
            onAdjustHijri = { viewModel.adjustHijri(it) },
            onBack = { showFullHijriCalendar = false },
            modifier = modifier
        )
        return
    }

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

    val displayCityName = if (prayerState.isGpsLocation) {
        prayerState.gpsLocationName ?: "موقعي الحالي"
    } else {
        prayerState.currentCity.nameAr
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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- 1. Spiritual Sacred Header (Greeting + Hijri Date) ---
        item {
            HijriCompactBar(
                uiState = uiState,
                apiHijriDate = prayerState.prayerTimes?.hijriDate,
                onOpenConverter = { showFullHijriCalendar = true }
            )
        }

        // --- 2. Location & Next Prayer Hero Card ---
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

        // --- 3. Horizontal Prayer Times Rail ---
        item {
            HorizontalPrayerSlider(
                items = prayerItems,
                nextPrayerName = nextName
            )
        }

        // --- 3b. Additional Timings (Imsak & Midnight) from API ---
        if (apiData != null && (!apiData.imsak.isNullOrBlank() || !apiData.midnight.isNullOrBlank())) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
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

                        VerticalDivider(
                            modifier = Modifier
                                .height(28.dp)
                                .width(1.dp),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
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

        // --- 4. Section Title: Quick Services Rail ---
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Dashboard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "الوصول السريع للأبواب والخدمات",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "مرّر لعرض الكل ⟵",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // --- 4b. Quick Shortcuts Rail (المصحف، القبلة، الأذكار، السبحة، المساعد، الحارس...) ---
        item {
            QuickShortcutsGrid(
                onOpenQuran = { viewModel.setTab(NavigationTab.QURAN) },
                onOpenQibla = { showQiblaSheet = true },
                onOpenTasbih = { viewModel.setTab(NavigationTab.TASBIH) },
                onOpenGuardian = { viewModel.setTab(NavigationTab.SETTINGS) },
                onOpenAdhkar = { viewModel.setTab(NavigationTab.ADHKAR) },
                onOpenAssistant = {
                    assistantInitialPrompt = null
                    showAssistantSheet = true
                },
                onOpenCustomTheme = { showCustomThemeStudio = true },
                onOpenMethodDialog = { showMethodDialog = true },
                onOpenHijriConverter = { showFullHijriCalendar = true }
            )
        }

        // --- 5. Section Title: Smart Assistant & Spiritual Feed ---
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "المساعد الذكي والزاد اليومي",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // --- 5b. Islamic Smart Assistant Hero Card ---
        item {
            SmartAssistantHeroCard(
                onOpenAssistant = { prompt ->
                    assistantInitialPrompt = prompt
                    showAssistantSheet = true
                }
            )
        }

        // --- 6. Daily Content Oasis (آية، حديث، دعاء) ---
        item {
            DailyContentCarouselCard()
        }

        // --- 7. Section Title: Quran Khatma ---
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "ختمة وتلاوة القرآن الكريم",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // --- 7b. Khatma Tracker Card ---
        item {
            KhatmaTrackerCard(
                onNavigateToPage = { _ ->
                    viewModel.setTab(NavigationTab.QURAN)
                }
            )
        }
    }

    // Modal Bottom Sheets for instant tools
    if (showQiblaSheet) {
        QiblaBottomSheet(
            latitude = prayerState.currentLatitude,
            longitude = prayerState.currentLongitude,
            cityName = displayCityName,
            onDismiss = { showQiblaSheet = false }
        )
    }

    if (showAssistantSheet) {
        val assistantSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        IslamicSmartAssistantSheet(
            initialPrompt = assistantInitialPrompt,
            onDismiss = {
                showAssistantSheet = false
                assistantInitialPrompt = null
            },
            sheetState = assistantSheetState
        )
    }

    if (showCustomThemeStudio) {
        CustomThemeStudioBottomSheet(
            initialPrimaryLong = uiState.customPrimaryColorLong,
            initialAccentLong = uiState.customAccentColorLong,
            initialBgModeId = uiState.customBgModeId,
            onSaveTheme = { primaryLong, accentLong, bgModeId ->
                viewModel.setCustomTheme(primaryLong, accentLong, bgModeId)
                showCustomThemeStudio = false
            },
            onDismiss = { showCustomThemeStudio = false },
            sheetState = customThemeSheetState
        )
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
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .clickable {
                                    viewModel.selectCity(city)
                                    prayerTimesViewModel.selectCity(city)
                                    showCityDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .clickable {
                                    viewModel.setCalculationMethod(method)
                                    prayerTimesViewModel.setCalculationMethod(method)
                                    showMethodDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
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
}

@Composable
fun NextPrayerHeroCard(
    uiState: RafiqUiState,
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
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Location & GPS selection tier
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // City selector button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectCityClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                // GPS & Refresh actions
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // GPS instant location button
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isGps) MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(
                            1.dp,
                            if (isGps) MaterialTheme.colorScheme.secondary else Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onGpsClick() }
                            .testTag("btn_gps_location")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = "تحديد موقعي GPS",
                                tint = if (isGps) MaterialTheme.colorScheme.secondary else Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "GPS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isGps) MaterialTheme.colorScheme.secondary else Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    // Refresh Button
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            .clickable { onRefreshClick() }
                            .testTag("btn_refresh_prayers"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "تحديث المواقيت",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Calculation method full pill (Dedicated uncrowded row)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectMethodClick() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "طريقة الحساب",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "طريقة الحساب: ${prayerTimesData?.calculationMethod ?: uiState.calculationMethod.titleAr}",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronLeft,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = Color.White.copy(alpha = 0.2f)
                )
            }

            // Next Prayer or Sunrise Showcase (Correct doctrinal wording: Sunrise is NOT a prayer)
            val isSunrise = isSunriseName(nextName)
            val eventCategoryLabel = if (isSunrise) "الموعد القادم" else "الصلاة القادمة"
            val eventTitle = if (isSunrise) "شروق الشمس" else "صلاة $nextName"
            val eventTimeSub = if (isSunrise) "شروق الشمس عند الساعة $nextTime" else "في تمام الساعة $nextTime"

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = eventCategoryLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color.White.copy(alpha = 0.85f),
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Text(
                        text = eventTitle,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = eventTimeSub,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Glowing countdown circle badge
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "متبقي",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White.copy(alpha = 0.85f),
                                fontWeight = FontWeight.Normal
                            )
                        )
                        Text(
                            text = displayCountdown,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        )
                    }
                }
            }
        }
    }
}

/** Returns true if the prayer name string refers to sunrise (not an actual prayer). */
private fun isSunriseName(name: String): Boolean =
    name == "الشروق" || name.contains("شروق")

data class PrayerDisplayItem(
    val name: String,
    val time: String,
    val icon: ImageVector,
    val identifier: String
)

@Composable
fun HijriCompactBar(
    uiState: RafiqUiState,
    apiHijriDate: String? = null,
    onOpenConverter: () -> Unit
) {
    val hijri = uiState.hijriDate
    val displayHijriStr = hijri?.fullFormattedArabic
        ?: apiHijriDate?.ifBlank { null }
        ?: "1 رمضان 1448 هـ"

    // Time-based spiritual greeting
    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = remember(currentHour) {
        when (currentHour) {
            in 4..11 -> "صباح الخير والبركة 🌅"
            in 12..16 -> "طابت أوقاتك بذكر الله ☀️"
            in 17..20 -> "مساء السكينة والطمأنينة 🌙"
            else -> "ليلة مباركة في طاعة الله ✨"
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                )
                Text(
                    text = displayHijriStr,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
                Text(
                    text = "${hijri?.dayOfWeekAr ?: "اليوم"}، ${hijri?.gregorianFormatted ?: ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FilledTonalButton(
                onClick = onOpenConverter,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "التقويم",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
fun HorizontalPrayerSlider(
    items: List<PrayerDisplayItem>,
    nextPrayerName: String,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(start = 2.dp, end = 28.dp)
    ) {
        items(items) { item ->
            val isNext = nextPrayerName.contains(item.name)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isNext)
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f)
                else
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(
                    if (isNext) 1.5.dp else 1.dp,
                    if (isNext) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                ),
                shadowElevation = if (isNext) 4.dp else 1.dp,
                modifier = Modifier.width(104.dp)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (isNext) MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                            )
                            .border(
                                1.dp,
                                if (isNext) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f) else Color.Transparent,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.name,
                            tint = if (isNext) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium
                        )
                    )

                    Text(
                        text = item.time,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isNext) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                        )
                    )

                    if (isNext) {
                        val isSunriseItem = isSunriseName(item.name)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondary
                        ) {
                            Text(
                                text = if (isSunriseItem) "موعد الشروق" else "الصلاة القادمة",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickShortcutsGrid(
    onOpenQuran: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenGuardian: () -> Unit,
    onOpenAdhkar: () -> Unit = {},
    onOpenAssistant: () -> Unit = {},
    onOpenCustomTheme: () -> Unit = {},
    onOpenMethodDialog: () -> Unit = {},
    onOpenHijriConverter: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(start = 2.dp, end = 28.dp)
    ) {
        item {
            ShortcutCard(
                title = "المصحف",
                subtitle = "تلاوة وورد",
                icon = Icons.AutoMirrored.Filled.MenuBook,
                accentColor = Color(0xFF10B981),
                onClick = onOpenQuran,
                modifier = Modifier.width(106.dp)
            )
        }
        item {
            ShortcutCard(
                title = "القبلة",
                subtitle = "بوصلة دقيقة",
                icon = Icons.Filled.Explore,
                accentColor = IslamicGold,
                onClick = onOpenQibla,
                modifier = Modifier.width(106.dp)
            )
        }
        item {
            ShortcutCard(
                title = "الأذكار",
                subtitle = "حصن المسلم",
                icon = Icons.Filled.AutoStories,
                accentColor = Color(0xFFF59E0B),
                onClick = onOpenAdhkar,
                modifier = Modifier.width(106.dp)
            )
        }
        item {
            ShortcutCard(
                title = "السبحة",
                subtitle = "أذكار وعداد",
                icon = Icons.Filled.RadioButtonChecked,
                accentColor = Color(0xFF0EA5E9),
                onClick = onOpenTasbih,
                modifier = Modifier.width(106.dp)
            )
        }
        item {
            ShortcutCard(
                title = "المساعد",
                subtitle = "إجابات إسلامية",
                icon = Icons.Filled.AutoAwesome,
                accentColor = Color(0xFFA855F7),
                onClick = onOpenAssistant,
                modifier = Modifier.width(106.dp)
            )
        }
        item {
            ShortcutCard(
                title = "الحارس",
                subtitle = "حماية ورقابة",
                icon = Icons.Filled.Shield,
                accentColor = Color(0xFF8B5CF6),
                onClick = onOpenGuardian,
                modifier = Modifier.width(106.dp)
            )
        }
        item {
            ShortcutCard(
                title = "المظهر",
                subtitle = "استوديو الثيمات",
                icon = Icons.Filled.Palette,
                accentColor = Color(0xFFEC4899),
                onClick = onOpenCustomTheme,
                modifier = Modifier.width(106.dp)
            )
        }
        item {
            ShortcutCard(
                title = "المواقيت",
                subtitle = "طريقة الحساب",
                icon = Icons.Outlined.AccessTime,
                accentColor = Color(0xFF3B82F6),
                onClick = onOpenMethodDialog,
                modifier = Modifier.width(106.dp)
            )
        }
        item {
            ShortcutCard(
                title = "التقويم",
                subtitle = "تقويم هجري كامل",
                icon = Icons.Filled.DateRange,
                accentColor = Color(0xFF14B8A6),
                onClick = onOpenHijriConverter,
                modifier = Modifier.width(106.dp)
            )
        }
    }
}

@Composable
private fun ShortcutCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DailyContentCarouselCard(modifier: Modifier = Modifier) {
    var selectedIndex by remember { mutableIntStateOf(0) }
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    val currentContent = when (selectedIndex) {
        0 -> "﴿ إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَوْقُوتًا ﴾ [النساء: 103]"
        1 -> "«أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ الصَّلَاةُ عَلَى وَقْتِهَا، ثُمَّ بِرُّ الْوَالِدَيْنِ، ثُمَّ الْجِهَادُ فِي سَبِيلِ اللَّهِ» [صحيح البخاري ومسلم]"
        else -> "«اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ» [دعاء نبوي مأثور]"
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Category Tabs: آية اليوم / حديث اليوم / دعاء اليوم
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("آية اليوم", "حديث شريف", "دعاء مأثور").forEachIndexed { idx, title ->
                    val isSelected = idx == selectedIndex
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedIndex = idx },
                        label = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (selectedIndex) {
                0 -> {
                    // Daily Ayah
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "﴿ إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَوْقُوتًا ﴾",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                lineHeight = 28.sp
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "سورة النساء • الآية ١٠٣",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "تذكير بوجوب الصلاة في وقتها المحدد",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f, fill = false),
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
                1 -> {
                    // Daily Hadith
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "«أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ الصَّلَاةُ عَلَى وَقْتِهَا، ثُمَّ بِرُّ الْوَالِدَيْنِ، ثُمَّ الْجِهَادُ فِي سَبِيلِ اللَّهِ»",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 26.sp
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "صحيح البخاري ومسلم • عن عبد الله بن مسعود رضي الله عنه",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                2 -> {
                    // Daily Dua
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "«اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ»",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                lineHeight = 28.sp
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "دعاء أوصى به النبي ﷺ معاذ بن جبل في دبر كل صلاة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            // Action Buttons: Copy & Share
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(currentContent))
                        Toast.makeText(context, "تم النسخ إلى الحافظة", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Filled.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("نسخ", style = MaterialTheme.typography.labelSmall)
                }

                Spacer(modifier = Modifier.width(8.dp))

                TextButton(
                    onClick = {
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, currentContent)
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, "مشاركة الفائدة الإسلامية")
                        context.startActivity(shareIntent)
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Share, contentDescription = "مشاركة", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("مشاركة", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
