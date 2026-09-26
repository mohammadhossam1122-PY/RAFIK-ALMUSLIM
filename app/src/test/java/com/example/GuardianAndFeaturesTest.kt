package com.example

import com.example.guardian.ContentFilterEngine
import com.example.guardian.ViolationCategory
import com.example.security.SecurityManager
import com.example.service.QiblaCalculator
import com.example.ui.components.TajweedAnnotator
import androidx.compose.ui.graphics.Color
import org.junit.Assert.*
import org.junit.Test

class GuardianAndFeaturesTest {

    @Test
    fun testContentFilterEngine_detectsArabicProfanity() {
        val test1 = ContentFilterEngine.checkText("يا كلب يا حقير")
        assertTrue("Should detect profane words", test1.isViolating)
        assertEquals(ViolationCategory.PROFANITY, test1.category)

        val test2 = ContentFilterEngine.checkText("سافل ومنحط")
        assertTrue("Should detect insults", test2.isViolating)
    }

    @Test
    fun testContentFilterEngine_sanitizeProfanityRemovesOnlyInsult() {
        val input = "السلام عليكم يا أخي يا كلب كيف حالك يا حمار و أراك غدا"
        val output = ContentFilterEngine.sanitizeProfanity(input)
        assertEquals("السلام عليكم يا أخي كيف حالك و أراك غدا", output)
        assertFalse("Insult 'كلب' should be removed", output.contains("كلب"))
        assertFalse("Insult 'حمار' should be removed", output.contains("حمار"))
        assertTrue("Rest of sentence must remain intact", output.contains("السلام عليكم يا أخي"))
        assertTrue("Rest of sentence must remain intact", output.contains("كيف حالك"))
    }

    @Test
    fun testContentFilterEngine_detectsEnglishProfanity() {
        val test = ContentFilterEngine.checkText("what the fuck is this")
        assertTrue("Should detect English profanity", test.isViolating)
        assertEquals(ViolationCategory.PROFANITY, test.category)
    }

    @Test
    fun testContentFilterEngine_detectsAdultSearch() {
        val test = ContentFilterEngine.checkText("مواقع اباحية ساخنة")
        assertTrue("Should detect adult search query", test.isViolating)
        assertEquals(ViolationCategory.ADULT_SEARCH, test.category)
    }

    @Test
    fun testContentFilterEngine_detectsBlasphemy() {
        val test = ContentFilterEngine.checkText("سب الدين والعياذ بالله")
        assertTrue("Should detect blasphemy", test.isViolating)
        assertEquals(ViolationCategory.BLASPHEMY, test.category)
    }

    @Test
    fun testContentFilterEngine_allowsCleanAndSacredText() {
        val clean1 = ContentFilterEngine.checkText("الحمد لله رب العالمين الرحمن الرحيم")
        assertFalse("Sacred text must not be flagged", clean1.isViolating)

        val clean2 = ContentFilterEngine.checkText("سبحان الله وبحمده سبحان الله العظيم")
        assertFalse("Dhikr must not be flagged", clean2.isViolating)

        val clean3 = ContentFilterEngine.checkText("سورة البقرة صفحة 2")
        assertFalse("Quran search query must not be flagged", clean3.isViolating)
    }

    @Test
    fun testContentFilterEngine_whitelistedDomainsAndPackagesNeverBlocked() {
        val whitelistedDomains = listOf(
            "bsky.app", "dailymotion.com", "discord.com", "disneyplus.com",
            "facebook.com", "fandom.com", "imgur.com", "instagram.com",
            "linkedin.com", "netflix.com", "pinterest.com", "primevideo.com",
            "reddit.com", "tiktok.com", "tumblr.com", "twitch.tv",
            "whatsapp.com", "x.com", "xkcd.com", "youtube.com"
        )

        for (domain in whitelistedDomains) {
            assertTrue("Domain $domain should be identified as whitelisted", ContentFilterEngine.isWhitelistedDomain(domain))
            val urlCheck = ContentFilterEngine.checkText("https://$domain/watch?v=12345")
            assertFalse("URL for $domain must not be flagged as violating", urlCheck.isViolating)
        }

        val whitelistedPackages = listOf(
            "com.google.android.youtube",
            "com.whatsapp",
            "com.facebook.katana",
            "com.instagram.android",
            "com.twitter.android",
            "com.discord",
            "com.reddit.frontpage",
            "com.zhiliaoapp.musically"
        )
        for (pkg in whitelistedPackages) {
            assertTrue("Package $pkg should be identified as whitelisted", ContentFilterEngine.isWhitelistedPackage(pkg))
        }
    }

    @Test
    fun testContentFilterEngine_normalizationHandlesTashkeelAndAlef() {
        val normalized = ContentFilterEngine.normalizeText("أَلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَالَمِينَ")
        assertFalse("Diacritics must be removed", normalized.contains("َ"))
        assertFalse("Diacritics must be removed", normalized.contains("ِ"))
        assertTrue(normalized.startsWith("الحمد"))
    }

    @Test
    fun testSecurityManager_saltedPinHashing() {
        val pin = "1234"
        val salt = SecurityManager.generateSalt()
        assertNotNull(salt)
        assertTrue(salt.length >= 16)

        val hash1 = SecurityManager.hashPin(pin, salt)
        val hash2 = SecurityManager.hashPin(pin, salt)
        val wrongHash = SecurityManager.hashPin("9999", salt)

        assertEquals("Same PIN and Salt must yield identical hash", hash1, hash2)
        assertNotEquals("Different PIN must yield different hash", hash1, wrongHash)
    }

    @Test
    fun testQiblaCalculator_accuracy() {
        // Cairo, Egypt: Latitude ~30.0444, Longitude ~31.2357 -> Qibla is roughly 136 degrees SE
        val cairoQibla = QiblaCalculator.calculateQiblaAngle(30.0444, 31.2357)
        assertTrue("Cairo Qibla angle should be between 130 and 145 degrees", cairoQibla in 130.0..145.0)

        // London, UK: Latitude ~51.5074, Longitude ~ -0.1278 -> Qibla is roughly 119 degrees ESE
        val londonQibla = QiblaCalculator.calculateQiblaAngle(51.5074, -0.1278)
        assertTrue("London Qibla angle should be between 115 and 125 degrees", londonQibla in 115.0..125.0)
    }

    @Test
    fun testTajweedAnnotator_formatting() {
        val sampleVerse = "إِنَّ ٱللَّهَ مَعَ ٱلصَّٰبِرِينَ"
        val annotated = TajweedAnnotator.formatTajweed(sampleVerse, Color.Black, isTajweedEnabled = true)
        assertEquals(sampleVerse, annotated.text)
    }

    @Test
    fun testAppThemeMode_valuesAndDefaults() {
        val modes = com.example.ui.theme.AppThemeMode.entries
        assertEquals(3, modes.size)
        assertTrue(modes.contains(com.example.ui.theme.AppThemeMode.SYSTEM))
        assertTrue(modes.contains(com.example.ui.theme.AppThemeMode.LIGHT))
        assertTrue(modes.contains(com.example.ui.theme.AppThemeMode.DARK))

        val defaultState = com.example.ui.NoorUiState()
        assertEquals(com.example.ui.theme.AppThemeMode.SYSTEM, defaultState.themeMode)
    }
}
