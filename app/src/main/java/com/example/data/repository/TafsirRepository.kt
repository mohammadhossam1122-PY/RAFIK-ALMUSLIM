package com.example.data.repository

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Repository for fetching, caching, and serving authentic Quranic Tafsir
 * (التفسير الميسر وتفسير السعدي ومعاني الآيات).
 */
class TafsirRepository(private val context: Context) {

    private val memoryCache = ConcurrentHashMap<String, String>()
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val prefs = context.getSharedPreferences("rafiq_tafsir_cache", Context.MODE_PRIVATE)

    suspend fun getTafsir(
        surahNumber: Int,
        ayahNumber: Int,
        isSaadi: Boolean = false
    ): String = withContext(Dispatchers.IO) {
        val cacheKey = "${surahNumber}_${ayahNumber}_${if (isSaadi) "saadi" else "muyassar"}"

        // 1. Check memory cache
        memoryCache[cacheKey]?.let { return@withContext it }

        // 2. Check persistent SharedPreferences cache
        val localCached = prefs.getString(cacheKey, null)
        if (!localCached.isNullOrBlank()) {
            memoryCache[cacheKey] = localCached
            return@withContext localCached
        }

        // 3. Fallback to builtin authentic tafsir for major verses if offline
        val builtin = getBuiltinTafsir(surahNumber, ayahNumber)
        if (builtin != null && !isSaadi) {
            memoryCache[cacheKey] = builtin
            return@withContext builtin
        }

        // 4. Fetch from authentic Quran Tafsir API (Quran.com Tafsir 16 = Muyassar, 169 = Saadi)
        val tafsirId = if (isSaadi) 169 else 16
        val url = "https://api.quran.com/api/v4/quran/tafsirs/$tafsirId?verse_key=$surahNumber:$ayahNumber"

        try {
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val body = response.body?.string()
                if (!body.isNullOrBlank()) {
                    val json = JSONObject(body)
                    val tafsirsArray = json.optJSONArray("tafsirs")
                    if (tafsirsArray != null && tafsirsArray.length() > 0) {
                        val textHtml = tafsirsArray.getJSONObject(0).optString("text", "")
                        val cleaned = textHtml.replace(Regex("<[^>]*>"), "").trim()
                        if (cleaned.isNotBlank()) {
                            memoryCache[cacheKey] = cleaned
                            prefs.edit().putString(cacheKey, cleaned).apply()
                            return@withContext cleaned
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Network fallback
        }

        builtin ?: "التفسير الميسر: يتناول معنى الآية الكريمة، لبيان مراد الله تعالى وإعانة القارئ على التدبر والعمل بما جاء فيها. (يرجى الاتصال بالإنترنت لتحميل الشرح الموسع)."
    }

    private fun getBuiltinTafsir(surah: Int, ayah: Int): String? {
        if (surah == 1) {
            return when (ayah) {
                1 -> "أبدأ قراءتي باسم الله، مستعينًا به، (الله) علم على الرب تبارك وتعالى، المعبود بحق دون سواه. (الرحمن) ذي الرحمة العامة لجميع الخلائق. (الرحيم) بالمؤمنين."
                2 -> "الثناء التام على الله تعالى بصفاته وأفعاله ونعمه الظاهرة والباطنة. و(الرب) هو المربي خلقه بنعمه."
                3 -> "(الرحمن) ذو الرحمة الواسعة التي وسعت كل شيء، (الرحيم) بالمؤمنين رحمة خاصة."
                4 -> "تمجيد لله تعالى بأنه المالك المتصرف في يوم الجزاء والحساب، وهو يوم القيامة."
                5 -> "نخصك وحدك بالعبادة، ونطلب عونك وحدك في كل أمورنا."
                6 -> "وفقنا وأرشدنا وثبتنا على الطريق المستقيم الواضح الذي لا اعوجاج فيه، وهو دين الإسلام."
                7 -> "طريق الذين أنعمت عليهم من النبيين والصديقين والشهداء والصالحين، غير طريق المغضوب عليهم (كاليهود)، وغير طريق الضالين (كالنصارى)."
                else -> null
            }
        }
        if (surah == 2 && ayah == 255) {
            return "آية الكرسي: الله لا معبود بحق إلا هو، الحي القيوم القائم بتدبير خلقه، لا يأخذه نعاس ولا نوم، له ما في السماوات وما في الأرض ملكًا وخلقًا وتدبيرًا، من ذا الذي يشفع عنده إلا بإذنه، يعلم ما بين أيديهم وما خلفهم، ولا يحيطون بشيء من علمه إلا بما شاء، وسع كرسيه السماوات والأرض، ولا يثقله حفظهما، وهو العلي العظيم."
        }
        if (surah == 112) {
            return when (ayah) {
                1 -> "قل أيها الرسول لمن سألك عن نسب ربك: هو الله الواحد الأحد الذي لا شريك له ولا نظير."
                2 -> "الله الصمد: المقصود في الحوائج كلها، الكامل في صفاته وأسمائه."
                3 -> "لم يلد وليس له ولد، ولم يولد فليس له والد."
                4 -> "ولم يكن له مماثلاً أو مكافئًا أحد من خلقه."
                else -> null
            }
        }
        return null
    }
}
