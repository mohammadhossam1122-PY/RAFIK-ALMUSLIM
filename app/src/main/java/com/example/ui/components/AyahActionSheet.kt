package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Ayah
import com.example.data.model.toArabicDigits
import com.example.data.local.QuranDataIndex
import com.example.data.local.SimilarAyahMatch
import com.example.data.local.SimilarAyahResource
import com.example.data.repository.TafsirRepository
import com.example.ui.theme.IslamicGold
import com.example.ui.theme.ScheherazadeFontFamily
import com.example.ui.theme.UthmanicHafsVer12FontFamily
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyahActionSheet(
    ayah: Ayah,
    onDismiss: () -> Unit,
    onPlaySingleAyah: (Ayah) -> Unit = {},
    onPlayFromAyah: (Ayah) -> Unit = {},
    onPlayAyah: (Ayah) -> Unit = onPlayFromAyah,
    onBookmark: (Ayah) -> Unit,
    modifier: Modifier = Modifier,
    fontScale: Float = 1f
) {
    val context = LocalContext.current
    val tafsirRepo = remember { TafsirRepository(context) }
    val appliedFontScale = fontScale.coerceIn(1f, 1.4f)

    var isTafsirOpen by remember(ayah.surahNumber, ayah.numberInSurah) { mutableStateOf(false) }
    var tafsirText by remember(ayah.surahNumber, ayah.numberInSurah) { mutableStateOf<String?>(null) }
    var tafsirError by remember(ayah.surahNumber, ayah.numberInSurah) { mutableStateOf(false) }
    var isLoadingTafsir by remember(ayah.surahNumber, ayah.numberInSurah) { mutableStateOf(false) }
    var tafsirRetry by remember(ayah.surahNumber, ayah.numberInSurah) { mutableIntStateOf(0) }
    var showSimilarAyahDialog by remember(ayah.surahNumber, ayah.numberInSurah) { mutableStateOf(false) }

    LaunchedEffect(
        isTafsirOpen,
        ayah.surahNumber,
        ayah.numberInSurah,
        tafsirRetry
    ) {
        if (!isTafsirOpen) return@LaunchedEffect

        isLoadingTafsir = true
        tafsirText = null
        tafsirError = false
        try {
            tafsirText = tafsirRepo.getTafsir(
                ayah.surahNumber,
                ayah.numberInSurah
            ).takeIf(String::isNotBlank)
            tafsirError = tafsirText == null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            tafsirError = true
        } finally {
            isLoadingTafsir = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "خيارات الآية",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "سورة ${ayah.surahNameAr} • الآية ${ayah.numberInSurah.toArabicDigits()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth(),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = ayah.textAr,
                        fontFamily = UthmanicHafsVer12FontFamily,
                        fontSize = (23f * appliedFontScale).sp,
                        lineHeight = (42f * appliedFontScale).sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AyahInfoChip("الجزء ${ayah.juz.toArabicDigits()}")
                        AyahInfoChip("الصفحة ${ayah.page.toArabicDigits()}")
                    }
                }
            }

            Text(
                text = "استماع وتفسير",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VerseActionTile(
                    icon = Icons.Filled.Headphones,
                    label = "تشغيل الآية",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onPlaySingleAyah(ayah)
                        onDismiss()
                    }
                )
                VerseActionTile(
                    icon = Icons.Filled.PlayCircle,
                    label = "التشغيل من هنا",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onPlayFromAyah(ayah)
                        onDismiss()
                    }
                )
                VerseActionTile(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    label = "تفسير",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        isTafsirOpen = !isTafsirOpen
                    }
                )
            }

            Text(
                text = "محتوى إضافي للآية",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurface
            )
            VerseActionTile(
                icon = Icons.Filled.CompareArrows,
                label = "الآيات المتشابهة",
                modifier = Modifier.fillMaxWidth(),
                onClick = { showSimilarAyahDialog = true }
            )

            Text(
                text = "حفظ ومشاركة",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VerseActionTile(
                    icon = Icons.Filled.BookmarkAdd,
                    label = "حفظ العلامة",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onBookmark(ayah)
                        Toast.makeText(context, "تم حفظ الآية في العلامات المرجعية", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                )
                VerseActionTile(
                    icon = Icons.Filled.ContentCopy,
                    label = "نسخ",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Quran Ayah", "«${ayah.textAr}» [${ayah.surahNameAr}: ${ayah.numberInSurah}]")
                        cm.setPrimaryClip(clip)
                        Toast.makeText(context, "تم نسخ الآية إلى الحافظة", Toast.LENGTH_SHORT).show()
                    }
                )

                VerseActionTile(
                    icon = Icons.Filled.Share,
                    label = "مشاركة",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "﴿ ${ayah.textAr} ﴾\n[سورة ${ayah.surahNameAr} - الآية ${ayah.numberInSurah}]\n— عبر تطبيق رفيق المسلم"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "مشاركة الآية الكريمة"))
                    }
                )
            }

            // Tafsir Expanded Section
            if (isTafsirOpen) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, IslamicGold.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "التفسير الميسر",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (isLoadingTafsir) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = IslamicGold)
                            }
                        } else if (tafsirError) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "تعذّر تحميل التفسير. حاول مرة أخرى.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.error
                                )
                                TextButton(onClick = { tafsirRetry++ }) {
                                    Text("إعادة المحاولة")
                                }
                            }
                        } else {
                            Text(
                                text = tafsirText ?: "",
                                fontFamily = ScheherazadeFontFamily,
                                fontSize = (18f * appliedFontScale).sp,
                                lineHeight = (32f * appliedFontScale).sp,
                                textAlign = TextAlign.Justify,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showSimilarAyahDialog) {
        SimilarAyahDialog(
            ayah = ayah,
            fontScale = appliedFontScale,
            onDismiss = { showSimilarAyahDialog = false },
            onOpenAyah = { matchedAyah ->
                showSimilarAyahDialog = false
                onDismiss()
                onOpenAyah(matchedAyah)
            }
        )
    }
}

@Composable
private fun SimilarAyahDialog(
    ayah: Ayah,
    fontScale: Float,
    onDismiss: () -> Unit,
    onOpenAyah: (Ayah) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var installed by remember(context) { mutableStateOf(SimilarAyahResource.packageFile(context).isFile) }
    var showResourcePage by remember { mutableStateOf(false) }
    var matches by remember(ayah.surahNumber, ayah.numberInSurah) { mutableStateOf<List<SimilarAyahMatch>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var downloadUrl by remember { mutableStateOf<String?>(null) }
    var downloadSize by remember { mutableStateOf<Long?>(null) }
    var isDownloading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(installed, ayah.surahNumber, ayah.numberInSurah) {
        if (!installed) return@LaunchedEffect
        isLoading = true
        errorMessage = null
        try {
            matches = SimilarAyahResource.getMatches(context, ayah.surahNumber, ayah.numberInSurah)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            errorMessage = error.message ?: "تعذّر قراءة حزمة الآيات المتشابهة."
        } finally {
            isLoading = false
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "الآيات المتشابهة",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!installed) {
                    Text(
                        text = "نزّل الحزمة مرة واحدة لتظهر النتائج دون إنترنت. سيعرض التطبيق حجمها قبل بدء التنزيل.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = { showResourcePage = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("تجهيز حزمة الآيات المتشابهة")
                    }
                } else if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally), color = IslamicGold)
                } else if (matches.isEmpty()) {
                    Text(
                        text = "لا توجد آيات مشابهة مسجلة لهذه الآية.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "${matches.size.toArabicDigits()} نتيجة، مرتبة حسب درجة التشابه",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    matches.take(12).forEach { match ->
                        val matchedAyah = remember(match.surahNumber, match.ayahNumber) {
                            QuranDataIndex.getAyah(match.surahNumber, match.ayahNumber)
                        }
                        val surahName = remember(match.surahNumber) {
                            com.example.data.repository.QuranBuiltinData.ALL_SURAHS
                                .firstOrNull { it.number == match.surahNumber }?.nameAr.orEmpty()
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { matchedAyah?.let(onOpenAyah) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${surahName.ifBlank { "سورة ${match.surahNumber.toArabicDigits()}" }} • الآية ${match.ayahNumber.toArabicDigits()}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = matchedAyah?.textAr ?: "",
                                    fontFamily = UthmanicHafsVer12FontFamily,
                                    fontSize = (19f * fontScale).sp,
                                    lineHeight = (34f * fontScale).sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${match.matchedWords.toArabicDigits()} كلمات مشتركة • تغطية ${match.coverage.toInt().toArabicDigits()}٪ • درجة ${match.score.toInt().toArabicDigits()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("إغلاق") }
                    if (installed) {
                        TextButton(onClick = { installed = false }) { Text("إزالة الحزمة") }
                    }
                }
            }
        }
    }

    if (showResourcePage) {
        SimilarAyahResourceWebDialog(
            isDownloading = isDownloading,
            onDismiss = { if (!isDownloading) showResourcePage = false },
            onDownloadLink = { url ->
                scope.launch {
                    try {
                        errorMessage = null
                        val size = SimilarAyahResource.getRemoteSize(url)
                        downloadUrl = url
                        downloadSize = size
                    } catch (error: Exception) {
                        errorMessage = error.message ?: "تعذّر فحص حجم الحزمة. سجّل الدخول ثم أعد المحاولة."
                    }
                }
            }
        )
    }

    if (downloadUrl != null && downloadSize != null) {
        AlertDialog(
            onDismissRequest = { if (!isDownloading) { downloadUrl = null; downloadSize = null } },
            title = { Text("حجم حزمة الآيات المتشابهة") },
            text = { Text("${formatAyahPackageSize(downloadSize!!)}. هل تريد تنزيلها لتعمل دون إنترنت؟") },
            confirmButton = {
                TextButton(
                    enabled = !isDownloading,
                    onClick = {
                        val url = downloadUrl ?: return@TextButton
                        val size = downloadSize ?: return@TextButton
                        isDownloading = true
                        scope.launch {
                            try {
                                SimilarAyahResource.download(context, url, size)
                                installed = true
                                matches = SimilarAyahResource.getMatches(context, ayah.surahNumber, ayah.numberInSurah)
                                showResourcePage = false
                                downloadUrl = null
                                downloadSize = null
                            } catch (error: Exception) {
                                errorMessage = error.message ?: "تعذّر حفظ الحزمة."
                            } finally {
                                isDownloading = false
                            }
                        }
                    }
                ) { Text(if (isDownloading) "جارٍ التنزيل…" else "تنزيل") }
            },
            dismissButton = {
                TextButton(enabled = !isDownloading, onClick = { downloadUrl = null; downloadSize = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun SimilarAyahResourceWebDialog(
    isDownloading: Boolean,
    onDismiss: () -> Unit,
    onDownloadLink: (String) -> Unit
) {
    val context = LocalContext.current
    val webView = remember(context) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            setDownloadListener { url, _, contentDisposition, _, _ ->
                val isJsonDownload = contentDisposition?.contains(".json", ignoreCase = true) == true ||
                    url.contains("aedd902a58c790a5302c21c9f88c025d")
                if (isJsonDownload) onDownloadLink(url)
            }
            loadUrl("https://qul.tarteel.ai/resources/similar-ayah/74")
        }
    }
    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.96f).fillMaxHeight(0.9f),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "بيانات الآيات المتشابهة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "سجّل الدخول داخل الصفحة عند الحاجة، ثم اختر Download json. سيفحص التطبيق الحجم قبل التنزيل.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AndroidView(factory = { webView }, modifier = Modifier.fillMaxWidth().weight(1f))
                OutlinedButton(onClick = onDismiss, enabled = !isDownloading, modifier = Modifier.fillMaxWidth()) {
                    Text("إغلاق")
                }
            }
        }
    }
}

private fun formatAyahPackageSize(bytes: Long): String {
    val mib = bytes / (1024.0 * 1024.0)
    return if (mib >= 1.0) "%.2f MiB (%s بايت)".format(java.util.Locale.ROOT, mib, bytes.toString())
    else "${bytes.toArabicDigits()} بايت"
}

@Composable
private fun AyahInfoChip(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun VerseActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .heightIn(min = 92.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(IslamicGold.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = IslamicGold,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                textAlign = TextAlign.Center,
                maxLines = 2,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
