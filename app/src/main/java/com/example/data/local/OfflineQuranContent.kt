package com.example.data.local

import android.content.Context
import org.json.JSONArray
import java.util.zip.GZIPInputStream

/** Reads the compact, official per-ayah text assets without loading unrelated content. */
object OfflineQuranContent {
    private const val SEARCH_ASSET = "quran_search_text.data"
    private const val TAFSIR_ASSET = "tafsir_muyassar.data"

    @Volatile
    private var searchText: Map<Long, String>? = null

    @Volatile
    private var tafsirText: Map<Long, String>? = null

    fun getSearchText(context: Context): Map<Long, String> {
        searchText?.let { return it }
        return synchronized(this) {
            searchText ?: readRecords(context, SEARCH_ASSET).also { searchText = it }
        }
    }

    fun getMuyassarTafsir(context: Context, surah: Int, ayah: Int): String? {
        val records = tafsirText ?: synchronized(this) {
            tafsirText ?: readRecords(context, TAFSIR_ASSET).also { tafsirText = it }
        }
        return records[key(surah, ayah)]
    }

    private fun readRecords(context: Context, asset: String): Map<Long, String> {
        val json = context.assets.open(asset).use { input ->
            GZIPInputStream(input).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        val array = JSONArray(json)
        val records = HashMap<Long, String>(array.length())
        for (i in 0 until array.length()) {
            val record = array.getJSONObject(i)
            val text = record.optString("t").trim()
            if (text.isNotEmpty()) records[key(record.getInt("s"), record.getInt("a"))] = text
        }
        return records
    }

    private fun key(surah: Int, ayah: Int): Long =
        (surah.toLong() shl 32) or (ayah.toLong() and 0xFFFFFFFFL)
}
