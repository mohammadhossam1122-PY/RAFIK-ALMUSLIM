package com.example.data.model

import com.squareup.moshi.JsonClass
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Data class representing daily prayer times and metadata,
 * fetched from the reliable Aladhan API or calculated with offline fallback.
 */
@JsonClass(generateAdapter = true)
data class PrayerTimesData(
    val fajr: String = "--:--",
    val sunrise: String = "--:--",
    val dhuhr: String = "--:--",
    val asr: String = "--:--",
    val maghrib: String = "--:--",
    val isha: String = "--:--",
    val imsak: String = "--:--",
    val midnight: String = "--:--",
    val gregorianDate: String = "",
    val hijriDate: String = "",
    val locationName: String = "مكة المكرمة",
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val calculationMethod: String = "أم القرى (مكة المكرمة)",
    val timezone: String = "Asia/Riyadh",
    val source: String = "Aladhan Cloud API",
    val isOffline: Boolean = false,
    val nextPrayerName: String = "الفجر",
    val nextPrayerTime: String = "--:--",
    val timeRemainingMillis: Long = 0L,
    val timeRemainingFormatted: String = "00:00:00"
) {

    data class PrayerItem(
        val key: String,
        val nameAr: String,
        val time: String,
        val isNext: Boolean = false
    )

    fun toDisplayList(): List<PrayerItem> {
        val cleanFajr = cleanTimeString(fajr)
        val cleanSunrise = cleanTimeString(sunrise)
        val cleanDhuhr = cleanTimeString(dhuhr)
        val cleanAsr = cleanTimeString(asr)
        val cleanMaghrib = cleanTimeString(maghrib)
        val cleanIsha = cleanTimeString(isha)

        return listOf(
            PrayerItem("FAJR", "الفجر", cleanFajr, nextPrayerName == "الفجر"),
            PrayerItem("SUNRISE", "الشروق", cleanSunrise, nextPrayerName == "الشروق"),
            PrayerItem("DHUHR", "الظهر", cleanDhuhr, nextPrayerName == "الظهر"),
            PrayerItem("ASR", "العصر", cleanAsr, nextPrayerName == "العصر"),
            PrayerItem("MAGHRIB", "المغرب", cleanMaghrib, nextPrayerName == "المغرب"),
            PrayerItem("ISHA", "العشاء", cleanIsha, nextPrayerName == "العشاء")
        )
    }

    companion object {
        fun cleanTimeString(raw: String): String {
            if (raw.isBlank() || raw == "--:--") return "--:--"
            // Some APIs return "05:12 (EEST)" or "05:12:00"
            val trimmed = raw.split(" ").firstOrNull() ?: raw
            val parts = trimmed.split(":")
            return if (parts.size >= 2) {
                "${parts[0].padStart(2, '0')}:${parts[1].padStart(2, '0')}"
            } else {
                trimmed
            }
        }

        /**
         * Computes the next prayer and countdown from the prayer times map.
         */
        fun computeNextPrayer(
            fajr: String,
            sunrise: String,
            dhuhr: String,
            asr: String,
            maghrib: String,
            isha: String,
            now: Calendar = Calendar.getInstance()
        ): Triple<String, String, Long> {
            val prayerTimes = listOf(
                "الفجر" to cleanTimeString(fajr),
                "الشروق" to cleanTimeString(sunrise),
                "الظهر" to cleanTimeString(dhuhr),
                "العصر" to cleanTimeString(asr),
                "المغرب" to cleanTimeString(maghrib),
                "العشاء" to cleanTimeString(isha)
            )

            val sdf = SimpleDateFormat("HH:mm", Locale.US)
            val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val currentSeconds = now.get(Calendar.SECOND)
            val nowTotalSeconds = currentMinutes * 60 + currentSeconds

            for ((name, timeStr) in prayerTimes) {
                try {
                    val parts = timeStr.split(":")
                    if (parts.size == 2) {
                        val prayerMinutes = parts[0].toInt() * 60 + parts[1].toInt()
                        val prayerTotalSeconds = prayerMinutes * 60
                        if (prayerTotalSeconds > nowTotalSeconds) {
                            val remainingSec = prayerTotalSeconds - nowTotalSeconds
                            return Triple(name, timeStr, remainingSec * 1000L)
                        }
                    }
                } catch (_: Exception) {}
            }

            // After Isha, next is Fajr tomorrow
            val fajrParts = cleanTimeString(fajr).split(":")
            val fajrSec = if (fajrParts.size == 2) {
                (fajrParts[0].toInt() * 60 + fajrParts[1].toInt()) * 60
            } else 5 * 3600
            val remainingSec = (24 * 3600 - nowTotalSeconds) + fajrSec
            return Triple("الفجر", cleanTimeString(fajr), remainingSec * 1000L)
        }
    }
}
