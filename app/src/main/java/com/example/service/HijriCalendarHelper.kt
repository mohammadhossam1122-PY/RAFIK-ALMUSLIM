package com.example.service

import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.Locale
import kotlin.math.floor

data class HijriDate(
    val day: Int,
    val monthNumber: Int,
    val monthNameAr: String,
    val year: Int,
    val dayOfWeekAr: String,
    val gregorianFormatted: String,
    val specialIslamicOccasion: String? = null
) {
    /**
     * Arabic formatted string.
     * To ensure correct visual ordering across all Android Bidirectional (Bidi) text renderers,
     * we format with day first:
     * مثلاً: 12 ربيع الآخر 1448 هـ
     */
    val fullFormattedArabic: String
        get() = "$day $monthNameAr $year هـ"
}

data class GregorianDate(
    val year: Int,
    val month: Int,
    val day: Int,
    val formattedAr: String,
    val dayOfWeekAr: String
)

/**
 * Robust Islamic Calendar Helper.
 * Works 100% OFFLINE without any network connection using standard Umm Al-Qura
 * (java.time.chrono.HijrahChronology / HijrahDate) with fallback astronomical algorithm.
 */
object HijriCalendarHelper {

    val HIJRI_MONTHS_AR = listOf(
        "مُحَرَّم",
        "صَفَر",
        "رَبِيع الأَوَّل",
        "رَبِيع الآخِر",
        "جُمَادَى الأُولَى",
        "جُمَادَى الآخِرَة",
        "رَجَب",
        "شَعْبَان",
        "رَمَضَان",
        "شَوَّال",
        "ذُو القَعْدَة",
        "ذُو الحِجَّة"
    )

    val DAYS_OF_WEEK_AR = listOf(
        "الأحد",
        "الإثنين",
        "الثلاثاء",
        "الأربعاء",
        "الخميس",
        "الجمعة",
        "السبت"
    )

    fun getHijriDate(
        calendar: Calendar = Calendar.getInstance(),
        adjustmentDays: Int = 0
    ): HijriDate {
        val cal = calendar.clone() as Calendar
        if (adjustmentDays != 0) {
            cal.add(Calendar.DAY_OF_MONTH, adjustmentDays)
        }

        val gYear = cal.get(Calendar.YEAR)
        val gMonth = cal.get(Calendar.MONTH) + 1
        val gDay = cal.get(Calendar.DAY_OF_MONTH)

        return convertGregorianToHijri(gYear, gMonth, gDay, adjustmentDays = 0)
    }

    /**
     * Converts a Gregorian date (year, month 1-12, day 1-31) to Hijri.
     * Uses Java 8+ java.time.chrono.HijrahDate (official Umm Al-Qura calendar).
     */
    fun convertGregorianToHijri(
        gYear: Int,
        gMonth: Int,
        gDay: Int,
        adjustmentDays: Int = 0
    ): HijriDate {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, gYear)
            set(Calendar.MONTH, gMonth - 1)
            set(Calendar.DAY_OF_MONTH, gDay)
        }
        if (adjustmentDays != 0) {
            cal.add(Calendar.DAY_OF_MONTH, adjustmentDays)
        }

        val adjYear = cal.get(Calendar.YEAR)
        val adjMonth = cal.get(Calendar.MONTH) + 1
        val adjDay = cal.get(Calendar.DAY_OF_MONTH)

        var hYear: Int
        var hMonth: Int
        var hDay: Int

        try {
            val localDate = LocalDate.of(adjYear, adjMonth, adjDay)
            val hijrahDate = HijrahDate.from(localDate)
            hYear = hijrahDate.get(ChronoField.YEAR)
            hMonth = hijrahDate.get(ChronoField.MONTH_OF_YEAR)
            hDay = hijrahDate.get(ChronoField.DAY_OF_MONTH)
        } catch (_: Exception) {
            // Algorithmic astronomical fallback
            val fallback = convertGregorianToHijriAlgorithmic(adjYear, adjMonth, adjDay)
            hYear = fallback.first
            hMonth = fallback.second
            hDay = fallback.third
        }

        val safeMonth = hMonth.coerceIn(1, 12)
        val safeDay = hDay.coerceIn(1, 30)
        val monthName = HIJRI_MONTHS_AR[safeMonth - 1]

        val dayOfWeekIndex = cal.get(Calendar.DAY_OF_WEEK) - 1
        val dayOfWeekName = DAYS_OF_WEEK_AR.getOrElse(dayOfWeekIndex) { "اليوم" }

        val sdf = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ar"))
        val gregStr = sdf.format(cal.time)

        val occasion = getIslamicOccasion(safeDay, safeMonth)

        return HijriDate(
            day = safeDay,
            monthNumber = safeMonth,
            monthNameAr = monthName,
            year = hYear,
            dayOfWeekAr = dayOfWeekName,
            gregorianFormatted = gregStr,
            specialIslamicOccasion = occasion
        )
    }

    /**
     * Converts a Hijri date (hYear, hMonth 1-12, hDay 1-30) to Gregorian.
     * Uses Java 8+ HijrahDate with algorithmic fallback.
     */
    fun convertHijriToGregorian(hYear: Int, hMonth: Int, hDay: Int): GregorianDate {
        val safeMonth = hMonth.coerceIn(1, 12)
        val safeDay = hDay.coerceIn(1, 30)

        var gYear: Int
        var gMonth: Int
        var gDay: Int

        try {
            val hijrahDate = HijrahDate.of(hYear, safeMonth, safeDay)
            val localDate = LocalDate.from(hijrahDate)
            gYear = localDate.year
            gMonth = localDate.monthValue
            gDay = localDate.dayOfMonth
        } catch (_: Exception) {
            // Fallback using Julian Day
            val jd = floor((11.0 * hYear + 3.0) / 30.0) +
                    354.0 * hYear +
                    30.0 * safeMonth -
                    floor((safeMonth - 1.0) / 2.0) +
                    safeDay + 1948440.0 - 385.0
            val (year, month, day) = julianDayToGregorian(jd)
            gYear = year
            gMonth = month
            gDay = day
        }

        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, gYear)
            set(Calendar.MONTH, gMonth - 1)
            set(Calendar.DAY_OF_MONTH, gDay)
        }

        val dayOfWeekIndex = cal.get(Calendar.DAY_OF_WEEK) - 1
        val dayOfWeekName = DAYS_OF_WEEK_AR.getOrElse(dayOfWeekIndex) { "اليوم" }

        val sdf = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ar"))
        val gregStr = sdf.format(cal.time)

        return GregorianDate(
            year = gYear,
            month = gMonth,
            day = gDay,
            formattedAr = gregStr,
            dayOfWeekAr = dayOfWeekName
        )
    }

    private fun convertGregorianToHijriAlgorithmic(year: Int, month: Int, day: Int): Triple<Int, Int, Int> {
        val jd = gregorianToJulianDay(year, month, day)
        val l = (jd - 1948440 + 10632).toInt()
        val n = ((l - 1) / 10631).toInt()
        val lRem = l - 10631 * n + 354
        val j = (((10985 - lRem) / 5316).toInt()) * (((50 * lRem) / 17719).toInt()) +
                ((lRem / 5670).toInt()) * (((43 * lRem) / 15238).toInt())
        val lFinal = lRem - (((30 - j) / 15).toInt()) * (((17719 * j) / 50).toInt()) -
                ((j / 16).toInt()) * (((15238 * j) / 43).toInt()) + 29
        val m = ((24 * lFinal) / 709).toInt()
        val hDay = lFinal - ((709 * m) / 24).toInt()
        val hYear = 30 * n + j - 30
        val hMonth = m
        return Triple(hYear, hMonth, hDay)
    }

    fun gregorianToJulianDay(year: Int, month: Int, day: Int): Double {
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

    fun julianDayToGregorian(jd: Double): Triple<Int, Int, Int> {
        val z = floor(jd + 0.5).toInt()
        val a = if (z < 2299161) z else {
            val alpha = floor((z - 1867216.25) / 36524.25).toInt()
            z + 1 + alpha - floor(alpha / 4.0).toInt()
        }
        val b = a + 1524
        val c = floor((b - 122.1) / 365.25).toInt()
        val d = floor(365.25 * c).toInt()
        val e = floor((b - d) / 30.6001).toInt()
        val day = b - d - floor(30.6001 * e).toInt()
        val month = if (e < 14) e - 1 else e - 13
        val year = if (month > 2) c - 4716 else c - 4715
        return Triple(year, month, day)
    }

    fun getIslamicOccasion(day: Int, month: Int): String? {
        return when (month) {
            1 -> when (day) {
                1 -> "رأس السنة الهجرية المباركة"
                9 -> "تاسوعاء"
                10 -> "يوم عاشوراء"
                else -> null
            }
            3 -> if (day == 12) "ذكرى المولد النبوي الشريف" else null
            7 -> if (day == 27) "ذكرى الإسراء والمعراج" else null
            8 -> if (day == 15) "ليلة النصف من شعبان" else null
            9 -> when (day) {
                1 -> "غُرّة شهر رمضان المبارك"
                in 21..29 -> if (day % 2 != 0) "إحدى الليالي الوترية (المتحرى لليلة القدر)" else null
                else -> null
            }
            10 -> when (day) {
                1, 2, 3 -> "عيد الفطر المبارك"
                else -> null
            }
            12 -> when (day) {
                in 1..8 -> "أيام العشر الأوائل من ذي الحجة"
                9 -> "يوم عرفة المبارك"
                10, 11, 12, 13 -> "عيد الأضحى المبارك وأيام التشريق"
                else -> null
            }
            else -> null
        }
    }
}
