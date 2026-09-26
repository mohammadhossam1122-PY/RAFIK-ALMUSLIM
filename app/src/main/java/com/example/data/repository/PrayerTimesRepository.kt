package com.example.data.repository

import com.example.data.api.AladhanApiService
import com.example.data.api.ApiClient
import com.example.data.model.PrayerTimesData
import com.example.service.CalculationMethod
import com.example.service.HijriCalendarHelper
import com.example.service.PrayerTimesCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

class PrayerTimesRepository(
    private val apiService: AladhanApiService = ApiClient.aladhanApi
) {

    /**
     * Map our CalculationMethod to Aladhan API method number.
     * 1: University of Islamic Sciences, Karachi
     * 2: Islamic Society of North America (ISNA)
     * 3: Muslim World League (MWL)
     * 4: Umm Al-Qura University, Makkah
     * 5: Egyptian General Authority of Survey
     * 8: Gulf Region
     */
    fun getAladhanMethodId(method: CalculationMethod): Int {
        return when (method) {
            CalculationMethod.UMM_AL_QURA -> 4
            CalculationMethod.EGYPT -> 5
            CalculationMethod.MWL -> 3
            CalculationMethod.ISNA -> 2
            CalculationMethod.KARACHI -> 1
            CalculationMethod.GULF -> 8
        }
    }

    suspend fun getDailyPrayerTimes(
        latitude: Double,
        longitude: Double,
        locationName: String = "موقعي الحالي",
        method: CalculationMethod = CalculationMethod.UMM_AL_QURA
    ): Result<PrayerTimesData> = withContext(Dispatchers.IO) {
        try {
            val methodId = getAladhanMethodId(method)
            val response = apiService.getTimings(
                latitude = latitude,
                longitude = longitude,
                method = methodId
            )

            if (response.isSuccessful && response.body()?.data != null) {
                val data = response.body()!!.data!!
                val timings = data.timings
                val date = data.date
                val meta = data.meta

                val fajr = timings?.fajr ?: "05:00"
                val sunrise = timings?.sunrise ?: "06:15"
                val dhuhr = timings?.dhuhr ?: "12:15"
                val asr = timings?.asr ?: "15:30"
                val maghrib = timings?.maghrib ?: "18:00"
                val isha = timings?.isha ?: "19:30"
                val imsak = timings?.imsak ?: "04:50"
                val midnight = timings?.midnight ?: "00:00"

                val (nextName, nextTime, remainingMillis) = PrayerTimesData.computeNextPrayer(
                    fajr = fajr,
                    sunrise = sunrise,
                    dhuhr = dhuhr,
                    asr = asr,
                    maghrib = maghrib,
                    isha = isha
                )

                val hours = (remainingMillis / (1000 * 60 * 60)) % 24
                val minutes = (remainingMillis / (1000 * 60)) % 60
                val seconds = (remainingMillis / 1000) % 60
                val countdown = String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)

                val hijriStr = date?.hijri?.let {
                    "${it.day} ${it.month?.ar ?: it.month?.en ?: ""} ${it.year} هـ"
                } ?: ""

                val gregorianStr = date?.readable ?: date?.gregorian?.date ?: ""

                val prayerTimesData = PrayerTimesData(
                    fajr = fajr,
                    sunrise = sunrise,
                    dhuhr = dhuhr,
                    asr = asr,
                    maghrib = maghrib,
                    isha = isha,
                    imsak = imsak,
                    midnight = midnight,
                    gregorianDate = gregorianStr,
                    hijriDate = hijriStr,
                    locationName = locationName,
                    latitude = latitude,
                    longitude = longitude,
                    calculationMethod = meta?.method?.name ?: method.titleAr,
                    timezone = meta?.timezone ?: "Local",
                    source = "مواقيت دقيقة معتمدة",
                    isOffline = false,
                    nextPrayerName = nextName,
                    nextPrayerTime = nextTime,
                    timeRemainingMillis = remainingMillis,
                    timeRemainingFormatted = countdown
                )

                Result.success(prayerTimesData)
            } else {
                // Network returned error status, fallback locally
                Result.success(calculateFallback(latitude, longitude, locationName, method))
            }
        } catch (e: Exception) {
            // Offline or network exception, fallback gracefully to astronomical formula
            Result.success(calculateFallback(latitude, longitude, locationName, method))
        }
    }

    private fun calculateFallback(
        latitude: Double,
        longitude: Double,
        locationName: String,
        method: CalculationMethod
    ): PrayerTimesData {
        val cal = Calendar.getInstance()
        val localTimes = PrayerTimesCalculator.calculate(
            latitude = latitude,
            longitude = longitude,
            date = cal,
            method = method
        )
        val hijri = HijriCalendarHelper.getHijriDate(cal)

        val (nextName, nextTime, remainingMillis) = PrayerTimesData.computeNextPrayer(
            fajr = localTimes.fajr,
            sunrise = localTimes.sunrise,
            dhuhr = localTimes.dhuhr,
            asr = localTimes.asr,
            maghrib = localTimes.maghrib,
            isha = localTimes.isha,
            now = cal
        )

        val hours = (remainingMillis / (1000 * 60 * 60)) % 24
        val minutes = (remainingMillis / (1000 * 60)) % 60
        val seconds = (remainingMillis / 1000) % 60
        val countdown = String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)

        return PrayerTimesData(
            fajr = localTimes.fajr,
            sunrise = localTimes.sunrise,
            dhuhr = localTimes.dhuhr,
            asr = localTimes.asr,
            maghrib = localTimes.maghrib,
            isha = localTimes.isha,
            imsak = localTimes.fajr,
            midnight = "00:00",
            gregorianDate = hijri.gregorianFormatted,
            hijriDate = "${hijri.day} ${hijri.monthNameAr} ${hijri.year} هـ",
            locationName = locationName,
            latitude = latitude,
            longitude = longitude,
            calculationMethod = method.titleAr,
            timezone = "Local",
            source = "الحساب الفلكي المحلي (بدون إنترنت)",
            isOffline = true,
            nextPrayerName = nextName,
            nextPrayerTime = nextTime,
            timeRemainingMillis = remainingMillis,
            timeRemainingFormatted = countdown
        )
    }
}
