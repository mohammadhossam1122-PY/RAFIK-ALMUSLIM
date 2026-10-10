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

data class HijriCalendarDay(
    val hijriDay: Int,
    val hijriMonth: Int,
    val hijriYear: Int,
    val gregorianDay: Int,
    val gregorianMonth: Int,
    val gregorianYear: Int,
    val dayOfWeek: Int, // Calendar.SUNDAY ... Calendar.SATURDAY (1..7)
    val dayOfWeekAr: String,
    val gregorianFormatted: String,
    val occasion: String?,
    val isWhiteDay: Boolean,
    val isMondayOrThursday: Boolean,
    val isFriday: Boolean,
    val isToday: Boolean
)

data class HijriMonthGrid(
    val hijriYear: Int,
    val hijriMonth: Int,
    val hijriMonthNameAr: String,
    val daysCount: Int,
    val startDayOfWeekIndex: Int, // 0 for Saturday, 1 for Sunday, ..., 6 for Friday
    val days: List<HijriCalendarDay>,
    val gregorianSpanAr: String
)

data class IslamicOccasionItem(
    val title: String,
    val hijriDay: Int,
    val hijriMonth: Int,
    val hijriMonthNameAr: String,
    val description: String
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

    // Indices map to Calendar.DAY_OF_WEEK - 1:  0=Sunday, 1=Monday, ..., 6=Saturday
    private val DAYS_OF_WEEK_AR = listOf(
        "الأحد",     // 0 → Calendar.SUNDAY   = 1
        "الإثنين",   // 1 → Calendar.MONDAY   = 2
        "الثلاثاء",  // 2 → Calendar.TUESDAY  = 3
        "الأربعاء",  // 3 → Calendar.WEDNESDAY = 4
        "الخميس",    // 4 → Calendar.THURSDAY = 5
        "الجمعة",    // 5 → Calendar.FRIDAY   = 6
        "السبت"      // 6 → Calendar.SATURDAY  = 7
    )

    fun getHijriDate(
        calendar: Calendar = Calendar.getInstance(),
        adjustmentDays: Int = 0
    ): HijriDate {
        val gYear = calendar.get(Calendar.YEAR)
        val gMonth = calendar.get(Calendar.MONTH) + 1
        val gDay = calendar.get(Calendar.DAY_OF_MONTH)

        return convertGregorianToHijri(gYear, gMonth, gDay, adjustmentDays = adjustmentDays)
    }

    /**
     * Converts a Gregorian date (year, month 1-12, day 1-31) to Hijri.
     * Uses Java 8+ java.time.chrono.HijrahDate (official Umm Al-Qura calendar).
     *
     * Note: adjustmentDays adjusts the Hijri lunar calculation strictly (e.g. for moon sighting / رؤية الهلال)
     * WITHOUT linking, shifting, or altering the real Gregorian date or Gregorian day-of-week.
     */
    fun convertGregorianToHijri(
        gYear: Int,
        gMonth: Int,
        gDay: Int,
        adjustmentDays: Int = 0
    ): HijriDate {
        // 1. Real unshifted Gregorian date and day-of-week (never affected by Hijri delta)
        val realCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, gYear)
            set(Calendar.MONTH, gMonth - 1)
            set(Calendar.DAY_OF_MONTH, gDay)
        }
        val dayOfWeekIndex = realCal.get(Calendar.DAY_OF_WEEK) - 1
        val dayOfWeekName = DAYS_OF_WEEK_AR.getOrElse(dayOfWeekIndex) { "اليوم" }

        val sdf = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ar"))
        val gregStr = sdf.format(realCal.time)

        // 2. Hijri lunar calculation: applies adjustmentDays solely to determine Hijri day, month, and year
        val lunarCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, gYear)
            set(Calendar.MONTH, gMonth - 1)
            set(Calendar.DAY_OF_MONTH, gDay)
        }
        if (adjustmentDays != 0) {
            lunarCal.add(Calendar.DAY_OF_MONTH, adjustmentDays)
        }

        val adjYear = lunarCal.get(Calendar.YEAR)
        val adjMonth = lunarCal.get(Calendar.MONTH) + 1
        val adjDay = lunarCal.get(Calendar.DAY_OF_MONTH)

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

        val occasion = getIslamicOccasion(safeDay, safeMonth)

        return HijriDate(
            day = safeDay,
            monthNumber = safeMonth,
            monthNameAr = monthName,
            year = hYear,
            dayOfWeekAr = dayOfWeekName, // ALWAYS FIXED TO REAL GREGORIAN DAY
            gregorianFormatted = gregStr, // ALWAYS FIXED TO REAL GREGORIAN DATE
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

    val MAJOR_OCCASIONS = listOf(
        IslamicOccasionItem("رأس السنة الهجرية", 1, 1, "مُحَرَّم", "غرة العام الهجري الجديد ويستحب الإكثار من الصيام فيه"),
        IslamicOccasionItem("يوم تاسوعاء", 9, 1, "مُحَرَّم", "سنة نبوية مؤكدة صيام تاسوعاء وعاشوراء"),
        IslamicOccasionItem("يوم عاشوراء", 10, 1, "مُحَرَّم", "صيام عاشوراء يكفر ذنوب السنة الماضية"),
        IslamicOccasionItem("المولد النبوي الشريف", 12, 3, "رَبِيع الأَوَّل", "ذكرى إشراق النور المحمدي ﷺ"),
        IslamicOccasionItem("الإسراء والمعراج", 27, 7, "رَجَب", "معجزة الإسراء والمعراج وفرض الصلوات الخمس"),
        IslamicOccasionItem("ليلة النصف من شعبان", 15, 8, "شَعْبَان", "تحويل القبلة وليلة مغفرة ورحمة"),
        IslamicOccasionItem("غرة شهر رمضان المبارك", 1, 9, "رَمَضَان", "أول أيام شهر الرحمة والمغفرة والقرآن"),
        IslamicOccasionItem("العشر الأواخر من رمضان", 21, 9, "رَمَضَان", "أشرف ليالي العام وتحري ليلة القدر المباركة"),
        IslamicOccasionItem("عيد الفطر المبارك", 1, 10, "شَوَّال", "أول أيام الفرح والسرور بعد تمام الصيام"),
        IslamicOccasionItem("أيام العشر من ذي الحجة", 1, 12, "ذُو الحِجَّة", "أفضل أيام الدنيا، العمل الصالح فيها أحب إلى الله"),
        IslamicOccasionItem("يوم عرفة المبارك", 9, 12, "ذُو الحِجَّة", "أعظم أيام الدهر وصيامه يكفر سنتين"),
        IslamicOccasionItem("عيد الأضحى المبارك", 10, 12, "ذُو الحِجَّة", "يوم النحر وأيام التشريق المباركة")
    )

    fun getDaysInHijriMonth(hYear: Int, hMonth: Int): Int {
        return try {
            val safeMonth = hMonth.coerceIn(1, 12)
            val hDate = HijrahDate.of(hYear, safeMonth, 1)
            hDate.lengthOfMonth()
        } catch (_: Exception) {
            try {
                val nextMonth = if (hMonth == 12) 1 else hMonth + 1
                val nextYear = if (hMonth == 12) hYear + 1 else hYear
                val g1 = convertHijriToGregorian(hYear, hMonth, 1)
                val g2 = convertHijriToGregorian(nextYear, nextMonth, 1)
                val c1 = Calendar.getInstance().apply { set(g1.year, g1.month - 1, g1.day, 12, 0) }
                val c2 = Calendar.getInstance().apply { set(g2.year, g2.month - 1, g2.day, 12, 0) }
                val diffDays = ((c2.timeInMillis - c1.timeInMillis) / (1000 * 60 * 60 * 24)).toInt()
                diffDays.coerceIn(29, 30)
            } catch (_: Exception) {
                if (hMonth % 2 != 0) 30 else 29
            }
        }
    }

    fun getHijriMonthGrid(
        hYear: Int,
        hMonth: Int,
        adjustmentDays: Int = 0
    ): HijriMonthGrid {
        val safeMonth = hMonth.coerceIn(1, 12)
        val monthName = HIJRI_MONTHS_AR[safeMonth - 1]
        val daysCount = getDaysInHijriMonth(hYear, safeMonth)

        val todayCal = Calendar.getInstance()
        val todayGYear = todayCal.get(Calendar.YEAR)
        val todayGMonth = todayCal.get(Calendar.MONTH) + 1
        val todayGDay = todayCal.get(Calendar.DAY_OF_MONTH)

        val daysList = mutableListOf<HijriCalendarDay>()

        for (d in 1..daysCount) {
            val greg = convertHijriToGregorian(hYear, safeMonth, d)
            val dCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, greg.year)
                set(Calendar.MONTH, greg.month - 1)
                set(Calendar.DAY_OF_MONTH, greg.day)
            }
            val dow = dCal.get(Calendar.DAY_OF_WEEK)
            val dowAr = DAYS_OF_WEEK_AR.getOrElse(dow - 1) { "اليوم" }

            val occasion = getIslamicOccasion(d, safeMonth)
            val isWhiteDay = (d == 13 || d == 14 || d == 15)
            val isMonThu = (dow == Calendar.MONDAY || dow == Calendar.THURSDAY)
            val isFri = (dow == Calendar.FRIDAY)
            val isToday = (greg.year == todayGYear && greg.month == todayGMonth && greg.day == todayGDay)

            daysList.add(
                HijriCalendarDay(
                    hijriDay = d,
                    hijriMonth = safeMonth,
                    hijriYear = hYear,
                    gregorianDay = greg.day,
                    gregorianMonth = greg.month,
                    gregorianYear = greg.year,
                    dayOfWeek = dow,
                    dayOfWeekAr = dowAr,
                    gregorianFormatted = greg.formattedAr,
                    occasion = occasion,
                    isWhiteDay = isWhiteDay,
                    isMondayOrThursday = isMonThu,
                    isFriday = isFri,
                    isToday = isToday
                )
            )
        }

        val firstDayDow = daysList.firstOrNull()?.dayOfWeek ?: Calendar.SATURDAY
        val startDayOfWeekIndex = when (firstDayDow) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }

        val firstGreg = daysList.firstOrNull()
        val lastGreg = daysList.lastOrNull()
        val gregSpan = if (firstGreg != null && lastGreg != null) {
            val gregMonths = listOf(
                "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
                "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
            )
            val m1 = gregMonths.getOrElse(firstGreg.gregorianMonth - 1) { "" }
            val m2 = gregMonths.getOrElse(lastGreg.gregorianMonth - 1) { "" }
            if (m1 == m2 && firstGreg.gregorianYear == lastGreg.gregorianYear) {
                "$m1 ${firstGreg.gregorianYear}"
            } else if (firstGreg.gregorianYear == lastGreg.gregorianYear) {
                "$m1 – $m2 ${firstGreg.gregorianYear}"
            } else {
                "$m1 ${firstGreg.gregorianYear} – $m2 ${lastGreg.gregorianYear}"
            }
        } else ""

        return HijriMonthGrid(
            hijriYear = hYear,
            hijriMonth = safeMonth,
            hijriMonthNameAr = monthName,
            daysCount = daysCount,
            startDayOfWeekIndex = startDayOfWeekIndex,
            days = daysList,
            gregorianSpanAr = gregSpan
        )
    }
}

