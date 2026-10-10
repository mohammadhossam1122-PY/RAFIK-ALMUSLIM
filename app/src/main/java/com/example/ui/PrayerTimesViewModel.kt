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
import com.example.data.repository.PrayerTimesRepository
import com.example.notifications.SmartNotificationManager
import com.example.service.CalculationMethod
import com.example.service.CityPreset
import com.example.service.PrayerTimesCalculator
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val isGpsLocation: Boolean = false,
    val gpsLocationName: String? = null,
    val currentLatitude: Double = PrayerTimesCalculator.POPULAR_CITIES[0].latitude,
    val currentLongitude: Double = PrayerTimesCalculator.POPULAR_CITIES[0].longitude,
    val errorMessage: String? = null,
    val statusMessage: String = "متصل بمواقيت الصلاة"
)

class PrayerTimesViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: PrayerTimesRepository = PrayerTimesRepository()
) : AndroidViewModel(application) {

    companion object {
        const val PREFS_LOCATION = "rafiq_prayer_location_prefs"
        const val KEY_LAT = "saved_latitude"
        const val KEY_LNG = "saved_longitude"
        const val KEY_LOCATION_NAME = "saved_location_name"
        const val KEY_IS_GPS = "saved_is_gps"
        const val KEY_METHOD = "saved_method"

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
        val savedLat = if (prefs.contains(KEY_LAT)) prefs.getFloat(KEY_LAT, 21.4225f).toDouble() else null
        val savedLng = if (prefs.contains(KEY_LNG)) prefs.getFloat(KEY_LNG, 39.8262f).toDouble() else null
        val savedName = prefs.getString(KEY_LOCATION_NAME, null)
        val savedIsGps = prefs.getBoolean(KEY_IS_GPS, false)
        val savedMethodName = prefs.getString(KEY_METHOD, CalculationMethod.UMM_AL_QURA.name)
        val method = try {
            CalculationMethod.valueOf(savedMethodName ?: CalculationMethod.UMM_AL_QURA.name)
        } catch (_: Exception) {
            CalculationMethod.UMM_AL_QURA
        }

        val lat = savedLat ?: PrayerTimesCalculator.POPULAR_CITIES[0].latitude
        val lng = savedLng ?: PrayerTimesCalculator.POPULAR_CITIES[0].longitude
        val name = savedName ?: PrayerTimesCalculator.POPULAR_CITIES[0].nameAr

        val matchingCity = PrayerTimesCalculator.POPULAR_CITIES.firstOrNull { it.nameAr == name }
            ?: PrayerTimesCalculator.POPULAR_CITIES[0]

        _uiState.update {
            it.copy(
                currentCity = matchingCity,
                currentLatitude = lat,
                currentLongitude = lng,
                isGpsLocation = savedIsGps,
                gpsLocationName = if (savedIsGps) name else null,
                calculationMethod = method
            )
        }

        loadPrayerTimes(
            lat = lat,
            lng = lng,
            locationName = name,
            method = method
        )
        startCountdownTicker()
    }

    /**
     * Fetch prayer times based on given latitude and longitude.
     */
    fun loadPrayerTimes(
        lat: Double,
        lng: Double,
        locationName: String,
        method: CalculationMethod = _uiState.value.calculationMethod
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    currentLatitude = lat,
                    currentLongitude = lng,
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

                        val prefs = getApplication<Application>().getSharedPreferences(PREFS_LOCATION, Context.MODE_PRIVATE)
                        prefs.edit()
                            .putFloat(KEY_LAT, lat.toFloat())
                            .putFloat(KEY_LNG, lng.toFloat())
                            .putString(KEY_LOCATION_NAME, resolvedName)
                            .putBoolean(KEY_IS_GPS, true)
                            .apply()

                        _uiState.update {
                            it.copy(
                                isLocationLoading = false,
                                isGpsLocation = true,
                                gpsLocationName = resolvedName,
                                currentLatitude = lat,
                                currentLongitude = lng
                            )
                        }

                        loadPrayerTimes(
                            lat = lat,
                            lng = lng,
                            locationName = resolvedName,
                            method = _uiState.value.calculationMethod
                        )
                    } else {
                        // Fallback to last known location
                        fusedClient.lastLocation.addOnSuccessListener { lastLoc ->
                            _uiState.update { it.copy(isLocationLoading = false) }
                            if (lastLoc != null) {
                                val prefs = getApplication<Application>().getSharedPreferences(PREFS_LOCATION, Context.MODE_PRIVATE)
                                prefs.edit()
                                    .putFloat(KEY_LAT, lastLoc.latitude.toFloat())
                                    .putFloat(KEY_LNG, lastLoc.longitude.toFloat())
                                    .putString(KEY_LOCATION_NAME, "موقعي الحالي")
                                    .putBoolean(KEY_IS_GPS, true)
                                    .apply()

                                loadPrayerTimes(
                                    lat = lastLoc.latitude,
                                    lng = lastLoc.longitude,
                                    locationName = "موقعي الحالي",
                                    method = _uiState.value.calculationMethod
                                )
                            } else {
                                _uiState.update {
                                    it.copy(errorMessage = "تعذر تحديد الموقع الجغرافي، يرجى التأكد من تفعيل الـ GPS")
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
        val prefs = getApplication<Application>().getSharedPreferences(PREFS_LOCATION, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_LAT, city.latitude.toFloat())
            .putFloat(KEY_LNG, city.longitude.toFloat())
            .putString(KEY_LOCATION_NAME, city.nameAr)
            .putBoolean(KEY_IS_GPS, false)
            .putString(KEY_METHOD, city.defaultMethod.name)
            .apply()

        _uiState.update {
            it.copy(
                currentCity = city,
                isGpsLocation = false,
                gpsLocationName = null,
                calculationMethod = city.defaultMethod,
                currentLatitude = city.latitude,
                currentLongitude = city.longitude
            )
        }
        loadPrayerTimes(
            lat = city.latitude,
            lng = city.longitude,
            locationName = city.nameAr,
            method = city.defaultMethod
        )
    }

    /**
     * Directly apply and persist GPS coordinates and location name.
     */
    fun applyGpsLocation(lat: Double, lng: Double, locationName: String? = null) {
        val name = locationName ?: "موقعي الحالي"
        val prefs = getApplication<Application>().getSharedPreferences(PREFS_LOCATION, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_LAT, lat.toFloat())
            .putFloat(KEY_LNG, lng.toFloat())
            .putString(KEY_LOCATION_NAME, name)
            .putBoolean(KEY_IS_GPS, true)
            .apply()

        _uiState.update {
            it.copy(
                isGpsLocation = true,
                gpsLocationName = name,
                currentLatitude = lat,
                currentLongitude = lng
            )
        }
        loadPrayerTimes(
            lat = lat,
            lng = lng,
            locationName = name,
            method = _uiState.value.calculationMethod
        )
    }

    /**
     * Change calculation method and refresh prayer times.
     */
    fun setCalculationMethod(method: CalculationMethod) {
        val prefs = getApplication<Application>().getSharedPreferences(PREFS_LOCATION, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_METHOD, method.name).apply()

        _uiState.update { it.copy(calculationMethod = method) }
        loadPrayerTimes(
            lat = _uiState.value.currentLatitude,
            lng = _uiState.value.currentLongitude,
            locationName = if (_uiState.value.isGpsLocation) {
                _uiState.value.gpsLocationName ?: "موقعي الحالي"
            } else {
                _uiState.value.currentCity.nameAr
            },
            method = method
        )
    }

    /**
     * Apply location and calculation method atomically from onboarding or settings.
     */
    fun applyOnboardingSettings(
        city: CityPreset?,
        isGps: Boolean,
        gpsLat: Double?,
        gpsLng: Double?,
        gpsName: String?,
        method: CalculationMethod
    ) {
        val finalName = if (isGps) (gpsName ?: "موقعي الحالي") else (city?.nameAr ?: _uiState.value.currentCity.nameAr)
        val finalLat = if (isGps) (gpsLat ?: _uiState.value.currentLatitude) else (city?.latitude ?: _uiState.value.currentCity.latitude)
        val finalLng = if (isGps) (gpsLng ?: _uiState.value.currentLongitude) else (city?.longitude ?: _uiState.value.currentCity.longitude)
        val matchingCity = if (!isGps && city != null) city else (PrayerTimesCalculator.POPULAR_CITIES.firstOrNull { it.nameAr == finalName } ?: _uiState.value.currentCity)

        val prefs = getApplication<Application>().getSharedPreferences(PREFS_LOCATION, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_LAT, finalLat.toFloat())
            .putFloat(KEY_LNG, finalLng.toFloat())
            .putString(KEY_LOCATION_NAME, finalName)
            .putBoolean(KEY_IS_GPS, isGps)
            .putString(KEY_METHOD, method.name)
            .apply()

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

        loadPrayerTimes(
            lat = finalLat,
            lng = finalLng,
            locationName = finalName,
            method = method
        )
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

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    /**
     * Starts a coroutine that updates the next prayer countdown every second.
     */
    private fun startCountdownTicker() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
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
