package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AudioPlaybackStatus
import com.example.data.model.toArabicDigits
import com.example.data.model.QuranBookmark
import com.example.data.model.RevelationType
import com.example.data.model.SurahMeta
import com.example.ui.QuranUiState
import com.example.ui.QuranViewModel
import com.example.ui.SurahFilter
import com.example.ui.components.QuranAudioPlayerBar
import com.example.ui.components.QuranFullPlayerDialog
import com.example.ui.components.ReciterSelectorDialog
import com.example.ui.theme.IslamicGold

@Composable
fun QuranScreen(
    quranViewModel: QuranViewModel = viewModel(),
    fontScale: Float = 1f,
    modifier: Modifier = Modifier
) {
    val uiState by quranViewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = modifier.fillMaxSize()) {
        // --- 1. Authentic King Fahd Complex Madinah Mushaf Reader (Primary & Default) ---
        QuranReaderView(
            currentPageNumber = uiState.currentMushafPage,
            useBoldFont = uiState.useBoldFont,
            fontScale = fontScale,
            onJumpToPage = { quranViewModel.openMushafPage(it) },
            onToggleBoldFont = { quranViewModel.toggleBoldFont() },
            onBookmark = { pNum, sNum, sName -> quranViewModel.saveBookmark(sNum, sName, 1, pNum) },
            isBookmarked = uiState.bookmark?.pageNumber == uiState.currentMushafPage,
            audioState = uiState.audioState,
            onPlaySurah = { quranViewModel.playSurah(it) },
            onTogglePlayPause = { quranViewModel.togglePlayPause() },
            onPlayFromAyah = { quranViewModel.playFromAyah(it) },
            onPlaySingleAyah = { quranViewModel.playSingleAyah(it) },
            onOpenReciterSelector = { quranViewModel.openReciterSelector() },
            allSurahs = uiState.allSurahs,
            isFullscreen = uiState.isFullscreenReading,
            onToggleFullscreen = { quranViewModel.toggleFullscreenReading() }
        )

        // --- 2. Persistent Mini Player Bar (Floats above content if audio is playing) ---
        if (uiState.audioState.status != AudioPlaybackStatus.IDLE) {
            QuranAudioPlayerBar(
                audioState = uiState.audioState,
                onTogglePlayPause = { quranViewModel.togglePlayPause() },
                onOpenFullPlayer = { quranViewModel.openFullPlayer() },
                onClosePlayer = { quranViewModel.stopAudio() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (uiState.isFullscreenReading) 8.dp else 56.dp)
            )
        }

        // --- 3. Full Audio Player Dialog ---
        if (uiState.isFullPlayerOpen) {
            QuranFullPlayerDialog(
                audioState = uiState.audioState,
                onTogglePlayPause = { quranViewModel.togglePlayPause() },
                onSeekAudio = { fraction -> quranViewModel.seekAudio(fraction) },
                onSkipForward10s = { quranViewModel.skipForward10s() },
                onSkipBackward10s = { quranViewModel.skipBackward10s() },
                onPlayNextSurah = { quranViewModel.playNextSurah() },
                onPlayPreviousSurah = { quranViewModel.playPreviousSurah() },
                onOpenReciterSelector = { quranViewModel.openReciterSelector() },
                onToggleSingleAyahOnly = { quranViewModel.toggleSingleAyahOnly() },
                onToggleRepeat = { quranViewModel.toggleRepeat() },
                onDismiss = { quranViewModel.closeFullPlayer() }
            )
        }

        // --- 4. Reciter Selector Dialog ---
        if (uiState.isReciterSelectorOpen) {
            ReciterSelectorDialog(
                reciters = uiState.reciters,
                selectedReciter = uiState.selectedReciter,
                onSelectReciter = { quranViewModel.selectReciter(it) },
                onDismiss = { quranViewModel.closeReciterSelector() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SurahExplorerView(
    uiState: QuranUiState,
    onSearchChanged: (String) -> Unit,
    onFilterChanged: (SurahFilter) -> Unit,
    onSelectSurahForReading: (Int) -> Unit,
    onNavigateToAyah: (pageNumber: Int, surahNumber: Int, ayahNumber: Int) -> Unit,
    onPlaySurah: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenReciterSelector: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("quran_surah_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // --- 1. Top Card: Reciter & Audio Controls Header ---
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ),
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(IslamicGold.copy(alpha = 0.4f), MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                    )
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quran_audio_reciter_banner")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(IslamicGold.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = IslamicGold
                                )
                            }

                            Column {
                                Text(
                                    text = "القارئ الحالي:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = uiState.selectedReciter?.nameAr ?: "مشاري راشد العفاسي",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = uiState.selectedReciter?.riwayah ?: "حفص عن عاصم",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenReciterSelector,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("btn_change_reciter")
                        ) {
                            Text("تغيير", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Mushaf Al-Madinah badge
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "مصحف المدينة المنورة • برواية حفص عن عاصم • بالرسم العثماني",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = IslamicGold
                            )
                        }
                    }
                }
            }
        }

        // --- 1.5. Daily Quran Khatma Tracker ---
        item {
            com.example.ui.components.KhatmaTrackerCard(
                onNavigateToPage = { targetPage ->
                    val surahMeta = com.example.data.repository.QuranBuiltinData.findSurahForPage(targetPage)
                    val sNum = surahMeta?.number ?: 1
                    onSelectSurahForReading(sNum)
                }
            )
        }

        // --- 2. Bookmark / Last Read Card (if present) ---
        uiState.bookmark?.let { bookmark ->
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectSurahForReading(bookmark.surahNumber) }
                        .testTag("quran_last_read_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bookmark,
                                contentDescription = null,
                                tint = IslamicGold,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = "متابعة القراءة: سورة ${bookmark.surahName}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "عند الآية (${bookmark.ayahNumber}) • صفحة ${bookmark.pageNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = { onSelectSurahForReading(bookmark.surahNumber) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("متابعة", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // --- 3. Search Bar ---
        item {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChanged,
                placeholder = { Text("ابحث في المصحف بالكلمات والآيات والسور...") },
                leadingIcon = {
                    Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChanged("") }) {
                            Icon(imageVector = Icons.Filled.Clear, contentDescription = "مسح")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_quran_search")
            )
        }

        // --- 4. Filter Chips: All, Meccan, Medinan ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SurahFilter.entries.forEach { filter ->
                    val isSelected = uiState.selectedFilter == filter
                    FilterChip(
                        selected = isSelected,
                        onClick = { onFilterChanged(filter) },
                        label = { Text(filter.titleAr) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("filter_chip_${filter.name}")
                    )
                }
            }
        }

        // --- 4.5. Ayah Search Results (نتائج البحث في آيات المصحف الشريف) ---
        if (uiState.ayahSearchResults.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, IslamicGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = IslamicGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "نتائج البحث في الآيات الكريمة",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "${uiState.ayahSearchResults.size} آية مطابقة",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = IslamicGold
                        )
                    }
                }
            }

            items(uiState.ayahSearchResults, key = { "ayah_${it.ayah.numberInQuran}" }) { result ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onNavigateToAyah(result.pageNumber, result.surahNumber, result.numberInSurah)
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = IslamicGold.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, IslamicGold.copy(alpha = 0.6f)),
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = result.numberInSurah.toArabicDigits(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = IslamicGold
                                        )
                                    }
                                }
                                Text(
                                    text = "سورة ${result.surahNameAr} • الآية (${result.numberInSurah.toArabicDigits()})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = "ص ${result.pageNumber.toArabicDigits()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "﴿ ${result.matchedSnippet} ﴾",
                            fontFamily = com.example.ui.theme.UthmanicHafsVer12FontFamily,
                            fontSize = 17.sp,
                            lineHeight = 28.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = "انقر للانتقال إلى الآية بالمصحف ←",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = IslamicGold
                            )
                        }
                    }
                }
            }
        }

        // --- 5. Surahs Count Indicator ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "فهرس سور القرآن الكريم",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${uiState.filteredSurahs.size} سورة",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // --- 6. Surah List Items (114 Surahs) ---
        items(uiState.filteredSurahs, key = { it.number }) { surah ->
            val isPlayingThisSurah = uiState.audioState.currentSurah?.number == surah.number &&
                    uiState.audioState.status == AudioPlaybackStatus.PLAYING
            val isBufferingThisSurah = uiState.audioState.currentSurah?.number == surah.number &&
                    uiState.audioState.status == AudioPlaybackStatus.BUFFERING

            SurahListItemCard(
                surah = surah,
                isPlaying = isPlayingThisSurah,
                isBuffering = isBufferingThisSurah,
                onCardClick = { onSelectSurahForReading(surah.number) },
                onAudioClick = {
                    if (uiState.audioState.currentSurah?.number == surah.number) {
                        onTogglePlayPause()
                    } else {
                        onPlaySurah(surah.number)
                    }
                }
            )
        }

        // Extra spacing at bottom so mini player doesn't hide last items
        item {
            Spacer(modifier = Modifier.height(70.dp))
        }
    }
}

@Composable
private fun SurahListItemCard(
    surah: SurahMeta,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onCardClick: () -> Unit,
    onAudioClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPlaying) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() }
            .testTag("surah_card_${surah.number}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Surah Number and Title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Circular Ornate Number
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPlaying) IslamicGold
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${surah.number}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isPlaying) Color.White else MaterialTheme.colorScheme.primary
                        )
                    )
                }

                Column {
                    Text(
                        text = "سورة ${surah.nameAr}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = surah.revelationType.titleAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(text = "•", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${surah.numberOfAyahs} آيات",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Quick Actions: Play Audio button & Open Reader icon
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Audio Play button
                FilledTonalIconButton(
                    onClick = onAudioClick,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("btn_play_surah_${surah.number}")
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "إيقاف مؤقت" else "استماع",
                            tint = if (isPlaying) IslamicGold else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Chevron to open Mushaf reader
                Icon(
                    imageVector = Icons.Filled.ChevronLeft,
                    contentDescription = "قراءة السورة",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
