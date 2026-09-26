package com.example.data.local

import android.content.Context
import com.example.data.model.Ayah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.concurrent.ConcurrentHashMap

data class QuranSearchResult(
    val ayah: Ayah,
    val surahNumber: Int,
    val surahNameAr: String,
    val numberInSurah: Int,
    val pageNumber: Int,
    val matchedSnippet: String
)

/**
 * High-performance in-memory index for all 6,236 Ayahs of the Holy Quran,
 * parsed authentically from the King Fahd Complex verified dataset (quran_pages_extracted.json).
 * Supports sub-millisecond search across words, verses, surahs, and instant tap-to-ayah selection.
 */
object QuranDataIndex {

    private val allAyahsList = ArrayList<Ayah>(6250)
    private val normalizedAyahsText = ArrayList<String>(6250)
    private val pageToAyahsMap = ConcurrentHashMap<Int, MutableList<Ayah>>()
    private val surahAyahKeyMap = ConcurrentHashMap<Long, Ayah>()
    private val tokenToAyahMap = ConcurrentHashMap<Int, Ayah>(90000)

    @Volatile
    private var isInitialized = false

    private val SURAH_NAMES = arrayOf(
        "الفاتحة", "البقرة", "آل عمران", "النساء", "المائدة", "الأنعام", "الأعراف", "الأنفال", "التوبة", "يونس",
        "هود", "يوسف", "الرعد", "إبراهيم", "الحجر", "النحل", "الإسراء", "الكهف", "مريم", "طه",
        "الأنبياء", "الحج", "المؤمنون", "النور", "الفرقان", "الشعراء", "النمل", "القصص", "العنكبوت", "الروم",
        "لقمان", "السجدة", "الأحزاب", "سبأ", "فاطر", "يس", "الصافات", "ص", "الزمر", "غافر",
        "فصلت", "الشورى", "الزخرف", "الدخان", "الجاثية", "الأحقاف", "محمد", "الفتح", "الحجرات", "ق",
        "الذاريات", "الطور", "النجم", "القمر", "الرحمن", "الواقعة", "الحديد", "المجادلة", "الحشر", "الممتحنة",
        "الصف", "الجمعة", "المنافقون", "التغابن", "الطلاق", "التحريم", "الملك", "القلم", "الحاقة", "المعارج",
        "نوح", "الجن", "المزمل", "المدثر", "القيامة", "الإنسان", "المرسلات", "النبأ", "النازعات", "عبس",
        "التكوير", "الانفطار", "المطففين", "الانشقاق", "البروج", "الطارق", "الأعلى", "الغاشية", "الفجر", "البلد",
        "الشمس", "الليل", "الضحى", "الشرح", "التين", "العلق", "القدر", "البينة", "الزلزلة", "العاديات",
        "القارعة", "التكاثر", "العصر", "الهمزة", "الفيل", "قريش", "الماعون", "الكوثر", "الكافرون", "النصر",
        "المسد", "الإخلاص", "الفلق", "الناس"
    )

    private val ARABIC_DIGITS = setOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun packTokenKey(page: Int, lineIndex: Int, tokenIndex: Int): Int {
        return (page shl 16) or ((lineIndex and 0xFF) shl 8) or (tokenIndex and 0xFF)
    }

    private fun arabicDigitsToInt(str: String): Int {
        var num = 0
        for (c in str) {
            when (c) {
                '٠' -> num = num * 10 + 0
                '١' -> num = num * 10 + 1
                '٢' -> num = num * 10 + 2
                '٣' -> num = num * 10 + 3
                '٤' -> num = num * 10 + 4
                '٥' -> num = num * 10 + 5
                '٦' -> num = num * 10 + 6
                '٧' -> num = num * 10 + 7
                '٨' -> num = num * 10 + 8
                '٩' -> num = num * 10 + 9
                in '0'..'9' -> num = num * 10 + (c - '0')
            }
        }
        return num
    }

    fun normalizeArabic(text: String): String {
        return text
            .replace(Regex("[\u0617-\u061A\u064B-\u065F\u0670\u06D6-\u06DC\u06DF-\u06E8\u06EA-\u06ED]"), "")
            .replace('إ', 'ا')
            .replace('أ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .replace("ـ", "")
            .trim()
    }

    suspend fun ensureInitialized(context: Context) = withContext(Dispatchers.IO) {
        if (isInitialized && allAyahsList.isNotEmpty()) return@withContext
        synchronized(this) {
            if (isInitialized && allAyahsList.isNotEmpty()) return@synchronized
            try {
                val jsonString = context.assets.open("quran_pages_extracted.json").bufferedReader().use { it.readText() }
                val jsonArray = JSONArray(jsonString)

                var currentSurahIdx = 0
                val pendingWords = mutableListOf<String>()
                val pendingTokenKeys = mutableListOf<Int>()

                for (i in 0 until jsonArray.length()) {
                    val pObj = jsonArray.getJSONObject(i)
                    val pNum = pObj.getInt("pageNumber")
                    val linesArray = pObj.getJSONArray("lines")

                    for (j in 0 until linesArray.length()) {
                        val line = linesArray.getString(j).trim()

                        if (line.startsWith("سُورَةُ")) {
                            currentSurahIdx++
                            continue
                        }

                        // Ignore standalone Bismillah on lines where it is not Ayah 1 of Al-Fatiha
                        if (line == "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ" && currentSurahIdx != 1) {
                            continue
                        }

                        val tokens = line.split(" ")
                        var tokenIdx = 0
                        for (token in tokens) {
                            val tok = token.trim()
                            if (tok.isEmpty()) continue

                            val key = packTokenKey(pNum, j, tokenIdx)
                            tokenIdx++

                            val isAyahMarker = tok.all { it in ARABIC_DIGITS }
                            if (isAyahMarker) {
                                val ayahNum = arabicDigitsToInt(tok)
                                val ayahText = pendingWords.joinToString(" ").trim()
                                pendingWords.clear()

                                val sNum = currentSurahIdx.coerceIn(1, 114)
                                val sName = if (sNum in 1..SURAH_NAMES.size) SURAH_NAMES[sNum - 1] else ""
                                val numberInQuran = allAyahsList.size + 1

                                val ayah = Ayah(
                                    numberInSurah = ayahNum,
                                    textAr = ayahText,
                                    numberInQuran = numberInQuran,
                                    juz = ((pNum - 1) / 20) + 1,
                                    page = pNum,
                                    surahNumber = sNum,
                                    surahNameAr = sName
                                )

                                allAyahsList.add(ayah)
                                normalizedAyahsText.add(normalizeArabic(ayahText))

                                val pageList = pageToAyahsMap.getOrPut(pNum) { mutableListOf() }
                                pageList.add(ayah)

                                val sAyahKey = (sNum.toLong() shl 32) or (ayahNum.toLong() and 0xFFFFFFFFL)
                                surahAyahKeyMap[sAyahKey] = ayah

                                // Map all preceding words + marker to this Ayah
                                pendingTokenKeys.forEach { tKey ->
                                    tokenToAyahMap[tKey] = ayah
                                }
                                tokenToAyahMap[key] = ayah
                                pendingTokenKeys.clear()
                            } else {
                                pendingWords.add(tok)
                                pendingTokenKeys.add(key)
                            }
                        }
                    }
                }
                isInitialized = true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun getAllAyahs(): List<Ayah> = allAyahsList

    fun getAyahsForSurah(surahNumber: Int): List<Ayah> {
        return allAyahsList.filter { it.surahNumber == surahNumber }
    }

    fun getAyahsForPage(page: Int): List<Ayah> {
        return pageToAyahsMap[page] ?: emptyList()
    }

    fun getAyah(surahNumber: Int, ayahNumber: Int): Ayah? {
        val key = (surahNumber.toLong() shl 32) or (ayahNumber.toLong() and 0xFFFFFFFFL)
        return surahAyahKeyMap[key]
    }

    fun getAyahAtToken(page: Int, lineIndex: Int, tokenIndex: Int): Ayah? {
        val key = packTokenKey(page, lineIndex, tokenIndex)
        return tokenToAyahMap[key]
    }

    fun getAyahByQuranNumber(numberInQuran: Int): Ayah? {
        val idx = numberInQuran - 1
        return if (idx in 0 until allAyahsList.size) allAyahsList[idx] else null
    }

    fun searchAyahs(context: Context, rawQuery: String, limit: Int = 100): List<QuranSearchResult> {
        val q = normalizeArabic(rawQuery).lowercase()
        if (q.isEmpty()) return emptyList()

        val results = mutableListOf<QuranSearchResult>()
        val numericVal = rawQuery.trim().toIntOrNull()

        for (i in allAyahsList.indices) {
            val ayah = allAyahsList[i]
            val normText = normalizedAyahsText[i]

            var isMatch = false
            if (normText.contains(q)) {
                isMatch = true
            } else if (normalizeArabic(ayah.surahNameAr).contains(q)) {
                isMatch = true
            } else if (numericVal != null && (ayah.numberInSurah == numericVal || ayah.page == numericVal)) {
                isMatch = true
            }

            if (isMatch) {
                results.add(
                    QuranSearchResult(
                        ayah = ayah,
                        surahNumber = ayah.surahNumber,
                        surahNameAr = ayah.surahNameAr,
                        numberInSurah = ayah.numberInSurah,
                        pageNumber = ayah.page,
                        matchedSnippet = ayah.textAr
                    )
                )
                if (results.size >= limit) break
            }
        }
        return results
    }

    fun getAyahAudioUrl(surahNumber: Int, ayahNumber: Int, reciterSubfolder: String = "Alafasy_128kbps"): String {
        val surahStr = String.format("%03d", surahNumber)
        val ayahStr = String.format("%03d", ayahNumber)
        return "https://everyayah.com/data/$reciterSubfolder/$surahStr$ayahStr.mp3"
    }

    fun getAyahCdnUrl(numberInQuran: Int): String {
        return "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$numberInQuran.mp3"
    }
}
