package com.example.data.repository

import com.example.data.model.Ayah
import com.example.data.model.QuranReciter
import com.example.data.model.RevelationType
import com.example.data.model.SurahMeta

object QuranBuiltinData {

    val POPULAR_RECITERS = listOf(
        QuranReciter(
            id = "mishary_alafasy",
            nameAr = "مشاري راشد العفاسي",
            nameEn = "Mishary Rashid Alafasy",
            riwayah = "حفص عن عاصم",
            audioBaseUrl = "https://server8.mp3quran.net/afs/%03d.mp3",
            ayahAudioSubfolder = "Alafasy_128kbps"
        ),
        QuranReciter(
            id = "abdul_basit",
            nameAr = "عبد الباسط عبد الصمد",
            nameEn = "Abdul Basit Abdul Samad",
            riwayah = "مرتل - حفص عن عاصم",
            audioBaseUrl = "https://server7.mp3quran.net/basit/%03d.mp3",
            ayahAudioSubfolder = "Abdul_Basit_Murattal_192kbps"
        ),
        QuranReciter(
            id = "mahmoud_alhusary",
            nameAr = "محمود خليل الحصري",
            nameEn = "Mahmoud Khalil Al-Husary",
            riwayah = "حفص عن عاصم",
            audioBaseUrl = "https://server13.mp3quran.net/husr/%03d.mp3",
            ayahAudioSubfolder = "Husary_128kbps"
        ),
        QuranReciter(
            id = "saad_alghamdi",
            nameAr = "سعد الغامدي",
            nameEn = "Saad Al-Ghamdi",
            riwayah = "حفص عن عاصم",
            audioBaseUrl = "https://server7.mp3quran.net/s_gmd/%03d.mp3",
            ayahAudioSubfolder = "Ghamadi_40kbps"
        ),
        QuranReciter(
            id = "maher_almuaiqly",
            nameAr = "ماهر المعيقلي",
            nameEn = "Maher Al-Muaiqly",
            riwayah = "حفص عن عاصم",
            audioBaseUrl = "https://server12.mp3quran.net/maher/%03d.mp3",
            ayahAudioSubfolder = "MaherAlMuaiqly128kbps"
        ),
        QuranReciter(
            id = "yasser_aldossari",
            nameAr = "ياسر الدوسري",
            nameEn = "Yasser Al-Dossari",
            riwayah = "حفص عن عاصم",
            audioBaseUrl = "https://server11.mp3quran.net/yasser/%03d.mp3",
            ayahAudioSubfolder = "Yasser_Ad-Dussary_128kbps"
        )
    )

    val ALL_SURAHS: List<SurahMeta> = listOf(
        SurahMeta(1, "الفاتحة", "Al-Fatihah", RevelationType.MECCAN, 7, 1),
        SurahMeta(2, "البقرة", "Al-Baqarah", RevelationType.MEDINAN, 286, 2),
        SurahMeta(3, "آل عمران", "Ali 'Imran", RevelationType.MEDINAN, 200, 50),
        SurahMeta(4, "النساء", "An-Nisa", RevelationType.MEDINAN, 176, 77),
        SurahMeta(5, "المائدة", "Al-Ma'idah", RevelationType.MEDINAN, 120, 106),
        SurahMeta(6, "الأنعام", "Al-An'am", RevelationType.MECCAN, 165, 128),
        SurahMeta(7, "الأعراف", "Al-A'raf", RevelationType.MECCAN, 206, 151),
        SurahMeta(8, "الأنفال", "Al-Anfal", RevelationType.MEDINAN, 75, 177),
        SurahMeta(9, "التوبة", "At-Tawbah", RevelationType.MEDINAN, 129, 187),
        SurahMeta(10, "يونس", "Yunus", RevelationType.MECCAN, 109, 208),
        SurahMeta(11, "هود", "Hud", RevelationType.MECCAN, 123, 221),
        SurahMeta(12, "يوسف", "Yusuf", RevelationType.MECCAN, 111, 235),
        SurahMeta(13, "الرعد", "Ar-Ra'd", RevelationType.MEDINAN, 43, 249),
        SurahMeta(14, "إبراهيم", "Ibrahim", RevelationType.MECCAN, 52, 255),
        SurahMeta(15, "الحجر", "Al-Hijr", RevelationType.MECCAN, 99, 262),
        SurahMeta(16, "النحل", "An-Nahl", RevelationType.MECCAN, 128, 267),
        SurahMeta(17, "الإسراء", "Al-Isra", RevelationType.MECCAN, 111, 282),
        SurahMeta(18, "الكهف", "Al-Kahf", RevelationType.MECCAN, 110, 293),
        SurahMeta(19, "مريم", "Maryam", RevelationType.MECCAN, 98, 305),
        SurahMeta(20, "طه", "Taha", RevelationType.MECCAN, 135, 312),
        SurahMeta(21, "الأنبياء", "Al-Anbiya", RevelationType.MECCAN, 112, 322),
        SurahMeta(22, "الحج", "Al-Hajj", RevelationType.MEDINAN, 78, 332),
        SurahMeta(23, "المؤمنون", "Al-Mu'minun", RevelationType.MECCAN, 118, 342),
        SurahMeta(24, "النور", "An-Nur", RevelationType.MEDINAN, 64, 350),
        SurahMeta(25, "الفرقان", "Al-Furqan", RevelationType.MECCAN, 77, 359),
        SurahMeta(26, "الشعراء", "Ash-Shu'ara", RevelationType.MECCAN, 227, 367),
        SurahMeta(27, "النمل", "An-Naml", RevelationType.MECCAN, 93, 377),
        SurahMeta(28, "القصص", "Al-Qasas", RevelationType.MECCAN, 88, 385),
        SurahMeta(29, "العنكبوت", "Al-'Ankabut", RevelationType.MECCAN, 69, 396),
        SurahMeta(30, "الروم", "Ar-Rum", RevelationType.MECCAN, 60, 404),
        SurahMeta(31, "لقمان", "Luqman", RevelationType.MECCAN, 34, 411),
        SurahMeta(32, "السجدة", "As-Sajdah", RevelationType.MECCAN, 30, 415),
        SurahMeta(33, "الأحزاب", "Al-Ahzab", RevelationType.MEDINAN, 73, 418),
        SurahMeta(34, "سبأ", "Saba", RevelationType.MECCAN, 54, 428),
        SurahMeta(35, "فاطر", "Fatir", RevelationType.MECCAN, 45, 434),
        SurahMeta(36, "يس", "Ya-Sin", RevelationType.MECCAN, 83, 440),
        SurahMeta(37, "الصافات", "As-Saffat", RevelationType.MECCAN, 182, 446),
        SurahMeta(38, "ص", "Sad", RevelationType.MECCAN, 88, 453),
        SurahMeta(39, "الزمر", "Az-Zumar", RevelationType.MECCAN, 75, 458),
        SurahMeta(40, "غافر", "Ghafir", RevelationType.MECCAN, 85, 467),
        SurahMeta(41, "فصلت", "Fussilat", RevelationType.MECCAN, 54, 477),
        SurahMeta(42, "الشورى", "Ash-Shura", RevelationType.MECCAN, 53, 483),
        SurahMeta(43, "الزخرف", "Az-Zukhruf", RevelationType.MECCAN, 89, 489),
        SurahMeta(44, "الدخان", "Ad-Dukhan", RevelationType.MECCAN, 59, 496),
        SurahMeta(45, "الجاثية", "Al-Jathiyah", RevelationType.MECCAN, 37, 499),
        SurahMeta(46, "الأحقاف", "Al-Ahqaf", RevelationType.MECCAN, 35, 502),
        SurahMeta(47, "محمد", "Muhammad", RevelationType.MEDINAN, 38, 507),
        SurahMeta(48, "الفتح", "Al-Fath", RevelationType.MEDINAN, 29, 511),
        SurahMeta(49, "الحجرات", "Al-Hujurat", RevelationType.MEDINAN, 18, 515),
        SurahMeta(50, "ق", "Qaf", RevelationType.MECCAN, 45, 518),
        SurahMeta(51, "الذاريات", "Adh-Dhariyat", RevelationType.MECCAN, 60, 520),
        SurahMeta(52, "الطور", "At-Tur", RevelationType.MECCAN, 49, 523),
        SurahMeta(53, "النجم", "An-Najm", RevelationType.MECCAN, 62, 526),
        SurahMeta(54, "القمر", "Al-Qamar", RevelationType.MECCAN, 55, 528),
        SurahMeta(55, "الرحمن", "Ar-Rahman", RevelationType.MEDINAN, 78, 531),
        SurahMeta(56, "الواقعة", "Al-Waqi'ah", RevelationType.MECCAN, 96, 534),
        SurahMeta(57, "الحديد", "Al-Hadid", RevelationType.MEDINAN, 29, 537),
        SurahMeta(58, "المجادلة", "Al-Mujadila", RevelationType.MEDINAN, 22, 542),
        SurahMeta(59, "الحشر", "Al-Hashr", RevelationType.MEDINAN, 24, 545),
        SurahMeta(60, "الممتحنة", "Al-Mumtahanah", RevelationType.MEDINAN, 13, 549),
        SurahMeta(61, "الصف", "As-Saff", RevelationType.MEDINAN, 14, 551),
        SurahMeta(62, "الجمعة", "Al-Jumu'ah", RevelationType.MEDINAN, 11, 553),
        SurahMeta(63, "المنافقون", "Al-Munafiqun", RevelationType.MEDINAN, 11, 554),
        SurahMeta(64, "التغابن", "At-Taghabun", RevelationType.MEDINAN, 18, 556),
        SurahMeta(65, "الطلاق", "At-Talaq", RevelationType.MEDINAN, 12, 558),
        SurahMeta(66, "التحريم", "At-Tahrim", RevelationType.MEDINAN, 12, 560),
        SurahMeta(67, "الملك", "Al-Mulk", RevelationType.MECCAN, 30, 562),
        SurahMeta(68, "القلم", "Al-Qalam", RevelationType.MECCAN, 52, 564),
        SurahMeta(69, "الحاقة", "Al-Haqqah", RevelationType.MECCAN, 52, 566),
        SurahMeta(70, "المعارج", "Al-Ma'arij", RevelationType.MECCAN, 44, 568),
        SurahMeta(71, "نوح", "Nuh", RevelationType.MECCAN, 28, 570),
        SurahMeta(72, "الجن", "Al-Jinn", RevelationType.MECCAN, 28, 572),
        SurahMeta(73, "المزمل", "Al-Muzzammil", RevelationType.MECCAN, 20, 574),
        SurahMeta(74, "المدثر", "Al-Muddaththir", RevelationType.MECCAN, 56, 575),
        SurahMeta(75, "القيامة", "Al-Qiyamah", RevelationType.MECCAN, 40, 577),
        SurahMeta(76, "الإنسان", "Al-Insan", RevelationType.MEDINAN, 31, 578),
        SurahMeta(77, "المرسلات", "Al-Mursalat", RevelationType.MECCAN, 50, 580),
        SurahMeta(78, "النبأ", "An-Naba", RevelationType.MECCAN, 40, 582),
        SurahMeta(79, "النازعات", "An-Nazi'at", RevelationType.MECCAN, 46, 583),
        SurahMeta(80, "عبس", "'Abasa", RevelationType.MECCAN, 42, 585),
        SurahMeta(81, "التكوير", "At-Takwir", RevelationType.MECCAN, 29, 586),
        SurahMeta(82, "الانفطار", "Al-Infitar", RevelationType.MECCAN, 19, 587),
        SurahMeta(83, "المطففين", "Al-Mutaffifin", RevelationType.MECCAN, 36, 587),
        SurahMeta(84, "الانشقاق", "Al-Inshiqaq", RevelationType.MECCAN, 25, 589),
        SurahMeta(85, "البروج", "Al-Buruj", RevelationType.MECCAN, 22, 590),
        SurahMeta(86, "الطارق", "At-Tariq", RevelationType.MECCAN, 17, 591),
        SurahMeta(87, "الأعلى", "Al-A'la", RevelationType.MECCAN, 19, 591),
        SurahMeta(88, "الغاشية", "Al-Ghashiyah", RevelationType.MECCAN, 26, 592),
        SurahMeta(89, "الفجر", "Al-Fajr", RevelationType.MECCAN, 30, 593),
        SurahMeta(90, "البلد", "Al-Balad", RevelationType.MECCAN, 20, 594),
        SurahMeta(91, "الشمس", "Ash-Shams", RevelationType.MECCAN, 15, 595),
        SurahMeta(92, "الليل", "Al-Layl", RevelationType.MECCAN, 21, 595),
        SurahMeta(93, "الضحى", "Ad-Duha", RevelationType.MECCAN, 11, 596),
        SurahMeta(94, "الشرح", "Ash-Sharh", RevelationType.MECCAN, 8, 596),
        SurahMeta(95, "التين", "At-Tin", RevelationType.MECCAN, 8, 597),
        SurahMeta(96, "العلق", "Al-'Alaq", RevelationType.MECCAN, 19, 597),
        SurahMeta(97, "القدر", "Al-Qadr", RevelationType.MECCAN, 5, 598),
        SurahMeta(98, "البينة", "Al-Bayyinah", RevelationType.MEDINAN, 8, 598),
        SurahMeta(99, "الزلزلة", "Az-Zalzalah", RevelationType.MEDINAN, 8, 599),
        SurahMeta(100, "العاديات", "Al-'Adiyat", RevelationType.MECCAN, 11, 599),
        SurahMeta(101, "القارعة", "Al-Qari'ah", RevelationType.MECCAN, 11, 600),
        SurahMeta(102, "التكاثر", "At-Takathur", RevelationType.MECCAN, 8, 600),
        SurahMeta(103, "العصر", "Al-'Asr", RevelationType.MECCAN, 3, 601),
        SurahMeta(104, "الهمزة", "Al-Humazah", RevelationType.MECCAN, 9, 601),
        SurahMeta(105, "الفيل", "Al-Fil", RevelationType.MECCAN, 5, 601),
        SurahMeta(106, "قريش", "Quraysh", RevelationType.MECCAN, 4, 602),
        SurahMeta(107, "الماعون", "Al-Ma'un", RevelationType.MECCAN, 7, 602),
        SurahMeta(108, "الكوثر", "Al-Kawthar", RevelationType.MECCAN, 3, 602),
        SurahMeta(109, "الكافرون", "Al-Kafirun", RevelationType.MECCAN, 6, 603),
        SurahMeta(110, "النصر", "An-Nasr", RevelationType.MEDINAN, 3, 603),
        SurahMeta(111, "المسد", "Al-Masad", RevelationType.MECCAN, 5, 603),
        SurahMeta(112, "الإخلاص", "Al-Ikhlas", RevelationType.MECCAN, 4, 604),
        SurahMeta(113, "الفلق", "Al-Falaq", RevelationType.MECCAN, 5, 604),
        SurahMeta(114, "الناس", "An-Nas", RevelationType.MECCAN, 6, 604)
    )

    val JUZ_NAMES: List<String> = listOf(
        "الجزء الأول", "الجزء الثاني", "الجزء الثالث", "الجزء الرابع", "الجزء الخامس",
        "الجزء السادس", "الجزء السابع", "الجزء الثامن", "الجزء التاسع", "الجزء العاشر",
        "الجزء الحادي عشر", "الجزء الثاني عشر", "الجزء الثالث عشر", "الجزء الرابع عشر", "الجزء الخامس عشر",
        "الجزء السادس عشر", "الجزء السابع عشر", "الجزء الثامن عشر", "الجزء التاسع عشر", "الجزء العشرون",
        "الجزء الحادي والعشرون", "الجزء الثاني والعشرون", "الجزء الثالث والعشرون", "الجزء الرابع والعشرون", "الجزء الخامس والعشرون",
        "الجزء السادس والعشرون", "الجزء السابع والعشرون", "الجزء الثامن والعشرون", "الجزء التاسع والعشرون", "الجزء الثلاثون"
    )

    fun getJuzForPage(page: Int): Int {
        return when {
            page <= 21 -> 1
            page >= 582 -> 30
            else -> (((page - 2) / 20) + 1).coerceIn(1, 30)
        }
    }

    fun getJuzName(juz: Int): String {
        val index = (juz - 1).coerceIn(0, JUZ_NAMES.lastIndex)
        return JUZ_NAMES[index]
    }

    fun findSurahForPage(page: Int): SurahMeta {
        // Find the last Surah whose start page is <= requested page
        return ALL_SURAHS.lastOrNull { it.pageNumber <= page } ?: ALL_SURAHS.first()
    }

    fun findSurahByNumber(number: Int): SurahMeta {
        return ALL_SURAHS.find { it.number == number } ?: ALL_SURAHS.first()
    }

    /**
     * Pages containing Quranic Sajdah (سجدات التلاوة) in Madinah Mushaf.
     */
    val SAJDAH_PAGES: Set<Int> = setOf(175, 250, 271, 282, 318, 333, 341, 378, 415, 479, 509, 528, 554, 589, 597)

    /**
     * Returns the traditional margin badge for the Madinah Mushaf (الحزب، نصف الحزب، ربع الحزب، سجدة).
     */
    fun getPageMarginBadge(page: Int): String? {
        if (page in SAJDAH_PAGES) return "سَجْدَة"

        // Authentic Hizb starting pages in the 604-page Madinah Mushaf
        val hizbPageMap = mapOf(
            1 to "الحِزْبُ ١",
            2 to "الجُزْءُ ١",
            11 to "الحِزْبُ ٢",
            22 to "الجُزْءُ ٢",
            32 to "الحِزْبُ ٤",
            42 to "الجُزْءُ ٣",
            51 to "الحِزْبُ ٦",
            62 to "الجُزْءُ ٤",
            72 to "الحِزْبُ ٨",
            82 to "الجُزْءُ ٥",
            92 to "الحِزْبُ ١٠",
            102 to "الجُزْءُ ٦",
            111 to "الحِزْبُ ١٢",
            121 to "الجُزْءُ ٧",
            132 to "الحِزْبُ ١٤",
            142 to "الجُزْءُ ٨",
            151 to "الحِزْبُ ١٦",
            162 to "الجُزْءُ ٩",
            173 to "الحِزْبُ ١٨",
            182 to "الجُزْءُ ١٠",
            192 to "الحِزْبُ ٢٠",
            201 to "الجُزْءُ ١١",
            212 to "الحِزْبُ ٢٢",
            222 to "الجُزْءُ ١٢",
            231 to "الحِزْبُ ٢٤",
            242 to "الجُزْءُ ١٣",
            252 to "الحِزْبُ ٢٦",
            262 to "الجُزْءُ ١٤",
            272 to "الحِزْبُ ٢٨",
            282 to "الجُزْءُ ١٥",
            292 to "الحِزْبُ ٣٠",
            302 to "الجُزْءُ ١٦",
            312 to "الحِزْبُ ٣٢",
            322 to "الجُزْءُ ١٧",
            332 to "الحِزْبُ ٣٤",
            342 to "الجُزْءُ ١٨",
            352 to "الحِزْبُ ٣٦",
            362 to "الجُزْءُ ١٩",
            372 to "الحِزْبُ ٣٨",
            382 to "الجُزْءُ ٢٠",
            392 to "الحِزْبُ ٤٠",
            402 to "الجُزْءُ ٢١",
            413 to "الحِزْبُ ٤٢",
            422 to "الجُزْءُ ٢٢",
            431 to "الحِزْبُ ٤٤",
            442 to "الجُزْءُ ٢٣",
            451 to "الحِزْبُ ٤٦",
            462 to "الجُزْءُ ٢٤",
            472 to "الحِزْبُ ٤٨",
            482 to "الجُزْءُ ٢٥",
            492 to "الحِزْبُ ٥٠",
            502 to "الجُزْءُ ٢٦",
            513 to "الحِزْبُ ٥٢",
            522 to "الجُزْءُ ٢٧",
            531 to "الحِزْبُ ٥٤",
            542 to "الجُزْءُ ٢٨",
            553 to "الحِزْبُ ٥٦",
            562 to "الجُزْءُ ٢٩",
            571 to "الحِزْبُ ٥٨",
            582 to "الجُزْءُ ٣٠",
            591 to "الحِزْبُ ٦٠"
        )

        hizbPageMap[page]?.let { return it }

        // Quarter/Half markers
        return when {
            page % 10 == 6 -> "نِصْفُ الحِزْبِ"
            page % 5 == 3 -> "رُبْعُ الحِزْبِ"
            page % 10 == 8 -> "ثَلَاثَةُ أَرْبَاعِ"
            else -> null
        }
    }

    // Complete embedded text in authentic Uthmanic script (Hafs an Asim - Madinah Mushaf)
    val BUILTIN_SURAHS: Map<Int, List<Ayah>> = mapOf(
        // 1: Al-Fatihah
        1 to listOf(
            Ayah(1, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", 1, 1),
            Ayah(2, "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ", 2, 1),
            Ayah(3, "ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", 3, 1),
            Ayah(4, "مَٰلِكِ يَوْمِ ٱلدِّينِ", 4, 1),
            Ayah(5, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", 5, 1),
            Ayah(6, "ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ", 6, 1),
            Ayah(7, "صِرَٰطَ ٱلَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ ٱلْمَغْضُوبِ عَلَيْهِمْ وَلَا ٱلضَّآلِّينَ", 7, 1)
        ),
        // 93: Ad-Duha
        93 to listOf(
            Ayah(1, "وَٱلضُّحَىٰ", 1, 30),
            Ayah(2, "وَٱلَّيْلِ إِذَا سَجَىٰ", 2, 30),
            Ayah(3, "مَا وَدَّعَكَ رَبُّكَ وَمَا قَلَىٰ", 3, 30),
            Ayah(4, "وَلَلْءَاخِرَةُ خَيْرٌ لَّكَ مِنَ ٱلْأُولَىٰ", 4, 30),
            Ayah(5, "وَلَسَوْفَ يُعْطِيكَ رَبُّكَ فَتَرْضَىٰٓ", 5, 30),
            Ayah(6, "أَلَمْ يَجِدْكَ يَتِيمًا فَـَٔاوَىٰ", 6, 30),
            Ayah(7, "وَوَجَدَكَ ضَآلًّا فَهَدَىٰ", 7, 30),
            Ayah(8, "وَوَجَدَكَ عَآئِلًا فَأَغْنَىٰ", 8, 30),
            Ayah(9, "فَأَمَّا ٱلْيَتِيمَ فَلَا تَقْهَرْ", 9, 30),
            Ayah(10, "وَأَمَّا ٱلسَّآئِلَ فَلَا تَنْهَرْ", 10, 30),
            Ayah(11, "وَأَمَّا بِنِعْمَةِ رَبِّكَ فَحَدِّثْ", 11, 30)
        ),
        // 94: Ash-Sharh
        94 to listOf(
            Ayah(1, "أَلَمْ نَشْرَحْ لَكَ صَدْرَكَ", 1, 30),
            Ayah(2, "وَوَضَعْنَا عَنكَ وِزْرَكَ", 2, 30),
            Ayah(3, "ٱلَّذِىٓ أَنقَضَ ظَهْرَكَ", 3, 30),
            Ayah(4, "وَرَفَعْنَا لَكَ ذِكْرَكَ", 4, 30),
            Ayah(5, "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا", 5, 30),
            Ayah(6, "إِنَّ مَعَ ٱلْعُسْرِ يُسْرًا", 6, 30),
            Ayah(7, "فَإِذَا فَرَغْتَ فَٱنصَبْ", 7, 30),
            Ayah(8, "وَإِلَىٰ رَبِّكَ فَٱرْغَب", 8, 30)
        ),
        // 97: Al-Qadr
        97 to listOf(
            Ayah(1, "إِنَّآ أَنزَلْنَٰهُ فِى لَيْلَةِ ٱلْقَدْرِ", 1, 30),
            Ayah(2, "وَمَآ أَدْرَىٰكَ مَا لَيْلَةُ ٱلْقَدْرِ", 2, 30),
            Ayah(3, "لَيْلَةُ ٱلْقَدْرِ خَيْرٌ مِّنْ أَلْفِ شَهْرٍ", 3, 30),
            Ayah(4, "تَنَزَّلُ ٱلْمَلَٰٓئِكَةُ وَٱلرُّوحُ فِيهَا بِإِذْنِ رَبِّهِم مِّن كُلِّ أَمْرٍ", 4, 30),
            Ayah(5, "سَلَٰمٌ هِىَ حَتَّىٰ مَطْلَعِ ٱلْفَجْرِ", 5, 30)
        ),
        // 103: Al-Asr
        103 to listOf(
            Ayah(1, "وَٱلْعَصْرِ", 1, 30),
            Ayah(2, "إِنَّ ٱلإِنسَٰنَ لَفِى خُسْرٍ", 2, 30),
            Ayah(3, "إِلَّا ٱلَّذِينَ ءَامَنُوا۟ وَعَمِلُوا۟ ٱلصَّٰلِحَٰتِ وَتَوَاصَوْا۟ بِٱلْحَقِّ وَتَوَاصَوْا۟ بِٱلصَّبْرِ", 3, 30)
        ),
        // 108: Al-Kawthar
        108 to listOf(
            Ayah(1, "إِنَّآ أَعْطَيْنَٰكَ ٱلْكَوْثَرَ", 1, 30),
            Ayah(2, "فَصَلِّ لِرَبِّكَ وَٱنْحَرْ", 2, 30),
            Ayah(3, "إِنَّ شَانِئَكَ هُوَ ٱلْأَبْتَرُ", 3, 30)
        ),
        // 110: An-Nasr
        110 to listOf(
            Ayah(1, "إِذَا جَآءَ نَصْرُ ٱللَّهِ وَٱلْفَتْحُ", 1, 30),
            Ayah(2, "وَرَأَيْتَ ٱلنَّاسَ يَدْخُلُونَ فِى دِينِ ٱللَّهِ أَفْوَاجًا", 2, 30),
            Ayah(3, "فَسَبِّحْ بِحَمْدِ رَبِّكَ وَٱسْتَغْفِرْهُ ۚ إِنَّهُۥ كَانَ تَوَّابًۢا", 3, 30)
        ),
        // 112: Al-Ikhlas
        112 to listOf(
            Ayah(1, "قُلْ هُوَ ٱللَّهُ أَحَدٌ", 1, 30),
            Ayah(2, "ٱللَّهُ ٱلصَّمَدُ", 2, 30),
            Ayah(3, "لَمْ يَلِدْ وَلَمْ يُولَدْ", 3, 30),
            Ayah(4, "وَلَمْ يَكُن لَّهُۥ كُفُوًا أَحَدٌۢ", 4, 30)
        ),
        // 113: Al-Falaq
        113 to listOf(
            Ayah(1, "قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ", 1, 30),
            Ayah(2, "مِن شَرِّ مَا خَلَقَ", 2, 30),
            Ayah(3, "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", 3, 30),
            Ayah(4, "وَمِن شَرِّ ٱلنَّفَّٰثَٰتِ فِى ٱلْعُقَدِ", 4, 30),
            Ayah(5, "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", 5, 30)
        ),
        // 114: An-Nas
        114 to listOf(
            Ayah(1, "قُلْ أَعُوذُ بِرَبِّ ٱلنَّاسِ", 1, 30),
            Ayah(2, "مَلِكِ ٱلنَّاسِ", 2, 30),
            Ayah(3, "إِلَٰهِ ٱلنَّاسِ", 3, 30),
            Ayah(4, "مِن شَرِّ ٱلْوَسْوَاسِ ٱلْخَنَّاسِ", 4, 30),
            Ayah(5, "ٱلَّذِى يُوَسْوِسُ فِى صُدُورِ ٱلنَّاسِ", 5, 30),
            Ayah(6, "مِنَ ٱلْجِنَّةِ وَٱلنَّاسِ", 6, 30)
        ),
        // 67: Al-Mulk (first 10 verses offline preview)
        67 to listOf(
            Ayah(1, "تَبَٰرَكَ ٱلَّذِى بِيَدِهِ ٱلْمُلْكُ وَهُوَ عَلَىٰ كُلِّ شَىْءٍ قَدِيرٌ", 1, 29),
            Ayah(2, "ٱلَّذِى خَلَقَ ٱلْمَوْتَ وَٱلْحَيَوٰةَ لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا ۚ وَهُوَ ٱلْعَزِيزُ ٱلْغَفُورُ", 2, 29),
            Ayah(3, "ٱلَّذِى خَلَقَ سَبْعَ سَمَٰوَٰتٍ طِبَاقًا ۖ مَّا تَرَىٰ فِى خَلْقِ ٱلرَّحْمَٰنِ مِن تَفَٰوُتٍ ۖ فَٱرْجِعِ ٱلْبَصَرَ هَلْ تَرَىٰ مِن فُطُورٍ", 3, 29),
            Ayah(4, "ثُمَّ ٱرْجِعِ ٱلْبَصَرَ كَرَّتَيْنِ يَنقَلِبْ إِلَيْكَ ٱلْبَصَرُ خَاسِئًا وَهُوَ حَسِيرٌ", 4, 29),
            Ayah(5, "وَلَقَدْ زَيَّنَّا ٱلسَّمَآءَ ٱلدُّنْيَا بِمَصَٰبِيحَ وَجَعَلْنَٰهَا رُجُومًا لِّلشَّيَٰطِينِ ۖ وَأَعْتَدْنَا لَهُمْ عَذَابَ ٱلسَّعِيرِ", 5, 29),
            Ayah(6, "وَلِلَّذِينَ كَفَرُوا۟ بِرَبِّهِمْ عَذَابُ جَهَنَّمَ ۖ وَبِئْسَ ٱلْمَصِيرُ", 6, 29),
            Ayah(7, "إِذَآ أُلْقُوا۟ فِيهَا سَمِعُوا۟ لَهَا شَهِيقًا وَهِىَ تَفُورُ", 7, 29),
            Ayah(8, "تَكَادُ تَمَيَّزُ مِنَ ٱلْغَيْظِ ۖ كُلَّمَآ أُلْقِىَ فِيهَا فَوْجٌ سَأَلَهُمْ خَزَنَتُهَآ أَلَمْ يَأْتِكُمْ نَذِيرٌ", 8, 29),
            Ayah(9, "قَالُوا۟ بَلَىٰ قَدْ جَآءَنَا نَذِيرٌ فَكَذَّبْنَا وَقُلْنَا مَا نَزَّلَ ٱللَّهُ مِن شَىْءٍ إِنْ أَنتُمْ إِلَّا فِى ضَلَٰلٍ كَبِيرٍ", 9, 29),
            Ayah(10, "وَقَالُوا۟ لَوْ كُنَّا نَسْمَعُ أَوْ نَعْقِلُ مَا كُنَّا فِىٓ أَصْحَٰبِ ٱلسَّعِيرِ", 10, 29)
        ),
        // 36: Ya-Sin (first 12 verses offline preview)
        36 to listOf(
            Ayah(1, "يسٓ", 1, 22),
            Ayah(2, "وَٱلْقُرْءَانِ ٱلْحَكِيمِ", 2, 22),
            Ayah(3, "إِنَّكَ لَمِنَ ٱلْمُرْسَلِينَ", 3, 22),
            Ayah(4, "عَلَىٰ صِرَٰطٍ مُّسْتَقِيمٍ", 4, 22),
            Ayah(5, "تَنزِيلَ ٱلْعَزِيزِ ٱلرَّحِيمِ", 5, 22),
            Ayah(6, "لِتُنذِرَ قَوْمًا مَّآ أُنذِرَ ءَابَآؤُهُمْ فَهُمْ غَٰفِلُونَ", 6, 22),
            Ayah(7, "لَقَدْ حَقَّ ٱلْقَوْلُ عَلَىٰٓ أَكْثَرِهِمْ فَهُمْ لَا يُؤْمِنُونَ", 7, 22),
            Ayah(8, "إِنَّا جَعَلْنَا فِىٓ أَعْنَٰقِهِمْ أَغْلَٰلًا فَهِىَ إِلَى ٱلْأَذْقَانِ فَهُم مُّقْمَحُونَ", 8, 22),
            Ayah(9, "وَجَعَلْنَا مِنۢ بَيْنِ أَيْدِيهِمْ سَدًّا وَمِنْ خَلْفِهِمْ سَدًّا فَأَغْشَيْنَٰهُمْ فَهُمْ لَا يُبْصِرُونَ", 9, 22),
            Ayah(10, "وَسَوَآءٌ عَلَيْهِمْ ءَأَنذَرْتَهُمْ أَمْ لَمْ تُنذِرْهُمْ لَا يُؤْمِنُونَ", 10, 22),
            Ayah(11, "إِنَّمَا تُنذِرُ مَنِ ٱتَّبَعَ ٱلذِّكْرَ وَخَشِىَ ٱلرَّحْمَٰنِ بِٱلْغَيْبِ ۖ فَبَشِّرْهُ بِمَغْفِرَةٍ وَأَجْرٍ كَرِيمٍ", 11, 22),
            Ayah(12, "إِنَّا نَحْنُ نُحْىِ ٱلْمَوْتَىٰ وَنَكْتُبُ مَا قَدَّمُوا۟ وَءَاثَٰرَهُمْ ۚ وَكُلَّ شَىْءٍ أَحْصَيْنَٰهُ فِىٓ إِمَامٍ مُّبِينٍ", 12, 22)
        )
    )
}
