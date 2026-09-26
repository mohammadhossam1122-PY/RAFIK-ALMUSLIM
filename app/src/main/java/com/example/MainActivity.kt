package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.NavigationTab
import com.example.ui.NoorViewModel
import com.example.ui.PrayerTimesViewModel
import com.example.ui.QuranViewModel
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasbihScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.NoorTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: NoorViewModel by viewModels {
        NoorViewModel.provideFactory(application)
    }

    private val quranViewModel: QuranViewModel by viewModels {
        QuranViewModel.provideFactory(application)
    }

    private val prayerTimesViewModel: PrayerTimesViewModel by viewModels {
        PrayerTimesViewModel.provideFactory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val quranUiState by quranViewModel.uiState.collectAsStateWithLifecycle()

            NoorTheme(themeMode = uiState.themeMode) {
                val snackbarHostState = remember { SnackbarHostState() }
                val isQuranReaderOpen = uiState.currentTab == NavigationTab.QURAN && quranUiState.isFullscreenReading
                val coroutineScope = rememberCoroutineScope()

                val tabs = remember { NavigationTab.entries }
                val pagerState = rememberPagerState(
                    initialPage = tabs.indexOf(uiState.currentTab).coerceAtLeast(0),
                    pageCount = { tabs.size }
                )

                // Sync pager to ViewModel state changes (e.g. if tab is selected programmatically)
                LaunchedEffect(uiState.currentTab) {
                    val targetPage = tabs.indexOf(uiState.currentTab)
                    if (targetPage >= 0 && targetPage != pagerState.currentPage) {
                        pagerState.animateScrollToPage(targetPage)
                    }
                }

                // Sync ViewModel state to pager page changes (when user swipes)
                LaunchedEffect(pagerState.currentPage) {
                    val currentTab = tabs.getOrNull(pagerState.currentPage)
                    if (currentTab != null && currentTab != uiState.currentTab) {
                        viewModel.setTab(currentTab)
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

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        if (!isQuranReaderOpen) {
                            NoorTopBar(
                                currentTab = uiState.currentTab,
                                themeMode = uiState.themeMode,
                                onSetThemeMode = { viewModel.setThemeMode(it) }
                            )
                        }
                    },
                    bottomBar = {
                        if (!isQuranReaderOpen) {
                            NoorBottomNavigation(
                                currentTab = uiState.currentTab,
                                onTabSelected = { tab ->
                                    val index = tabs.indexOf(tab)
                                    if (index >= 0) {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(index)
                                        }
                                    }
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
                    // HorizontalPager allows swiping smoothly between tabs!
                    // When Quran Reader (Mushaf) is active inside QuranScreen, swipe is disabled on top-level
                    // to avoid gesture conflicts with the Quran page turner.
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        userScrollEnabled = uiState.currentTab != NavigationTab.QURAN
                    ) { pageIndex ->
                        when (tabs[pageIndex]) {
                            NavigationTab.PRAYER_TIMES -> {
                                PrayerTimesScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    prayerTimesViewModel = prayerTimesViewModel
                                )
                            }
                            NavigationTab.QURAN -> {
                                QuranScreen(quranViewModel = quranViewModel)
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
                                    viewModel = viewModel
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoorTopBar(
    currentTab: NavigationTab,
    themeMode: AppThemeMode,
    onSetThemeMode: (AppThemeMode) -> Unit
) {
    var showThemeDialog by remember { mutableStateOf(false) }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentMode = themeMode,
            onSelectMode = { mode ->
                onSetThemeMode(mode)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    TopAppBar(
        title = {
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
        },
        actions = {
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
                    contentDescription = "التحكم في المظهر (ليلي / نهاري / كالهاتف)",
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
fun ThemeSelectionDialog(
    currentMode: AppThemeMode,
    onSelectMode: (AppThemeMode) -> Unit,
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
                    text = "مظهر التطبيق",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemeMode.entries.forEach { mode ->
                    val isSelected = mode == currentMode
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectMode(mode) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = when (mode) {
                                    AppThemeMode.SYSTEM -> Icons.Filled.SettingsBrightness
                                    AppThemeMode.LIGHT -> Icons.Filled.LightMode
                                    AppThemeMode.DARK -> Icons.Filled.DarkMode
                                },
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.titleAr,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                                Text(
                                    text = mode.subtitleAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectMode(mode) }
                            )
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
fun NoorBottomNavigation(
    currentTab: NavigationTab,
    onTabSelected: (NavigationTab) -> Unit
) {
    NavigationBar(
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("bottom_nav_bar"),
        containerColor = MaterialTheme.colorScheme.surface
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
            modifier = Modifier.testTag("nav_prayer_times")
        )

        NavigationBarItem(
            selected = currentTab == NavigationTab.QURAN,
            onClick = { onTabSelected(NavigationTab.QURAN) },
            icon = {
                Icon(
                    imageVector = if (currentTab == NavigationTab.QURAN) Icons.Filled.MenuBook else Icons.Outlined.MenuBook,
                    contentDescription = "المصحف"
                )
            },
            label = { Text("المصحف", style = MaterialTheme.typography.labelSmall) },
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
            modifier = Modifier.testTag("nav_settings")
        )
    }
}
