package com.example.data.local

import android.content.Context
import android.webkit.CookieManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import java.util.concurrent.TimeUnit

data class SimilarAyahMatch(
    val surahNumber: Int,
    val ayahNumber: Int,
    val matchedWords: Int,
    val coverage: Double,
    val score: Double
)

/** Stores and reads the QUL Similar Ayah JSON package for offline ayah options. */
object SimilarAyahResource {
    private const val QUL_HOST = "qul.tarteel.ai"
    private const val MAX_DOWNLOAD_BYTES = 64L * 1024 * 1024
    private const val MAX_REDIRECTS = 5

    private val client = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun packageFile(context: Context): File = File(context.filesDir, "ayah-resources/similar-ayah.json")

    /** Resolves redirects and reads the file size without downloading its body. */
    suspend fun getRemoteSize(url: String): Long = withContext(Dispatchers.IO) {
        var currentUrl = HttpUrl.get(url)
        require(currentUrl.isHttps && currentUrl.host == QUL_HOST) { "رابط المورد غير موثوق." }
        repeat(MAX_REDIRECTS + 1) {
            val request = requestFor(currentUrl).head().build()
            client.newCall(request).execute().use { response ->
                if (response.isRedirect) {
                    currentUrl = nextUrl(currentUrl, response.header("Location"))
                    return@use
                }
                check(response.isSuccessful) { "تعذّر معرفة حجم الملف (HTTP ${response.code})." }
                return@withContext response.header("Content-Length")?.toLongOrNull()
                    ?.takeIf { it in 1..MAX_DOWNLOAD_BYTES }
                    ?: error("المصدر لم يحدد حجمًا صالحًا للملف.")
            }
        }
        error("تجاوز رابط التنزيل عدد التحويلات المسموح.")
    }

    suspend fun download(context: Context, url: String, expectedBytes: Long): File = withContext(Dispatchers.IO) {
        require(expectedBytes in 1..MAX_DOWNLOAD_BYTES) { "حجم الملف خارج النطاق المسموح." }
        var currentUrl = HttpUrl.get(url)
        require(currentUrl.isHttps && currentUrl.host == QUL_HOST) { "رابط المورد غير موثوق." }
        val temporary = File(context.cacheDir, "similar-ayah-${System.nanoTime()}.part")
        val destination = packageFile(context)
        try {
            repeat(MAX_REDIRECTS + 1) {
                val request = requestFor(currentUrl).get().build()
                client.newCall(request).execute().use { response ->
                    if (response.isRedirect) {
                        currentUrl = nextUrl(currentUrl, response.header("Location"))
                        return@use
                    }
                    check(response.isSuccessful) { "تعذّر تنزيل بيانات الآيات المتشابهة (HTTP ${response.code})." }
                    val body = response.body ?: error("وصل ملف فارغ من المصدر.")
                    val bodySize = body.contentLength()
                    if (bodySize >= 0) require(bodySize == expectedBytes) { "تغيّر حجم الملف بعد فحصه؛ أعد المحاولة." }
                    var received = 0L
                    temporary.outputStream().buffered().use { output ->
                        body.byteStream().use { input ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                received += count
                                require(received <= expectedBytes && received <= MAX_DOWNLOAD_BYTES) {
                                    "تجاوز التنزيل الحجم الذي تم عرضه."
                                }
                                output.write(buffer, 0, count)
                            }
                        }
                    }
                    require(received == expectedBytes) { "اكتمل التنزيل بحجم غير مطابق؛ أعد المحاولة." }
                    validatePackage(temporary)
                    check(destination.parentFile?.mkdirs() == true || destination.parentFile?.isDirectory == true) {
                        "تعذّر تجهيز مساحة بيانات الآيات."
                    }
                    if (destination.exists()) destination.delete()
                    check(temporary.renameTo(destination)) { "تعذّر حفظ الحزمة على الجهاز." }
                    return@withContext destination
                }
            }
            error("تجاوز رابط التنزيل عدد التحويلات المسموح.")
        } finally {
            temporary.delete()
        }
    }

    suspend fun getMatches(context: Context, surahNumber: Int, ayahNumber: Int): List<SimilarAyahMatch> =
        withContext(Dispatchers.IO) {
            val file = packageFile(context)
            check(file.isFile) { "نزّل حزمة الآيات المتشابهة أولًا." }
            val records = readRows(file.readText(Charsets.UTF_8))
            val verseKey = "$surahNumber:$ayahNumber"
            records.mapNotNull { row ->
                if (row.optString("verse_key") != verseKey) return@mapNotNull null
                val matchedKey = row.optString("matched_ayah_key").split(':')
                if (matchedKey.size != 2) return@mapNotNull null
                val matchedSurah = matchedKey[0].toIntOrNull() ?: return@mapNotNull null
                val matchedAyah = matchedKey[1].toIntOrNull() ?: return@mapNotNull null
                if (matchedSurah !in 1..114 || matchedAyah !in 1..286) return@mapNotNull null
                SimilarAyahMatch(
                    surahNumber = matchedSurah,
                    ayahNumber = matchedAyah,
                    matchedWords = row.optInt("matched_words_count"),
                    coverage = row.optDouble("coverage"),
                    score = row.optDouble("score")
                )
            }.sortedWith(compareByDescending<SimilarAyahMatch> { it.score }.thenByDescending { it.coverage })
        }

    private fun requestFor(url: HttpUrl): Request.Builder {
        val builder = Request.Builder().url(url).header("User-Agent", "RafiqAndroid/1.0")
        if (url.host == QUL_HOST) {
            val cookie = CookieManager.getInstance().getCookie(url.toString())
            if (!cookie.isNullOrBlank()) builder.header("Cookie", cookie)
        }
        return builder
    }

    private fun nextUrl(current: HttpUrl, location: String?): HttpUrl {
        val next = current.resolve(location ?: error("المصدر أعاد رابط تحويل فارغ."))
            ?: error("رابط التحويل غير صالح.")
        require(next.isHttps) { "رابط التنزيل غير آمن." }
        return next
    }

    private fun validatePackage(file: File) {
        val text = file.readText(Charsets.UTF_8)
        val rows = readRows(text)
        require(rows.isNotEmpty()) { "ملف المورد لا يحتوي سجلات آيات متشابهة." }
        require(rows.size <= 1_000_000) { "عدد سجلات المورد أكبر من المتوقع." }
        val sample = rows.first()
        require(sample.has("verse_key") && sample.has("matched_ayah_key")) {
            "ملف المورد لا يطابق بنية الآيات المتشابهة المتوقعة."
        }
    }

    private fun readRows(text: String): List<JSONObject> {
        val root = JSONTokener(text).nextValue()
        val array = when (root) {
            is JSONArray -> root
            is JSONObject -> root.optJSONArray("data")
                ?: root.optJSONArray("similar_ayahs")
                ?: root.optJSONArray("rows")
                ?: JSONArray().also { values ->
                    val keys = root.keys()
                    while (keys.hasNext()) root.optJSONObject(keys.next())?.let(values::put)
                }
            else -> error("تنسيق حزمة الآيات المتشابهة غير معروف.")
        }
        return List(array.length()) { index -> array.getJSONObject(index) }
    }
}
