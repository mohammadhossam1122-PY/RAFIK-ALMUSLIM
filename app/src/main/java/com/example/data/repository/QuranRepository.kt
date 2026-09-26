package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.Ayah
import com.example.data.model.MushafPage
import com.example.data.model.QuranBookmark
import com.example.data.model.QuranReciter
import com.example.data.model.SurahDetail
import com.example.data.model.SurahMeta
import com.example.data.model.UthmaniTextAdjuster
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.util.concurrent.ConcurrentHashMap

class QuranRepository(private val context: Context) {

    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences("quran_prefs", Context.MODE_PRIVATE)
    }

    // In-memory cache for fetched Surahs & Pages
    private val surahCache = ConcurrentHashMap<Int, SurahDetail>()
    private val pageCache = ConcurrentHashMap<Int, MushafPage>()

    fun getAllSurahs(): List<SurahMeta> {
        return QuranBuiltinData.ALL_SURAHS
    }

    fun getReciters(): List<QuranReciter> {
        return QuranBuiltinData.POPULAR_RECITERS
    }

    fun getDefaultReciter(): QuranReciter {
        val savedId = prefs.getString("selected_reciter_id", "mishary_alafasy")
        return QuranBuiltinData.POPULAR_RECITERS.find { it.id == savedId }
            ?: QuranBuiltinData.POPULAR_RECITERS.first()
    }

    fun saveSelectedReciter(reciterId: String) {
        prefs.edit().putString("selected_reciter_id", reciterId).apply()
    }

    fun getSurahMeta(number: Int): SurahMeta? {
        return QuranBuiltinData.ALL_SURAHS.find { it.number == number }
    }

    fun getMushafPage(pageNumber: Int): Flow<Result<MushafPage>> = flow {
        val validPage = pageNumber.coerceIn(1, 604)
        pageCache[validPage]?.let { cached ->
            emit(Result.success(cached))
            return@flow
        }
        // Always load the 100% verified text from the user's King Fahd Complex Word Document
        try {
            val verifiedPage = com.example.data.local.VerifiedWordDocQuranDataSource.getMushafPage(context, validPage)
            if (verifiedPage.pageLines.isNotEmpty()) {
                pageCache[validPage] = verifiedPage
                emit(Result.success(verifiedPage))
                return@flow
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val juzNum = QuranBuiltinData.getJuzForPage(validPage)
        val juzName = QuranBuiltinData.getJuzName(juzNum)
        val surahMeta = QuranBuiltinData.findSurahForPage(validPage)

        val indexedAyahs = com.example.data.local.QuranDataIndex.getAyahsForPage(validPage)
        val lines = com.example.data.local.VerifiedWordDocQuranDataSource.getPageLinesSync(context, validPage)
        val pageObj = MushafPage(
            pageNumber = validPage,
            juzNumber = juzNum,
            juzNameAr = juzName,
            ayahs = indexedAyahs,
            mainSurahName = surahMeta.nameAr,
            hizbQuarter = 1,
            pageLines = lines
        )
        pageCache[validPage] = pageObj
        emit(Result.success(pageObj))
    }.flowOn(Dispatchers.IO)

    fun getSurahDetail(surahNumber: Int): Flow<Result<SurahDetail>> = flow {
        // 1. Check memory cache first
        surahCache[surahNumber]?.let { cached ->
            emit(Result.success(cached))
            return@flow
        }

        val meta = getSurahMeta(surahNumber) ?: run {
            emit(Result.failure(IllegalArgumentException("رقم السورة غير صالح")))
            return@flow
        }

        // 2. Check if we have builtin complete text
        val builtinAyahs = QuranBuiltinData.BUILTIN_SURAHS[surahNumber]
        if (builtinAyahs != null && builtinAyahs.size >= meta.numberOfAyahs) {
            val detail = SurahDetail(
                surah = meta,
                ayahs = builtinAyahs,
                bismillahPre = surahNumber != 9 && surahNumber != 1
            )
            surahCache[surahNumber] = detail
            emit(Result.success(detail))
            return@flow
        }

        // 3. Check authentic QuranDataIndex
        val indexedAyahs = com.example.data.local.QuranDataIndex.getAyahsForSurah(surahNumber)
        if (indexedAyahs.isNotEmpty()) {
            val detail = SurahDetail(
                surah = meta,
                ayahs = indexedAyahs,
                bismillahPre = surahNumber != 9 && surahNumber != 1
            )
            surahCache[surahNumber] = detail
            emit(Result.success(detail))
            return@flow
        }

        if (builtinAyahs != null) {
            val detail = SurahDetail(
                surah = meta,
                ayahs = builtinAyahs,
                bismillahPre = surahNumber != 9 && surahNumber != 1
            )
            surahCache[surahNumber] = detail
            emit(Result.success(detail))
        } else {
            emit(Result.failure(IllegalStateException("تعذر تحميل نص السورة")))
        }
    }.flowOn(Dispatchers.IO)

    fun saveBookmark(surahNumber: Int, surahName: String, ayahNumber: Int = 1, pageNumber: Int = 1) {
        prefs.edit()
            .putInt("bookmark_surah_num", surahNumber)
            .putString("bookmark_surah_name", surahName)
            .putInt("bookmark_ayah_num", ayahNumber)
            .putInt("bookmark_page_num", pageNumber)
            .putLong("bookmark_timestamp", System.currentTimeMillis())
            .apply()
    }

    fun getBookmark(): QuranBookmark? {
        val num = prefs.getInt("bookmark_surah_num", -1)
        if (num == -1) return null
        val name = prefs.getString("bookmark_surah_name", "") ?: ""
        val ayah = prefs.getInt("bookmark_ayah_num", 1)
        val page = prefs.getInt("bookmark_page_num", 1)
        val time = prefs.getLong("bookmark_timestamp", 0L)
        return QuranBookmark(num, name, ayah, page, time)
    }

    fun getSavedFontSize(): Float {
        return prefs.getFloat("quran_font_size", 22f)
    }

    fun saveFontSize(size: Float) {
        prefs.edit().putFloat("quran_font_size", size).apply()
    }

    fun getSavedBoldFont(): Boolean {
        return prefs.getBoolean("use_bold_font", false)
    }

    fun saveBoldFont(useBold: Boolean) {
        prefs.edit().putBoolean("use_bold_font", useBold).apply()
    }
}
