package com.example.service

import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.*

data class PrayerTimes(
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val fajrDate: Date,
    val sunriseDate: Date,
    val dhuhrDate: Date,
    val asrDate: Date,
    val maghribDate: Date,
    val ishaDate: Date,
    val nextPrayerName: String,
    val nextPrayerTime: String,
    val timeRemainingMillis: Long
)

enum class CalculationMethod(
    val idName: String,
    val titleAr: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val isIshaFixedMinutes: Boolean = false,
    val ishaFixedMinutes: Int = 90
) {
    UMM_AL_QURA("UMM_AL_QURA", "أم القرى (مكة المكرمة)", 18.5, 0.0, true, 90),
    EGYPT("EGYPT", "الهيئة المصرية العامة للمساحة", 19.5, 17.5),
    MWL("MWL", "رابطة العالم الإسلامي", 18.0, 17.0),
    ISNA("ISNA", "أمريكا الشمالية (ISNA)", 15.0, 15.0),
    KARACHI("KARACHI", "جامعة العلوم الإسلامية بكراتشي", 18.0, 18.0),
    GULF("GULF", "دول الخليج العربي", 19.5, 0.0, true, 90);

    companion object {
        fun fromId(id: String): CalculationMethod {
            return entries.firstOrNull { it.idName == id } ?: UMM_AL_QURA
        }
    }
}

data class CityPreset(
    val nameAr: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneOffsetHours: Double,
    val defaultMethod: CalculationMethod
)

object PrayerTimesCalculator {

    val POPULAR_CITIES = listOf(
        CityPreset("مكة المكرمة", 21.4225, 39.8262, 3.0, CalculationMethod.UMM_AL_QURA),
        CityPreset("المدينة المنورة", 24.4672, 39.6111, 3.0, CalculationMethod.UMM_AL_QURA),
        CityPreset("الرياض", 24.7136, 46.6753, 3.0, CalculationMethod.UMM_AL_QURA),
        CityPreset("القاهرة", 30.0444, 31.2357, 2.0, CalculationMethod.EGYPT),
        CityPreset("القدس الشريف", 31.7683, 35.2137, 2.0, CalculationMethod.MWL),
        CityPreset("عمان", 31.9454, 35.9284, 3.0, CalculationMethod.MWL),
        CityPreset("دبي", 25.2048, 55.2708, 4.0, CalculationMethod.GULF),
        CityPreset("أبوظبي", 24.4539, 54.3773, 4.0, CalculationMethod.GULF),
        CityPreset("الكويت", 29.3759, 47.9774, 3.0, CalculationMethod.GULF),
        CityPreset("الدوحة", 25.2854, 51.5310, 3.0, CalculationMethod.GULF),
        CityPreset("المنامة", 26.2285, 50.5860, 3.0, CalculationMethod.GULF),
        CityPreset("مسقط", 23.5880, 58.3829, 4.0, CalculationMethod.GULF),
        CityPreset("بغداد", 33.3152, 44.3661, 3.0, CalculationMethod.MWL),
        CityPreset("دمشق", 33.5138, 36.2765, 3.0, CalculationMethod.MWL),
        CityPreset("بيروت", 33.8938, 35.5018, 2.0, CalculationMethod.MWL),
        CityPreset("الدار البيضاء", 33.5731, -7.5898, 1.0, CalculationMethod.MWL),
        CityPreset("الجزائر", 36.7538, 3.0588, 1.0, CalculationMethod.MWL),
        CityPreset("تونس", 36.8065, 10.1815, 1.0, CalculationMethod.MWL),
        CityPreset("طرابلس", 32.8872, 13.1913, 2.0, CalculationMethod.MWL),
        CityPreset("الخرطوم", 15.5007, 32.5599, 2.0, CalculationMethod.EGYPT),
        CityPreset("إسطنبول", 41.0082, 28.9784, 3.0, CalculationMethod.MWL),
        CityPreset("لندن", 51.5074, -0.1278, 0.0, CalculationMethod.ISNA)
    )

    fun calculate(
        latitude: Double,
        longitude: Double,
        date: Calendar = Calendar.getInstance(),
        method: CalculationMethod = CalculationMethod.UMM_AL_QURA
    ): PrayerTimes {
        val year = date.get(Calendar.YEAR)
        val month = date.get(Calendar.MONTH) + 1
        val day = date.get(Calendar.DAY_OF_MONTH)

        // Timezone calculation
        val timeZoneOffset = date.timeZone.getOffset(date.timeInMillis) / 3600000.0

        // Julian Date calculation
        val d = julianDate(year, month, day) - 2451545.0

        // Sun parameters
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))

        val e = 23.439 - 0.00000036 * d
        val declination = asinDeg(sinDeg(e) * sinDeg(l))
        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0

        val eqt = q / 15.0 - fixHour(ra)

        // Solar noon (Dhuhr)
        val noon = fixHour(12.0 + timeZoneOffset - longitude / 15.0 - eqt)

        // Sunrise & Sunset angle (0.833 deg atmospheric refraction)
        val sunAltAngle = 0.833
        val sunriseHourAngle = calculateHourAngle(-sunAltAngle, latitude, declination)
        val sunrise = if (sunriseHourAngle.isNaN()) noon - 6.0 else noon - sunriseHourAngle / 15.0
        val sunset = if (sunriseHourAngle.isNaN()) noon + 6.0 else noon + sunriseHourAngle / 15.0

        // Fajr
        val fajrHourAngle = calculateHourAngle(-method.fajrAngle, latitude, declination)
        val fajr = if (fajrHourAngle.isNaN()) noon - 7.5 else noon - fajrHourAngle / 15.0

        // Asr (Standard: Shadow length = object length + noon shadow)
        val asrAlt = acotDeg(1.0 + tanDeg(abs(latitude - declination)))
        val asrHourAngle = calculateHourAngle(asrAlt, latitude, declination)
        val asr = if (asrHourAngle.isNaN()) noon + 3.0 else noon + asrHourAngle / 15.0

        // Maghrib (Sunset + 2 mins safety)
        val maghrib = sunset + (2.0 / 60.0)

        // Isha
        val isha = if (method.isIshaFixedMinutes) {
            maghrib + (method.ishaFixedMinutes / 60.0)
        } else {
            val ishaHourAngle = calculateHourAngle(-method.ishaAngle, latitude, declination)
            if (ishaHourAngle.isNaN()) maghrib + 1.5 else noon + ishaHourAngle / 15.0
        }

        // Convert to Date objects
        val fajrDate = hourToDate(date, fajr)
        val sunriseDate = hourToDate(date, sunrise)
        val dhuhrDate = hourToDate(date, noon)
        val asrDate = hourToDate(date, asr)
        val maghribDate = hourToDate(date, maghrib)
        val ishaDate = hourToDate(date, isha)

        // Determine next prayer & remaining time
        val now = System.currentTimeMillis()
        val prayers = listOf(
            Triple("الفجر", fajrDate, formatTime(fajr)),
            Triple("الشروق", sunriseDate, formatTime(sunrise)),
            Triple("الظهر", dhuhrDate, formatTime(noon)),
            Triple("العصر", asrDate, formatTime(asr)),
            Triple("المغرب", maghribDate, formatTime(maghrib)),
            Triple("العشاء", ishaDate, formatTime(isha))
        )

        var nextName = "الفجر"
        var nextTimeStr = formatTime(fajr)
        var remaining = 0L

        val upcoming = prayers.firstOrNull { it.second.time > now }
        if (upcoming != null) {
            nextName = upcoming.first
            nextTimeStr = upcoming.third
            remaining = upcoming.second.time - now
        } else {
            // After Isha, next is tomorrow's Fajr
            val calTomorrow = (date.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
            val tomorrowFajr = hourToDate(calTomorrow, fajr)
            nextName = "الفجر (غداً)"
            nextTimeStr = formatTime(fajr)
            remaining = (tomorrowFajr.time - now).coerceAtLeast(0L)
        }

        return PrayerTimes(
            fajr = formatTime(fajr),
            sunrise = formatTime(sunrise),
            dhuhr = formatTime(noon),
            asr = formatTime(asr),
            maghrib = formatTime(maghrib),
            isha = formatTime(isha),
            fajrDate = fajrDate,
            sunriseDate = sunriseDate,
            dhuhrDate = dhuhrDate,
            asrDate = asrDate,
            maghribDate = maghribDate,
            ishaDate = ishaDate,
            nextPrayerName = nextName,
            nextPrayerTime = nextTimeStr,
            timeRemainingMillis = remaining
        )
    }

    private fun calculateHourAngle(angle: Double, lat: Double, dec: Double): Double {
        val cosHA = (sinDeg(angle) - sinDeg(lat) * sinDeg(dec)) / (cosDeg(lat) * cosDeg(dec))
        if (cosHA < -1.0 || cosHA > 1.0) return Double.NaN
        return acosDeg(cosHA)
    }

    private fun hourToDate(baseCal: Calendar, decimalHour: Double): Date {
        val cal = baseCal.clone() as Calendar
        val hours = decimalHour.toInt() % 24
        val minutes = ((decimalHour - decimalHour.toInt()) * 60).toInt() % 60
        val seconds = ((((decimalHour - decimalHour.toInt()) * 60) - minutes) * 60).toInt() % 60
        cal.set(Calendar.HOUR_OF_DAY, (hours + 24) % 24)
        cal.set(Calendar.MINUTE, minutes)
        cal.set(Calendar.SECOND, seconds)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.time
    }

    private fun formatTime(decimalHour: Double): String {
        var h = decimalHour.toInt() % 24
        if (h < 0) h += 24
        val m = ((decimalHour - decimalHour.toInt()) * 60).toInt() % 60
        return String.format(Locale.getDefault(), "%02d:%02d", h, m)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sinDeg(deg: Double) = sin(Math.toRadians(deg))
    private fun cosDeg(deg: Double) = cos(Math.toRadians(deg))
    private fun tanDeg(deg: Double) = tan(Math.toRadians(deg))
    private fun asinDeg(x: Double) = Math.toDegrees(asin(x))
    private fun acosDeg(x: Double) = Math.toDegrees(acos(x))
    private fun atan2Deg(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
    private fun acotDeg(x: Double) = Math.toDegrees(atan(1.0 / x))

    private fun fixAngle(angle: Double): Double {
        var a = angle - 360.0 * floor(angle / 360.0)
        if (a < 0) a += 360.0
        return a
    }

    private fun fixHour(hour: Double): Double {
        var h = hour - 24.0 * floor(hour / 24.0)
        if (h < 0) h += 24.0
        return h
    }
}
