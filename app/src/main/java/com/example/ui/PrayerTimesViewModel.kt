package com.example.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import androidx.core.content.ContextCompat
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.PrayerTimesData
import com.example.data.repository.DhikrRepository
import com.example.data.repository.PrayerTimesRepository
import com.example.RafiqApplication
import com.example.notifications.SmartNotificationManager
import com.example.service.CalculationMethod
import com.example.service.CityPreset
import com.example.service.HijriCalendarHelper
import com.example.service.HijriDate
import com.example.service.PrayerTimesCalculator
import com.example.service.QiblaCalculator
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

data class PrayerTimesUiState(
    val isLoading: Boolean = false,
    val isLocationLoading: Boolean = false,
    val prayerTimes: PrayerTimesData? = null,
    val currentCity: CityPreset = PrayerTimesCalculator.POPULAR_CITIES[0],
    val calculationMethod: CalculationMethod = CalculationMethod.UMM_AL_QURA,
    val hijriDate: HijriDate? = null,
    val hijriAdjustment: Int = 0,
    val qiblaAngle: Double = 0.0,
    val isGpsLocation: Boolean = false,
    val gpsLocationName: String? = null,
    val currentLatitude: Double = PrayerTimesCalculator.POPULAR_CITIES[0].latitude,
    val currentLongitude: Double = PrayerTimesCalculator.POPULAR_CITIES[0].longitude,
    val errorMessage: String? = null,
    val eventMessage: String? = null,
    val statusMessage: String = "متصل بمواقيت الصلاة"
)

class PrayerTimesViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: PrayerTimesRepository = PrayerTimesRepository(),
    private val settingsRepository: DhikrRepository = (application as RafiqApplication).repository
) : AndroidViewModel(application) {

    companion object {
        const val PREFS_LOCATION = "rafiq_prayer_location_prefs"
        const val KEY_LAT = "saved_latitude"
        const val KEY_LNG = "saved_longitude"
        const val KEY_LOCATION_NAME = "saved_location_name"
        const val KEY_IS_GPS = "saved_is_gps"
        const val KEY_METHOD = "saved_method"
        private const val KEY_ROOM_MIGRATED = "room_prayer_settings_migrated_v1"

        fun provideFactory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PrayerTimesViewModel(application) as T
                }
            }
    }

    private val _uiState = MutableStateFlow(PrayerTimesUiState())
    val uiState: StateFlow<PrayerTimesUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null

    init {
        val oldPrefs = application.getSharedPreferences("noor_prayer_location_prefs", Context.MODE_PRIVATE)
        val prefs = application.getSharedPreferences(PREFS_LOCATION, Context.MODE_PRIVATE)
        if (oldPrefs.all.isNotEmpty() && prefs.all.isEmpty()) {
            val editor = prefs.edit()
            oldPrefs.all.forEach { (k, v) ->
                when (v) {
                    is Float -> editor.putFloat(k, v)
                    is String -> editor.putString(k, v)
                    is Boolean -> editor.putBoolean(k, v)
                    is Int -> editor.putInt(k, v)
                    is Long -> editor.putLong(k, v)
                }
            }
            editor.apply()
        }
        viewModelScope.launch {
            val roomSettings = settingsRepository.settingsFlow.filterNotNull().first()
            val hasLegacyConfiguration = prefs.contains(KEY_LAT) || prefs.contains(KEY_LNG) ||
                prefs.contains(KEY_LOCATION_NAME) || prefs.contains(KEY_METHOD)
            val settings = if (!prefs.getBoolean(KEY_ROOM_MIGRATED, false) && hasLegacyConfiguration) {
                val storedMethod = prefs.getString(KEY_METHOD, null)
                val legacyMethod = CalculationMethod.entries.firstOrNull {
                    it.name == storedMethod || it.idName == storedMethod
                } ?: CalculationMethod.fromId(roomSettings.calculationMethod)
                roomSettings.copy(
                    cityName = prefs.getString(KEY_LOCATION_NAME, roomSettings.cityName) ?: roomSettings.cityName,
                    latitude = prefs.getFloat(KEY_LAT, roomSettings.latitude.toFloat()).toDouble(),
                    longitude = prefs.getFloat(KEY_LNG, roomSettings.longitude.toFloat()).toDouble(),
                    calculationMethod = legacyMethod.idName
                ).also { migrated ->
                    settingsRepository.updatePrayerConfiguration(
                        cityName = migrated.cityName,
                        latitude = migrated.latitude,
                        longitude = migrated.longitude,
                        calculationMethod = migrated.calculationMethod,
                        hijriAdjustment = migrated.hijriAdjustment
                    )
                }
            } else {
                roomSettings
            }

            prefs.edit().putBoolean(KEY_ROOM_MIGRATED, true).apply()
            applySettingsToUi(settings, prefs.getBoolean(KEY_IS_GPS, false))
            loadPrayerTimes(
                lat = settings.latitude,
                lng = settings.longitude,
                locationName = settings.cityName,
                method = CalculationMethod.fromId(settings.calculationMethod)
            )

            settingsRepository.settingsFlow.filterNotNull().collect { updatedSettings ->
                applySettingsToUi(updatedSettings, prefs.getBoolean(KEY_IS_GPS, false))
            }
        }
        startCountdownTicker()
    }

    private fun applySettingsToUi(
        settings: com.example.data.model.PrayerSettingsEntity,
        isGps: Boolean
    ) {
        val method = CalculationMethod.fromId(settings.calculationMethod)
        val matchingCity = PrayerTimesCalculator.POPULAR_CITIES.firstOrNull { it.nameAr == settings.cityName }
            ?: _uiState.value.currentCity
        _uiState.update { state ->
            state.copy(
                currentCity = matchingCity,
                currentLatitude = settings.latitude,
                currentLongitude = settings.longitude,
                calculationMethod = method,
                hijriAdjustment = settings.hijriAdjustment,
                hijriDate = HijriCalendarHelper.getHijriDate(Calendar.getInstance(), settings.hijriAdjustment),
                qiblaAngle = QiblaCalculator.calculateQiblaAngle(settings.latitude, settings.longitude),
                isGpsLocation = isGps,
                gpsLocationName = if (isGps) settings.cityName else null
            )
        }
    }

    private suspend fun persistPrayerConfiguration(
        cityName: String,
        latitude: Double,
        longitude: Double,
        isGps: Boolean,
        method: CalculationMethod = _uiState.value.calculationMethod,
        hijriAdjustment: Int = _uiState.value.hijriAdjustment
    ) {
        settingsRepository.updatePrayerConfiguration(
            cityName = cityName,
            latitude = latitude,
            longitude = longitude,
            calculationMethod = method.idName,
            hijriAdjustment = hijriAdjustment
        )
        val prefs = getApplication<Application>().getSharedPreferences(PREFS_LOCATION, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_IS_GPS, isGps)
            .putBoolean(KEY_ROOM_MIGRATED, true)
            .apply()
    }

    /**
     * Fetch prayer times based on given latitude and longitude.
     */
    fun loadPrayerTimes(
        lat: Double,
        lng: Double,
        locationName: String,
        method: CalculationMethod = _uiState.value.calculationMethod,
        scheduleNotifications: Boolean = true
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    currentLatitude = lat,
                    currentLongitude = lng,
                    qiblaAngle = QiblaCalculator.calculateQiblaAngle(lat, lng),
                    hijriDate = HijriCalendarHelper.getHijriDate(Calendar.getInstance(), it.hijriAdjustment),
                    errorMessage = null
                )
            }

            val result = repository.getDailyPrayerTimes(
                latitude = lat,
                longitude = lng,
                locationName = locationName,
                method = method
            )

            result.onSuccess { data ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        prayerTimes = data,
                        statusMessage = if (data.isOffline) "وضع عدم الاتصال (حساب محلي)" else "تم تحديث مواقيت الصلاة بنجاح"
                    )
                }
                if (scheduleNotifications) {
                    try {
                        SmartNotificationManager.scheduleAllPrayers(
                            context = getApplication(),
                            fajr = data.fajr,
                            dhuhr = data.dhuhr,
                            asr = data.asr,
                            maghrib = data.maghrib,
                            isha = data.isha
                        )
                    } catch (_: Exception) {}
                }
            }.onFailure { exception ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = exception.localizedMessage ?: "حدث خطأ أثناء جلب مواقيت الصلاة"
                    )
                }
            }
        }
    }

    /**
     * Request user's device location using FusedLocationProviderClient and fetch prayer times.
     */
    fun fetchPrayerTimesByGps(context: Context) {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) {
            _uiState.update {
                it.copy(
                    errorMessage = "يرجى منح إذن الموقع الجغرافي لجلب مواقيت الصلاة لموقعك الحالي بدقة"
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLocationLoading = true, errorMessage = null) }
            try {
                val fusedClient: FusedLocationProviderClient =
                    LocationServices.getFusedLocationProviderClient(context)

                val cancellationSource = CancellationTokenSource()
                fusedClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cancellationSource.token
                ).addOnSuccessListener { location ->
                    if (location != null) {
                        val lat = location.latitude
                        val lng = location.longitude
                        var resolvedName = "موقعي الحالي"

                        try {
                            val geocoder = Geocoder(context, Locale.forLanguageTag("ar"))
                            // Synchronous API deprecated in API 33; acceptable here as it runs on
                            // the GPS success callback thread and the result set is small (maxResults=1).
                            @Suppress("DEPRECATION")
                            val addresses = geocoder.getFromLocation(lat, lng, 1)
                            if (!addresses.isNullOrEmpty()) {
                                val address = addresses[0]
                                val city = address.locality ?: address.subAdminArea ?: address.adminArea
                                val country = address.countryName
                                resolvedName = listOfNotNull(city, country).joinToString("، ")
                            }
                        } catch (_: Exception) {}

                        viewModelScope.launch {
                            persistPrayerConfiguration(resolvedName, lat, lng, true)
                            _uiState.update {
                                it.copy(
                                    isLocationLoading = false,
                                    isGpsLocation = true,
                                    gpsLocationName = resolvedName,
                                    currentLatitude = lat,
                                    currentLongitude = lng,
                                    eventMessage = "تم تحديث الموقع بنجاح: $resolvedName"
                                )
                            }
                            loadPrayerTimes(lat, lng, resolvedName, _uiState.value.calculationMethod)
                        }
                    } else {
                        // Fallback to last known location
                        fusedClient.lastLocation.addOnSuccessListener { lastLoc ->
                            if (lastLoc != null) {
                                val fallbackName = "موقعي الحالي"
                                viewModelScope.launch {
                                    persistPrayerConfiguration(fallbackName, lastLoc.latitude, lastLoc.longitude, true)
                                    _uiState.update {
                                        it.copy(
                                            isLocationLoading = false,
                                            isGpsLocation = true,
                                            gpsLocationName = fallbackName,
                                            currentLatitude = lastLoc.latitude,
                                            currentLongitude = lastLoc.longitude,
                                            eventMessage = "تم تحديث الموقع بنجاح: $fallbackName"
                                        )
                                    }
                                    loadPrayerTimes(lastLoc.latitude, lastLoc.longitude, fallbackName, _uiState.value.calculationMethod)
                                }
                            } else {
                                _uiState.update {
                                    it.copy(
                                        isLocationLoading = false,
                                        errorMessage = "تعذر تحديد الموقع الجغرافي، يرجى التأكد من تفعيل الـ GPS"
                                    )
                                }
                            }
                        }.addOnFailureListener {
                            _uiState.update { state ->
                                state.copy(
                                    isLocationLoading = false,
                                    errorMessage = "تعذر الحصول على الموقع الجغرافي"
                                )
                            }
                        }
                    }
                }.addOnFailureListener { e ->
                    _uiState.update {
                        it.copy(
                            isLocationLoading = false,
                            errorMessage = e.localizedMessage ?: "تعذر جلب إحداثيات الموقع"
                        )
                    }
                }
            } catch (e: SecurityException) {
                _uiState.update {
                    it.copy(
                        isLocationLoading = false,
                        errorMessage = "إذن الموقع غير متوفر"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLocationLoading = false,
                        errorMessage = e.localizedMessage ?: "حدث خطأ أثناء تحديد الموقع"
                    )
                }
            }
        }
    }

    /**
     * User selects a predefined city.
     */
    fun selectCity(city: CityPreset) {
        viewModelScope.launch {
            persistPrayerConfiguration(city.nameAr, city.latitude, city.longitude, false, city.defaultMethod)
            _uiState.update {
                it.copy(
                    currentCity = city,
                    isGpsLocation = false,
                    gpsLocationName = null,
                    calculationMethod = city.defaultMethod,
                    currentLatitude = city.latitude,
                    currentLongitude = city.longitude,
                    eventMessage = "تم ضبط الموقع على: ${city.nameAr}"
                )
            }
            loadPrayerTimes(city.latitude, city.longitude, city.nameAr, city.defaultMethod)
        }
    }

    /**
     * Change calculation method and refresh prayer times.
     */
    fun setCalculationMethod(method: CalculationMethod) {
        viewModelScope.launch {
            val state = _uiState.value
            val locationName = if (state.isGpsLocation) state.gpsLocationName ?: "موقعي الحالي" else state.currentCity.nameAr
            persistPrayerConfiguration(locationName, state.currentLatitude, state.currentLongitude, state.isGpsLocation, method)
            _uiState.update { it.copy(calculationMethod = method, eventMessage = "تم اعتماد طريقة الحساب: ${method.titleAr}") }
            loadPrayerTimes(state.currentLatitude, state.currentLongitude, locationName, method)
        }
    }

    /**
     * Apply location and calculation method atomically from onboarding or settings.
     */
    suspend fun applyOnboardingSettings(
        city: CityPreset?,
        isGps: Boolean,
        gpsLat: Double?,
        gpsLng: Double?,
        gpsName: String?,
        method: CalculationMethod,
        hijriAdjustment: Int
    ) {
        val finalName = if (isGps) (gpsName ?: "موقعي الحالي") else (city?.nameAr ?: _uiState.value.currentCity.nameAr)
        val finalLat = if (isGps) (gpsLat ?: _uiState.value.currentLatitude) else (city?.latitude ?: _uiState.value.currentCity.latitude)
        val finalLng = if (isGps) (gpsLng ?: _uiState.value.currentLongitude) else (city?.longitude ?: _uiState.value.currentCity.longitude)
        val matchingCity = if (!isGps && city != null) city else (PrayerTimesCalculator.POPULAR_CITIES.firstOrNull { it.nameAr == finalName } ?: _uiState.value.currentCity)

        persistPrayerConfiguration(finalName, finalLat, finalLng, isGps, method, hijriAdjustment)
        _uiState.update {
            it.copy(
                currentCity = matchingCity,
                isGpsLocation = isGps,
                gpsLocationName = if (isGps) finalName else null,
                calculationMethod = method,
                currentLatitude = finalLat,
                currentLongitude = finalLng
            )
        }
        loadPrayerTimes(finalLat, finalLng, finalName, method, scheduleNotifications = false)
    }

    /**
     * Refresh the current prayer times.
     */
    fun refresh() {
        val state = _uiState.value
        val name = if (state.isGpsLocation) {
            state.gpsLocationName ?: "موقعي الحالي"
        } else {
            state.currentCity.nameAr
        }
        loadPrayerTimes(
            lat = state.currentLatitude,
            lng = state.currentLongitude,
            locationName = name,
            method = state.calculationMethod
        )
    }

    fun adjustHijri(delta: Int) {
        val adjustment = (_uiState.value.hijriAdjustment + delta).coerceIn(-3, 3)
        viewModelScope.launch {
            settingsRepository.updateHijriAdjustment(adjustment)
            _uiState.update {
                it.copy(
                    hijriAdjustment = adjustment,
                    hijriDate = HijriCalendarHelper.getHijriDate(Calendar.getInstance(), adjustment),
                    eventMessage = "تم تعديل التقويم الهجري بمقدار $adjustment يوم"
                )
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearEventMessage() {
        _uiState.update { it.copy(eventMessage = null) }
    }

    /**
     * Starts a coroutine that updates the next prayer countdown every second.
     */
    private fun startCountdownTicker() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            var lastDay = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            var lastYear = Calendar.getInstance().get(Calendar.YEAR)
            while (isActive) {
                delay(1000L)
                val currentCalendar = Calendar.getInstance()
                val currentDay = currentCalendar.get(Calendar.DAY_OF_YEAR)
                val currentYear = currentCalendar.get(Calendar.YEAR)
                if (currentDay != lastDay || currentYear != lastYear) {
                    lastDay = currentDay
                    lastYear = currentYear
                    _uiState.update {
                        it.copy(hijriDate = HijriCalendarHelper.getHijriDate(currentCalendar, it.hijriAdjustment))
                    }
                    refresh()
                }
                val currentData = _uiState.value.prayerTimes ?: continue
                val now = Calendar.getInstance()
                val (nextName, nextTime, remainingMillis) = PrayerTimesData.computeNextPrayer(
                    fajr = currentData.fajr,
                    sunrise = currentData.sunrise,
                    dhuhr = currentData.dhuhr,
                    asr = currentData.asr,
                    maghrib = currentData.maghrib,
                    isha = currentData.isha,
                    now = now
                )

                val hours = (remainingMillis / (1000 * 60 * 60)) % 24
                val minutes = (remainingMillis / (1000 * 60)) % 60
                val seconds = (remainingMillis / 1000) % 60
                val countdownStr = String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)

                _uiState.update { state ->
                    state.copy(
                        prayerTimes = currentData.copy(
                            nextPrayerName = nextName,
                            nextPrayerTime = nextTime,
                            timeRemainingMillis = remainingMillis,
                            timeRemainingFormatted = countdownStr
                        )
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        countdownJob?.cancel()
    }
}
