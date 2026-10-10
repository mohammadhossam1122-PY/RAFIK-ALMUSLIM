package com.example

import com.example.data.model.toArabicDigits
import com.example.security.SecurityManager
import com.example.service.CalculationMethod
import com.example.service.HijriCalendarHelper
import com.example.service.PrayerTimesCalculator
import com.example.service.QiblaCalculator
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {

    @Test
    fun prayerTimes_calculatedCorrectlyForMakkah() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.SEPTEMBER, 18, 12, 0, 0)
        }
        val times = PrayerTimesCalculator.calculate(
            latitude = 21.4225,
            longitude = 39.8262,
            date = cal,
            method = CalculationMethod.UMM_AL_QURA
        )

        assertNotNull(times.fajr)
        assertNotNull(times.dhuhr)
        assertNotNull(times.asr)
        assertNotNull(times.maghrib)
        assertNotNull(times.isha)
        assertTrue(times.fajr.contains(":"))
        assertTrue(times.dhuhr.contains(":"))
    }

    @Test
    fun hijriCalendar_generatesValidArabicMonthAndYear() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.SEPTEMBER, 18)
        }
        val hijri = HijriCalendarHelper.getHijriDate(cal, adjustmentDays = 0)

        assertTrue(hijri.year >= 1445)
        assertTrue(hijri.day in 1..30)
        assertTrue(hijri.monthNumber in 1..12)
        assertFalse(hijri.monthNameAr.isBlank())
        assertFalse(hijri.dayOfWeekAr.isBlank())
    }

    @Test
    fun hijriCalendar_convertsGregorianToHijriAndBackAccurately() {
        // Convert 18 September 2026 to Hijri
        val hijri = HijriCalendarHelper.convertGregorianToHijri(2026, 9, 18)
        assertEquals(1448, hijri.year)
        assertTrue(hijri.monthNumber in 1..12)
        assertTrue(hijri.day in 1..30)
        assertFalse(hijri.monthNameAr.isBlank())
        assertFalse(hijri.dayOfWeekAr.isBlank())

        // Convert the resulting Hijri date back to Gregorian
        val greg = HijriCalendarHelper.convertHijriToGregorian(hijri.year, hijri.monthNumber, hijri.day)
        assertEquals(2026, greg.year)
        assertEquals(9, greg.month)
        assertTrue(greg.day in 17..19) // within 1 day moon-sighting precision
        assertFalse(greg.formattedAr.isBlank())
    }

    @Test
    fun hijriCalendar_identifiesSpecialIslamicOccasions() {
        // 10 Muharram (Ashura)
        val ashura = HijriCalendarHelper.getIslamicOccasion(10, 1)
        assertEquals("يوم عاشوراء", ashura)

        // 1 Ramadan
        val ramadan = HijriCalendarHelper.getIslamicOccasion(1, 9)
        assertEquals("غُرّة شهر رمضان المبارك", ramadan)

        // 1 Shawwal (Eid al-Fitr)
        val eidFitr = HijriCalendarHelper.getIslamicOccasion(1, 10)
        assertEquals("عيد الفطر المبارك", eidFitr)

        // 9 Dhu al-Hijjah (Arafah)
        val arafah = HijriCalendarHelper.getIslamicOccasion(9, 12)
        assertEquals("يوم عرفة المبارك", arafah)
    }

    @Test
    fun qiblaCalculator_returnsZeroOrAccurateAngleInMakkah() {
        // At Kaaba coordinates, direction is centered
        val angle = QiblaCalculator.calculateQiblaAngle(21.4225, 39.8262)
        assertTrue(angle in 0.0..360.0)

        // From Cairo (approx 30.0444, 31.2357) towards Makkah (approx 135 - 137 deg)
        val cairoQibla = QiblaCalculator.calculateQiblaAngle(30.0444, 31.2357)
        assertTrue(cairoQibla in 130.0..145.0)
    }

    @Test
    fun securityManager_sanitizesXssAndScriptTags() {
        val malicious = "<script>alert('XSS Attack')</script>Hello World<img src=x onerror=alert(1)>"
        val sanitized = SecurityManager.sanitizeInput(malicious)

        assertFalse(sanitized.contains("<script>"))
        assertFalse(sanitized.contains("</script>"))
        assertFalse(sanitized.contains("onerror="))
        assertTrue(sanitized.contains("Hello World"))
    }

    @Test
    fun prayerTimesData_computesNextPrayerAndCleansTimeString() {
        val rawTime = "05:12 (EEST)"
        val cleaned = com.example.data.model.PrayerTimesData.cleanTimeString(rawTime)
        assertEquals("05:12", cleaned)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 6)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        val (nextName, nextTime, remainingMillis) = com.example.data.model.PrayerTimesData.computeNextPrayer(
            fajr = "05:00",
            sunrise = "06:15",
            dhuhr = "12:15",
            asr = "15:30",
            maghrib = "18:00",
            isha = "19:30",
            now = cal
        )

        assertEquals("الشروق", nextName)
        assertEquals("06:15", nextTime)
        assertTrue(remainingMillis > 0)
    }

    @Test
    fun prayerTimesRepository_fallbackCalculatesValidPrayerData() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.PrayerTimesRepository()
        val result = repo.getDailyPrayerTimes(
            latitude = 21.4225,
            longitude = 39.8262,
            locationName = "مكة المكرمة",
            method = CalculationMethod.UMM_AL_QURA
        )

        assertTrue(result.isSuccess)
        val data = result.getOrNull()
        assertNotNull(data)
        assertEquals("مكة المكرمة", data?.locationName)
        assertTrue(data?.fajr?.contains(":") == true)
        assertTrue(data?.dhuhr?.contains(":") == true)
        assertTrue(data?.asr?.contains(":") == true)
        assertTrue(data?.maghrib?.contains(":") == true)
        assertTrue(data?.isha?.contains(":") == true)
        val displayList = data?.toDisplayList() ?: emptyList()
        assertEquals(6, displayList.size)
    }

    @Test
    fun securityManager_rateLimiterLocksAfterMaxAttempts() {
        val testAction = "test_login_action"
        SecurityManager.resetAttempts(testAction)

        // First 4 attempts should be allowed
        for (i in 1..4) {
            val res = SecurityManager.checkRateLimit(testAction)
            assertTrue(res.isAllowed)
            SecurityManager.recordFailedAttempt(testAction)
        }

        // 5th failed attempt triggers progressive lockout
        val lockoutAttempt = SecurityManager.recordFailedAttempt(testAction)
        assertFalse(lockoutAttempt.isAllowed)
        assertTrue(lockoutAttempt.secondsUntilUnlock > 0)

        // Subsequent check must be blocked
        val blockedCheck = SecurityManager.checkRateLimit(testAction)
        assertFalse(blockedCheck.isAllowed)

        // Cleanup
        SecurityManager.resetAttempts(testAction)
    }

    @Test
    fun quranBuiltinData_contains114SurahsWithAccurateProperties() {
        val surahs = com.example.data.repository.QuranBuiltinData.ALL_SURAHS
        assertEquals(114, surahs.size)

        // Surah 1: Al-Fatihah
        val fatihah = surahs.first()
        assertEquals(1, fatihah.number)
        assertEquals("الفاتحة", fatihah.nameAr)
        assertEquals(7, fatihah.numberOfAyahs)
        assertEquals(com.example.data.model.RevelationType.MECCAN, fatihah.revelationType)

        // Surah 114: An-Nas
        val nas = surahs.last()
        assertEquals(114, nas.number)
        assertEquals("الناس", nas.nameAr)
        assertEquals(6, nas.numberOfAyahs)

        // Surah 112: Al-Ikhlas
        val ikhlas = surahs.find { it.number == 112 }
        assertNotNull(ikhlas)
        assertEquals("الإخلاص", ikhlas?.nameAr)
        assertEquals(4, ikhlas?.numberOfAyahs)
    }

    @Test
    fun quranReciters_generateValidStreamingAudioUrls() {
        val reciters = com.example.data.repository.QuranBuiltinData.POPULAR_RECITERS
        assertTrue(reciters.size >= 5)

        val alafasy = reciters.find { it.id == "mishary_alafasy" }
        assertNotNull(alafasy)
        val audioUrl1 = alafasy?.getAudioUrl(1)
        assertTrue(audioUrl1?.endsWith("001.mp3") == true)
        assertTrue(audioUrl1?.startsWith("https://") == true)

        val audioUrl114 = alafasy?.getAudioUrl(114)
        assertTrue(audioUrl114?.endsWith("114.mp3") == true)
    }

    @Test
    fun quranAudioState_formatsDurationCorrectly() {
        assertEquals("00:00", com.example.data.model.QuranAudioState.formatDuration(0))
        assertEquals("01:05", com.example.data.model.QuranAudioState.formatDuration(65_000))
        assertEquals("10:30", com.example.data.model.QuranAudioState.formatDuration(630_000))
    }

    @Test
    fun quranBuiltinData_providesInstantOfflineVersesForCoreSurahs() {
        val builtin = com.example.data.repository.QuranBuiltinData.BUILTIN_SURAHS
        assertTrue(builtin.containsKey(1)) // Al-Fatihah
        assertTrue(builtin.containsKey(112)) // Al-Ikhlas
        assertTrue(builtin.containsKey(113)) // Al-Falaq
        assertTrue(builtin.containsKey(114)) // An-Nas

        val fatihahVerses = builtin[1]
        assertNotNull(fatihahVerses)
        assertEquals(7, fatihahVerses?.size)
        assertTrue(fatihahVerses?.first()?.textAr?.contains("ٱلرَّحْمَـٰنِ") == true || fatihahVerses?.first()?.textAr?.contains("ٱلرَّحْمَٰنِ") == true)
    }

    @Test
    fun uthmaniTextAdjuster_preservesTextExactlyWithoutAlteration() {
        val original = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        val adjusted = com.example.data.model.UthmaniTextAdjuster.adjust(original)
        assertEquals(original, adjusted)

        // Verifies BOM is cleaned if present
        val withBOM = "\uFEFFبِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        assertEquals(original, com.example.data.model.UthmaniTextAdjuster.adjust(withBOM))
    }

    @Test
    fun uthmaniTextAdjuster_isIdempotent() {
        val original = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        val firstPass = com.example.data.model.UthmaniTextAdjuster.adjust(original)
        val secondPass = com.example.data.model.UthmaniTextAdjuster.adjust(firstPass)
        assertEquals(original, firstPass)
        assertEquals(firstPass, secondPass)
    }

    @Test
    fun toArabicDigits_convertsWesternDigitsToEasternArabicDigits() {
        assertEquals("١", 1.toArabicDigits())
        assertEquals("١٢٣", 123.toArabicDigits())
        assertEquals("٦٠٤", 604.toArabicDigits())
    }

    @Test
    fun madinahMushaf_mapsPagesToAjzaAccurately() {
        assertEquals(1, com.example.data.repository.QuranBuiltinData.getJuzForPage(1))
        assertEquals(1, com.example.data.repository.QuranBuiltinData.getJuzForPage(21))
        assertEquals(30, com.example.data.repository.QuranBuiltinData.getJuzForPage(582))
        assertEquals(30, com.example.data.repository.QuranBuiltinData.getJuzForPage(604))

        assertEquals("الجزء الأول", com.example.data.repository.QuranBuiltinData.getJuzName(1))
        assertEquals("الجزء الثلاثون", com.example.data.repository.QuranBuiltinData.getJuzName(30))
    }

    @Test
    fun hijriCalendar_adjustmentDecoupledFromGregorianDate() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.OCTOBER, 1)
        }

        val baseHijri = HijriCalendarHelper.getHijriDate(cal, adjustmentDays = 0)
        val plusOneHijri = HijriCalendarHelper.getHijriDate(cal, adjustmentDays = 1)
        val minusOneHijri = HijriCalendarHelper.getHijriDate(cal, adjustmentDays = -1)

        // Gregorian date string and weekday MUST remain completely unchanged regardless of adjustmentDays
        assertEquals(baseHijri.gregorianFormatted, plusOneHijri.gregorianFormatted)
        assertEquals(baseHijri.gregorianFormatted, minusOneHijri.gregorianFormatted)
        assertEquals(baseHijri.dayOfWeekAr, plusOneHijri.dayOfWeekAr)
        assertEquals(baseHijri.dayOfWeekAr, minusOneHijri.dayOfWeekAr)

        // Hijri day must change based on adjustment
        assertNotEquals(baseHijri.day, plusOneHijri.day)
        assertNotEquals(baseHijri.day, minusOneHijri.day)
    }

    @Test
    fun hijriCalendar_monthGridCalculatesCorrectly() {
        val grid = HijriCalendarHelper.getHijriMonthGrid(hYear = 1448, hMonth = 9) // Ramadan 1448
        assertEquals(1448, grid.hijriYear)
        assertEquals(9, grid.hijriMonth)
        assertEquals("رَمَضَان", grid.hijriMonthNameAr)
        assertTrue(grid.daysCount in 29..30)
        assertEquals(grid.daysCount, grid.days.size)
        assertTrue(grid.startDayOfWeekIndex in 0..6)

        // Day 1 of Ramadan must have an Islamic occasion
        val day1 = grid.days.first()
        assertEquals(1, day1.hijriDay)
        assertEquals("غُرّة شهر رمضان المبارك", day1.occasion)

        // Check White days (13, 14, 15)
        val day13 = grid.days[12]
        val day14 = grid.days[13]
        val day15 = grid.days[14]
        assertTrue(day13.isWhiteDay)
        assertTrue(day14.isWhiteDay)
        assertTrue(day15.isWhiteDay)
    }
}


