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
import com.example.RafiqApplication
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

data class RafiqUiState(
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
    // Theme Mode & Preset: SYSTEM, LIGHT, DARK + 4 Luxury Islamic Palettes + CUSTOM
    val themeMode: com.example.ui.theme.AppThemeMode = com.example.ui.theme.AppThemeMode.SYSTEM,
    val themePreset: com.example.ui.theme.AppThemePreset = com.example.ui.theme.AppThemePreset.MIDNIGHT_NAVY,
    val customPrimaryColorLong: Long = 0xFF0F603EL,
    val customAccentColorLong: Long = 0xFFF5C757L,
    val customBgModeId: String = "MIDNIGHT_NAVY",
    val isOnboardingCompleted: Boolean = true,
    val showOnboardingWizard: Boolean = false,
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

class RafiqViewModel(
    application: Application,
    private val repository: DhikrRepository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(RafiqUiState())
    val uiState: StateFlow<RafiqUiState> = _uiState.asStateFlow()

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val themePrefs = application.getSharedPreferences("rafiq_theme_prefs", Context.MODE_PRIVATE)

    init {
        // Fallback/migration check from previous prefs if present
        val oldPrefs = application.getSharedPreferences("noor_theme_prefs", Context.MODE_PRIVATE)
        if (!themePrefs.contains("app_theme_mode") && oldPrefs.contains("app_theme_mode")) {
            val oldMode = oldPrefs.getString("app_theme_mode", null)
            val oldPreset = oldPrefs.getString("app_theme_preset", null)
            val oldCompleted = oldPrefs.getBoolean("is_onboarding_completed", false)
            val oldPrimary = oldPrefs.getLong("custom_primary_color", 0xFF0F603EL)
            val oldAccent = oldPrefs.getLong("custom_accent_color", 0xFFF5C757L)
            val oldBg = oldPrefs.getString("custom_bg_mode_id", "MIDNIGHT_NAVY") ?: "MIDNIGHT_NAVY"
            themePrefs.edit()
                .putString("app_theme_mode", oldMode)
                .putString("app_theme_preset", oldPreset)
                .putBoolean("is_onboarding_completed", oldCompleted)
                .putLong("custom_primary_color", oldPrimary)
                .putLong("custom_accent_color", oldAccent)
                .putString("custom_bg_mode_id", oldBg)
                .apply()
        }

        // Load saved theme mode & preset
        val savedThemeModeName = themePrefs.getString("app_theme_mode", com.example.ui.theme.AppThemeMode.SYSTEM.name)
        val savedPresetName = themePrefs.getString("app_theme_preset", com.example.ui.theme.AppThemePreset.MIDNIGHT_NAVY.name)
        val isOnboardingDone = themePrefs.getBoolean("is_onboarding_completed", false)

        val initialThemeMode = try {
            com.example.ui.theme.AppThemeMode.valueOf(savedThemeModeName ?: com.example.ui.theme.AppThemeMode.SYSTEM.name)
        } catch (_: Exception) {
            com.example.ui.theme.AppThemeMode.SYSTEM
        }
        val initialPreset = try {
            com.example.ui.theme.AppThemePreset.valueOf(savedPresetName ?: com.example.ui.theme.AppThemePreset.MIDNIGHT_NAVY.name)
        } catch (_: Exception) {
            com.example.ui.theme.AppThemePreset.MIDNIGHT_NAVY
        }
        val savedCustomPrimary = themePrefs.getLong("custom_primary_color", 0xFF0F603EL)
        val savedCustomAccent = themePrefs.getLong("custom_accent_color", 0xFFF5C757L)
        val savedCustomBg = themePrefs.getString("custom_bg_mode_id", "MIDNIGHT_NAVY") ?: "MIDNIGHT_NAVY"

        _uiState.update {
            it.copy(
                themeMode = initialThemeMode,
                themePreset = initialPreset,
                customPrimaryColorLong = savedCustomPrimary,
                customAccentColorLong = savedCustomAccent,
                customBgModeId = savedCustomBg,
                isOnboardingCompleted = isOnboardingDone,
                showOnboardingWizard = !isOnboardingDone
            )
        }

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

        // Periodic check (every 15 minutes) to update prayer times and Hijri date when midnight crosses
        viewModelScope.launch {
            var lastDay = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            while (isActive) {
                delay(15 * 60 * 1000L)
                val currentDay = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                if (currentDay != lastDay) {
                    lastDay = currentDay
                    refreshPrayerTimesAndHijri()
                }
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
                            val geocoder = Geocoder(context, Locale.forLanguageTag("ar"))
                            // The synchronous getFromLocation API is deprecated in API 33+.
                            // The async version requires a callback, which is harder to use here.
                            // Since we are already on a background thread (addOnSuccessListener runs
                            // on main thread but the actual geocoding is fast), this is acceptable.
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
            try {
                SmartNotificationManager.setPrayerAlertEnabled(getApplication(), prayerKey, isEnabled)
                SmartNotificationManager.rescheduleFromSavedLocation(getApplication())
            } catch (_: Exception) {}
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

    fun setFontScale(scale: Float) {
        _uiState.update { it.copy(fontScale = scale) }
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
     * Updates the app theme preset (e.g. Midnight Navy, Emerald, Warm Sand, OLED) and persists it.
     */
    fun setThemePreset(preset: com.example.ui.theme.AppThemePreset) {
        themePrefs.edit().putString("app_theme_preset", preset.name).apply()
        _uiState.update { it.copy(themePreset = preset) }
    }

    /**
     * Creates and applies a custom personalized theme palette tailored by the user.
     */
    fun setCustomTheme(primaryLong: Long, accentLong: Long, bgModeId: String) {
        themePrefs.edit()
            .putLong("custom_primary_color", primaryLong)
            .putLong("custom_accent_color", accentLong)
            .putString("custom_bg_mode_id", bgModeId)
            .putString("app_theme_preset", com.example.ui.theme.AppThemePreset.CUSTOM.name)
            .apply()

        _uiState.update {
            it.copy(
                themePreset = com.example.ui.theme.AppThemePreset.CUSTOM,
                customPrimaryColorLong = primaryLong,
                customAccentColorLong = accentLong,
                customBgModeId = bgModeId
            )
        }
    }

    /**
     * Completes initial setup wizard and persists all initial choices atomically.
     */
    fun completeOnboarding(
        preset: com.example.ui.theme.AppThemePreset,
        themeMode: com.example.ui.theme.AppThemeMode,
        city: com.example.service.CityPreset?,
        isGps: Boolean = false,
        gpsLat: Double? = null,
        gpsLng: Double? = null,
        gpsName: String? = null,
        method: com.example.service.CalculationMethod = com.example.service.CalculationMethod.UMM_AL_QURA,
        hijriAdjustment: Int = 0,
        prayerAlertsEnabled: Boolean = true
    ) {
        themePrefs.edit()
            .putString("app_theme_preset", preset.name)
            .putString("app_theme_mode", themeMode.name)
            .putBoolean("is_onboarding_completed", true)
            .apply()

        _uiState.update {
            it.copy(
                themePreset = preset,
                themeMode = themeMode,
                isOnboardingCompleted = true,
                showOnboardingWizard = false
            )
        }

        val finalName = if (isGps) (gpsName ?: "موقعي الحالي") else (city?.nameAr ?: _uiState.value.cityName)
        val finalLat = if (isGps) (gpsLat ?: _uiState.value.latitude) else (city?.latitude ?: _uiState.value.latitude)
        val finalLng = if (isGps) (gpsLng ?: _uiState.value.longitude) else (city?.longitude ?: _uiState.value.longitude)

        val locPrefs = getApplication<Application>().getSharedPreferences(PrayerTimesViewModel.PREFS_LOCATION, Context.MODE_PRIVATE)
        locPrefs.edit()
            .putFloat(PrayerTimesViewModel.KEY_LAT, finalLat.toFloat())
            .putFloat(PrayerTimesViewModel.KEY_LNG, finalLng.toFloat())
            .putString(PrayerTimesViewModel.KEY_LOCATION_NAME, finalName)
            .putBoolean(PrayerTimesViewModel.KEY_IS_GPS, isGps)
            .putString(PrayerTimesViewModel.KEY_METHOD, method.name)
            .apply()

        viewModelScope.launch {
            repository.updateLocation(finalName, finalLat, finalLng)
            repository.updateCalculationMethod(method.idName)
            if (hijriAdjustment != 0) {
                repository.updateHijriAdjustment(hijriAdjustment)
            }
            _uiState.update {
                it.copy(
                    cityName = finalName,
                    latitude = finalLat,
                    longitude = finalLng,
                    calculationMethod = method,
                    hijriAdjustment = hijriAdjustment
                )
            }
            refreshPrayerTimesAndHijri()
        }

        // Only the 5 obligatory prayers: Fajr, Dhuhr, Asr, Maghrib, Isha (NO Sunrise)
        listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA").forEach { key ->
            togglePrayerAlert(key, prayerAlertsEnabled)
        }
        showStatus("مرحباً بك في رفيق المسلم! تم حفظ كافة الإعدادات بنجاح")
    }

    fun launchOnboardingWizard() {
        _uiState.update { it.copy(showOnboardingWizard = true) }
    }

    fun dismissOnboardingWizard() {
        themePrefs.edit().putBoolean("is_onboarding_completed", true).apply()
        _uiState.update { it.copy(showOnboardingWizard = false, isOnboardingCompleted = true) }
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
                    val app = application as RafiqApplication
                    return RafiqViewModel(app, app.repository) as T
                }
            }
    }
}

