package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DhikrEntity
import com.example.ui.RafiqUiState
import com.example.ui.RafiqViewModel
import com.example.ui.theme.IslamicGold

@Composable
fun AdhkarScreen(
    uiState: RafiqUiState,
    viewModel: RafiqViewModel,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showRenewDialog by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    if (showRenewDialog) {
        AlertDialog(
            onDismissRequest = { showRenewDialog = false },
            title = {
                Text(
                    text = "تجديد مكتبة الأذكار",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "هل ترغب في إعادة بناء وتجديد مكتبة الأذكار كاملة من كتاب حصن المسلم الأصيل (132 باباً) ومسح أي بيانات قديمة؟",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renewAdhkarLibrary()
                        showRenewDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("نعم، تجديد المكتبة")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenewDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Comprehensive Hisn al-Muslim Categories covering all 132 Chapters
    val categories = listOf(
        Pair("ALL", "جميع الأبواب (132)"),
        Pair("FAVORITES", "المفضلة ⭐"),
        Pair("MORNING_EVENING", "الصباح والمساء"),
        Pair("PRAYER", "الصلاة والأذان"),
        Pair("AFTER_PRAYER", "أذكار بعد الصلاة"),
        Pair("SLEEP", "النوم والاستيقاظ"),
        Pair("DISTRESS", "الكرب والهم والحزن"),
        Pair("DAILY", "الأحوال واللباس والخلاء"),
        Pair("TRAVEL", "السفر والركوب"),
        Pair("FOOD", "الطعام والشراب والضيافة"),
        Pair("FUNERAL", "الجنائز والمريض والتعزية"),
        Pair("HAJJ", "الحج والعمرة"),
        Pair("FASTING", "الصيام والإفطار"),
        Pair("NATURE", "الرياح والرعد والمطر"),
        Pair("RUQYAH", "الرقية والاستعاذة"),
        Pair("REPENTANCE", "التوبة والاستغفار"),
        Pair("PRAISE", "فضائل الذكر والتسبيح")
    )

    // Filter by Category and Search Query
    val filteredAdhkar = remember(uiState.adhkarList, uiState.selectedDhikrCategory, searchQuery) {
        val query = searchQuery.trim().lowercase()
        uiState.adhkarList.filter { dhikr ->
            val matchesCategory = when (uiState.selectedDhikrCategory) {
                "ALL" -> true
                "FAVORITES" -> dhikr.isFavorite
                "MORNING" -> dhikr.category == "MORNING_EVENING" || dhikr.category == "MORNING"
                "EVENING" -> dhikr.category == "MORNING_EVENING" || dhikr.category == "EVENING"
                "PRAYER_WUDU" -> dhikr.category == "PRAYER"
                "FOOD_HOME" -> dhikr.category == "FOOD" || dhikr.category == "DAILY"
                "TASBIH" -> dhikr.category == "PRAISE" || dhikr.category == "REPENTANCE" || dhikr.category == "TASBIH"
                else -> dhikr.category == uiState.selectedDhikrCategory
            }

            val matchesSearch = if (query.isEmpty()) {
                true
            } else {
                dhikr.arabicText.contains(query, ignoreCase = true) ||
                dhikr.transliteration.contains(query, ignoreCase = true) ||
                dhikr.virtue.contains(query, ignoreCase = true) ||
                dhikr.reference.contains(query, ignoreCase = true)
            }

            matchesCategory && matchesSearch
        }
    }

    val completedCount = filteredAdhkar.count { it.isCompleted }
    val totalCount = filteredAdhkar.size
    val progressFraction = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- 1. Hero Card: حصن المسلم من أذكار الكتاب والسنة ---
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ),
                border = BorderStroke(1.dp, IslamicGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    IslamicGold.copy(alpha = 0.12f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = IslamicGold,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "حِصْنُ الْمُسْلِمِ",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "كتاب حصن المسلم كاملاً (132 باباً) محققاً بالأحاديث وتخريجها وفضائلها",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // --- 2. Search Bar & Font Scale Tool ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { input ->
                        if (!com.example.guardian.ContentFilterEngine.checkText(input).isViolating) {
                            searchQuery = input
                        }
                    },
                    placeholder = {
                        Text(
                            text = "ابحث في الأذكار (الاسم، النص، الفضل)...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "بحث",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "مسح البحث"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_adhkar_input")
                )

                // Font Scale Toggle Button
                FilledTonalIconButton(
                    onClick = { viewModel.cycleFontScale() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("font_scale_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FormatSize,
                        contentDescription = "تكبير أو تصغير الخط",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                // Renew Azkar Library Button
                FilledTonalIconButton(
                    onClick = { showRenewDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = IslamicGold.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("renew_adhkar_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Autorenew,
                        contentDescription = "تجديد مكتبة الأذكار من الكتاب",
                        tint = IslamicGold
                    )
                }
            }
        }

        // --- 3. Category Filter Chips (Scrollable Row) ---
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(start = 2.dp, end = 28.dp, top = 2.dp, bottom = 2.dp)
            ) {
                items(categories.size) { i ->
                    val (catKey, catTitle) = categories[i]
                    val isSelected = catKey == uiState.selectedDhikrCategory
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            viewModel.setDhikrCategory(catKey)
                            focusManager.clearFocus()
                        },
                        label = {
                            Text(
                                text = catTitle,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("filter_chip_$catKey")
                    )
                }
            }
        }

        // --- 4. Category Progress & Quick Stats Card ---
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "الإنجاز: $completedCount من أصل $totalCount مكتمل",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        if (completedCount > 0) {
                            TextButton(
                                onClick = { viewModel.resetCategory(uiState.selectedDhikrCategory) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RestartAlt,
                                    contentDescription = "تصفير",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تصفير العداد", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }

        // --- 5. Empty State if Search yields no results ---
        if (filteredAdhkar.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "لم يتم العثور على أذكار مطابقة",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "جرب البحث بكلمات أخرى أو اختر تصنيفاً آخر",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        // --- 6. Adhkar Cards ---
        items(filteredAdhkar.size) { index ->
            val dhikr = filteredAdhkar[index]
            DhikrCard(
                dhikr = dhikr,
                fontScale = uiState.fontScale,
                onIncrement = { viewModel.incrementDhikr(dhikr) },
                onReset = { viewModel.resetDhikr(dhikr.id) },
                onToggleFavorite = { viewModel.toggleFavorite(dhikr) }
            )
        }
    }
}

@Composable
fun DhikrCard(
    dhikr: DhikrEntity,
    fontScale: Float,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var expandedVirtue by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (dhikr.isCompleted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surface
        ),
        border = if (dhikr.isCompleted) {
            CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary))
        } else {
            CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dhikr_card_${dhikr.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Title, Target & Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Title or Progress Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (dhikr.isCompleted) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (dhikr.isCompleted) "مكتمل ✓" else "التكرار: ${dhikr.targetCount}x",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (dhikr.isCompleted) Color.White else MaterialTheme.colorScheme.primary
                            )
                        )
                    }

                    if (dhikr.transliteration.isNotBlank()) {
                        Text(
                            text = dhikr.transliteration,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            ),
                            maxLines = 2
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Copy dhikr text button
                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Dhikr", "${dhikr.arabicText}\n${dhikr.reference}")
                            clipboard.setPrimaryClip(clip)
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "نسخ الذكر",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (dhikr.isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "المفضلة",
                            tint = if (dhikr.isFavorite) IslamicGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(onClick = onReset, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "إعادة ضبط",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Arabic Dhikr Body Text
            Text(
                text = dhikr.arabicText,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = (20 * fontScale).sp,
                    lineHeight = (32 * fontScale).sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Right
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onIncrement() }
            )

            // Hadith Reference
            if (dhikr.reference.isNotBlank()) {
                Text(
                    text = "المصدر: ${dhikr.reference}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }

            // Virtue / Hadith Explanation (Expandable)
            if (dhikr.virtue.isNotBlank()) {
                Column {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { expandedVirtue = !expandedVirtue }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (expandedVirtue) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            tint = IslamicGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "فضل هذا الذكر",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = IslamicGold,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    AnimatedVisibility(visible = expandedVirtue) {
                        Text(
                            text = dhikr.virtue,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(10.dp)
                        )
                    }
                }
            }

            // Big Counter Touch Button
            Button(
                onClick = onIncrement,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (dhikr.isCompleted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.primaryContainer,
                    contentColor = if (dhikr.isCompleted) Color.White
                    else MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("increment_btn_${dhikr.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (dhikr.isCompleted) "تقبل الله طاعتك ✓" else "انقر للتسبيح",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${dhikr.currentCount} / ${dhikr.targetCount}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
