package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import com.example.data.model.Ayah
import com.example.data.model.toArabicDigits
import com.example.data.repository.TafsirRepository
import com.example.ui.theme.IslamicGold
import com.example.ui.theme.UthmanicHafsVer12FontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyahActionSheet(
    ayah: Ayah,
    onDismiss: () -> Unit,
    onPlaySingleAyah: (Ayah) -> Unit = {},
    onPlayFromAyah: (Ayah) -> Unit = {},
    onPlayAyah: (Ayah) -> Unit = onPlayFromAyah,
    onBookmark: (Ayah) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val tafsirRepo = remember { TafsirRepository(context) }

    var isTafsirOpen by remember { mutableStateOf(false) }
    var isSaadiTafsir by remember { mutableStateOf(false) }
    var tafsirText by remember { mutableStateOf<String?>(null) }
    var isLoadingTafsir by remember { mutableStateOf(false) }

    fun loadTafsir(saadi: Boolean) {
        isLoadingTafsir = true
        isSaadiTafsir = saadi
        coroutineScope.launch {
            tafsirText = tafsirRepo.getTafsir(ayah.surahNumber, ayah.numberInSurah, saadi)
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "سورة ${ayah.surahNameAr} - الآية ${ayah.numberInSurah.toArabicDigits()}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "الجزء ${ayah.juz} • صفحة ${ayah.page}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Ayah Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = ayah.textAr,
                    fontFamily = UthmanicHafsVer12FontFamily,
                    fontSize = 20.sp,
                    lineHeight = 36.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
            }

            // Quick Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // 1. Play Single Ayah Only
                ActionIconButton(
                    icon = Icons.Filled.Headphones,
                    label = "الآية فقط",
                    onClick = {
                        onPlaySingleAyah(ayah)
                        onDismiss()
                    }
                )

                // 2. Play Continuous from Ayah
                ActionIconButton(
                    icon = Icons.Filled.PlayCircle,
                    label = "متابعة",
                    onClick = {
                        onPlayFromAyah(ayah)
                        onDismiss()
                    }
                )

                // 2. Tafsir
                ActionIconButton(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    label = "تفسير",
                    onClick = {
                        isTafsirOpen = !isTafsirOpen
                        if (isTafsirOpen && tafsirText == null) {
                            loadTafsir(false)
                        }
                    }
                )

                // 3. Copy Ayah
                ActionIconButton(
                    icon = Icons.Filled.ContentCopy,
                    label = "نسخ",
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Quran Ayah", "«${ayah.textAr}» [${ayah.surahNameAr}: ${ayah.numberInSurah}]")
                        cm.setPrimaryClip(clip)
                        Toast.makeText(context, "تم نسخ الآية إلى الحافظة", Toast.LENGTH_SHORT).show()
                    }
                )

                // 4. Share Ayah
                ActionIconButton(
                    icon = Icons.Filled.Share,
                    label = "مشاركة",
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

                // 5. Bookmark
                ActionIconButton(
                    icon = Icons.Filled.BookmarkAdd,
                    label = "حفظ",
                    onClick = {
                        onBookmark(ayah)
                        Toast.makeText(context, "تم حفظ الآية في العلامات المرجعية", Toast.LENGTH_SHORT).show()
                        onDismiss()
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
                        // Tafsir Selector: Muyassar vs Saadi
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isSaadiTafsir) "تفسير السعدي" else "التفسير الميسر",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = !isSaadiTafsir,
                                    onClick = { loadTafsir(false) },
                                    label = { Text("الميسر", fontSize = 11.sp) }
                                )
                                FilterChip(
                                    selected = isSaadiTafsir,
                                    onClick = { loadTafsir(true) },
                                    label = { Text("السعدي", fontSize = 11.sp) }
                                )
                            }
                        }

                        if (isLoadingTafsir) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = IslamicGold)
                            }
                        } else {
                            Text(
                                text = tafsirText ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                lineHeight = 24.sp,
                                textAlign = TextAlign.Justify
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ActionIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(IslamicGold.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = IslamicGold,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
        )
    }
}
