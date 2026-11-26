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

    private const val PREFS_NAME = "rafiq_guardian_prefs"
    private const val KEY_CUSTOM_WORDS = "guardian_custom_words"
    private const val KEY_GUARDIAN_ENABLED = "guardian_enabled"
    private const val KEY_AUTO_ERASE = "guardian_auto_erase"
    private const val KEY_CLOSE_PAGE = "guardian_close_page"
    private const val KEY_VIBRATION = "guardian_vibration"

    // Arabic diacritics / tashkeel regex
    private val TASHKEEL_REGEX = Pattern.compile("[\\u064B-\\u0652\\u0670\\u0640]")

    // Built-in baseline Arabic & English profanity / slur dictionaries (fallback & offline core)
    // NOTE: Bare animal words (كلب, حمار, خنزير, حيوان) are NOT unconditional profanities,
    // as they are standard nouns for search, animals, media (صور كلاب), and religion (أهل الكهف).
    // They are only considered violations when used in direct abusive syntax (يا كلب, انت حمار, ابن الكلب).
    private val ARABIC_PROFANITY_ROOTS = setOf(
        "شتم", "لعن", "سب", "حقير", "سافل", "واطي", "منحط",
        "تفو", "يلعن", "قذر", "نجس", "ياكلب", "ياحمار", "ياحقير", "ياسافل",
        "عرص", "شرموط", "شرموطة", "قحبة", "منيك", "منيوك", "كس",
        "طيز", "زب", "سكس", "بورن", "نيك", "تناك", "ديوس", "لوطي", "مخنث",
        "عرصة", "خول", "ميبون", "فاسق", "فاجر", "ابن الكلب", "ابن الحرام",
        "ابن القحبة", "ابن الشرموطة", "ياواطي", "يانجس", "ياخنزير", "لعنة",
        "ياحيوان", "ابن الحمار", "ابن الخنزير"
    )

    // Contextual animal terms that can be legitimate nouns OR verbal abuse depending on context
    val CONTEXTUAL_ANIMAL_TERMS = setOf(
        "كلب", "الكلب", "كلاب", "الكلاب", "كلبه", "كلبة", "الكلبة", "الكلبه",
        "حمار", "الحمار", "حمير", "الحمير", "حماره", "حمارة", "الحمارة", "الحماره",
        "خنزير", "الخنزير", "خنازير", "الخنازير",
        "حيوان", "الحيوان", "حيوانات", "الحيوانات",
        "ثور", "الثور", "ثيران", "الثيران",
        "بغل", "البغل", "بغال", "البغال",
        "قرد", "القرد", "قرود", "القرود"
    )

    // Legitimate contexts where animal terms are informative, educational, media, or religious (100% safe)
    val LEGITIMATE_ANIMAL_CONTEXT_KEYWORDS = setOf(
        // Media & Visuals
        "صورة", "صوره", "صور", "فيديو", "فيديوهات", "مقطع", "مقاطع", "لقطة", "لقطات",
        "خلفية", "خلفيات", "رسم", "رسومات", "كرتون", "انمي", "فيلم", "افلام", "أفلام", "وثائقي",
        "صوت", "أصوات", "اصوات", "نباح", "نهيق", "عواء", "wallpaper", "photo", "image", "video", "picture",

        // Breeds, Species & Zoology
        "نوع", "أنواع", "انواع", "فصيلة", "فصائل", "سلالة", "سلالات", "بري", "وحشي", "مائي",
        "هاسكي", "جيرمن", "بيتبول", "دوبرمان", "لولو", "جولدن", "بلدي", "شيواوا", "بوكسر", "روتوايلر", "جري هاوند",
        "جرو", "جروه", "جراء", "صغير", "انثى", "ذكر",

        // Care, Training, Health & Veterinary
        "تربية", "تدريب", "طعام", "أكل", "اكل", "غذاء", "وجبة", "علاج", "بيطري", "دكتور بيطري",
        "تطعيم", "تطعيمات", "لقاح", "لقاحات", "دواء", "ادوية", "أدوية", "صحة", "مرض", "فطريات", "سعرات",
        "حراسة", "بوليسي", "صيد", "أليف", "اليف", "اليفة", "أليفة",
        "وفاء", "ذكاء", "سلوك", "تبني", "شراء", "بيع", "سعر", "اسعار", "أسعار", "متجر", "سوق", "قفص", "طوق", "بيت", "مأوى", "مزرعة", "حديقة", "محمية", "عالم",

        // Natural species compounds
        "بحر", "ماء", "وحشي", "بري", "غابة", "طبيعة", "غابات",

        // Fiqh, Quranic, Islamic Context
        "حكم", "فقه", "إسلام", "اسلام", "القرآن", "القران", "سورة", "آية", "اية", "تفسير",
        "أهل الكهف", "اهل الكهف", "أصحاب الكهف", "اصحاب الكهف", "كلبهم", "طهارة", "نجاسة", "لعاب", "تطهير", "وضوء", "غسل", "حديث", "شريعة", "معلم"
    )

    // Direct abusive animal phrases (used for fast lookup and regex sanitization)
    val DIRECT_ABUSIVE_ANIMAL_PHRASES = listOf(
        "يا كلب", "يا كلبة", "يا كلاب", "ياكلب", "ياكلبة", "ياكلاب",
        "يا حمار", "يا حمارة", "يا حمير", "ياحمار", "ياحمارة", "ياحمير",
        "يا خنزير", "يا خنزيرة", "يا خنازير", "ياخنزير", "ياخنزيرة", "ياخنازير",
        "يا حيوان", "يا حيوانات", "ياحيوان", "ياحيوانات",
        "يا ثور", "يا بغل", "يا قرد", "يا قرود", "ياثور", "يابغل", "ياقرد", "ياقرود",
        "انت كلب", "أنت كلب", "انتي كلبة", "أنتي كلبة", "انتم كلاب", "أنتم كلاب", "انتو كلاب", "انك كلب", "إنك كلب", "هو كلب", "هي كلبة",
        "انت حمار", "أنت حمار", "انتي حمارة", "أنتي حمارة", "انتم حمير", "أنتم حمير", "انك حمار", "إنك حمار", "هو حمار", "هي حمارة",
        "انت خنزير", "أنت خنزير", "انك خنزير", "هو خنزير",
        "انت حيوان", "أنت حيوان", "انتي حيوانة", "أنتم حيوانات", "انك حيوان", "هو حيوان",
        "انت ثور", "أنت ثور", "انت بغل", "أنت بغل", "انت قرد", "أنت قرد",
        "ابن الكلب", "ابن كلب", "بنت الكلب", "بنت كلب", "ولاد الكلب", "اولاد الكلب", "أولاد الكلب", "عيال الكلب", "يا ابن الكلب", "ياابن الكلب",
        "ابن الحمار", "ابن حمار", "بنت الحمار", "ولاد الحمار", "عيال الحمار",
        "ابن الخنزير", "ابن خنزير", "بنت الخنزير", "ولاد الخنزير",
        "ابن ستين كلب", "ولاد ستين كلب", "كلب ابن كلب", "حمار ابن حمار",
        "كلب حقير", "كلب سافل", "كلب واطي", "كلب نجس", "كلب قذر", "كلب وسخ",
        "حمار غبي", "حمار حقير", "خنزير قذر", "خنزير نجس", "حيوان نجس", "حيوان قذر"
    )

    // Structural regexes matching directed abuse using animal nouns
    private val DIRECT_ANIMAL_ABUSE_PATTERNS = listOf(
        // 1. Vocative abuse: يا كلب, يا حمار, يا خنزير...
        Pattern.compile("(?:^|[\\s،,.:;!؟?_\\-])(?:يا|يـا|ياايها|ياأيها)(?:\\s+)?(?:ال)?(كلب|كلبه|كلبة|كلاب|حمار|حماره|حمارة|حمير|خنزير|خنازير|حيوان|حيوانات|ثور|ثيران|بغل|قرد|قرود)(?:$|[\\s،,.:;!؟?_\\-])", Pattern.CASE_INSENSITIVE),
        // 2. Direct personal accusation: انت كلب, هو حمار, راك كلب...
        Pattern.compile("(?:^|[\\s،,.:;!؟?_\\-])(?:انت|أنت|انتي|أنتي|انتم|أنتم|انتو|انتوا|انك|إنك|انكم|إنكم|هو|هي|هذا|هدا|ذاك|دا|دي|راك|راكم)\\s+(?:واحد\\s+|واحده\\s+|واحدة\\s+)?(?:ال)?(كلب|كلبه|كلبة|كلاب|حمار|حماره|حمارة|حمير|خنزير|خنازير|حيوان|حيوانات|ثور|بغل|قرد)(?:$|[\\s،,.:;!؟?_\\-])", Pattern.CASE_INSENSITIVE),
        // 3. Lineage slander: ابن الكلب, ولاد الكلب, عيال الحمار...
        Pattern.compile("(?:^|[\\s،,.:;!؟?_\\-])(?:ابن|إبن|ابنه|إبنه|ابنة|إبنة|بنت|ولاد|اولاد|أولاد|عيال|نسل|ذريه|ذرية|سلاله|سلالة)\\s+(?:ال)?(كلب|كلبه|كلبة|كلاب|حمار|حماره|حمارة|حمير|خنزير|خنازير|حيوان)(?:$|[\\s،,.:;!؟?_\\-])", Pattern.CASE_INSENSITIVE),
        // 4. Animal paired with insult adjective: كلب حقير, حمار غبي...
        Pattern.compile("(?:^|[\\s،,.:;!؟?_\\-])(?:ال)?(كلب|كلبه|كلبة|كلاب|حمار|حماره|حمارة|حمير|خنزير|خنازير|حيوان|حيوانات)\\s+(حقير|سافل|واطي|نجس|قذر|وسخ|ملعون|منحط|غبي|تافه|جربان|مسعور)(?:$|[\\s،,.:;!؟?_\\-])", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?:^|[\\s،,.:;!؟?_\\-])(حقير|سافل|واطي|نجس|قذر|وسخ|ملعون|منحط|غبي|تافه)\\s+(?:و)?(?:يا\\s+)?(?:ال)?(كلب|كلبه|كلبة|كلاب|حمار|حماره|حمارة|حمير|خنزير|حيوان)(?:$|[\\s،,.:;!؟?_\\-])", Pattern.CASE_INSENSITIVE),
        // 5. Cursing / Damning: يلعن كلبك, تفو عليك يا كلب
        Pattern.compile("(?:^|[\\s،,.:;!؟?_\\-])(?:يلعن|لعنه\\s+الله\\s+علي|لعنة\\s+الله\\s+على|تفو\\s+عليك\\s+يا|الله\\s+ياخذك\\s+يا)\\s*(?:ال)?(كلب|حمار|خنزير|حيوان)(?:$|[\\s،,.:;!؟?_\\-])", Pattern.CASE_INSENSITIVE)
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
            // Ensure bare animal terms are never stored in loadedArabicProfanities as standalone bad words
            synchronized(loadedArabicProfanities) {
                val normalizedAnimalTerms = CONTEXTUAL_ANIMAL_TERMS.map { normalizeText(it) }.toSet()
                loadedArabicProfanities.removeAll(normalizedAnimalTerms)
                loadedArabicProfanities.removeAll(CONTEXTUAL_ANIMAL_TERMS)
            }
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
        val oldPrefs = context.getSharedPreferences("noor_guardian_prefs", Context.MODE_PRIVATE)
        val newPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (oldPrefs.all.isNotEmpty() && newPrefs.all.isEmpty()) {
            val editor = newPrefs.edit()
            oldPrefs.all.forEach { (k, v) ->
                when (v) {
                    is Boolean -> editor.putBoolean(k, v)
                    is String -> editor.putString(k, v)
                    is Set<*> -> @Suppress("UNCHECKED_CAST") editor.putStringSet(k, v as Set<String>)
                }
            }
            editor.apply()
        }
        return newPrefs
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
    fun sanitizeProfanity(text: String?, blockedWord: String? = null): String {
        if (text.isNullOrBlank()) return ""

        var result: String = text

        // 1. Sanitize direct animal abuse expressions first (e.g. "يا كلب", "انت حمار", "ابن الكلب")
        if (blockedWord.isNullOrBlank()) {
            for (pattern in DIRECT_ANIMAL_ABUSE_PATTERNS) {
                try {
                    result = pattern.matcher(result).replaceAll(" ")
                } catch (_: Exception) {}
            }
        }

        // 2. Collect all profanities: baseline + dynamic + custom + abusive phrases
        val allProfanities = mutableSetOf<String>()
        allProfanities.addAll(ARABIC_PROFANITY_ROOTS)
        allProfanities.addAll(ENGLISH_PROFANITIES)
        allProfanities.addAll(DIRECT_ABUSIVE_ANIMAL_PHRASES)
        synchronized(loadedArabicProfanities) { allProfanities.addAll(loadedArabicProfanities) }
        synchronized(loadedEnglishProfanities) { allProfanities.addAll(loadedEnglishProfanities) }
        synchronized(customWords) { allProfanities.addAll(customWords) }

        // Ensure bare animal words are completely excluded so legitimate words/queries (like "كلب" in "صورة كلب") are preserved!
        allProfanities.removeAll(CONTEXTUAL_ANIMAL_TERMS)

        // Sort descending by length so compound phrases ("ابن الكلب", "يا كلب") are matched before single words
        val sortedList = if (!blockedWord.isNullOrBlank()) {
            listOf(blockedWord)
        } else {
            allProfanities.filter { it.length >= 2 }.sortedByDescending { it.length }
        }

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
            val patternStr = "(?<![\\p{L}\\p{N}])(?:(?:يا\\s*)|(?:[وفل]?ال)|[وفكب])?" +
                    wRegex + "(?![\\p{L}\\p{N}])"
            try {
                val pattern = Pattern.compile(patternStr, Pattern.CASE_INSENSITIVE)
                result = pattern.matcher(result).replaceAll("")
            } catch (_: Exception) {}
        }

        // Clean up multiple spaces and trim
        return result.replace(Regex("\\s+"), " ").trim()
    }

    /** Removes only the text that caused this specific filter result. */
    fun sanitizeMatchedContent(text: String?, filterResult: FilterResult): String {
        if (text.isNullOrEmpty() || !filterResult.isViolating) return text.orEmpty()
        val blockedWord = filterResult.matchedWord?.trim().orEmpty()
        if (blockedWord.isEmpty()) return text

        if (filterResult.category == ViolationCategory.PROFANITY ||
            filterResult.category == ViolationCategory.CUSTOM_BLOCKED
        ) {
            return sanitizeProfanity(text, blockedWord)
        }

        val flexibleTerm = buildString {
            val tashkeel = "[\\u064B-\\u0652\\u0670\\u0640]*"
            for (character in blockedWord) {
                when (character) {
                    'ا', 'أ', 'إ', 'آ', 'ٱ' -> append("[اأإآٱ]").append(tashkeel)
                    'ة', 'ه' -> append("[ةه]").append(tashkeel)
                    'ي', 'ى' -> append("[يى]").append(tashkeel)
                    ' ' -> append("\\s+")
                    else -> append(Pattern.quote(character.toString())).append(tashkeel)
                }
            }
        }

        val literalPattern = Pattern.compile(
            "(?<![\\p{L}\\p{N}])$flexibleTerm(?![\\p{L}\\p{N}])",
            Pattern.CASE_INSENSITIVE
        )
        val literalMatcher = literalPattern.matcher(text)
        if (literalMatcher.find()) {
            return literalMatcher.replaceAll(" ").replace(Regex("\\s+"), " ").trim()
        }

        return text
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
            // Check direct animal abuse patterns (e.g. "يا كلب", "انت حمار")
            for (pattern in DIRECT_ANIMAL_ABUSE_PATTERNS) {
                val m = pattern.matcher(normalized)
                if (m.find()) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = m.group().trim(),
                        category = ViolationCategory.PROFANITY
                    )
                }
            }
            for (abusivePhrase in DIRECT_ABUSIVE_ANIMAL_PHRASES) {
                val normPhrase = normalizeText(abusivePhrase)
                if (normalized.contains(normPhrase)) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = abusivePhrase,
                        category = ViolationCategory.PROFANITY
                    )
                }
            }

            // Check direct profanities
            for (w in words) {
                if ((ARABIC_PROFANITY_ROOTS.contains(w) && !CONTEXTUAL_ANIMAL_TERMS.contains(w)) || ENGLISH_PROFANITIES.contains(w)) {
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
                val rawMatcher = regex.matcher(rawLower)
                val normalizedMatcher = regex.matcher(normalized)
                val matchedText = when {
                    rawMatcher.find() -> (1..rawMatcher.groupCount())
                        .mapNotNull { index -> rawMatcher.group(index)?.takeIf(String::isNotBlank) }
                        .firstOrNull() ?: rawMatcher.group()
                    normalizedMatcher.find() -> (1..normalizedMatcher.groupCount())
                        .mapNotNull { index -> normalizedMatcher.group(index)?.takeIf(String::isNotBlank) }
                        .firstOrNull() ?: normalizedMatcher.group()
                    else -> null
                }
                if (matchedText != null) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = matchedText,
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

        // 9.5 Context-Aware Animal & Dual-Meaning Word Disambiguation
        // Check if the query contains any animal term (like "كلب", "حمار", "خنزير", "حيوان")
        val containsAnimalTerm = words.any { CONTEXTUAL_ANIMAL_TERMS.contains(it) } ||
                CONTEXTUAL_ANIMAL_TERMS.any { normalized.contains(it) }

        if (containsAnimalTerm) {
            // Check if there is explicit direct abuse (e.g. "يا كلب", "انت حمار", "ابن الكلب")
            for (pattern in DIRECT_ANIMAL_ABUSE_PATTERNS) {
                val m = pattern.matcher(normalized)
                if (m.find()) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = m.group().trim(),
                        category = ViolationCategory.PROFANITY
                    )
                }
            }
            for (abusivePhrase in DIRECT_ABUSIVE_ANIMAL_PHRASES) {
                val normPhrase = normalizeText(abusivePhrase)
                if (normalized.contains(normPhrase)) {
                    return FilterResult(
                        isViolating = true,
                        matchedWord = abusivePhrase,
                        category = ViolationCategory.PROFANITY
                    )
                }
            }

            // Check if it's legitimate context (media, search, care, species, biology, fiqh, Quran)
            val hasLegitimateContext = words.any { LEGITIMATE_ANIMAL_CONTEXT_KEYWORDS.contains(it) } ||
                    LEGITIMATE_ANIMAL_CONTEXT_KEYWORDS.any { normalized.contains(it) }
            // Standalone or neutral query (1 or 2 neutral words, e.g. "كلب", "الكلب", "كلاب")
            val isNeutralSearch = words.size <= 2 && !words.any { ARABIC_PROFANITY_ROOTS.contains(it) }

            if (hasLegitimateContext || isNeutralSearch) {
                // If the entire text contains no other offensive profanities, it's safe!
                val hasOtherProfanity = words.any {
                    (ARABIC_PROFANITY_ROOTS.contains(it) && !CONTEXTUAL_ANIMAL_TERMS.contains(it)) ||
                    ENGLISH_PROFANITIES.contains(it)
                }
                if (!hasOtherProfanity) {
                    return FilterResult(isViolating = false)
                }
            }
        }

        // 10. Check Exact Words & Roots in Arabic Profanities
        for (w in words) {
            if (ARABIC_PROFANITY_ROOTS.contains(w) && !CONTEXTUAL_ANIMAL_TERMS.contains(w)) {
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
                if (loadedArabicProfanities.contains(w) && !CONTEXTUAL_ANIMAL_TERMS.contains(w)) {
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
            if (root.length >= 4 && !CONTEXTUAL_ANIMAL_TERMS.contains(root) && normalized.contains(root)) {
                return FilterResult(
                    isViolating = true,
                    matchedWord = root,
                    category = ViolationCategory.PROFANITY
                )
            }
        }
        synchronized(loadedArabicProfanities) {
            for (root in loadedArabicProfanities) {
                if (root.length >= 4 && !CONTEXTUAL_ANIMAL_TERMS.contains(root) && normalized.contains(root)) {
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
