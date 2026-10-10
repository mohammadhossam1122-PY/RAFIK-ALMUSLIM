package com.example

import com.example.guardian.ContentFilterEngine
import com.example.guardian.ViolationCategory
import com.example.security.SecurityManager
import com.example.service.QiblaCalculator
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

        // Legitimate search queries MUST remain 100% untouched by sanitization!
        val searchInput = "أريد البحث عن صورة كلب جميلة"
        val searchOutput = ContentFilterEngine.sanitizeProfanity(searchInput)
        assertEquals("Legitimate animal queries must not be altered", searchInput, searchOutput)
    }

    @Test
    fun testContentFilterEngine_contextualAnimalTermsAllowedInSearchAndBlockedInAbuse() {
        // 1. Legitimate search, informational, educational, and Quranic queries (MUST BE SAFE)
        val safeQueries = listOf(
            "صورة كلب",
            "صور كلاب",
            "كلب",
            "الكلب",
            "كلاب للبيع",
            "كلب هاسكي",
            "أنواع الكلاب وأسعارها",
            "طعام كلاب بيطري",
            "تدريب الكلاب على الحراسة",
            "حكم تربية الكلاب في الإسلام",
            "وكلبهم باسط ذراعيه بالوصيد",
            "حمار وحشي أفريقي",
            "خنزير بري في الغابة",
            "عالم الحيوان للأطفال",
            "حيوان أليف لطيف",
            "صوت القرد في الحديقة"
        )
        for (q in safeQueries) {
            val res = ContentFilterEngine.checkText(q)
            assertFalse("Query '$q' should be recognized as safe and allowed", res.isViolating)
        }

        // 2. Direct personal abuse and curses using animal words (MUST BE BLOCKED)
        val abusiveQueries = listOf(
            "يا كلب",
            "ياكلب",
            "يا حمار",
            "ياحمار",
            "يا خنزير",
            "ياخنزير",
            "يا حيوان",
            "ياحيوان",
            "يا قرد",
            "انت كلب",
            "أنت حمار",
            "إنك خنزير",
            "هو حيوان",
            "ابن الكلب",
            "ولاد الكلب",
            "ابن الحمار",
            "كلب حقير",
            "حمار غبي",
            "يلعن كلبك"
        )
        for (q in abusiveQueries) {
            val res = ContentFilterEngine.checkText(q)
            assertTrue("Abusive phrase '$q' must be detected as a violation", res.isViolating)
            assertEquals("Abusive phrase '$q' must be categorized as PROFANITY", ViolationCategory.PROFANITY, res.category)
        }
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
    fun testAppThemeMode_valuesAndDefaults() {
        val modes = com.example.ui.theme.AppThemeMode.entries
        assertEquals(3, modes.size)
        assertTrue(modes.contains(com.example.ui.theme.AppThemeMode.SYSTEM))
        assertTrue(modes.contains(com.example.ui.theme.AppThemeMode.LIGHT))
        assertTrue(modes.contains(com.example.ui.theme.AppThemeMode.DARK))

        val defaultState = com.example.ui.RafiqUiState()
        assertEquals(com.example.ui.theme.AppThemeMode.SYSTEM, defaultState.themeMode)
    }

    @Test
    fun testAppThemePreset_customThemePresetAndModes() {
        val presets = com.example.ui.theme.AppThemePreset.entries
        assertEquals(5, presets.size)
        assertTrue(presets.contains(com.example.ui.theme.AppThemePreset.MIDNIGHT_NAVY))
        assertTrue(presets.contains(com.example.ui.theme.AppThemePreset.EMERALD))
        assertTrue(presets.contains(com.example.ui.theme.AppThemePreset.WARM_SAND))
        assertTrue(presets.contains(com.example.ui.theme.AppThemePreset.OLED_BLACK))
        assertTrue(presets.contains(com.example.ui.theme.AppThemePreset.CUSTOM))

        assertEquals(com.example.ui.theme.AppThemePreset.MIDNIGHT_NAVY, com.example.ui.theme.AppThemePreset.fromId("MIDNIGHT_NAVY"))
        assertEquals(com.example.ui.theme.AppThemePreset.CUSTOM, com.example.ui.theme.AppThemePreset.fromId("CUSTOM"))
        assertEquals(com.example.ui.theme.AppThemePreset.MIDNIGHT_NAVY, com.example.ui.theme.AppThemePreset.fromId("UNKNOWN_ID"))
        assertEquals(com.example.ui.theme.AppThemePreset.MIDNIGHT_NAVY, com.example.ui.theme.AppThemePreset.fromId(null))

        assertTrue(com.example.ui.theme.CURATED_PRIMARY_SWATCHES.isNotEmpty())
        assertTrue(com.example.ui.theme.CURATED_ACCENT_SWATCHES.isNotEmpty())
    }

    @Test
    fun testCustomBackgroundMode_entriesAndResolutions() {
        val bgModes = com.example.ui.theme.CustomBackgroundMode.entries
        assertEquals(5, bgModes.size)
        assertTrue(bgModes.contains(com.example.ui.theme.CustomBackgroundMode.OLED_BLACK))
        assertTrue(bgModes.contains(com.example.ui.theme.CustomBackgroundMode.MIDNIGHT_NAVY))
        assertTrue(bgModes.contains(com.example.ui.theme.CustomBackgroundMode.CHARCOAL))
        assertTrue(bgModes.contains(com.example.ui.theme.CustomBackgroundMode.WARM_EARTH))
        assertTrue(bgModes.contains(com.example.ui.theme.CustomBackgroundMode.LIGHT_IVORY))

        assertEquals(com.example.ui.theme.CustomBackgroundMode.OLED_BLACK, com.example.ui.theme.CustomBackgroundMode.fromId("OLED_BLACK"))
        assertEquals(com.example.ui.theme.CustomBackgroundMode.LIGHT_IVORY, com.example.ui.theme.CustomBackgroundMode.fromId("LIGHT_IVORY"))
        assertEquals(com.example.ui.theme.CustomBackgroundMode.MIDNIGHT_NAVY, com.example.ui.theme.CustomBackgroundMode.fromId("INVALID"))
        assertEquals(com.example.ui.theme.CustomBackgroundMode.MIDNIGHT_NAVY, com.example.ui.theme.CustomBackgroundMode.fromId(null))
    }

    @Test
    fun testBuildCustomColorScheme_generatesConsistentColorSchemes() {
        val primary = Color(0xFF0F603E)
        val accent = Color(0xFFF5C757)

        // Dark custom scheme
        val darkScheme = com.example.ui.theme.buildCustomColorScheme(
            primaryColor = primary,
            accentColor = accent,
            bgMode = com.example.ui.theme.CustomBackgroundMode.MIDNIGHT_NAVY,
            isDark = true
        )
        assertNotNull(darkScheme)
        assertEquals(primary, darkScheme.primaryContainer)
        assertEquals(accent, darkScheme.secondary)

        // Light ivory scheme
        val lightScheme = com.example.ui.theme.buildCustomColorScheme(
            primaryColor = primary,
            accentColor = accent,
            bgMode = com.example.ui.theme.CustomBackgroundMode.LIGHT_IVORY,
            isDark = true
        )
        assertNotNull(lightScheme)
        assertEquals(primary, lightScheme.primary)

        // Light mode test
        val lightModeScheme = com.example.ui.theme.buildCustomColorScheme(
            primaryColor = primary,
            accentColor = accent,
            bgMode = com.example.ui.theme.CustomBackgroundMode.CHARCOAL,
            isDark = false
        )
        assertNotNull(lightModeScheme)
        assertEquals(primary, lightModeScheme.primary)
    }

    @Test
    fun testIslamicKnowledgeBase_coverageAndEvidences() {
        val kb = com.example.ui.components.ISLAMIC_KNOWLEDGE_BASE
        assertTrue("Knowledge base should contain at least 15 verified Q&As", kb.size >= 15)

        val categories = kb.map { it.category }.distinct()
        assertTrue("Must cover أحكام الصلاة", categories.contains("أحكام الصلاة"))
        assertTrue("Must cover الطهارة", categories.contains("الطهارة"))
        assertTrue("Must cover الصيام", categories.contains("الصيام"))
        assertTrue("Must cover الاستخارة", categories.any { it.contains("الاستخارة") })
        assertTrue("Must cover تفسير القرآن", categories.contains("تفسير القرآن"))
        assertTrue("Must cover الأذكار المأثورة", categories.contains("الأذكار المأثورة"))

        for (item in kb) {
            assertTrue("Question title should not be blank", item.questionTitle.isNotBlank())
            assertTrue("Keywords must not be empty", item.keywords.isNotEmpty())
            assertTrue("Answer must not be blank", item.answer.isNotBlank())
            assertTrue("Answer length should be substantial", item.answer.length > 50)
        }
    }

    @Test
    fun testGenerateContextualIslamicAnswer_variousTopics() {
        val prayerAnswer = com.example.ui.components.generateContextualIslamicAnswer("ما فضل المحافظة على الصلاة؟")
        assertTrue(prayerAnswer.contains("الصلاة"))

        val quranAnswer = com.example.ui.components.generateContextualIslamicAnswer("كيف أتدبر القرآن الكريم والمصحف؟")
        assertTrue(quranAnswer.contains("القرآن"))

        val fastingAnswer = com.example.ui.components.generateContextualIslamicAnswer("ما هي سنن صيام رمضان؟")
        assertTrue(fastingAnswer.contains("الصيام"))

        val duaAnswer = com.example.ui.components.generateContextualIslamicAnswer("أريد أدعية مستجابة لقضاء الحاجة")
        assertTrue(duaAnswer.contains("الدعاء"))

        val zakatAnswer = com.example.ui.components.generateContextualIslamicAnswer("كيف أحسب زكاة المال والصدقة؟")
        assertTrue(zakatAnswer.contains("الزكاة"))

        val tawbahAnswer = com.example.ui.components.generateContextualIslamicAnswer("كيف أتوب من الذنوب وما هي شروط التوبة؟")
        assertTrue(tawbahAnswer.contains("التوبة"))

        val hajjAnswer = com.example.ui.components.generateContextualIslamicAnswer("ما هي مناسك الحج والعمرة؟")
        assertTrue(hajjAnswer.contains("العمرة") || hajjAnswer.contains("الحج"))

        val istikharaAnswer = com.example.ui.components.generateContextualIslamicAnswer("كيف أصلي صلاة الاستخارة؟")
        assertTrue(istikharaAnswer.contains("الاستخارة"))

        val dhikrAnswer = com.example.ui.components.generateContextualIslamicAnswer("ما أجر التسبيح والذكر؟")
        assertTrue(dhikrAnswer.contains("الذكر"))

        val parentsAnswer = com.example.ui.components.generateContextualIslamicAnswer("ما فضل بر الوالدين والإحسان إليهما؟")
        assertTrue(parentsAnswer.contains("الوالدين"))

        val patienceAnswer = com.example.ui.components.generateContextualIslamicAnswer("أنا في هم وضيق وبلاء شديد وأحتاج إلى الصبر")
        assertTrue(patienceAnswer.contains("الصبر"))

        val mannersAnswer = com.example.ui.components.generateContextualIslamicAnswer("ما فضل حسن الخلق والأدب والمعاملة الحسنة؟")
        assertTrue(mannersAnswer.contains("الخلق"))

        val afterlifeAnswer = com.example.ui.components.generateContextualIslamicAnswer("تذكر الموت وحضور الجنازة والاستعداد للآخرة")
        assertTrue(afterlifeAnswer.contains("الموت"))

        val generalAnswer = com.example.ui.components.generateContextualIslamicAnswer("موضوع غير معروف بتاتا")
        assertTrue(generalAnswer.contains("بارك الله فيك"))
    }
}

