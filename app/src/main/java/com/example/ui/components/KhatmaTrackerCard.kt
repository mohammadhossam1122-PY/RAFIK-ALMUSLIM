package com.example.ui.components

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.IslamicGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Daily Quran Khatma (ورد الختمة اليومي) Tracker.
 * Tracks reading progress towards completing the 604 pages of the Holy Quran.
 */
@Composable
fun KhatmaTrackerCard(
    onNavigateToPage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember {
        val oldPrefs = context.getSharedPreferences("noor_khatma_prefs", Context.MODE_PRIVATE)
        val newPrefs = context.getSharedPreferences("rafiq_khatma_prefs", Context.MODE_PRIVATE)
        if (oldPrefs.all.isNotEmpty() && newPrefs.all.isEmpty()) {
            val editor = newPrefs.edit()
            oldPrefs.all.forEach { (k, v) ->
                when (v) {
                    is Int -> editor.putInt(k, v)
                    is String -> editor.putString(k, v)
                    is Boolean -> editor.putBoolean(k, v)
                    is Long -> editor.putLong(k, v)
                    is Float -> editor.putFloat(k, v)
                }
            }
            editor.apply()
        }
        newPrefs
    }

    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }

    var currentPage by remember { mutableIntStateOf(prefs.getInt("khatma_current_page", 1)) }
    var targetDays by remember { mutableIntStateOf(prefs.getInt("khatma_target_days", 30)) }
    var pagesReadToday by remember {
        val lastDate = prefs.getString("khatma_last_date", "")
        if (lastDate == todayStr) {
            mutableIntStateOf(prefs.getInt("khatma_today_read", 0))
        } else {
            mutableIntStateOf(0)
        }
    }

    val totalPages = 604
    val pagesPerDay = remember(targetDays) { ceil(totalPages.toFloat() / targetDays).toInt().coerceAtLeast(1) }
    val progress = (currentPage.toFloat() / totalPages).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "khatmaProgress")

    var showSetupDialog by remember { mutableStateOf(false) }

    fun saveProgress(newPage: Int, addedToday: Int) {
        currentPage = newPage.coerceIn(1, totalPages)
        pagesReadToday = (pagesReadToday + addedToday).coerceAtLeast(0)
        prefs.edit()
            .putInt("khatma_current_page", currentPage)
            .putInt("khatma_today_read", pagesReadToday)
            .putString("khatma_last_date", todayStr)
            .apply()
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, IslamicGold.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(IslamicGold.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = IslamicGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "متابعة الختمة القرآنية",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "الورد اليومي: $pagesPerDay صفحة (ختمة في $targetDays يوماً)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = { showSetupDialog = true }) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "تعديل خطة الختمة",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Progress Bar & Percentage
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "وصلت إلى صفحة $currentPage من $totalPages",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "${(progress * 100).roundToInt()}%",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = IslamicGold
                    )
                }

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = IslamicGold,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            // Daily Reading Status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = "قراءة اليوم: $pagesReadToday من $pagesPerDay صفحة",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                    )
                    val remainingToday = (pagesPerDay - pagesReadToday).coerceAtLeast(0)
                    Text(
                        text = if (remainingToday == 0) "🎉 تم إنجاز ورد اليوم بحمد الله!" else "متبقي $remainingToday صفحة لإكمال ورد اليوم",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (remainingToday == 0) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(
                        onClick = { saveProgress(currentPage + 1, 1) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("+ صفحة", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    FilledTonalButton(
                        onClick = { saveProgress(currentPage + pagesPerDay, pagesPerDay) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("+ ورد كامل", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Quick Jump to Current Khatma Page
            Button(
                onClick = { onNavigateToPage(currentPage) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("افتح المصحف عند ص $currentPage للبدء بالقراءة")
            }
        }
    }

    // Setup / Adjust Khatma Dialog
    if (showSetupDialog) {
        AlertDialog(
            onDismissRequest = { showSetupDialog = false },
            title = { Text("تحديد خطة الختمة القرآنية", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("اختر المدة الزمنية المرغوبة لختم كتاب الله:")

                    listOf(30, 60, 90, 180).forEach { days ->
                        val isSelected = targetDays == days
                        val pages = ceil(totalPages.toFloat() / days).toInt()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    targetDays = days
                                    prefs.edit().putInt("khatma_target_days", days).apply()
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("$days يوماً ($pages صفحة يومياً)")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSetupDialog = false }) {
                    Text("تم")
                }
            }
        )
    }
}
