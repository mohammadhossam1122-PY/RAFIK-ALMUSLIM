package com.example.guardian

import android.content.Context
import android.content.SharedPreferences
import java.util.regex.Pattern

/**
 * Result of content moderation analysis.
 */
data class FilterResult(
    val isViolating: Boolean,
    val matchedWord: String? = null,
    val category: ViolationCategory = ViolationCategory.NONE
)

enum class ViolationCategory(val titleAr: String) {
    NONE("سليم"),
    PROFANITY("شتائم وألفاظ نابية"),
    ADULT_SEARCH("بحث عن محتوى غير لائق ومواقع إباحية"),
    DATING("مواقع وتطبيقات تعارف ومواعدة"),
    GAMBLING("مراهنات وقمار وكازينو"),
    PROXY_VPN("محاولة تجاوز الحظر وبروكسي وVPN"),
    BLASPHEMY("ازدراء أديان وإساءة للمقدسات"),
    DRUGS_GAMBLING("مخدرات ومراهنات"),
    CUSTOM_BLOCKED("كلمة محظورة مخصصة")
}

/**
 * High-performance, offline-first content moderation and profanity filter engine.
 * Handles Arabic character normalization, regex sanitization, dynamic asset dictionaries, and custom blacklists.
 */
object ContentFilterEngine {

    private const val PREFS_NAME = "noor_guardian_prefs"
    private const val KEY_CUSTOM_WORDS = "guardian_custom_words"
    private const val KEY_GUARDIAN_ENABLED = "guardian_enabled"
    private const val KEY_AUTO_ERASE = "guardian_auto_erase"
    private const val KEY_CLOSE_PAGE = "guardian_close_page"
    private const val KEY_VIBRATION = "guardian_vibration"

    // Arabic diacritics / tashkeel regex
    private val TASHKEEL_REGEX = Pattern.compile("[\\u064B-\\u0652\\u0670\\u0640]")

    // Built-in baseline Arabic & English profanity / slur dictionaries (fallback & offline core)
    private val ARABIC_PROFANITY_ROOTS = setOf(
        "شتم", "لعن", "سب", "كلب", "حمار", "حقير", "سافل", "واطي", "منحط",
        "تفو", "يلعن", "قذر", "نجس", "ياكلب", "ياحمار", "ياحقير", "ياسافل",
        "خنزير", "عرص", "شرموط", "شرموطة", "قحبة", "منيك", "منيوك", "كس",
        "طيز", "زب", "سكس", "بورن", "نيك", "تناك", "ديوس", "لوطي", "مخنث",
        "عرصة", "خول", "ميبون", "فاسق", "فاجر", "ابن الكلب", "ابن الحرام",
        "ابن القحبة", "ابن الشرموطة", "ياواطي", "يانجس", "ياخنزير", "لعنة"
    )

    private val ADULT_SEARCH_PATTERNS = listOf(
        "سكس", "بورن", "porn", "xxx", "sex", "افلام للكبار", "مقاطع ساخنة",
        "صور عارية", "مواقع اباحية", "مواقع إباحية", "افلام اباحية", "رقص ساخن",
        "مؤخرة", "ثدي", "عري", "شواذ", "لواط", "سحاق", "نيك مباشر", "مساج جنسي",
        "تعارف بنات", "كاميرات جنس", "مكالمات جنسية", "nude", "erotic", "adult"
    )

    private val BLASPHEMY_PATTERNS = listOf(
        "سب الله", "يلعن الله", "يلعن الدين", "سب الدين", "يلعن ربك", "يلعن دينك",
        "سب الرسول", "يلعن النبي", "استهزاء بالقران", "استهزاء بالقرآن", "سب الذات الالهية", "سب الذات الإلهية"
    )

    private val ENGLISH_PROFANITIES = setOf(
        "fuck", "fucking", "shit", "bitch", "asshole", "bastard", "dick",
        "pussy", "cunt", "motherfucker", "whore", "slut", "cock", "porn",
        "porno", "nude", "boobs", "blowjob", "sex"
    )

    // 20 Explicitly Whitelisted & Allowed Apps and Websites (User Exempted Services)
    val WHITELISTED_DOMAINS = setOf(
        "bsky.app",
        "dailymotion.com",
        "discord.com",
        "disneyplus.com",
        "facebook.com",
        "fandom.com",
        "imgur.com",
        "instagram.com",
        "linkedin.com",
        "netflix.com",
        "pinterest.com",
        "primevideo.com",
        "reddit.com",
        "tiktok.com",
        "tumblr.com",
        "twitch.tv",
        "whatsapp.com",
        "x.com",
        "xkcd.com",
        "youtube.com"
    )

    val WHITELISTED_PACKAGES = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "com.facebook.katana",
        "com.facebook.orca",
        "com.facebook.lite",
        "com.instagram.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.google.android.youtube",
        "com.google.android.apps.youtube.music",
        "com.twitter.android",
        "com.discord",
        "com.reddit.frontpage",
        "com.netflix.mediaclient",
        "com.disney.disneyplus",
        "com.amazon.avod.thirdpartyclient",
        "tv.twitch.android.app",
        "com.pinterest",
        "com.linkedin.android",
        "com.tumblr",
        "com.imgur.mobile",
        "app.bsky.android",
        "com.dailymotion.videoplayer"
    )

    fun isWhitelistedDomain(domainOrUrl: String?): Boolean {
        if (domainOrUrl.isNullOrBlank()) return false
        val lower = domainOrUrl.trim().lowercase()
        return WHITELISTED_DOMAINS.any { d ->
            lower == d ||
            lower.startsWith("https://$d") ||
            lower.startsWith("http://$d") ||
            lower.startsWith("www.$d") ||
            lower.contains("://$d") ||
            lower.contains("://www.$d") ||
            lower.contains("/$d") ||
            lower.endsWith(".$d") ||
            lower.contains("$d/") ||
            lower.contains("$d?")
        }
    }

    fun isWhitelistedPackage(pkg: String?): Boolean {
        if (pkg.isNullOrBlank()) return false
        return WHITELISTED_PACKAGES.contains(pkg.trim().lowercase())
    }

    // Dynamic sets loaded from assets/guardian_blacklist.json
    private val loadedArabicProfanities = mutableSetOf<String>()
    private val loadedAdultPatterns = mutableSetOf<String>()
    private val loadedDatingDomains = mutableSetOf<String>()
    private val loadedGamblingDomains = mutableSetOf<String>()
    private val loadedProxyVpnDomains = mutableSetOf<String>()
    private val loadedBlockedIps = mutableSetOf<String>()
    private val loadedUrlRegexPatterns = mutableListOf<Pair<Pattern, ViolationCategory>>()
    private val loadedBlasphemyPatterns = mutableSetOf<String>()
    private val loadedDrugsGambling = mutableSetOf<String>()
    private val loadedEnglishProfanities = mutableSetOf<String>()

    private val customWords = mutableSetOf<String>()
    @Volatile private var isInitialized = false

    fun init(context: Context) {
        val prefs = getPrefs(context)
        val saved = prefs.getStringSet(KEY_CUSTOM_WORDS, emptySet()) ?: emptySet()
        synchronized(customWords) {
            customWords.clear()
            customWords.addAll(saved)
        }

        loadBlacklistFromAssets(context)
        isInitialized = true
    }

    private fun loadBlacklistFromAssets(context: Context) {
        try {
            val inputStream = context.assets.open("guardian_blacklist.json")
            val jsonString = inputStream.bufferedReader().use { it.readText() }
            val root = org.json.JSONObject(jsonString)
            val categories = root.optJSONObject("categories") ?: return

            fun readArray(catKey: String, arrayKey: String, targetSet: MutableSet<String>, normalize: Boolean = true) {
                val catObj = categories.optJSONObject(catKey) ?: return
                val arr = catObj.optJSONArray(arrayKey) ?: return
                synchronized(targetSet) {
                    targetSet.clear()
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i, "").trim().lowercase()
                        if (item.isNotBlank()) {
                            targetSet.add(if (normalize) normalizeText(item) else item)
                        }
                    }
                }
            }

            readArray("arabic_profanity", "words", loadedArabicProfanities, normalize = true)
            readArray("adult_and_pornographic", "words", loadedAdultPatterns, normalize = false)
            readArray("dating_and_hookup", "domains", loadedDatingDomains, normalize = false)
            readArray("gambling_and_betting", "domains", loadedGamblingDomains, normalize = false)
            readArray("gambling_and_betting", "words", loadedDrugsGambling, normalize = true)
            readArray("proxy_vpn_bypass", "domains", loadedProxyVpnDomains, normalize = false)
            readArray("proxy_vpn_bypass", "ips", loadedBlockedIps, normalize = false)
            readArray("blasphemy_and_sacrilege", "words", loadedBlasphemyPatterns, normalize = true)
            readArray("gambling_and_drugs", "words", loadedDrugsGambling, normalize = true)
            readArray("english_profanity", "words", loadedEnglishProfanities, normalize = false)

            // Compile URL Patterns
            val patternCat = categories.optJSONObject("url_query_patterns")
            val patternArr = patternCat?.optJSONArray("patterns")
            if (patternArr != null) {
                synchronized(loadedUrlRegexPatterns) {
                    loadedUrlRegexPatterns.clear()
                    for (i in 0 until patternArr.length()) {
                        val raw = patternArr.optString(i, "").trim()
                        if (raw.isNotBlank()) {
                            val category = when {
                                raw.contains("bet") || raw.contains("gamble") || raw.contains("lotter") || raw.contains("lotto") || raw.contains("slot") || raw.contains("jack") -> ViolationCategory.GAMBLING
                                raw.contains("proxy") || raw.contains("vpn") -> ViolationCategory.PROXY_VPN
                                else -> ViolationCategory.ADULT_SEARCH
                            }
                            val regexStr = convertWildcardToRegex(raw)
                            try {
                                loadedUrlRegexPatterns.add(Pair(Pattern.compile(regexStr, Pattern.CASE_INSENSITIVE), category))
                            } catch (_: Exception) {}
                        }
                    }
                }
            }
            // Explicitly purge any whitelisted domains from loaded blacklist sets
            fun purgeWhitelisted(set: MutableSet<String>) {
                synchronized(set) {
                    set.removeAll { domain ->
                        WHITELISTED_DOMAINS.any { w -> domain == w || domain.endsWith(".$w") || domain.contains("/$w") }
                    }
                }
            }
            purgeWhitelisted(loadedDatingDomains)
            purgeWhitelisted(loadedGamblingDomains)
            purgeWhitelisted(loadedProxyVpnDomains)
            purgeWhitelisted(loadedAdultPatterns)
        } catch (e: Exception) {
            android.util.Log.e("ContentFilterEngine", "Notice: using built-in dictionaries: ${e.message}")
        }
    }

    private fun convertWildcardToRegex(wildcard: String): String {
        val s = wildcard.replace(".", "\\.")
            .replace("*.*", ".*")
            .replace("*", ".*")
        return ".*$s.*"
    }

    fun getTotalBlockedTermsCount(): Int {
        var count = ARABIC_PROFANITY_ROOTS.size + ADULT_SEARCH_PATTERNS.size + ENGLISH_PROFANITIES.size + BLASPHEMY_PATTERNS.size
        synchronized(loadedArabicProfanities) { count += loadedArabicProfanities.size }
        synchronized(loadedAdultPatterns) { count += loadedAdultPatterns.size }
        synchronized(loadedDatingDomains) { count += loadedDatingDomains.size }
        synchronized(loadedGamblingDomains) { count += loadedGamblingDomains.size }
        synchronized(loadedProxyVpnDomains) { count += loadedProxyVpnDomains.size }
        synchronized(loadedBlockedIps) { count += loadedBlockedIps.size }
        synchronized(loadedUrlRegexPatterns) { count += loadedUrlRegexPatterns.size }
        synchronized(loadedBlasphemyPatterns) { count += loadedBlasphemyPatterns.size }
        synchronized(loadedDrugsGambling) { count += loadedDrugsGambling.size }
        synchronized(loadedEnglishProfanities) { count += loadedEnglishProfanities.size }
        synchronized(customWords) { count += customWords.size }
        return count
    }

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun isGuardianEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_GUARDIAN_ENABLED, true)
    }

    fun setGuardianEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_GUARDIAN_ENABLED, enabled).apply()
    }

    fun isAutoEraseEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_AUTO_ERASE, true)
    }

    fun setAutoEraseEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_AUTO_ERASE, enabled).apply()
    }

    fun isClosePageEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_CLOSE_PAGE, true)
    }

    fun setClosePageEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_CLOSE_PAGE, enabled).apply()
    }

    fun isVibrationEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_VIBRATION, true)
    }

    fun setVibrationEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_VIBRATION, enabled).apply()
    }

    fun getCustomWords(context: Context): Set<String> {
        return getPrefs(context).getStringSet(KEY_CUSTOM_WORDS, emptySet())?.toSet() ?: emptySet()
    }

    fun addCustomWord(context: Context, word: String): Boolean {
        val clean = normalizeText(word)
        if (clean.isBlank()) return false
        val prefs = getPrefs(context)
        val current = prefs.getStringSet(KEY_CUSTOM_WORDS, mutableSetOf())?.toMutableSet() ?: mutableSetOf()
        current.add(clean)
        prefs.edit().putStringSet(KEY_CUSTOM_WORDS, current).apply()
        synchronized(customWords) { customWords.add(clean) }
        return true
    }

    fun removeCustomWord(context: Context, word: String): Boolean {
        val clean = normalizeText(word)
        val prefs = getPrefs(context)
        val current = prefs.getStringSet(KEY_CUSTOM_WORDS, mutableSetOf())?.toMutableSet() ?: mutableSetOf()
        val removed = current.remove(clean)
        prefs.edit().putStringSet(KEY_CUSTOM_WORDS, current).apply()
        synchronized(customWords) { customWords.remove(clean) }
        return removed
    }

    /**
     * Normalizes Arabic text by removing tashkeel, tatweel, normalizing alef, teh marbuta, and repeated chars.
     */
    fun normalizeText(input: String?): String {
        if (input.isNullOrBlank()) return ""
        var text = input.trim().lowercase()

        // 1. Remove diacritics & tatweel
        text = TASHKEEL_REGEX.matcher(text).replaceAll("")

        // 2. Normalize Alefs
        text = text.replace(Regex("[إأآٱ]"), "ا")

        // 3. Normalize Teh Marbuta and Heh
        text = text.replace('ة', 'ه')

        // 4. Normalize Ya and Alef Maksura
        text = text.replace('ى', 'ي')

        // 5. Deduplicate excessive repeated Arabic letters (e.g. سسسس -> س), preserving English patterns like "xxx"
        text = text.replace(Regex("([\\u0600-\\u06FF])\\1{2,}"), "$1")

        return text
    }

    /**
     * Removes ONLY the profane words and abusive phrases from the given text,
     * preserving all surrounding sentence context and other words typed by the user.
     */
    fun sanitizeProfanity(text: String?): String {
        if (text.isNullOrBlank()) return ""

        var result: String = text

        // Collect all profanities: baseline + dynamic + custom
        val allProfanities = mutableSetOf<String>()
        allProfanities.addAll(ARABIC_PROFANITY_ROOTS)
        allProfanities.addAll(ENGLISH_PROFANITIES)
        synchronized(loadedArabicProfanities) { allProfanities.addAll(loadedArabicProfanities) }
        synchronized(loadedEnglishProfanities) { allProfanities.addAll(loadedEnglishProfanities) }
        synchronized(customWords) { allProfanities.addAll(customWords) }

        // Sort descending by length so compound phrases ("ابن الكلب", "يا كلب") are matched before single words ("كلب")
        val sortedList = allProfanities.filter { it.length >= 2 }.sortedByDescending { it.length }

        val tashkeel = "[\\u064B-\\u0652\\u0670\\u0640]*"

        for (word in sortedList) {
            val sb = java.lang.StringBuilder()
            for (ch in word) {
                when (ch) {
                    'إ', 'أ', 'آ', 'ا', 'ٱ' -> sb.append("[إأآاٱ]").append(tashkeel)
                    'ة', 'ه' -> sb.append("[ةه]").append(tashkeel)
                    'ي', 'ى' -> sb.append("[يى]").append(tashkeel)
                    ' ' -> sb.append("\\s+")
                    else -> sb.append(Pattern.quote(ch.toString())).append(tashkeel)
                }
            }
            val wRegex = sb.toString()
            // Match with optional vocative particle "يا ", or prefixes "و", "ف", "ال", "وال"
            val patternStr = "(?:\\b|(?<=[\\s،,.:;!؟?]))(?:(?:يا\\s*)|(?:[وفل]?ال)|[وفكب])?" + wRegex + "(?=\\b|[\\s،,.:;!؟?]|$)"
            try {
                val pattern = Pattern.compile(patternStr, Pattern.CASE_INSENSITIVE)
                result = pattern.matcher(result).replaceAll("")
            } catch (_: Exception) {}
        }

        // Clean up multiple spaces and trim
        return result.replace(Regex("\\s+"), " ").trim()
    }

    /**
     * Inspects arbitrary text, search queries, or URLs to detect profanities, adult sites, gambling, proxies, or inappropriate queries.
     */
    fun checkText(text: String?): FilterResult {
        if (text.isNullOrBlank()) return FilterResult(isViolating = false)

        val rawLower = text.trim().lowercase()
        val normalized = normalizeText(text)
        val words = normalized.split(Regex("[\\s,.:;!؟?_\\-/\\[\\]()]+")).filter { it.isNotBlank() }

        // Whitelist check: If the query or URL belongs to one of the 20 exempted services,
        // bypass all domain, proxy, gambling, adult pattern, and URL regex blocks!
        val isWhitelisted = isWhitelistedDomain(rawLower)
        if (isWhitelisted) {
            // Check Blasphemy & Sacrilege
            for (pattern in BLASPHEMY_PATTERNS) {
                val normPattern = normalizeText(pattern)
                if (normalized.contains(normPattern)) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = pattern,
                        category = ViolationCategory.BLASPHEMY
                    )
                }
            }
            // Check direct profanities
            for (w in words) {
                if (ARABIC_PROFANITY_ROOTS.contains(w) || ENGLISH_PROFANITIES.contains(w)) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = w,
                        category = ViolationCategory.PROFANITY
                    )
                }
            }
            return FilterResult(isViolating = false)
        }

        // 1. Check Custom Blacklist
        synchronized(customWords) {
            for (custom in customWords) {
                if (custom.isNotBlank() && (normalized.contains(custom) || words.contains(custom))) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = custom,
                        category = ViolationCategory.CUSTOM_BLOCKED
                    )
                }
            }
        }

        // 2. Check Blasphemy & Sacrilege (Top priority)
        for (pattern in BLASPHEMY_PATTERNS) {
            val normPattern = normalizeText(pattern)
            if (normalized.contains(normPattern)) {
                return FilterResult(
                    isViolating = true,
                    matchedWord = pattern,
                    category = ViolationCategory.BLASPHEMY
                )
            }
        }
        synchronized(loadedBlasphemyPatterns) {
            for (pattern in loadedBlasphemyPatterns) {
                if (pattern.isNotBlank() && (normalized.contains(pattern) || words.contains(pattern))) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = pattern,
                        category = ViolationCategory.BLASPHEMY
                    )
                }
            }
        }

        // 3. Check Blocked IP Addresses
        synchronized(loadedBlockedIps) {
            for (ip in loadedBlockedIps) {
                if (rawLower.contains(ip)) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = ip,
                        category = ViolationCategory.PROXY_VPN
                    )
                }
            }
        }

        // 4. Check Proxy / VPN Bypass Domains
        synchronized(loadedProxyVpnDomains) {
            for (domain in loadedProxyVpnDomains) {
                if (rawLower.contains(domain)) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = domain,
                        category = ViolationCategory.PROXY_VPN
                    )
                }
            }
        }

        // 5. Check Gambling, Betting & Casino Domains
        synchronized(loadedGamblingDomains) {
            for (domain in loadedGamblingDomains) {
                if (rawLower.contains(domain)) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = domain,
                        category = ViolationCategory.GAMBLING
                    )
                }
            }
        }

        // 6. Check Dating & Hookup Domains
        synchronized(loadedDatingDomains) {
            for (domain in loadedDatingDomains) {
                if (rawLower.contains(domain)) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = domain,
                        category = ViolationCategory.DATING
                    )
                }
            }
        }

        // 7. Check URL Query & Wildcard Regex Patterns
        synchronized(loadedUrlRegexPatterns) {
            for ((regex, cat) in loadedUrlRegexPatterns) {
                if (regex.matcher(rawLower).find() || regex.matcher(normalized).find()) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = regex.pattern(),
                        category = cat
                    )
                }
            }
        }

        // 8. Check Adult & Inappropriate Search Patterns & Domains
        for (pattern in ADULT_SEARCH_PATTERNS) {
            val normPattern = normalizeText(pattern)
            val isMultiWord = normPattern.contains(" ")
            if (isMultiWord) {
                if (normalized.contains(normPattern)) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = pattern,
                        category = ViolationCategory.ADULT_SEARCH
                    )
                }
            } else {
                // Single words must match exact word tokens to prevent substring false positives
                // (e.g. "عري" should never match "تعريف", "عريس", or "تعريب", and "sex" shouldn't match "sussex")
                if (words.contains(normPattern) || rawLower == pattern.lowercase() || words.contains(pattern.lowercase())) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = pattern,
                        category = ViolationCategory.ADULT_SEARCH
                    )
                }
            }
        }
        synchronized(loadedAdultPatterns) {
            for (pattern in loadedAdultPatterns) {
                if (pattern.isBlank()) continue
                val pNorm = normalizeText(pattern)
                val isDomain = pattern.contains(".")
                if (isDomain) {
                    if (rawLower.contains(pattern)) {
                        return FilterResult(
                            isViolating = true,
                            matchedWord = pattern,
                            category = ViolationCategory.ADULT_SEARCH
                        )
                    }
                } else if (pNorm.contains(" ")) {
                    if (normalized.contains(pNorm)) {
                        return FilterResult(
                            isViolating = true,
                            matchedWord = pattern,
                            category = ViolationCategory.ADULT_SEARCH
                        )
                    }
                } else {
                    if (words.contains(pNorm) || words.contains(pattern.lowercase()) || rawLower == pattern.lowercase()) {
                        return FilterResult(
                            isViolating = true,
                            matchedWord = pattern,
                            category = ViolationCategory.ADULT_SEARCH
                        )
                    }
                }
            }
        }

        // 9. Check Drugs & Gambling keywords
        synchronized(loadedDrugsGambling) {
            for (pattern in loadedDrugsGambling) {
                if (pattern.isNotBlank() && (normalized.contains(pattern) || words.contains(pattern))) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = pattern,
                        category = ViolationCategory.GAMBLING
                    )
                }
            }
        }

        // 10. Check Exact Words & Roots in Arabic Profanities
        for (w in words) {
            if (ARABIC_PROFANITY_ROOTS.contains(w)) {
                return FilterResult(
                    isViolating = true,
                    matchedWord = w,
                    category = ViolationCategory.PROFANITY
                )
            }
            if (ENGLISH_PROFANITIES.contains(w)) {
                return FilterResult(
                    isViolating = true,
                    matchedWord = w,
                    category = ViolationCategory.PROFANITY
                )
            }
            synchronized(loadedArabicProfanities) {
                if (loadedArabicProfanities.contains(w)) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = w,
                        category = ViolationCategory.PROFANITY
                    )
                }
            }
            synchronized(loadedEnglishProfanities) {
                if (loadedEnglishProfanities.contains(w)) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = w,
                        category = ViolationCategory.PROFANITY
                    )
                }
            }
        }

        // 11. Check Substring Patterns for compound offensive phrases
        for (root in ARABIC_PROFANITY_ROOTS) {
            if (root.length >= 4 && normalized.contains(root)) {
                return FilterResult(
                    isViolating = true,
                    matchedWord = root,
                    category = ViolationCategory.PROFANITY
                )
            }
        }
        synchronized(loadedArabicProfanities) {
            for (root in loadedArabicProfanities) {
                if (root.length >= 4 && normalized.contains(root)) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = root,
                        category = ViolationCategory.PROFANITY
                    )
                }
            }
        }

        return FilterResult(isViolating = false)
    }
}
