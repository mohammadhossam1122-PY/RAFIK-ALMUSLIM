package com.example.ui.prototype

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

/**
 * Isolated Prototype for rendering Quran text directly extracted from the user's
 * verified Word Document (UthmanicHafs1 Ex1 Ver12.doc) using the exact provided
 * OTF font files (UthmanicHafs1 Ex1 Ver12.otf & UthmanicHafs1B Ex1 Ver12.otf).
 *
 * Stays isolated in the prototype package without modifying production files.
 */
data class ExtractedQuranPage(
    val pageNumber: Int,
    val lines: List<String>
)

object VerifiedDocTextRepository {
    private var cachedPages: List<ExtractedQuranPage>? = null

    suspend fun loadPages(context: Context): List<ExtractedQuranPage> = withContext(Dispatchers.IO) {
        cachedPages?.let { return@withContext it }
        try {
            val jsonString = context.assets.open("quran_pages_extracted.json").bufferedReader().use { it.readText() }
            val jsonArray = JSONArray(jsonString)
            val result = mutableListOf<ExtractedQuranPage>()
            for (i in 0 until jsonArray.length()) {
                val pageObj = jsonArray.getJSONObject(i)
                val pageNum = pageObj.getInt("pageNumber")
                val linesArray = pageObj.getJSONArray("lines")
                val lines = mutableListOf<String>()
                for (j in 0 until linesArray.length()) {
                    lines.add(linesArray.getString(j))
                }
                result.add(ExtractedQuranPage(pageNum, lines))
            }
            cachedPages = result
            result
        } catch (e: Exception) {
            emptyList()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifiedDocQuranPrototypeScreen(
    onDismiss: () -> Unit = {}
) {
    val context = LocalContext.current
    var pages by remember { mutableStateOf<List<ExtractedQuranPage>>(emptyList()) }
    var currentPageIndex by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var useBoldFont by remember { mutableStateOf(false) }
    var showTechInfoDialog by remember { mutableStateOf(false) }

    // Load custom OTF fonts provided by user in the zip
    val quranFontFamily = remember(useBoldFont) {
        if (useBoldFont) {
            FontFamily(Font(R.font.uthmanic_hafs_bold_ver12, FontWeight.Bold))
        } else {
            FontFamily(Font(R.font.uthmanic_hafs_ver12, FontWeight.Normal))
        }
    }

    LaunchedEffect(Unit) {
        pages = VerifiedDocTextRepository.loadPages(context)
        isLoading = false
    }

    val currentPage = pages.getOrNull(currentPageIndex)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "نموذج تصيير مستند الوورد والخطوط",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "UthmanicHafs1 Ex1 Ver12 (OTF)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { useBoldFont = !useBoldFont },
                        modifier = Modifier.testTag("toggle_font_weight_button")
                    ) {
                        Text(
                            text = if (useBoldFont) "B" else "R",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { showTechInfoDialog = true },
                        modifier = Modifier.testTag("tech_info_button")
                    ) {
                        Icon(Icons.Default.Info, contentDescription = "تقرير الفروق الفنية")
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_prototype_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "إغلاق النموذج")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Next page (mushaf reading moves right-to-left, so back goes to higher page)
                    Button(
                        onClick = {
                            if (currentPageIndex < pages.size - 1) currentPageIndex++
                        },
                        enabled = currentPageIndex < pages.size - 1,
                        modifier = Modifier.testTag("next_page_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "الصفحة التالية")
                        Spacer(Modifier.width(4.dp))
                        Text("التالية")
                    }

                    Text(
                        text = "صفحة ${currentPageIndex + 1} من ${pages.size}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    Button(
                        onClick = {
                            if (currentPageIndex > 0) currentPageIndex--
                        },
                        enabled = currentPageIndex > 0,
                        modifier = Modifier.testTag("prev_page_button")
                    ) {
                        Text("السابقة")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "الصفحة السابقة")
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color(0xFFFBF9F4)), // Mushaf paper tone
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator()
            } else if (currentPage != null) {
                QuranPageLayoutView(
                    page = currentPage,
                    fontFamily = quranFontFamily
                )
            } else {
                Text("لا توجد صفحات مستخرجة")
            }
        }
    }

    if (showTechInfoDialog) {
        AlertDialog(
            onDismissRequest = { showTechInfoDialog = false },
            title = { Text("تقرير التصيير والمطابقة الفنية") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "• المصدر: مستند Word الأصلي المعتمد بالكامل (604 صفحات، 15 سطراً لكل صفحة قياسية).\n" +
                               "• الخط المستخدم: UthmanicHafs1 Ex1 Ver12.otf و Ver12B.otf (نسخة مجمع الملك فهد الرسمية رقم 12).\n" +
                               "• النصوص: لم يتم تطبيع أو استبدال أي حرف أو حركة أو علامة وقف نهائياً.\n" +
                               "• محرك النص بأندرويد: يدعم HarfBuzz جداول OpenType (GSUB/GPOS) المضمنة لتركيب التشكيل وعلامات الآيات وتراكب الحركات بدقة متطابقة مع Word.",
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 22.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showTechInfoDialog = false }) {
                    Text("حسناً")
                }
            }
        )
    }
}

/**
 * Renders an exact extracted Quran page with zoom & pan support.
 */
@Composable
fun QuranPageLayoutView(
    page: ExtractedQuranPage,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(Size.Zero) }
    var contentSize by remember { mutableStateOf(Size.Zero) }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val newScale = (scale * zoomChange).coerceIn(1f, 3f)
        scale = newScale
        if (newScale <= 1f) {
            offset = Offset.Zero
        } else {
            val maxPanX = if (contentSize.width * newScale > containerSize.width) (contentSize.width * newScale - containerSize.width) / 2f else 0f
            val maxPanY = if (contentSize.height * newScale > containerSize.height) (contentSize.height * newScale - containerSize.height) / 2f else 0f
            offset = Offset(
                x = (offset.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                y = (offset.y + panChange.y).coerceIn(-maxPanY, maxPanY)
            )
        }
    }

    // Mushaf page standard frame
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = Size(it.width.toFloat(), it.height.toFloat()) },
        contentAlignment = Alignment.Center
    ) {
        // Standard Mushaf aspect ratio
        val pageAspectRatio = 1260f / 2038f

        Card(
            modifier = Modifier
                .aspectRatio(pageAspectRatio)
                .fillMaxHeight()
                .padding(8.dp)
                .onSizeChanged { contentSize = Size(it.width.toFloat(), it.height.toFloat()) }
                .transformable(transformState)
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
                .testTag("quran_page_card_${page.pageNumber}"),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFBF7)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, Color(0xFFD4AF37), RoundedCornerShape(8.dp)) // Golden border
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header with page number
                    Text(
                        text = "ـ ${page.pageNumber} ـ",
                        fontFamily = fontFamily,
                        fontSize = 14.sp,
                        color = Color(0xFF8B6B23),
                        textAlign = TextAlign.Center
                    )

                    // Lines of the page preserved exactly as extracted from the Word document
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        page.lines.forEachIndexed { index, lineText ->
                            val isSurahHeader = lineText.startsWith("سُورَةُ")
                            val isBismillah = lineText.contains("بِسۡمِ ٱللَّهِ") && !lineText.contains("ٱلۡحَمۡدُ")

                            if (isSurahHeader) {
                                Surface(
                                    color = Color(0xFFF5EFE0),
                                    shape = RoundedCornerShape(4.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD4AF37)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                ) {
                                    Text(
                                        text = lineText,
                                        fontFamily = fontFamily,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF5A3E00),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                            } else if (isBismillah) {
                                Text(
                                    text = lineText,
                                    fontFamily = fontFamily,
                                    fontSize = 18.sp,
                                    color = Color(0xFF2C2416),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)
                                )
                            } else {
                                Text(
                                    text = lineText,
                                    fontFamily = fontFamily,
                                    fontSize = if (page.lines.size > 12) 17.sp else 19.sp,
                                    lineHeight = if (page.lines.size > 12) 27.sp else 30.sp,
                                    color = Color(0xFF1E1A14),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Footer
                    Text(
                        text = "مصحف المدينة النبوية (رواية حفص - الإصدار ١٢)",
                        fontFamily = fontFamily,
                        fontSize = 11.sp,
                        color = Color(0xFFA09070),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
