package com.example.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.guardian.ContentFilterEngine
import com.example.ui.theme.IslamicGold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ChatMessage(
    val sender: String, // "USER" or "AI"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

object GeminiApiKeyStorage {
    private const val PREFS_NAME = "noor_ai_prefs"
    private const val KEY_API_KEY = "gemini_api_key"

    fun getApiKey(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_API_KEY, null)?.trim()
        if (!saved.isNullOrBlank()) {
            return saved
        }
        return try {
            val field = BuildConfig::class.java.getField("GEMINI_API_KEY")
            val buildKey = field.get(null) as? String ?: ""
            if (buildKey == "YOUR_GEMINI_API_KEY" || buildKey == "MY_GEMINI_API_KEY") "" else buildKey
        } catch (_: Throwable) {
            ""
        }
    }

    fun setApiKey(context: Context, key: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_API_KEY, key.trim()).apply()
    }
}

/**
 * AI-powered Islamic Devotion & Spiritual Assistant (powered by Google Gemini).
 * Moderated and filtered to ensure sacred, wholesome interaction.
 * Supports custom Gemini API key configuration and built-in verified answers.
 */
@Composable
fun GeminiIslamicAssistantDialog(
    initialPrompt: String? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    var showKeyDialog by remember { mutableStateOf(false) }
    var currentApiKey by remember { mutableStateOf(GeminiApiKeyStorage.getApiKey(context)) }

    val quickQuestions = listOf(
        "ما فضل سورة الكهف يوم الجمعة؟",
        "اشرح لي فضل آية الكرسي ومعانيها العظيمة",
        "أذكار مأثورة لتفريج الهم والكرب",
        "كيفية صلاة قيام الليل والوتر؟",
        "ما أجر قراءة القرآن وحفظه؟"
    )

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                sender = "AI",
                text = "السلام عليكم ورحمة الله وبركاته.\nمرحباً بك في المساعد الإسلامي الذكي لرفيق المسلم. كيف يمكنني إعانتك اليوم في تدبر آيات القرآن أو فضل الأذكار والأعمال الصالحة؟"
            )
        )
    }

    var userInput by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var inputError by remember { mutableStateOf<String?>(null) }

    val httpClient = remember {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    fun sendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return

        // 1. Content Moderation & Profanity Filter Inspection
        val filterResult = ContentFilterEngine.checkText(trimmed)
        if (filterResult.isViolating) {
            inputError = "نرجو الالتزام بالألفاظ الطيبة ومراعاة آداب السؤال الإسلامي."
            return
        }

        inputError = null
        messages.add(ChatMessage(sender = "USER", text = trimmed))
        userInput = ""
        isLoading = true

        coroutineScope.launch {
            val response = queryGemini(context, httpClient, trimmed, currentApiKey)
            messages.add(ChatMessage(sender = "AI", text = response))
            isLoading = false
        }
    }

    // Auto-send initial prompt if provided
    LaunchedEffect(initialPrompt) {
        if (!initialPrompt.isNullOrBlank()) {
            sendMessage(initialPrompt)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .border(1.2.dp, IslamicGold.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // --- 1. Dialog Header ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(IslamicGold),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "المساعد الإسلامي الذكي",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (currentApiKey.isNotBlank()) "متصل عبر Google Gemini API ✓" else "ذكاء إسلامي مدمج + دعم API",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (currentApiKey.isNotBlank()) Color(0xFF2E7D32) else IslamicGold
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        // API Key Settings Button
                        IconButton(onClick = { showKeyDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = "إعداد مفتاح API",
                                tint = if (currentApiKey.isNotBlank()) IslamicGold else MaterialTheme.colorScheme.error
                            )
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // API Key Notice if missing
                if (currentApiKey.isBlank()) {
                    Surface(
                        color = IslamicGold.copy(alpha = 0.15f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showKeyDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.VpnKey, contentDescription = null, tint = IslamicGold, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "أضف مفتاح Gemini API للإجابات الشاملة الفورية",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                text = "إدخال المفتاح",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = IslamicGold,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                // --- 2. Chat Messages Area ---
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages) { message ->
                        val isUser = message.sender == "USER"
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                        ) {
                            Card(
                                shape = RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (isUser) 16.dp else 4.dp,
                                    bottomEnd = if (isUser) 4.dp else 16.dp
                                ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isUser) IslamicGold.copy(alpha = 0.25f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier.widthIn(max = 300.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = message.text,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            lineHeight = 22.sp,
                                            fontWeight = if (isUser) FontWeight.Medium else FontWeight.Normal
                                        )
                                    )
                                    if (!isUser) {
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            Text(
                                                text = "نسخ الإجابة",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = IslamicGold,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                modifier = Modifier.clickable {
                                                    clipboardManager.setText(AnnotatedString(message.text))
                                                    Toast.makeText(context, "تم نسخ الرد", Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isLoading) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = IslamicGold
                                )
                                Text(
                                    text = "جاري استحضار الإجابة من الذكاء الاصطناعي...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // --- 3. Quick Suggested Questions ---
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(quickQuestions) { question ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, IslamicGold.copy(alpha = 0.4f)),
                            modifier = Modifier.clickable { sendMessage(question) }
                        ) {
                            Text(
                                text = question,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                inputError?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }

                // --- 4. Input Row ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = userInput,
                        onValueChange = {
                            userInput = it
                            if (inputError != null) inputError = null
                        },
                        placeholder = { Text("اكتب سؤالك الديني أو الآية للتدبر...", fontSize = 13.sp) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    IconButton(
                        onClick = { sendMessage(userInput) },
                        enabled = userInput.isNotBlank() && !isLoading,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (userInput.isNotBlank() && !isLoading) IslamicGold else MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "إرسال",
                            tint = if (userInput.isNotBlank() && !isLoading) Color.Black else Color.Gray
                        )
                    }
                }
            }
        }
    }

    // API Key Input Dialog
    if (showKeyDialog) {
        var tempKey by remember { mutableStateOf(currentApiKey) }
        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            title = {
                Text(
                    text = "إعداد مفتاح Gemini API",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "أدخل مفتاح Google Gemini API للتمتع بالإجابات الفورية والاستشارات الإسلامية الشاملة المدعومة بالذكاء الاصطناعي.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = tempKey,
                        onValueChange = { tempKey = it },
                        placeholder = { Text("الصق مفتاح API هنا...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (tempKey.isNotBlank()) {
                        Text(
                            text = "المفتاح جاهز للحفظ والتفعيل",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF2E7D32)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        GeminiApiKeyStorage.setApiKey(context, tempKey)
                        currentApiKey = tempKey.trim()
                        showKeyDialog = false
                        Toast.makeText(context, "تم حفظ مفتاح API بنجاح", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IslamicGold, contentColor = Color.Black)
                ) {
                    Text("حفظ وتفعيل", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showKeyDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

private suspend fun queryGemini(
    context: Context,
    client: OkHttpClient,
    userPrompt: String,
    apiKey: String
): String = withContext(Dispatchers.IO) {
    if (apiKey.isNotBlank()) {
        val systemInstruction = "أنت مساعد إسلامي حكيم، رفيق المسلم، تقدم إجابات موثوقة ومبسطة في تدبر القرآن الكريم وشرح الأحاديث والتشجيع على مكارم الأخلاق والعبادات، باللغة العربية الفصيحة الميسرة مع ذكر الأدلة القرآنية والأحاديث الصحيحة كلما أمكن."

        val jsonBody = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", "$systemInstruction\n\nالسؤال: $userPrompt") })
                    })
                })
            })
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey"
        val request = Request.Builder()
            .url(url)
            .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
            .build()

        try {
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val responseBody = response.body?.string() ?: ""
                val json = JSONObject(responseBody)
                val candidates = json.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val content = candidates.getJSONObject(0).optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        return@withContext parts.getJSONObject(0).optString("text", "لم يتم تلقي رد مناسب.")
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Built-in intelligent Islamic answers when offline or before setting custom API key
    val p = userPrompt.trim()
    when {
        p.contains("الكهف") -> {
            "فضل قراءة سورة الكهف يوم الجمعة:\n" +
            "قال رسول الله ﷺ: «من قرأ سورةَ الكهفِ في يومِ الجمعةِ أضاء له من النورِ ما بين الجُمُعتَين» (رواه الحاكم وصححه الألباني).\n" +
            "كما أن حفظ أول عشر آيات منها يعصم العبد من فتنة المسيح الدجال كما ثبت في صحيح مسلم.\n\n" +
            "💡 يمكنك إدخال مفتاح Gemini API عبر زر المفتاح 🔑 بأعلى الشاشة لطرح أي أسئلة أخرى بتوسع."
        }
        p.contains("الكرسي") -> {
            "فضل آية الكرسي العظيمة (البقرة: ٢٥٥):\n" +
            "هي أعظم آية في كتاب الله تعالى، تشتمل على أسماء الله الحسنى وصفات كماله، وتدل على توحيد الألوهية والربوبية والملك المطلق.\n" +
            "قال النبي ﷺ: «من قرأ آية الكرسي دبر كل صلاة مكتوبة لم يمنعه من دخول الجنة إلا أن يموت» (رواه النسائي وصححه الألباني).\n" +
            "وقراءتها عند النوم حرز وحصن من الشيطان حتى يصبح العبد.\n\n" +
            "💡 يمكنك تفعيل مفتاح Gemini API عبر زر المفتاح 🔑 لمزيد من التدبر والفوائد."
        }
        p.contains("الهم") || p.contains("الكرب") -> {
            "أدعية مأثورة لتفريج الهم وتيسير الكرب:\n" +
            "١. «لا إلهَ إلا أنتَ سُبحانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ» - دعوة ذي النون ما دعا بها مسلم في شيء قط إلا استجاب الله له.\n" +
            "٢. «اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الهَمِّ وَالحَزَنِ، وَالعَجْزِ وَالكَسَلِ، وَالبُخْلِ وَالجُبْنِ، وَضَلَعِ الدَّيْنِ، وَغَلَبَةِ الرِّجَالِ» (صحيح البخاري).\n" +
            "٣. «يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ».\n\n" +
            "💡 لتلقي أدعية وتوجيهات مخصصة لحالتك، أضف مفتاح Gemini API من زر المفتاح 🔑."
        }
        p.contains("قيام الليل") || p.contains("الوتر") -> {
            "كيفية صلاة قيام الليل والوتر:\n" +
            "قيام الليل مثنى مثنى، يصلي ركعتين ثم يسلم، وهكذا إلى ما تيسر له.\n" +
            "وأفضل أوقاته الثلث الأخير من الليل حين ينزل ربنا تبارك وتعالى نزولاً يليق بجلاله.\n" +
            "ويختم قيامه بركعة واحدة يوتر بها صلاته، لقوله ﷺ: «صلاة الليل مثنى مثنى، فإذا خشي أحدكم الصبح صلى ركعة واحدة توتر له ما قد صلى» (متفق عليه).\n\n" +
            "💡 يمكنك إدخال مفتاح Gemini API عبر زر 🔑 لأي استفسارات فقهية أخرى."
        }
        p.contains("أجر قراءة القرآن") || p.contains("حفظ القرآن") -> {
            "أجر قراءة القرآن الكريم وحفظه:\n" +
            "قال رسول الله ﷺ: «من قرأ حرفاً من كتاب الله فله به حسنة، والحسنة بعشر أمثالها، لا أقول ألم حرف، ولكن ألف حرف، ولام حرف، وميم حرف» (رواه الترمذي وصححه).\n" +
            "ويقال لقارئ القرآن يوم القيامة: «اقرأ وارتقِ ورتل كما كنت ترتل في الدنيا، فإن منزلتك عند آخر آية تقرأ بها».\n\n" +
            "💡 يمكنك تفعيل مفتاح Gemini API من زر 🔑 للتفسير والتدبر المباشر."
        }
        else -> {
            if (apiKey.isBlank()) {
                "أهلاً بك أخي الكريم.\n" +
                "للإجابة المباشرة الشاملة على سؤالك «$userPrompt» عبر الذكاء الاصطناعي، يرجى إدخال مفتاح Google Gemini API بالضغط على زر المفتاح 🔑 بأعلى الشاشة، أو الاختيار من الأسئلة المقترحة أعلاه."
            } else {
                "عفواً، تعذر الاتصال بخدمة الذكاء الاصطناعي حالياً. يرجى التأكد من اتصالك بالإنترنت وصلاحية مفتاح API المدخل."
            }
        }
    }
}
