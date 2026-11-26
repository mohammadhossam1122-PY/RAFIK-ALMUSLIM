package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.ui.theme.IslamicGold
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.NavigationTab
import com.example.ui.RafiqViewModel
import com.example.ui.PrayerTimesViewModel
import com.example.ui.PrayerTimesUiState
import com.example.ui.QuranViewModel
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasbihScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.RafiqTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {

    private val viewModel: RafiqViewModel by viewModels {
        RafiqViewModel.provideFactory(application)
    }

    private val quranViewModel: QuranViewModel by viewModels {
        QuranViewModel.provideFactory(application)
    }

    private val prayerTimesViewModel: PrayerTimesViewModel by viewModels {
        PrayerTimesViewModel.provideFactory(application)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Request notification permission on Android 13+ (API 33+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotif = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotif) {
                registerForActivityResult(ActivityResultContracts.RequestPermission()) {}.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val quranUiState by quranViewModel.uiState.collectAsStateWithLifecycle()
            val prayerShellFlow = remember(prayerTimesViewModel) {
                prayerTimesViewModel.uiState
                    .map { it.withoutCountdownForAppShell() }
                    .distinctUntilChanged()
            }
            val prayerUiState by prayerShellFlow.collectAsStateWithLifecycle(
                initialValue = prayerTimesViewModel.uiState.value.withoutCountdownForAppShell()
            )
            val gpsLocationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                prayerTimesViewModel.fetchPrayerTimesByGps(this@MainActivity)
            }

            RafiqTheme(
                themeMode = uiState.themeMode,
                themePreset = uiState.themePreset,
                customPrimaryColor = Color(uiState.customPrimaryColorLong),
                customAccentColor = Color(uiState.customAccentColorLong),
                customBgMode = com.example.ui.theme.CustomBackgroundMode.fromId(uiState.customBgModeId)
            ) {
                if (uiState.showOnboardingWizard) {
                    com.example.ui.screens.OnboardingSetupScreen(
                        viewModel = viewModel,
                        prayerTimesViewModel = prayerTimesViewModel,
                        onFinish = {
                            viewModel.dismissOnboardingWizard()
                        }
                    )
                } else {
                    val snackbarHostState = remember { SnackbarHostState() }
                    val isQuranReaderOpen = uiState.currentTab == NavigationTab.QURAN && quranUiState.isFullscreenReading
                    val isDarkTheme = when (uiState.themeMode) {
                        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                        AppThemeMode.LIGHT -> false
                        AppThemeMode.DARK -> true
                    }

                    SideEffect {
                        val useLightSystemBarIcons = !isDarkTheme
                        WindowCompat.getInsetsController(window, window.decorView).apply {
                            isAppearanceLightStatusBars = useLightSystemBarIcons
                            isAppearanceLightNavigationBars = useLightSystemBarIcons
                        }
                    }

                    LaunchedEffect(uiState.statusMessage) {
                        uiState.statusMessage?.let { message ->
                            snackbarHostState.showSnackbar(
                                message = message,
                                duration = SnackbarDuration.Short
                            )
                        }
                    }

                    LaunchedEffect(prayerUiState.errorMessage) {
                        prayerUiState.errorMessage?.let { message ->
                            snackbarHostState.showSnackbar(
                                message = message,
                                duration = SnackbarDuration.Short
                            )
                            prayerTimesViewModel.dismissError()
                        }
                    }

                    LaunchedEffect(prayerUiState.eventMessage) {
                        prayerUiState.eventMessage?.let { message ->
                            snackbarHostState.showSnackbar(
                                message = message,
                                duration = SnackbarDuration.Short
                            )
                            prayerTimesViewModel.clearEventMessage()
                        }
                    }

                    var showCustomThemeStudio by remember { mutableStateOf(false) }
                    var showCityDialog by remember { mutableStateOf(false) }

                    if (showCityDialog) {
                        CitySelectionDialog(
                            currentCityName = if (prayerUiState.isGpsLocation) {
                                prayerUiState.gpsLocationName ?: "موقعي الحالي"
                            } else prayerUiState.currentCity.nameAr,
                            onSelectCity = { city ->
                                prayerTimesViewModel.selectCity(city)
                                showCityDialog = false
                            },
                            onGpsClick = {
                                val hasFinePermission = ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                val hasCoarsePermission = ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasFinePermission || hasCoarsePermission) {
                                    prayerTimesViewModel.fetchPrayerTimesByGps(this@MainActivity)
                                } else {
                                    gpsLocationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                                showCityDialog = false
                            },
                            onDismiss = { showCityDialog = false }
                        )
                    }

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        topBar = {
                            if (!isQuranReaderOpen) {
                                RafiqTopBar(
                                    currentTab = uiState.currentTab,
                                    cityName = if (prayerUiState.isGpsLocation) {
                                        prayerUiState.gpsLocationName ?: "موقعي الحالي"
                                    } else prayerUiState.currentCity.nameAr,
                                    themeMode = uiState.themeMode,
                                    themePreset = uiState.themePreset,
                                    customPrimaryColorLong = uiState.customPrimaryColorLong,
                                    customAccentColorLong = uiState.customAccentColorLong,
                                    onSetThemeMode = { viewModel.setThemeMode(it) },
                                    onSetThemePreset = { viewModel.setThemePreset(it) },
                                    onOpenCustomStudio = { showCustomThemeStudio = true },
                                    onOpenCityDialog = { showCityDialog = true }
                                )
                            }
                        },
                        bottomBar = {
                            if (!isQuranReaderOpen) {
                                RafiqBottomNavigation(
                                    currentTab = uiState.currentTab,
                                    onTabSelected = { tab ->
                                        viewModel.setTab(tab)
                                    }
                                )
                            }
                        },
                        snackbarHost = {
                            SnackbarHost(hostState = snackbarHostState)
                        },
                        contentWindowInsets = WindowInsets.safeDrawing
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            when (uiState.currentTab) {
                                NavigationTab.PRAYER_TIMES -> {
                                    PrayerTimesScreen(
                                        uiState = uiState,
                                        viewModel = viewModel,
                                        prayerTimesViewModel = prayerTimesViewModel
                                    )
                                }
                                NavigationTab.QURAN -> {
                                    QuranScreen(
                                        quranViewModel = quranViewModel,
                                        fontScale = uiState.fontScale
                                    )
                                }
                                NavigationTab.ADHKAR -> {
                                    AdhkarScreen(
                                        uiState = uiState,
                                        viewModel = viewModel
                                    )
                                }
                                NavigationTab.TASBIH -> {
                                    TasbihScreen(
                                        uiState = uiState,
                                        viewModel = viewModel
                                    )
                                }
                                NavigationTab.SETTINGS -> {
                                    SettingsScreen(
                                        uiState = uiState,
                                        viewModel = viewModel,
                                        prayerTimesViewModel = prayerTimesViewModel
                                    )
                                }
                            }
                        }

                        if (showCustomThemeStudio) {
                            val customThemeSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                            com.example.ui.components.CustomThemeStudioBottomSheet(
                                initialPrimaryLong = uiState.customPrimaryColorLong,
                                initialAccentLong = uiState.customAccentColorLong,
                                initialBgModeId = uiState.customBgModeId,
                                onSaveTheme = { primaryLong, accentLong, bgModeId ->
                                    viewModel.setCustomTheme(primaryLong, accentLong, bgModeId)
                                },
                                onDismiss = { showCustomThemeStudio = false },
                                sheetState = customThemeSheetState
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun PrayerTimesUiState.withoutCountdownForAppShell(): PrayerTimesUiState = copy(
    prayerTimes = prayerTimes?.copy(
        timeRemainingMillis = 0L,
        timeRemainingFormatted = ""
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RafiqTopBar(
    currentTab: NavigationTab,
    cityName: String,
    themeMode: AppThemeMode,
    themePreset: com.example.ui.theme.AppThemePreset,
    customPrimaryColorLong: Long,
    customAccentColorLong: Long,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetThemePreset: (com.example.ui.theme.AppThemePreset) -> Unit,
    onOpenCustomStudio: () -> Unit,
    onOpenCityDialog: () -> Unit
) {
    var showThemeDialog by remember { mutableStateOf(false) }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentMode = themeMode,
            currentPreset = themePreset,
            customPrimaryColorLong = customPrimaryColorLong,
            customAccentColorLong = customAccentColorLong,
            onSelectMode = { mode -> onSetThemeMode(mode) },
            onSelectPreset = { preset -> onSetThemePreset(preset) },
            onOpenCustomStudio = {
                showThemeDialog = false
                onOpenCustomStudio()
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    TopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = when (currentTab) {
                        NavigationTab.PRAYER_TIMES -> "رفيق المسلم • مواقيت الصلاة"
                        NavigationTab.QURAN -> "رفيق المسلم • المصحف الشريف"
                        NavigationTab.ADHKAR -> "حصن المسلم والأذكار"
                        NavigationTab.TASBIH -> "المسبحة الإلكترونية"
                        NavigationTab.SETTINGS -> "الإعدادات والتنبيهات"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        actions = {
            // Location Badge Chip: only shown on Prayer Times screen, and fully interactive!
            if (currentTab == NavigationTab.PRAYER_TIMES) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClickLabel = "تغيير المدينة") { onOpenCityDialog() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = "تغيير المدينة",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = cityName.take(12),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = { showThemeDialog = true },
                modifier = Modifier.testTag("btn_theme_toggle")
            ) {
                Icon(
                    imageVector = when (themeMode) {
                        AppThemeMode.SYSTEM -> Icons.Filled.SettingsBrightness
                        AppThemeMode.LIGHT -> Icons.Filled.LightMode
                        AppThemeMode.DARK -> Icons.Filled.DarkMode
                    },
                    contentDescription = "التحكم في المظهر والسمت اللوني",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        )
    )
}

@Composable
fun CitySelectionDialog(
    currentCityName: String,
    onSelectCity: (com.example.service.CityPreset) -> Unit,
    onGpsClick: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "تحديد موقع ومواقيت الصلاة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // GPS button
                OutlinedButton(
                    onClick = onGpsClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "تحديد الموقع تلقائياً عبر GPS",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                Text(
                    text = "أو اختر من المدن الشائعة:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(com.example.service.PrayerTimesCalculator.POPULAR_CITIES) { city ->
                        val isSelected = city.nameAr == currentCityName
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                    else Color.Transparent
                                )
                                .clickable { onSelectCity(city) }
                                .padding(vertical = 10.dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = city.nameAr,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )
}

@Composable
fun ThemeSelectionDialog(
    currentMode: AppThemeMode,
    currentPreset: com.example.ui.theme.AppThemePreset,
    customPrimaryColorLong: Long,
    customAccentColorLong: Long,
    onSelectMode: (AppThemeMode) -> Unit,
    onSelectPreset: (com.example.ui.theme.AppThemePreset) -> Unit,
    onOpenCustomStudio: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "مظهر وسمت التطبيق",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "وضع الإضاءة:",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val isSelected = mode == currentMode
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectMode(mode) },
                            label = {
                                Text(
                                    text = when (mode) {
                                        AppThemeMode.SYSTEM -> "تلقائي"
                                        AppThemeMode.LIGHT -> "نهاري"
                                        AppThemeMode.DARK -> "ليلي"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                Text(
                    text = "السمت والنمط اللوني:",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                com.example.ui.theme.AppThemePreset.entries.forEach { preset ->
                    val isSelected = preset == currentPreset
                    val isCustom = preset == com.example.ui.theme.AppThemePreset.CUSTOM
                    val previewBg = if (isCustom) Color(customPrimaryColorLong) else preset.previewColor
                    val previewBorder = if (isCustom) Color(customAccentColorLong) else preset.accentColor

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else Color.Transparent,
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectPreset(preset)
                                if (isCustom) {
                                    onOpenCustomStudio()
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(previewBg)
                                    .border(1.5.dp, previewBorder, androidx.compose.foundation.shape.CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCustom) {
                                    Icon(
                                        imageVector = Icons.Filled.ColorLens,
                                        contentDescription = null,
                                        tint = Color(customAccentColorLong),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.titleAr,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                                Text(
                                    text = preset.subtitleAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            if (isCustom) {
                                FilledTonalButton(
                                    onClick = {
                                        onSelectPreset(preset)
                                        onOpenCustomStudio()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("تخصيص", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            } else {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { onSelectPreset(preset) }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("تم الاعتماد")
            }
        }
    )
}

@Composable
fun RafiqBottomNavigation(
    currentTab: NavigationTab,
    onTabSelected: (NavigationTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
            ),
            shadowElevation = 10.dp,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("bottom_nav_bar")
        ) {
            val navItemColors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.secondary,
                selectedTextColor = MaterialTheme.colorScheme.secondary,
                indicatorColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
            NavigationBar(
                containerColor = Color.Transparent,
                modifier = Modifier.height(68.dp)
            ) {
                NavigationBarItem(
                    selected = currentTab == NavigationTab.PRAYER_TIMES,
                    onClick = { onTabSelected(NavigationTab.PRAYER_TIMES) },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == NavigationTab.PRAYER_TIMES) Icons.Filled.AccessTime else Icons.Outlined.AccessTime,
                            contentDescription = "المواقيت"
                        )
                    },
                    label = { Text("المواقيت", style = MaterialTheme.typography.labelSmall) },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_prayer_times")
                )

                NavigationBarItem(
                    selected = currentTab == NavigationTab.QURAN,
                    onClick = { onTabSelected(NavigationTab.QURAN) },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == NavigationTab.QURAN) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = "المصحف"
                        )
                    },
                    label = { Text("المصحف", style = MaterialTheme.typography.labelSmall) },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_quran")
                )

                NavigationBarItem(
                    selected = currentTab == NavigationTab.ADHKAR,
                    onClick = { onTabSelected(NavigationTab.ADHKAR) },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == NavigationTab.ADHKAR) Icons.Filled.AutoStories else Icons.Outlined.AutoStories,
                            contentDescription = "الأذكار"
                        )
                    },
                    label = { Text("الأذكار", style = MaterialTheme.typography.labelSmall) },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_adhkar")
                )

                NavigationBarItem(
                    selected = currentTab == NavigationTab.TASBIH,
                    onClick = { onTabSelected(NavigationTab.TASBIH) },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == NavigationTab.TASBIH) Icons.Filled.RadioButtonChecked else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = "المسبحة"
                        )
                    },
                    label = { Text("المسبحة", style = MaterialTheme.typography.labelSmall) },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_tasbih")
                )

                NavigationBarItem(
                    selected = currentTab == NavigationTab.SETTINGS,
                    onClick = { onTabSelected(NavigationTab.SETTINGS) },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == NavigationTab.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                            contentDescription = "الإعدادات"
                        )
                    },
                    label = { Text("الإعدادات", style = MaterialTheme.typography.labelSmall) },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_settings")
                )
            }
        }
    }
}

