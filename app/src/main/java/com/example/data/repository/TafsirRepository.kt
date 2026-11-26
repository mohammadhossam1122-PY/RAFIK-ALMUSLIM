package com.example.data.repository

import android.content.Context
import android.text.Html
import android.os.Build
import com.example.data.local.OfflineQuranContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Repository for fetching, caching, and serving authentic Quranic Tafsir
 * (التفسير الميسر).
 */
class TafsirRepository(private val context: Context) {

    private companion object {
        val memoryCache = ConcurrentHashMap<String, String>()
    }

    private val prefs = context.applicationContext.getSharedPreferences("rafiq_tafsir_cache", Context.MODE_PRIVATE)

    suspend fun getTafsir(
        surahNumber: Int,
        ayahNumber: Int
    ): String = withContext(Dispatchers.IO) {
        val cacheKey = "${surahNumber}_${ayahNumber}_muyassar"

        // 1. Check memory cache
        memoryCache[cacheKey]?.let { return@withContext it }

        // The King Fahd Complex Muyassar dataset is bundled locally for complete offline access.
        val official = runCatching {
            OfflineQuranContent.getMuyassarTafsir(context, surahNumber, ayahNumber)
        }.getOrNull()?.let(::decodeHtml)
        if (!official.isNullOrBlank()) {
            memoryCache[cacheKey] = official
            return@withContext official
        }

        // 2. Check persistent SharedPreferences cache
        val localCached = prefs.getString(cacheKey, null)
        if (!localCached.isNullOrBlank()) {
            memoryCache[cacheKey] = localCached
            return@withContext localCached
        }

        // 3. Fallback to the bundled short tafsir for a verse missing from the complete local dataset.
        val builtin = getBuiltinTafsir(surahNumber, ayahNumber)
        val result = builtin ?: "لا يتوفر تفسير محفوظ لهذه الآية."
        memoryCache[cacheKey] = result
        result
    }

    private fun decodeHtml(text: String): String {
        val spanned = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Html.fromHtml(text, Html.FROM_HTML_MODE_COMPACT)
        } else {
            @Suppress("DEPRECATION")
            Html.fromHtml(text)
        }
        return spanned.toString().replace(Regex("[\\t\\x0B\\f\\r ]+"), " ")
            .replace(Regex(" *\\n *"), "\n").trim()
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
