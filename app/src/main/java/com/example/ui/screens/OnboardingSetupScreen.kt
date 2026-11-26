package com.example.ui.screens

import android.Manifest
import android.location.Geocoder
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.CalculationMethod
import com.example.service.CityPreset
import com.example.service.HijriCalendarHelper
import com.example.service.PrayerTimesCalculator
import com.example.ui.PrayerTimesViewModel
import com.example.ui.RafiqViewModel
import com.example.ui.components.CustomThemeStudioBottomSheet
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.CustomBackgroundMode
import com.example.ui.theme.IslamicGold
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingSetupScreen(
    viewModel: RafiqViewModel,
    prayerTimesViewModel: PrayerTimesViewModel,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prayerUiState by prayerTimesViewModel.uiState.collectAsStateWithLifecycle()
    var currentStep by remember { mutableIntStateOf(0) }
    var showCustomThemeStudio by remember { mutableStateOf(false) }
    val customThemeSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // State selections initialized with user's current or best defaults
    var selectedPreset by remember { mutableStateOf(uiState.themePreset) }
    var selectedThemeMode by remember { mutableStateOf(uiState.themeMode) }
    var selectedCity by remember { mutableStateOf(prayerUiState.currentCity) }
    var isGpsSelected by remember { mutableStateOf(prayerUiState.isGpsLocation) }
    var gpsCityName by remember { mutableStateOf(prayerUiState.gpsLocationName) }
    var gpsLat by remember { mutableDoubleStateOf(prayerUiState.currentLatitude) }
    var gpsLng by remember { mutableDoubleStateOf(prayerUiState.currentLongitude) }
    var isGpsLocating by remember { mutableStateOf(false) }
    var gpsErrorMessage by remember { mutableStateOf<String?>(null) }

    var selectedMethod by remember { mutableStateOf(prayerUiState.calculationMethod) }
    var hijriDelta by remember(prayerUiState.hijriAdjustment) { mutableIntStateOf(prayerUiState.hijriAdjustment) }
    var prayerAlertsEnabled by remember { mutableStateOf(true) }

    val totalSteps = 4

    fun acceptGpsLocation(location: Location) {
        isGpsLocating = false
        gpsErrorMessage = null
        gpsLat = location.latitude
        gpsLng = location.longitude
        isGpsSelected = true
        var resolvedName = "موقعي الحالي"
        try {
            val geocoder = Geocoder(context, Locale.forLanguageTag("ar"))
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                val city = address.locality ?: address.subAdminArea ?: address.adminArea
                resolvedName = listOfNotNull(city, address.countryName).joinToString("، ")
                    .ifBlank { "موقعي الحالي" }
            }
        } catch (_: Exception) {
            // Coordinates remain usable if reverse geocoding is unavailable.
        }
        gpsCityName = resolvedName
    }

    fun useLastKnownLocation(fusedClient: FusedLocationProviderClient) {
        fusedClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null) {
                    acceptGpsLocation(location)
                } else {
                    isGpsLocating = false
                    gpsErrorMessage = "لم يتوفر موقع حالي أو محفوظ. فعّل الموقع أو اختر مدينتك يدويًا."
                }
            }
            .addOnFailureListener {
                isGpsLocating = false
                gpsErrorMessage = "تعذر الحصول على الموقع. فعّل الموقع أو اختر مدينتك يدويًا."
            }
    }

    // Location Permission Launcher
    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            isGpsLocating = true
            gpsErrorMessage = null
            val fused = LocationServices.getFusedLocationProviderClient(context)
            val cancelSource = CancellationTokenSource()
            try {
                fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancelSource.token)
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            acceptGpsLocation(loc)
                        } else {
                            useLastKnownLocation(fused)
                        }
                    }
                    .addOnFailureListener { useLastKnownLocation(fused) }
            } catch (_: SecurityException) {
                isGpsLocating = false
                gpsErrorMessage = "إذن الموقع غير متاح. اسمح للتطبيق باستخدام الموقع ثم أعد المحاولة."
            } catch (_: Exception) {
                useLastKnownLocation(fused)
            }
        } else {
            isGpsLocating = false
            gpsErrorMessage = "لم يتم منح إذن الموقع. يمكنك اختيار مدينة يدويًا أو تفعيل الإذن."
        }
    }

    // Unified finalize function ensuring atomic persistence without race conditions
    val finalizeOnboarding: () -> Unit = {
        coroutineScope.launch {
            prayerTimesViewModel.applyOnboardingSettings(
                city = if (isGpsSelected) null else selectedCity,
                isGps = isGpsSelected,
                gpsLat = if (isGpsSelected) gpsLat else null,
                gpsLng = if (isGpsSelected) gpsLng else null,
                gpsName = if (isGpsSelected) (gpsCityName ?: "موقعي الحالي") else null,
                method = selectedMethod,
                hijriAdjustment = hijriDelta
            )

            viewModel.completeOnboarding(
                preset = selectedPreset,
                themeMode = selectedThemeMode,
                prayerAlertsEnabled = prayerAlertsEnabled
            )
            onFinish()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, IslamicGold.copy(alpha = 0.5f)),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = IslamicGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "رفيق المسلم",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "معالج التهيئة الأولى المخصصة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = finalizeOnboarding,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "تخطي والبدء",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                shadowElevation = 12.dp,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentStep > 0) {
                        OutlinedButton(
                            onClick = { currentStep-- },
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.5.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .weight(0.35f)
                                .height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("السابق", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Button(
                        onClick = {
                            if (currentStep < totalSteps - 1) {
                                currentStep++
                            } else {
                                finalizeOnboarding()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(if (currentStep > 0) 0.65f else 1f)
                            .height(50.dp)
                    ) {
                        if (currentStep == totalSteps - 1) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "حفظ والبدء في رفيق المسلم ✨",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                        } else {
                            Text(
                                "متابعة للخطوة التالية",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Elegant Multi-Step Interactive Progress Stepper
            Spacer(modifier = Modifier.height(6.dp))
            OnboardingStepper(
                currentStep = currentStep,
                totalSteps = totalSteps,
                onStepClicked = { clickedIndex ->
                    currentStep = clickedIndex
                }
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Animated Step Container
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { width -> -width } + fadeIn()).togetherWith(
                            slideOutHorizontally { width -> width } + fadeOut()
                        )
                    } else {
                        (slideInHorizontally { width -> width } + fadeIn()).togetherWith(
                            slideOutHorizontally { width -> -width } + fadeOut()
                        )
                    }
                },
                label = "onboarding_steps",
                modifier = Modifier.fillMaxSize()
            ) { step ->
                when (step) {
                    0 -> StepThemeAndAppearance(
                        selectedPreset = selectedPreset,
                        onPresetSelected = { preset ->
                            selectedPreset = preset
                            viewModel.setThemePreset(preset)
                            if (preset == AppThemePreset.CUSTOM) {
                                showCustomThemeStudio = true
                            }
                        },
                        selectedMode = selectedThemeMode,
                        onModeSelected = { mode ->
                            selectedThemeMode = mode
                            viewModel.setThemeMode(mode)
                        },
                        customPrimaryColorLong = uiState.customPrimaryColorLong,
                        customAccentColorLong = uiState.customAccentColorLong,
                        customBgModeId = uiState.customBgModeId,
                        onOpenCustomStudio = {
                            selectedPreset = AppThemePreset.CUSTOM
                            viewModel.setThemePreset(AppThemePreset.CUSTOM)
                            showCustomThemeStudio = true
                        }
                    )
                    1 -> StepLocation(
                        isGpsSelected = isGpsSelected,
                        gpsCityName = gpsCityName,
                        gpsErrorMessage = gpsErrorMessage,
                        isLocating = isGpsLocating,
                        selectedCity = selectedCity,
                        onSelectGps = {
                            gpsErrorMessage = null
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        onSelectCity = { city ->
                            selectedCity = city
                            isGpsSelected = false
                            gpsErrorMessage = null
                            selectedMethod = city.defaultMethod
                        }
                    )
                    2 -> StepCalculationMethod(
                        selectedMethod = selectedMethod,
                        onSelectMethod = { method ->
                            selectedMethod = method
                        }
                    )
                    3 -> StepTimeAndAlerts(
                        hijriDelta = hijriDelta,
                        onDeltaChanged = { hijriDelta = it },
                        prayerAlertsEnabled = prayerAlertsEnabled,
                        onTogglePrayerAlerts = { prayerAlertsEnabled = it },
                        onTestSound = {
                            viewModel.sendTestNotification(
                                isPrayer = true,
                                nextPrayerName = prayerUiState.prayerTimes?.nextPrayerName
                            )
                        }
                    )
                }
            }
        }
    }

    if (showCustomThemeStudio) {
        CustomThemeStudioBottomSheet(
            initialPrimaryLong = uiState.customPrimaryColorLong,
            initialAccentLong = uiState.customAccentColorLong,
            initialBgModeId = uiState.customBgModeId,
            onSaveTheme = { primaryLong, accentLong, bgModeId ->
                viewModel.setCustomTheme(primaryLong, accentLong, bgModeId)
                selectedPreset = AppThemePreset.CUSTOM
                showCustomThemeStudio = false
            },
            onDismiss = { showCustomThemeStudio = false },
            sheetState = customThemeSheetState
        )
    }
}

// -------------------------------------------------------------
// Interactive Stepper Header (مؤشر الخطوات التفاعلي الفاخر)
// -------------------------------------------------------------
@Composable
private fun OnboardingStepper(
    currentStep: Int,
    totalSteps: Int,
    onStepClicked: (Int) -> Unit
) {
    val stepTitles = listOf("المظهر", "الموقع", "الحساب", "التنبيهات")
    val stepIcons = listOf(
        Icons.Outlined.Palette,
        Icons.Outlined.LocationOn,
        Icons.Outlined.AccountBalance,
        Icons.Outlined.NotificationsActive
    )
    val arabicNumbers = listOf("١", "٢", "٣", "٤")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Step Nodes Row with connecting tracks
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until totalSteps) {
                val isCompleted = i < currentStep
                val isActive = i == currentStep

                // Step Circle Badge
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isCompleted -> MaterialTheme.colorScheme.primary
                                isActive -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                        )
                        .border(
                            width = if (isActive) 2.dp else 1.dp,
                            color = when {
                                isActive -> IslamicGold
                                isCompleted -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            },
                            shape = CircleShape
                        )
                        .clickable { onStepClicked(i) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = arabicNumbers.getOrElse(i) { "${i + 1}" },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Connecting Track between nodes
                if (i < totalSteps - 1) {
                    val isLineFilled = i < currentStep
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (isLineFilled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )
                    )
                }
            }
        }

        // Active Step Information Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = stepIcons.getOrElse(currentStep) { Icons.Filled.Star },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "الخطوة ${arabicNumbers.getOrElse(currentStep) { "${currentStep + 1}" }}: ${stepTitles.getOrElse(currentStep) { "" }}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "${currentStep + 1} من $totalSteps",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// -------------------------------------------------------------
// STEP 1: المظهر والألوان (Theme & Style)
// -------------------------------------------------------------
@Composable
private fun StepThemeAndAppearance(
    selectedPreset: AppThemePreset,
    onPresetSelected: (AppThemePreset) -> Unit,
    selectedMode: AppThemeMode,
    onModeSelected: (AppThemeMode) -> Unit,
    customPrimaryColorLong: Long,
    customAccentColorLong: Long,
    customBgModeId: String,
    onOpenCustomStudio: () -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "١. اختر السمت البصري وألوان التطبيق",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "حدد الوضع المفضل لك والسمت اللوني الإسلامي المريح للقراءة والذكر",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Section A: وضع الإضاءة (Light, Dark, System)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "وضع الإضاءة:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val isSelected = mode == selectedMode
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected)
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onModeSelected(mode) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = when (mode) {
                                            AppThemeMode.SYSTEM -> Icons.Filled.SettingsBrightness
                                            AppThemeMode.LIGHT -> Icons.Filled.LightMode
                                            AppThemeMode.DARK -> Icons.Filled.DarkMode
                                        },
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = when (mode) {
                                            AppThemeMode.SYSTEM -> "تلقائي"
                                            AppThemeMode.LIGHT -> "نهاري"
                                            AppThemeMode.DARK -> "ليلي"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section B: أنماط السمات الإسلامية المعتمدة
        item {
            Text(
                text = "الأنماط الإسلامية الفاخرة:",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        items(AppThemePreset.entries.filter { it != AppThemePreset.CUSTOM }) { preset ->
            val isSelected = preset == selectedPreset
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected)
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ),
                border = androidx.compose.foundation.BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPresetSelected(preset) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Visual Preview Badge
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(preset.previewColor)
                            .border(2.dp, preset.accentColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(preset.accentColor)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = preset.titleAr,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (preset == AppThemePreset.MIDNIGHT_NAVY) {
                                Surface(
                                    color = IslamicGold.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = androidx.compose.foundation.BorderStroke(0.5.dp, IslamicGold.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "الموصى به",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = IslamicGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        softWrap = false,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (preset == AppThemePreset.OLED_BLACK) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "موفر للبطارية",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        softWrap = false,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = preset.subtitleAr,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    RadioButton(
                        selected = isSelected,
                        onClick = { onPresetSelected(preset) }
                    )
                }
            }
        }

        // Section C: استوديو الثيمات المخصص (Custom Studio Standout Card)
        item {
            val isCustomSelected = selectedPreset == AppThemePreset.CUSTOM
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isCustomSelected)
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ),
                border = androidx.compose.foundation.BorderStroke(
                    width = if (isCustomSelected) 2.dp else 1.5.dp,
                    color = if (isCustomSelected) IslamicGold else IslamicGold.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onPresetSelected(AppThemePreset.CUSTOM)
                        onOpenCustomStudio()
                    }
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = IslamicGold.copy(alpha = 0.18f),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, IslamicGold),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = IslamicGold,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "استوديو الثيمات المخصص",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    color = IslamicGold.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "ابتكار حر",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = IslamicGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        softWrap = false,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "اختر ألوانك المفضلة للمصحف والواجهة والخلفيات بكل حرية",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        RadioButton(
                            selected = isCustomSelected,
                            onClick = {
                                onPresetSelected(AppThemePreset.CUSTOM)
                                onOpenCustomStudio()
                            }
                        )
                    }

                    // Live Swatches Palette Display
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "ألوانك الحالية:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            // Primary circle
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(customPrimaryColorLong))
                                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                            )
                            // Accent circle
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(customAccentColorLong))
                                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                            )
                        }

                        Text(
                            text = CustomBackgroundMode.fromId(customBgModeId).titleAr,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Direct Action Button to Launch Custom Studio
                    FilledTonalButton(
                        onClick = {
                            onPresetSelected(AppThemePreset.CUSTOM)
                            onOpenCustomStudio()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ColorLens,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isCustomSelected) "تعديل ألوان الثيم المخصص ✨" else "فتح استوديو التخصيص واختيار الألوان ✨",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// STEP 2: الموقع الجغرافي (Location & City)
// -------------------------------------------------------------
@Composable
private fun StepLocation(
    isGpsSelected: Boolean,
    gpsCityName: String?,
    gpsErrorMessage: String?,
    isLocating: Boolean,
    selectedCity: CityPreset,
    onSelectGps: () -> Unit,
    onSelectCity: (CityPreset) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedRegionFilter by remember { mutableStateOf("الكل") }

    val regions = listOf("الكل", "السعودية", "مصر والسودان", "بلاد الشام", "الخليج العربي", "المغرب العربي", "دول أخرى")

    fun getCityRegion(cityName: String): String {
        return when (cityName) {
            "مكة المكرمة", "المدينة المنورة", "الرياض" -> "السعودية"
            "القاهرة", "الخرطوم" -> "مصر والسودان"
            "القدس الشريف", "عمان", "دمشق", "بيروت" -> "بلاد الشام"
            "دبي", "أبوظبي", "الكويت", "الدوحة", "المنامة", "مسقط" -> "الخليج العربي"
            "الدار البيضاء", "الجزائر", "تونس", "طرابلس" -> "المغرب العربي"
            else -> "دول أخرى"
        }
    }

    val filteredCities = remember(searchQuery, selectedRegionFilter) {
        PrayerTimesCalculator.POPULAR_CITIES.filter { city ->
            val matchesSearch = searchQuery.isBlank() || city.nameAr.contains(searchQuery.trim())
            val matchesRegion = selectedRegionFilter == "الكل" || getCityRegion(city.nameAr) == selectedRegionFilter
            matchesSearch && matchesRegion
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "٢. ضبط موقعك الجغرافي",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "لحساب مواقيت الصلاة واتجاه القبلة بدقة متناهية بناءً على إحداثياتك",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // GPS Auto-detect Hero Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isGpsSelected)
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ),
                border = androidx.compose.foundation.BorderStroke(
                    width = if (isGpsSelected) 2.dp else 1.dp,
                    color = if (isGpsSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectGps() }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                if (isGpsSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLocating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "تحديد موقعي تلقائياً (GPS)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isGpsSelected) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "مفعل ومضبوط",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        softWrap = false,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when {
                                isLocating -> "جاري الاتصال بالأقمار الصناعية لتحديد إحداثياتك..."
                                isGpsSelected -> "تم التحديد بدقة: ${gpsCityName ?: "موقعي الحالي"}"
                                else -> "اضغط لجلب إحداثيات مدينتك بدقة عالية تلقائياً"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isGpsSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (isGpsSelected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        if (gpsErrorMessage != null) {
            item {
                Text(
                    text = gpsErrorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Section Divider & Manual Selection Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "أو اختر مدينتك من القائمة:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!isGpsSelected) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "المحدد: ${selectedCity.nameAr}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // City Search Field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث عن المدينة (مثل: القاهرة، مكة، دبي...)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(imageVector = Icons.Filled.Close, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick Region Filter Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(start = 2.dp, end = 28.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(regions) { region ->
                        val isRegionSelected = region == selectedRegionFilter
                        FilterChip(
                            selected = isRegionSelected,
                            onClick = { selectedRegionFilter = region },
                            label = { Text(region, fontSize = 12.sp) },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }

        // Cities List
        if (filteredCities.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier.padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "لم يتم العثور على مدينة مطابقة للبحث",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredCities) { city ->
                val isSelected = !isGpsSelected && city.nameAr == selectedCity.nameAr
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected)
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectCity(city) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = city.nameAr,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "الهيئة الافتراضية: ${city.defaultMethod.titleAr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// STEP 3: هيئة ضبط الوقت وطريقة الحساب (Calculation Authority)
// -------------------------------------------------------------
@Composable
private fun StepCalculationMethod(
    selectedMethod: CalculationMethod,
    onSelectMethod: (CalculationMethod) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "٣. هيئة ضبط الوقت وطريقة الحساب",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "تختلف زوايا حساب صلاتي الفجر والعشاء بين الهيئات الإسلامية الرسمية، اختر الهيئة المعتمدة في بلدك",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Astronomical clarification callout
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "فائدة فلكية: مواقيت الظهر، العصر، والمغرب وموعد الشروق موحدة فلكياً، والفارق بين الهيئات ينحصر في زاويتي الفجر والعشاء.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        items(CalculationMethod.entries) { method ->
            val isSelected = method == selectedMethod
            val (regionCoverage, angleTag) = when (method) {
                CalculationMethod.UMM_AL_QURA -> Pair(
                    "المملكة العربية السعودية واليمن",
                    "الفجر: 18.5° • العشاء: بعد 90 دقيقة"
                )
                CalculationMethod.EGYPT -> Pair(
                    "جمهورية مصر العربية والدول المجاورة",
                    "الفجر: 19.5° • العشاء: 17.5°"
                )
                CalculationMethod.MWL -> Pair(
                    "بلاد الشام وأوروبا ومعظم الدول الإسلامية",
                    "الفجر: 18.0° • العشاء: 17.0°"
                )
                CalculationMethod.GULF -> Pair(
                    "الإمارات، الكويت، قطر، عمان، البحرين",
                    "الفجر: 19.5° • العشاء: بعد 90 دقيقة"
                )
                CalculationMethod.KARACHI -> Pair(
                    "باكستان، الهند، بنغلاديش، وأفغانستان",
                    "الفجر: 18.0° • العشاء: 18.0°"
                )
                CalculationMethod.ISNA -> Pair(
                    "المسلمون في الولايات المتحدة الأمريكية وكندا",
                    "الفجر: 15.0° • العشاء: 15.0°"
                )
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected)
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ),
                border = androidx.compose.foundation.BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectMethod(method) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = method.titleAr,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = regionCoverage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = angleTag,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    RadioButton(
                        selected = isSelected,
                        onClick = { onSelectMethod(method) }
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// STEP 4: الوقت، التقويم، والتنبيهات (Time & Alerts)
// -------------------------------------------------------------
@Composable
private fun StepTimeAndAlerts(
    hijriDelta: Int,
    onDeltaChanged: (Int) -> Unit,
    prayerAlertsEnabled: Boolean,
    onTogglePrayerAlerts: (Boolean) -> Unit,
    onTestSound: () -> Unit
) {
    val cal = Calendar.getInstance()
    val previewHijri = remember(hijriDelta) {
        HijriCalendarHelper.getHijriDate(cal, hijriDelta)
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "٤. ضبط الوقت والتنبيهات",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "تعديل رؤية الهلال للتقويم الهجري وتفعيل نداء الأذان لكل صلاة",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Hijri Adjustment Ornamental Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DateRange,
                                contentDescription = null,
                                tint = IslamicGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "معايرة التقويم الهجري:",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = IslamicGold.copy(alpha = 0.18f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, IslamicGold.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = previewHijri.fullFormattedArabic,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = IslamicGold
                                ),
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "إذا كان التاريخ يختلف يوماً عن الرؤية الشرعية الرسمية في بلدك، يمكنك ضبطه هنا بسهولة:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(-2, -1, 0, 1, 2).forEach { delta ->
                            val isSelected = delta == hijriDelta
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected)
                                    MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onDeltaChanged(delta) }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = when {
                                            delta > 0 -> "+$delta"
                                            delta < 0 -> "$delta"
                                            else -> "مطابق"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Prayer Notifications & Azan Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تنبيهات وأذان الصلوات الخمس",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "رفع نداء الأذان وإرسال إشعار مبارك عند دخول وقت كل صلاة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prayerAlertsEnabled,
                            onCheckedChange = { onTogglePrayerAlerts(it) }
                        )
                    }

                    // Clarification note regarding Sunrise (never a prayer or azan)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(
                            0.5.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WbSunny,
                                contentDescription = null,
                                tint = IslamicGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "تنبيه شرعي وفلكي: يُرفع الأذان للصلوات الخمس فقط. شروق الشمس هو ميقات فلكي لانتهاء وقت الفجر ولا أذان فيه.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                    // Audio Test Button
                    OutlinedButton(
                        onClick = onTestSound,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "تجربة صوت التنبيه الآن",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Welcome blessing card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                border = androidx.compose.foundation.BorderStroke(1.dp, IslamicGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Spa,
                        contentDescription = null,
                        tint = IslamicGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "جزاك الله خيراً.. أصبحت إعداداتك جاهزة بالكامل، ويمكنك دائماً تعديل أيٍّ منها لاحقاً من شاشة الإعدادات.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
