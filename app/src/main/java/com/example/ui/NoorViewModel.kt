package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.NoorApplication
import com.example.data.model.DhikrEntity
import com.example.data.model.PrayerSettingsEntity
import com.example.data.repository.DhikrRepository
import com.example.notifications.SmartNotificationManager
import com.example.security.SecurityManager
import com.example.service.CalculationMethod
import com.example.service.HijriCalendarHelper
import com.example.service.HijriDate
import com.example.service.PrayerTimes
import com.example.service.PrayerTimesCalculator
import com.example.service.QiblaCalculator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import android.location.Geocoder
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale
import java.util.Calendar

data class NoorUiState(
    val currentTab: NavigationTab = NavigationTab.PRAYER_TIMES,
    val selectedDhikrCategory: String = "ALL", // "MORNING", "EVENING", "AFTER_PRAYER", "TASBIH", "FAVORITE"
    val adhkarList: List<DhikrEntity> = emptyList(),
    val activeDhikrIndex: Int = 0,
    val prayerTimes: PrayerTimes? = null,
    val hijriDate: HijriDate? = null,
    val qiblaAngle: Double = 0.0,
    val cityName: String = "مكة المكرمة",
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val calculationMethod: CalculationMethod = CalculationMethod.UMM_AL_QURA,
    val hijriAdjustment: Int = 0,
    val settings: PrayerSettingsEntity = PrayerSettingsEntity(),
    // Electronic Tasbih
    val tasbihCount: Int = 0,
    val tasbihTarget: Int = 33,
    val tasbihPhrase: String = "سُبْحَانَ اللَّهِ",
    val totalTasbihCount: Int = 0,
    // Accessibility & Sound
    val isVibrationEnabled: Boolean = true,
    val fontScale: Float = 1.0f,
    // Theme Mode: SYSTEM, LIGHT, DARK
    val themeMode: com.example.ui.theme.AppThemeMode = com.example.ui.theme.AppThemeMode.SYSTEM,
    // Security & OWASP
    val isPinLocked: Boolean = false,
    val rateLimitRemaining: Int = 5,
    val rateLimitSecondsUntilUnlock: Long = 0L,
    val statusMessage: String? = null,
    val owaspAuditList: List<SecurityManager.OwaspAuditItem> = emptyList(),
    val sanitizerTestInput: String = "<script>alert('xss')</script> SELECT * FROM users; --",
    val sanitizerTestOutput: String = ""
)

enum class NavigationTab(val titleAr: String) {
    PRAYER_TIMES("المواقيت والتقويم"),
    QURAN("القرآن والمصحف"),
    ADHKAR("حصن المسلم"),
    TASBIH("المسبحة الذكية"),
    SETTINGS("الإعدادات")
}

class NoorViewModel(
    application: Application,
    private val repository: DhikrRepository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(NoorUiState())
    val uiState: StateFlow<NoorUiState> = _uiState.asStateFlow()

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val themePrefs = application.getSharedPreferences("noor_theme_prefs", Context.MODE_PRIVATE)

    init {
        // Load saved theme mode
        val savedThemeModeName = themePrefs.getString("app_theme_mode", com.example.ui.theme.AppThemeMode.SYSTEM.name)
        val initialThemeMode = try {
            com.example.ui.theme.AppThemeMode.valueOf(savedThemeModeName ?: com.example.ui.theme.AppThemeMode.SYSTEM.name)
        } catch (_: Exception) {
            com.example.ui.theme.AppThemeMode.SYSTEM
        }
        _uiState.update { it.copy(themeMode = initialThemeMode) }

        // Load initial OWASP status
        val owaspList = SecurityManager.getOwaspSecurityStatus()
        val sanitized = SecurityManager.sanitizeInput(_uiState.value.sanitizerTestInput)
        _uiState.update {
            it.copy(
                owaspAuditList = owaspList,
                sanitizerTestOutput = sanitized
            )
        }

        // Observe Settings
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                if (settings != null) {
                    val method = CalculationMethod.fromId(settings.calculationMethod)
                    _uiState.update { current ->
                        current.copy(
                            settings = settings,
                            cityName = settings.cityName,
                            latitude = settings.latitude,
                            longitude = settings.longitude,
                            calculationMethod = method,
                            hijriAdjustment = settings.hijriAdjustment
                        )
                    }
                    refreshPrayerTimesAndHijri()
                }
            }
        }

        // Observe Adhkar
        viewModelScope.launch {
            repository.allAdhkar.collect { list ->
                _uiState.update { it.copy(adhkarList = list) }
            }
        }

        // Real-time countdown clock (updates remaining prayer seconds every second)
        viewModelScope.launch {
            while (isActive) {
                refreshPrayerTimesAndHijri()
                delay(1000L)
            }
        }
    }

    fun setTab(tab: NavigationTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun setDhikrCategory(category: String) {
        _uiState.update { it.copy(selectedDhikrCategory = category) }
    }

    fun refreshPrayerTimesAndHijri() {
        val current = _uiState.value
        val cal = Calendar.getInstance()
        val prayers = PrayerTimesCalculator.calculate(
            latitude = current.latitude,
            longitude = current.longitude,
            date = cal,
            method = current.calculationMethod
        )
        val hijri = HijriCalendarHelper.getHijriDate(cal, current.hijriAdjustment)
        val qibla = QiblaCalculator.calculateQiblaAngle(current.latitude, current.longitude)

        _uiState.update {
            it.copy(
                prayerTimes = prayers,
                hijriDate = hijri,
                qiblaAngle = qibla
            )
        }
    }

    fun selectCity(city: com.example.service.CityPreset) {
        val locPrefs = getApplication<Application>().getSharedPreferences(PrayerTimesViewModel.PREFS_LOCATION, Context.MODE_PRIVATE)
        locPrefs.edit()
            .putFloat(PrayerTimesViewModel.KEY_LAT, city.latitude.toFloat())
            .putFloat(PrayerTimesViewModel.KEY_LNG, city.longitude.toFloat())
            .putString(PrayerTimesViewModel.KEY_LOCATION_NAME, city.nameAr)
            .putBoolean(PrayerTimesViewModel.KEY_IS_GPS, false)
            .putString(PrayerTimesViewModel.KEY_METHOD, city.defaultMethod.name)
            .apply()

        viewModelScope.launch {
            repository.updateLocation(city.nameAr, city.latitude, city.longitude)
            repository.updateCalculationMethod(city.defaultMethod.idName)
            _uiState.update {
                it.copy(
                    cityName = city.nameAr,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    calculationMethod = city.defaultMethod
                )
            }
            refreshPrayerTimesAndHijri()
            showStatus("تم ضبط الموقع على: ${city.nameAr}")
        }
    }

    fun fetchPrayerTimesByGps(context: Context) {
        val fusedClient: FusedLocationProviderClient =
            LocationServices.getFusedLocationProviderClient(context)
        val cancellationSource = CancellationTokenSource()
        try {
            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationSource.token)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        val lat = location.latitude
                        val lng = location.longitude
                        var resolvedName = "موقعي الحالي"
                        try {
                            val geocoder = Geocoder(context, Locale("ar"))
                            @Suppress("DEPRECATION")
                            val addresses = geocoder.getFromLocation(lat, lng, 1)
                            if (!addresses.isNullOrEmpty()) {
                                val address = addresses[0]
                                val city = address.locality ?: address.subAdminArea ?: address.adminArea
                                val country = address.countryName
                                resolvedName = listOfNotNull(city, country).joinToString("، ")
                            }
                        } catch (_: Exception) {}

                        val locPrefs = getApplication<Application>().getSharedPreferences(PrayerTimesViewModel.PREFS_LOCATION, Context.MODE_PRIVATE)
                        locPrefs.edit()
                            .putFloat(PrayerTimesViewModel.KEY_LAT, lat.toFloat())
                            .putFloat(PrayerTimesViewModel.KEY_LNG, lng.toFloat())
                            .putString(PrayerTimesViewModel.KEY_LOCATION_NAME, resolvedName)
                            .putBoolean(PrayerTimesViewModel.KEY_IS_GPS, true)
                            .apply()

                        viewModelScope.launch {
                            repository.updateLocation(resolvedName, lat, lng)
                            _uiState.update {
                                it.copy(cityName = resolvedName, latitude = lat, longitude = lng)
                            }
                            refreshPrayerTimesAndHijri()
                            showStatus("تم تحديث الموقع بنجاح: $resolvedName")
                        }
                    }
                }
        } catch (_: SecurityException) {
            showStatus("يرجى منح إذن الوصول للموقع الجغرافي")
        } catch (e: Exception) {
            showStatus("تعذر جلب الموقع الجغرافي")
        }
    }

    fun setCalculationMethod(method: CalculationMethod) {
        val locPrefs = getApplication<Application>().getSharedPreferences(PrayerTimesViewModel.PREFS_LOCATION, Context.MODE_PRIVATE)
        locPrefs.edit().putString(PrayerTimesViewModel.KEY_METHOD, method.name).apply()

        viewModelScope.launch {
            repository.updateCalculationMethod(method.idName)
            _uiState.update { it.copy(calculationMethod = method) }
            refreshPrayerTimesAndHijri()
            showStatus("تم اعتماد طريقة الحساب: ${method.titleAr}")
        }
    }

    fun adjustHijri(delta: Int) {
        val currentAdjustment = _uiState.value.hijriAdjustment
        val newAdjustment = (currentAdjustment + delta).coerceIn(-3, 3)
        viewModelScope.launch {
            repository.updateHijriAdjustment(newAdjustment)
            _uiState.update { it.copy(hijriAdjustment = newAdjustment) }
            refreshPrayerTimesAndHijri()
            showStatus("تم تعديل التقويم الهجري بمقدار $newAdjustment يوم")
        }
    }

    fun incrementDhikr(dhikr: DhikrEntity) {
        viewModelScope.launch {
            repository.incrementDhikrCount(dhikr.id, dhikr.currentCount, dhikr.targetCount)
            triggerHapticFeedback(isCompletion = dhikr.currentCount + 1 >= dhikr.targetCount)
        }
    }

    fun resetDhikr(id: Int) {
        viewModelScope.launch {
            repository.resetDhikr(id)
        }
    }

    fun resetCategory(category: String) {
        viewModelScope.launch {
            repository.resetCategory(category)
            showStatus("تم تصفير عداد الأذكار")
        }
    }

    fun renewAdhkarLibrary() {
        viewModelScope.launch {
            repository.renewAllAdhkarFromBook()
            showStatus("تم تجديد مكتبة حصن المسلم كاملة (132 باباً)")
        }
    }

    fun toggleFavorite(dhikr: DhikrEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(dhikr.id, dhikr.isFavorite)
        }
    }

    // --- Electronic Tasbih ---
    fun clickTasbih() {
        val current = _uiState.value
        val nextCount = current.tasbihCount + 1
        val isTargetReached = nextCount >= current.tasbihTarget

        triggerHapticFeedback(isCompletion = isTargetReached)

        _uiState.update {
            it.copy(
                tasbihCount = if (isTargetReached) 0 else nextCount,
                totalTasbihCount = it.totalTasbihCount + 1
            )
        }
    }

    fun resetTasbih() {
        _uiState.update { it.copy(tasbihCount = 0) }
    }

    fun setTasbihTarget(target: Int) {
        _uiState.update { it.copy(tasbihTarget = target, tasbihCount = 0) }
    }

    fun setTasbihPhrase(phrase: String) {
        _uiState.update { it.copy(tasbihPhrase = phrase, tasbihCount = 0) }
    }

    // --- Settings & Notifications ---
    fun togglePrayerAlert(prayerKey: String, isEnabled: Boolean) {
        val currentSettings = _uiState.value.settings
        val updated = when (prayerKey) {
            "FAJR" -> currentSettings.copy(fajrAlert = isEnabled)
            "SUNRISE" -> currentSettings.copy(sunriseAlert = isEnabled)
            "DHUHR" -> currentSettings.copy(dhuhrAlert = isEnabled)
            "ASR" -> currentSettings.copy(asrAlert = isEnabled)
            "MAGHRIB" -> currentSettings.copy(maghribAlert = isEnabled)
            "ISHA" -> currentSettings.copy(ishaAlert = isEnabled)
            "MORNING_ADHKAR" -> currentSettings.copy(morningAdhkarAlert = isEnabled)
            "EVENING_ADHKAR" -> currentSettings.copy(eveningAdhkarAlert = isEnabled)
            else -> currentSettings
        }
        viewModelScope.launch {
            repository.updateSettings(updated)
            _uiState.update { it.copy(settings = updated) }
        }
    }

    fun sendTestNotification(isPrayer: Boolean) {
        val context = getApplication<Application>()
        if (isPrayer) {
            val prayer = _uiState.value.prayerTimes?.nextPrayerName ?: "الظهر"
            SmartNotificationManager.sendTestNotification(
                context = context,
                title = "حان الآن موعد أذان $prayer",
                body = "حي على الصلاة.. حي على الفلاح (تجربة نظام التنبيهات الذكي)",
                isPrayer = true
            )
        } else {
            SmartNotificationManager.sendTestNotification(
                context = context,
                title = "تذكير بأذكار الصباح والمساء",
                body = "ألا بذكر الله تطمئن القلوب.. حصّن نفسك الآن بأذكار اليوم المباركة",
                isPrayer = false
            )
        }
        showStatus("تم إرسال إشعار تجريبي فوري بنجاح")
    }

    // --- OWASP & Security Demonstration ---
    fun testSanitizer(rawInput: String) {
        // Enforce anti-brute force check
        val rateLimit = SecurityManager.checkRateLimit("sanitizer_test")
        if (!rateLimit.isAllowed) {
            _uiState.update {
                it.copy(
                    rateLimitRemaining = 0,
                    rateLimitSecondsUntilUnlock = rateLimit.secondsUntilUnlock,
                    statusMessage = "تم قفل العملية مؤقتاً لحمايتك من هجمات التخمين (Brute-Force). انتظر ${rateLimit.secondsUntilUnlock} ثانية."
                )
            }
            return
        }

        val sanitized = SecurityManager.sanitizeInput(rawInput)
        val attempt = SecurityManager.recordFailedAttempt("sanitizer_test")

        _uiState.update {
            it.copy(
                sanitizerTestInput = rawInput,
                sanitizerTestOutput = sanitized,
                rateLimitRemaining = attempt.remainingAttempts,
                rateLimitSecondsUntilUnlock = attempt.secondsUntilUnlock,
                statusMessage = "تم تنظيف المدخل وإزالة وسوم XSS و SQLi بنجاح"
            )
        }
    }

    fun resetRateLimiter() {
        SecurityManager.resetAttempts("sanitizer_test")
        _uiState.update {
            it.copy(
                rateLimitRemaining = 5,
                rateLimitSecondsUntilUnlock = 0L,
                statusMessage = "تمت إعادة تعيين محاولات الأمان"
            )
        }
    }

    fun toggleVibration() {
        _uiState.update { it.copy(isVibrationEnabled = !it.isVibrationEnabled) }
    }

    fun cycleFontScale() {
        val nextScale = when (_uiState.value.fontScale) {
            1.0f -> 1.2f
            1.2f -> 1.4f
            else -> 1.0f
        }
        _uiState.update { it.copy(fontScale = nextScale) }
    }

    private fun triggerHapticFeedback(isCompletion: Boolean = false) {
        if (!_uiState.value.isVibrationEnabled || vibrator == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (isCompletion) {
                    VibrationEffect.createWaveform(longArrayOf(0, 80, 50, 100), -1)
                } else {
                    VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (isCompletion) 150L else 30L)
            }
        } catch (_: Exception) {
            // Safe fallback
        }
    }

    private fun showStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
        viewModelScope.launch {
            delay(3000L)
            _uiState.update { if (it.statusMessage == message) it.copy(statusMessage = null) else it }
        }
    }

    /**
     * Updates the app theme mode and persists it to SharedPreferences.
     */
    fun setThemeMode(mode: com.example.ui.theme.AppThemeMode) {
        themePrefs.edit().putString("app_theme_mode", mode.name).apply()
        _uiState.update { it.copy(themeMode = mode) }
    }

    /**
     * Cycles through SYSTEM -> LIGHT -> DARK -> SYSTEM.
     */
    fun cycleThemeMode() {
        val nextMode = when (_uiState.value.themeMode) {
            com.example.ui.theme.AppThemeMode.SYSTEM -> com.example.ui.theme.AppThemeMode.LIGHT
            com.example.ui.theme.AppThemeMode.LIGHT -> com.example.ui.theme.AppThemeMode.DARK
            com.example.ui.theme.AppThemeMode.DARK -> com.example.ui.theme.AppThemeMode.SYSTEM
        }
        setThemeMode(nextMode)
    }

    companion object {
        fun provideFactory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val app = application as NoorApplication
                    return NoorViewModel(app, app.repository) as T
                }
            }
    }
}
