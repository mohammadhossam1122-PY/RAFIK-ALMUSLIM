package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.QuranDataIndex
import com.example.data.local.QuranSearchResult
import kotlin.math.roundToInt
import com.example.data.local.VerifiedWordDocQuranDataSource
import com.example.data.model.*
import com.example.data.repository.QuranBuiltinData
import com.example.ui.components.AyahActionSheet
import com.example.ui.theme.IslamicGold
import com.example.ui.theme.LocalThemeIsDark
import kotlinx.coroutines.launch

/**
 * Authentic King Fahd Complex Madinah Mushaf (مصحف المدينة النبوية - مجمع الملك فهد)
 * 100% verified text directly rendered line-by-line from UthmanicHafs1 Ex1 Ver12.doc
 * using its exact authentic OTF fonts (uthmanic_hafs_ver12.otf & uthmanic_hafs_bold_ver12.otf).
 *
 * Supports:
 * - 604 Madinah Mushaf pages with 15 lines per standard page (8 lines for pages 1 & 2).
 * - Full RTL interactive page turning.
 * - Double-tap and pinch-to-zoom (1x - 3x) with smooth panning.
 * - Tap to toggle distraction-free fullscreen reading.
 * - Surah index (114 Surahs with Meccan/Medinan tags & audio).
 * - Juz index (30 Juz with start Surah and page).
 * - Jump to page (1..604).
 * - Live Ayah search with instant results.
 * - Regular / Bold authentic font switching.
 * - Page Tafsir & Ayah action sheet.
 * - Day / Night theme support.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReaderView(
    currentPageNumber: Int,
    useBoldFont: Boolean,
    onJumpToPage: (Int) -> Unit,
    onToggleBoldFont: () -> Unit,
    onBookmark: (pageNumber: Int, surahNumber: Int, surahName: String) -> Unit,
    isBookmarked: Boolean,
    audioState: QuranAudioState,
    onPlaySurah: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayFromAyah: (Ayah) -> Unit,
    onPlaySingleAyah: (Ayah) -> Unit = {},
    onOpenReciterSelector: () -> Unit,
    allSurahs: List<SurahMeta>,
    isFullscreen: Boolean = false,
    onToggleFullscreen: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isDark = LocalThemeIsDark.current

    // Dialog & Sheet States
    var showSurahIndexDialog by remember { mutableStateOf(false) }
    var showJuzIndexDialog by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showPageAyahsSheet by remember { mutableStateOf(false) }
    var selectedAyahForAction by remember { mutableStateOf<Ayah?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var areControlsVisible by remember { mutableStateOf(!isFullscreen) }

    // Color Palette: AMOLED pure black for dark mode, authentic cream for light mode
    val mushafPaperColor = if (isDark) Color(0xFF000000) else Color(0xFFFCFAF3)
    val mushafCardBg = if (isDark) Color(0xFF000000) else Color(0xFFFCFAF3)
    val mushafInkColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFF1F1A14)
    val outerFrameColor = if (isDark) Color(0xFF9E7728) else Color(0xFFC49A45)
    val innerFrameColor = if (isDark) Color(0xFF7A5C1F) else Color(0xFFD4AA55)
    val bannerGold = if (isDark) Color(0xFF1C1917) else Color(0xFFF5EFE0)
    val bannerTextGold = if (isDark) Color(0xFFD4AF37) else Color(0xFF5A3E00)

    // Load authentic OTF font from King Fahd Complex
    val quranFontFamily = remember(useBoldFont) {
        if (useBoldFont) {
            FontFamily(Font(R.font.uthmanic_hafs_bold_ver12, FontWeight.Bold))
        } else {
            FontFamily(Font(R.font.uthmanic_hafs_ver12, FontWeight.Normal))
        }
    }

    val initialPageIdx = (currentPageNumber - 1).coerceIn(0, 603)
    val pagerState = rememberPagerState(
        initialPage = initialPageIdx,
        pageCount = { 604 }
    )

    // Sync pager when page changes externally
    LaunchedEffect(currentPageNumber) {
        val targetIdx = (currentPageNumber - 1).coerceIn(0, 603)
        if (pagerState.currentPage != targetIdx) {
            pagerState.scrollToPage(targetIdx)
        }
    }

    // Sync external state when swiping
    LaunchedEffect(pagerState.currentPage) {
        val newPage = pagerState.currentPage + 1
        if (newPage != currentPageNumber) {
            onJumpToPage(newPage)
        }
    }

    // Current page metadata
    val currentSurahMeta = remember(pagerState.currentPage) {
        QuranBuiltinData.findSurahForPage(pagerState.currentPage + 1)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(mushafPaperColor)
            .testTag("quran_reader_view")
    ) {
        // --- 1. 604 Continuous Pages with RTL Page Swiping ---
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1
            ) { pageIndex ->
                val displayPageNumber = pageIndex + 1
                val lines = remember(displayPageNumber) {
                    VerifiedWordDocQuranDataSource.getPageLinesSync(context, displayPageNumber)
                }

                MushafPageItem(
                    pageNumber = displayPageNumber,
                    lines = lines,
                    fontFamily = quranFontFamily,
                    useBoldFont = useBoldFont,
                    mushafCardBg = mushafCardBg,
                    mushafInkColor = mushafInkColor,
                    outerFrameColor = outerFrameColor,
                    innerFrameColor = innerFrameColor,
                    bannerGold = bannerGold,
                    bannerTextGold = bannerTextGold,
                    onPageTap = {
                        areControlsVisible = !areControlsVisible
                        onToggleFullscreen()
                    },
                    onFooterClick = { showJumpDialog = true },
                    onAyahLongClick = { ayah ->
                        selectedAyahForAction = ayah
                    }
                )
            }
        }

        // --- 2. Top Animated Control Bar ---
        AnimatedVisibility(
            visible = areControlsVisible,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Quick Navigation Actions
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        // Surah Index Button
                        OutlinedButton(
                            onClick = { showSurahIndexDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("btn_surah_index")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("السور", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        // Juz Index Button
                        OutlinedButton(
                            onClick = { showJuzIndexDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("btn_juz_index")
                        ) {
                            Text("الأجزاء", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        // Quick Jump to Page
                        IconButton(
                            onClick = { showJumpDialog = true },
                            modifier = Modifier.testTag("btn_jump_to_page")
                        ) {
                            Icon(Icons.Default.FindInPage, contentDescription = "انتقال إلى صفحة", tint = IslamicGold)
                        }
                    }

                    // Right: Utility Controls (Search, Font style, Bookmark, Audio, Ayahs)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        // Search Button
                        IconButton(
                            onClick = { showSearchDialog = true },
                            modifier = Modifier.testTag("btn_search_ayahs")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "بحث في القرآن")
                        }

                        // Bold Font Toggle
                        IconButton(
                            onClick = onToggleBoldFont,
                            modifier = Modifier.testTag("btn_toggle_bold")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (useBoldFont) IslamicGold else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, IslamicGold),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (useBoldFont) "B" else "R",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (useBoldFont) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Bookmark Button
                        IconButton(
                            onClick = {
                                val sMeta = currentSurahMeta ?: QuranBuiltinData.findSurahForPage(currentPageNumber)
                                onBookmark(currentPageNumber, sMeta.number, sMeta.nameAr)
                                feedbackMessage = "تم حفظ العلامة: صفحة $currentPageNumber (${sMeta.nameAr})"
                            },
                            modifier = Modifier.testTag("btn_reader_bookmark")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "حفظ علامة",
                                tint = if (isBookmarked) IslamicGold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Page Ayahs & Tafsir Sheet Button
                        IconButton(
                            onClick = { showPageAyahsSheet = true },
                            modifier = Modifier.testTag("btn_page_tafsir")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.LibraryBooks, contentDescription = "تفسير وآيات الصفحة", tint = MaterialTheme.colorScheme.primary)
                        }

                        // Audio Play / Pause for this page's Surah
                        val isPlayingCurrentSurah = audioState.isPlaying && audioState.currentSurah?.number == currentSurahMeta?.number
                        FilledIconButton(
                            onClick = {
                                if (isPlayingCurrentSurah) {
                                    onTogglePlayPause()
                                } else {
                                    currentSurahMeta?.let { onPlaySurah(it.number) }
                                }
                            },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (isPlayingCurrentSurah) IslamicGold else MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("btn_reader_play")
                        ) {
                            Icon(
                                imageVector = if (isPlayingCurrentSurah) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "تلاوة السورة",
                                tint = if (isPlayingCurrentSurah) Color.Black else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // --- 3. Bottom Animated Navigation Bar ---
        AnimatedVisibility(
            visible = areControlsVisible,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Previous Page Button
                        OutlinedButton(
                            onClick = {
                                if (pagerState.currentPage > 0) {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                }
                            },
                            enabled = pagerState.currentPage > 0,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("btn_prev_page")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("السابقة")
                        }

                        // Center: Page indicator (clickable to jump)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = IslamicGold.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, IslamicGold.copy(alpha = 0.5f)),
                            modifier = Modifier.clickable { showJumpDialog = true }
                        ) {
                            Text(
                                text = "صفحة ${(pagerState.currentPage + 1).toArabicDigits()} من ٦٠٤",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = IslamicGold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        // Next Page Button
                        OutlinedButton(
                            onClick = {
                                if (pagerState.currentPage < 603) {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                }
                            },
                            enabled = pagerState.currentPage < 603,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("btn_next_page")
                        ) {
                            Text("التالية")
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // --- 4. Feedback Snack/Banner ---
        feedbackMessage?.let { msg ->
            LaunchedEffect(msg) {
                kotlinx.coroutines.delay(2600)
                feedbackMessage = null
            }
            Surface(
                color = IslamicGold,
                shape = RoundedCornerShape(12.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (areControlsVisible) 60.dp else 16.dp, start = 16.dp, end = 16.dp)
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }

    // --- DIALOGS & BOTTOM SHEETS ---

    // 1. Surah Index Dialog
    if (showSurahIndexDialog) {
        SurahIndexDialog(
            allSurahs = allSurahs,
            onDismiss = { showSurahIndexDialog = false },
            onSelectSurah = { surah ->
                showSurahIndexDialog = false
                onJumpToPage(surah.pageNumber)
                coroutineScope.launch {
                    pagerState.scrollToPage(surah.pageNumber - 1)
                }
            },
            onPlaySurah = { surah ->
                onPlaySurah(surah.number)
            }
        )
    }

    // 2. Juz Index Dialog
    if (showJuzIndexDialog) {
        JuzIndexDialog(
            onDismiss = { showJuzIndexDialog = false },
            onSelectJuzPage = { page ->
                showJuzIndexDialog = false
                onJumpToPage(page)
                coroutineScope.launch {
                    pagerState.scrollToPage(page - 1)
                }
            }
        )
    }

    // 3. Page Jump Dialog
    if (showJumpDialog) {
        PageJumpDialog(
            currentPage = pagerState.currentPage + 1,
            onDismiss = { showJumpDialog = false },
            onPageSelected = { page ->
                showJumpDialog = false
                onJumpToPage(page)
                coroutineScope.launch {
                    pagerState.scrollToPage(page - 1)
                }
            }
        )
    }

    // 4. Ayah Search Dialog
    if (showSearchDialog) {
        AyahSearchDialog(
            onDismiss = { showSearchDialog = false },
            onSelectResult = { result ->
                showSearchDialog = false
                onJumpToPage(result.pageNumber)
                coroutineScope.launch {
                    pagerState.scrollToPage(result.pageNumber - 1)
                }
            }
        )
    }

    // 5. Page Ayahs & Tafsir Sheet
    if (showPageAyahsSheet) {
        val pageAyahs = remember(pagerState.currentPage) {
            QuranDataIndex.getAyahsForPage(pagerState.currentPage + 1)
        }
        PageAyahsSheet(
            pageNumber = pagerState.currentPage + 1,
            ayahs = pageAyahs,
            onDismiss = { showPageAyahsSheet = false },
            onSelectAyah = { ayah ->
                selectedAyahForAction = ayah
            }
        )
    }

    // 6. Ayah Action Sheet (Tafsir, Audio, Copy, Bookmark)
    selectedAyahForAction?.let { ayah ->
        AyahActionSheet(
            ayah = ayah,
            onDismiss = { selectedAyahForAction = null },
            onPlaySingleAyah = {
                onPlaySingleAyah(it)
                selectedAyahForAction = null
            },
            onPlayFromAyah = {
                onPlayFromAyah(it)
                selectedAyahForAction = null
            },
            onBookmark = {
                val sMeta = currentSurahMeta ?: QuranBuiltinData.findSurahForPage(ayah.page)
                onBookmark(ayah.page, sMeta.number, sMeta.nameAr)
                selectedAyahForAction = null
                feedbackMessage = "تم حفظ علامة الآية: سورة ${sMeta.nameAr} - آية ${ayah.numberInSurah}"
            }
        )
    }
}
/**
 * Builds an authentic annotated Quran line preserving full Arabic ligatures
 * while formatting verse numbers in ornate gold brackets ﴿ ٤ ﴾.
 */
fun buildAnnotatedQuranLine(
    lineText: String,
    textColor: Color,
    goldColor: Color
): AnnotatedString {
    val numberRegex = Regex("[٠-٩]+")
    val matches = numberRegex.findAll(lineText).toList()
    if (matches.isEmpty()) {
        return AnnotatedString(lineText, SpanStyle(color = textColor))
    }

    return buildAnnotatedString {
        var currentIndex = 0
        for (match in matches) {
            if (match.range.first > currentIndex) {
                val segment = lineText.substring(currentIndex, match.range.first).trim()
                if (segment.isNotEmpty()) {
                    withStyle(SpanStyle(color = textColor)) {
                        append(segment)
                    }
                }
            }
            withStyle(SpanStyle(color = goldColor, fontWeight = FontWeight.Bold)) {
                append(" ﴿${match.value}﴾ ")
            }
            currentIndex = match.range.last + 1
        }
        if (currentIndex < lineText.length) {
            val trailing = lineText.substring(currentIndex).trim()
            if (trailing.isNotEmpty()) {
                withStyle(SpanStyle(color = textColor)) {
                    append(trailing)
                }
            }
        }
    }
}

/**
 * Renders an authentic Mushaf line where text stretches completely from the start
 * of the page to the end of the page, ensuring full-width justification with
 * high-fidelity Arabic ligatures and ornate gold verse brackets ﴿ ٤ ﴾.
 */
@Composable
fun JustifiedQuranLine(
    lineText: String,
    fontFamily: FontFamily,
    useBoldFont: Boolean,
    mushafInkColor: Color,
    bannerTextGold: Color,
    fontSize: TextUnit = 19.2.sp,
    isEndOfSurah: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = remember(lineText) {
        lineText.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    }

    if (tokens.isEmpty()) return

    val numberRegex = remember { Regex("^[٠-٩]+$") }

    Layout(
        content = {
            tokens.forEach { token ->
                if (numberRegex.matches(token)) {
                    Text(
                        text = "﴿$token﴾",
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = fontSize,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        color = bannerTextGold
                    )
                } else if (token.any { it in '٠'..'٩' }) {
                    val annotated = buildAnnotatedQuranLine(token, mushafInkColor, bannerTextGold)
                    Text(
                        text = annotated,
                        fontFamily = fontFamily,
                        fontWeight = if (useBoldFont) FontWeight.Bold else FontWeight.Normal,
                        fontSize = fontSize,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        color = mushafInkColor
                    )
                } else {
                    Text(
                        text = token,
                        fontFamily = fontFamily,
                        fontWeight = if (useBoldFont) FontWeight.Bold else FontWeight.Normal,
                        fontSize = fontSize,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        color = mushafInkColor
                    )
                }
            }
        },
        modifier = modifier.fillMaxWidth()
    ) { measurables, constraints ->
        // Measure each token unconstrained so words never wrap or break internally
        val unconstrainedConstraints = androidx.compose.ui.unit.Constraints(
            minWidth = 0,
            maxWidth = androidx.compose.ui.unit.Constraints.Infinity,
            minHeight = 0,
            maxHeight = androidx.compose.ui.unit.Constraints.Infinity
        )
        val placeables = measurables.map { it.measure(unconstrainedConstraints) }
        val count = placeables.size
        val totalNaturalWordsWidth = placeables.sumOf { it.width }
        val maxHeight = placeables.maxOfOrNull { it.height } ?: 0
        val totalWidth = constraints.maxWidth

        layout(totalWidth, maxHeight) {
            if (count == 0) return@layout

            if (count == 1) {
                val x = (totalWidth - placeables[0].width) / 2
                placeables[0].placeRelative(x, (maxHeight - placeables[0].height) / 2)
                return@layout
            }

            val minGapPx     = 2.5f  * density   // densest line still readable
            val standardGapPx = 6.0f * density   // comfortable inter-word spacing
            val maxJustifyGapPx = 11f * density  // cap: beyond this we center instead of stretch

            // Gap needed for perfect edge-to-edge justification
            val rawNeededGap = if (count > 1) {
                (totalWidth - totalNaturalWordsWidth.toFloat()) / (count - 1)
            } else 0f

            // A line should be CENTERED (not stretched) when:
            //   • it is an explicit end-of-surah closing line, OR
            //   • it has very few words (<=5) and would need huge gaps, OR
            //   • the computed gap exceeds our aesthetics cap
            val shouldCenter = isEndOfSurah ||
                (count <= 5 && rawNeededGap > maxJustifyGapPx) ||
                rawNeededGap > maxJustifyGapPx

            if (shouldCenter) {
                // Use the smallest of: what justification would give, or the standard gap
                val gapToUse = if (rawNeededGap in minGapPx..maxJustifyGapPx) {
                    rawNeededGap  // fits nicely → still justify but gap is small
                } else {
                    standardGapPx // too sparse → center with uniform comfortable gap
                }
                val groupWidth = totalNaturalWordsWidth + (count - 1) * gapToUse
                val startX = if (groupWidth >= totalWidth) {
                    0f
                } else {
                    (totalWidth - groupWidth) / 2f  // center the group
                }
                var curX = startX
                for (placeable in placeables) {
                    val y = (maxHeight - placeable.height) / 2
                    placeable.placeRelative(curX.roundToInt(), y)
                    curX += placeable.width + gapToUse
                }
            } else if (rawNeededGap < minGapPx) {
                // Line is too dense → compress words horizontally (scaleX) to guarantee minGapPx
                val maxScale = (totalWidth - (count - 1) * minGapPx) /
                    totalNaturalWordsWidth.toFloat()
                val scale = maxScale.coerceIn(0.80f, 1.0f)
                val scaledWordsWidth = totalNaturalWordsWidth * scale
                val actualGap = (totalWidth - scaledWordsWidth) / (count - 1)

                var curX = 0f
                for (placeable in placeables) {
                    val scaledW = placeable.width * scale
                    val y = (maxHeight - placeable.height) / 2
                    val scaleYVal = if (scale < 0.88f) 0.88f else 1.0f
                    placeable.placeRelativeWithLayer(curX.roundToInt(), y) {
                        scaleX = scale
                        scaleY = scaleYVal
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    curX += scaledW + actualGap
                }
            } else {
                // Standard edge-to-edge justification with authentic Arabic RTL reading flow
                var curX = 0f
                for (i in 0 until count) {
                    val placeable = placeables[i]
                    val y = (maxHeight - placeable.height) / 2
                    val posX = if (i == count - 1) {
                        totalWidth - placeable.width // Anchor final word flush to the trailing boundary
                    } else {
                        curX.roundToInt()
                    }
                    placeable.placeRelative(posX, y)
                    curX += placeable.width + rawNeededGap
                }
            }
        }
    }
}

/**
 * Single Quran Page View with Pinch-to-Zoom & Pan and exact 15-line layout.
 * Pages 1 & 2 maintain traditional ornate decorative borders and centered presentation.
 * Pages 3..604 use edge-to-edge 15 justified lines on pure black background with gold verse numbers.
 */
@Composable
private fun MushafPageItem(
    pageNumber: Int,
    lines: List<String>,
    fontFamily: FontFamily,
    useBoldFont: Boolean,
    mushafCardBg: Color,
    mushafInkColor: Color,
    outerFrameColor: Color,
    innerFrameColor: Color,
    bannerGold: Color,
    bannerTextGold: Color,
    onPageTap: () -> Unit,
    onFooterClick: () -> Unit,
    onAyahLongClick: (Ayah) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val newScale = (scale * zoomChange).coerceIn(1f, 3f)
        scale = newScale
        if (newScale <= 1f) {
            offset = Offset.Zero
        } else {
            offset += panChange
        }
    }

    val isOpeningPage = pageNumber == 1 || pageNumber == 2
    val pageAyahs = remember(pageNumber) { QuranDataIndex.getAyahsForPage(pageNumber) }

    val screenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val dynamicFontSize = when {
        screenWidthDp <= 360 -> 18.0.sp
        screenWidthDp <= 390 -> 19.2.sp
        screenWidthDp <= 420 -> 20.2.sp
        else -> 21.2.sp
    }

    if (isOpeningPage) {
        // --- Pages 1 & 2: Clean Borderless Presentation (Centered lines without frames) ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(mushafCardBg)
                .transformable(state = transformState, enabled = scale > 1.05f)
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
                .testTag("quran_page_card_$pageNumber")
                .padding(horizontal = 4.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                lines.forEach { lineText ->
                    val isSurahHeader = lineText.startsWith("سُورَةُ")
                    // On Page 1, Basmalah is Ayah 1 of Al-Fatihah, not a standalone decorative header
                    val isStandaloneBasmalah = (pageNumber != 1 && lineText.contains("بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ") && !lineText.contains("ٱلۡحَمۡدُ"))

                    if (isSurahHeader) {
                        MadinahSurahBanner(
                            surahName = lineText.replace("سُورَةُ ", "").trim(),
                            fontFamily = fontFamily,
                            bgColor = bannerGold,
                            textColor = bannerTextGold,
                            borderColor = innerFrameColor
                        )
                    } else if (isStandaloneBasmalah) {
                        MadinahBasmalahHeader(
                            fontFamily = fontFamily,
                            textColor = mushafInkColor,
                            fontSizeSp = 20f
                        )
                    } else {
                        val matchedAyah = remember(lineText, pageNumber) {
                            pageAyahs.firstOrNull { a ->
                                lineText.contains(a.numberInSurah.toArabicDigits()) ||
                                (a.textAr.length >= 10 && lineText.contains(a.textAr.take(12)))
                            } ?: pageAyahs.firstOrNull()
                        }

                        val annotatedLine = remember(lineText, mushafInkColor, bannerTextGold) {
                            buildAnnotatedQuranLine(lineText, mushafInkColor, bannerTextGold)
                        }

                        Text(
                            text = annotatedLine,
                            fontFamily = fontFamily,
                            fontWeight = if (useBoldFont) FontWeight.Bold else FontWeight.Normal,
                            fontSize = dynamicFontSize,
                            lineHeight = (dynamicFontSize.value * 1.65f).sp,
                            color = mushafInkColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(lineText) {
                                    detectTapGestures(
                                        onTap = { onPageTap() },
                                        onLongPress = {
                                            matchedAyah?.let { onAyahLongClick(it) }
                                        }
                                    )
                                }
                        )
                    }
                }
            }
        }
    } else {
        // --- Pages 3..604: Authentic Mushaf Layout with Page Header & Footer ---
        val surahMeta = remember(pageNumber) { QuranBuiltinData.findSurahForPage(pageNumber) }
        val juzNum    = remember(pageNumber) { QuranBuiltinData.getJuzForPage(pageNumber) }
        val juzName   = remember(juzNum)     { QuranBuiltinData.getJuzName(juzNum) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(mushafCardBg)
                .transformable(state = transformState, enabled = scale > 1.05f)
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
                .testTag("quran_page_card_$pageNumber")
                .padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            // ── PAGE HEADER ───────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = juzName,
                    fontFamily = fontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = bannerTextGold.copy(alpha = 0.85f)
                )
                Text(
                    text = "سُورَةُ " + surahMeta.nameAr,
                    fontFamily = fontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = bannerTextGold.copy(alpha = 0.85f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.6.dp)
                    .background(bannerTextGold.copy(alpha = 0.35f))
            )

            // ── QURAN LINES ─────────────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                lines.forEachIndexed { lineIdx, lineText ->
                    val isSurahHeader = lineText.startsWith("سُورَةُ")
                    val isStandaloneBasmalah = (pageNumber != 1 && lineText.contains("بِسۡمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ") && !lineText.contains("ٱلۡحَمْدُ"))
                    val nextLine = lines.getOrNull(lineIdx + 1)?.trim() ?: ""
                    val isEndOfSurah = nextLine.startsWith("سُورَةُ") || (pageNumber == 604 && lineIdx == lines.lastIndex)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSurahHeader) {
                            MadinahSurahBanner(
                                surahName = lineText.replace("سُورَةُ ", "").trim(),
                                fontFamily = fontFamily,
                                bgColor = bannerGold,
                                textColor = bannerTextGold,
                                borderColor = innerFrameColor
                            )
                        } else if (isStandaloneBasmalah) {
                            MadinahBasmalahHeader(
                                fontFamily = fontFamily,
                                textColor = mushafInkColor,
                                fontSizeSp = 18f
                            )
                        } else {
                            val matchedAyah = remember(lineText, pageNumber) {
                                pageAyahs.firstOrNull { a ->
                                    lineText.contains(a.numberInSurah.toArabicDigits()) ||
                                    (a.textAr.length >= 10 && lineText.contains(a.textAr.take(12)))
                                } ?: pageAyahs.firstOrNull()
                            }

                            JustifiedQuranLine(
                                lineText = lineText,
                                fontFamily = fontFamily,
                                useBoldFont = useBoldFont,
                                mushafInkColor = mushafInkColor,
                                bannerTextGold = bannerTextGold,
                                fontSize = dynamicFontSize,
                                isEndOfSurah = isEndOfSurah,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(lineText) {
                                        detectTapGestures(
                                            onTap = { onPageTap() },
                                            onLongPress = {
                                                matchedAyah?.let { onAyahLongClick(it) }
                                            }
                                        )
                                    }
                            )
                        }
                    }
                }
            }

            // ── PAGE FOOTER ───────────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.6.dp)
                    .background(bannerTextGold.copy(alpha = 0.35f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .clickable { onFooterClick() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = pageNumber.toArabicDigits(),
                    fontFamily = fontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = bannerTextGold.copy(alpha = 0.85f)
                )
            }
        }
    }
}

/**
 * Authentic Ornate Surah Banner for Madinah Mushaf.
 */
@Composable
fun MadinahSurahBanner(
    surahName: String,
    fontFamily: FontFamily,
    bgColor: Color = Color(0xFFF5EFE0),
    textColor: Color = Color(0xFF5A3E00),
    borderColor: Color = Color(0xFFC59B46),
    modifier: Modifier = Modifier
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "سُورَةُ $surahName",
                fontFamily = fontFamily,
                fontSize = 17.5.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Authentic Centered Basmalah Calligraphy Line.
 */
@Composable
fun MadinahBasmalahHeader(
    fontFamily: FontFamily,
    textColor: Color,
    fontSizeSp: Float = 17f,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ",
            fontFamily = fontFamily,
            fontSize = fontSizeSp.sp,
            color = textColor,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Dialog for jumping to any of the 114 Surahs with live search & audio play.
 */
@Composable
fun SurahIndexDialog(
    allSurahs: List<SurahMeta>,
    onDismiss: () -> Unit,
    onSelectSurah: (SurahMeta) -> Unit,
    onPlaySurah: (SurahMeta) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf<RevelationType?>(null) }

    val filteredSurahs = remember(searchQuery, filterType, allSurahs) {
        allSurahs.filter { surah ->
            val matchQuery = searchQuery.isBlank() ||
                    surah.nameAr.contains(searchQuery.trim(), ignoreCase = true) ||
                    surah.number.toString() == searchQuery.trim()
            val matchType = filterType == null || surah.revelationType == filterType
            matchQuery && matchType
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق", fontWeight = FontWeight.Bold)
            }
        },
        title = {
            Text(
                text = "فهرس سور القرآن الكريم",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Search Input
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث باسم السورة أو رقمها...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Meccan / Medinan Filter Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filterType == null,
                        onClick = { filterType = null },
                        label = { Text("الكل (١١٤)") }
                    )
                    FilterChip(
                        selected = filterType == RevelationType.MECCAN,
                        onClick = { filterType = if (filterType == RevelationType.MECCAN) null else RevelationType.MECCAN },
                        label = { Text("مكية") }
                    )
                    FilterChip(
                        selected = filterType == RevelationType.MEDINAN,
                        onClick = { filterType = if (filterType == RevelationType.MEDINAN) null else RevelationType.MEDINAN },
                        label = { Text("مدنية") }
                    )
                }

                // List of Surahs
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredSurahs, key = { it.number }) { surah ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectSurah(surah) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Number Badge
                                    Surface(
                                        shape = CircleShape,
                                        color = IslamicGold.copy(alpha = 0.15f),
                                        border = BorderStroke(1.dp, IslamicGold),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = surah.number.toArabicDigits(),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = IslamicGold
                                            )
                                        }
                                    }

                                    Column {
                                        Text(
                                            text = "سورة ${surah.nameAr}",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "${if (surah.revelationType == RevelationType.MECCAN) "مكية" else "مدنية"} • ${surah.numberOfAyahs.toArabicDigits()} آية • صفحة ${surah.pageNumber.toArabicDigits()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onPlaySurah(surah) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayCircle,
                                            contentDescription = "استماع",
                                            tint = IslamicGold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    )
}

/**
 * Dialog for jumping to any of the 30 Juz.
 */
@Composable
fun JuzIndexDialog(
    onDismiss: () -> Unit,
    onSelectJuzPage: (Int) -> Unit
) {
    val juzList = remember {
        listOf(
            Triple(1, "الجزء الأول", 1),
            Triple(2, "الجزء الثاني (سيقول السفهاء)", 22),
            Triple(3, "الجزء الثالث (تلك الرسل)", 42),
            Triple(4, "الجزء الرابع (لن تنالوا البر)", 62),
            Triple(5, "الجزء الخامس (والمحصنات)", 82),
            Triple(6, "الجزء السادس (لا يحب الله)", 102),
            Triple(7, "الجزء السابع (وإذا سمعوا)", 122),
            Triple(8, "الجزء الثامن (ولو أننا)", 142),
            Triple(9, "الجزء التاسع (قال الملأ)", 162),
            Triple(10, "الجزء العاشر (واعلموا)", 182),
            Triple(11, "الجزء الحادي عشر (يعتذرون)", 202),
            Triple(12, "الجزء الثاني عشر (وما من دابة)", 222),
            Triple(13, "الجزء الثالث عشر (وما أبرئ)", 242),
            Triple(14, "الجزء الرابع عشر (ربما)", 262),
            Triple(15, "الجزء الخامس عشر (سبحان الذي)", 282),
            Triple(16, "الجزء السادس عشر (قال ألم)", 302),
            Triple(17, "الجزء السابع عشر (اقترب)", 322),
            Triple(18, "الجزء الثامن عشر (قد أفلح)", 342),
            Triple(19, "الجزء التاسع عشر (وقال الذين)", 362),
            Triple(20, "الجزء العشرون (أمن خلق)", 382),
            Triple(21, "الجزء الحادي والعشرون (اتل ما أوحي)", 402),
            Triple(22, "الجزء الثاني والعشرون (ومن يقنت)", 422),
            Triple(23, "الجزء الثالث والعشرون (وما أنزلنا)", 442),
            Triple(24, "الجزء الرابع والعشرون (فمن أظلم)", 462),
            Triple(25, "الجزء الخامس والعشرون (إليه يرد)", 482),
            Triple(26, "الجزء السادس والعشرون (حم)", 502),
            Triple(27, "الجزء السابع والعشرون (قال فما خطبكم)", 522),
            Triple(28, "الجزء الثامن والعشرون (قد سمع)", 542),
            Triple(29, "الجزء التاسع والعشرون (تبارك)", 562),
            Triple(30, "الجزء الثلاثون (عمّ يتساءلون)", 582)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق", fontWeight = FontWeight.Bold)
            }
        },
        title = {
            Text(
                text = "فهرس أجزاء القرآن الكريم",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(juzList) { (num, name, startPage) ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectJuzPage(startPage) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = IslamicGold.copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, IslamicGold),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = num.toArabicDigits(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = IslamicGold
                                        )
                                    }
                                }
                                Text(text = name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            }
                            Text(
                                text = "صفحة ${startPage.toArabicDigits()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    )
}

/**
 * Numeric Dialog to jump to any page between 1 and 604.
 */
@Composable
fun PageJumpDialog(
    currentPage: Int,
    onDismiss: () -> Unit,
    onPageSelected: (Int) -> Unit
) {
    var pageInput by remember { mutableStateOf(currentPage.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "الانتقال السريع إلى صفحة",
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { if (it.length <= 3 && it.all { c -> c.isDigit() }) pageInput = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        val p = pageInput.toIntOrNull() ?: currentPage
                        onPageSelected(p.coerceIn(1, 604))
                    }),
                    singleLine = true,
                    label = { Text("رقم الصفحة (١ - ٦٠٤)") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick Jumps
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf(1, 100, 200, 300, 400, 500, 604).forEach { p ->
                        OutlinedButton(
                            onClick = { onPageSelected(p) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(p.toArabicDigits(), fontSize = 11.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = pageInput.toIntOrNull() ?: currentPage
                    onPageSelected(p.coerceIn(1, 604))
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("انتقال", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

/**
 * Instant Search Dialog for all 6,236 Ayahs.
 */
@Composable
fun AyahSearchDialog(
    onDismiss: () -> Unit,
    onSelectResult: (QuranSearchResult) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<QuranSearchResult>>(emptyList()) }

    LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.length >= 2) {
            results = QuranDataIndex.searchAyahs(context, trimmed, limit = 60)
        } else {
            results = emptyList()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق", fontWeight = FontWeight.Bold)
            }
        },
        title = {
            Text(
                text = "بحث في القرآن الكريم",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("اكتب كلمة أو آية للبحث...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (results.isNotEmpty()) {
                    Text(
                        text = "عُثر على ${results.size.toArabicDigits()} نتيجة:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(results) { res ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectResult(res) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "سورة ${res.surahNameAr} • آية ${res.numberInSurah.toArabicDigits()}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = IslamicGold
                                    )
                                    Text(
                                        text = "ص ${res.pageNumber.toArabicDigits()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = res.matchedSnippet,
                                    fontFamily = com.example.ui.theme.UthmanicHafsVer12FontFamily,
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}

/**
 * Bottom Sheet displaying all verses of the current page with access to Tafsir & Audio.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageAyahsSheet(
    pageNumber: Int,
    ayahs: List<Ayah>,
    onDismiss: () -> Unit,
    onSelectAyah: (Ayah) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .heightIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "آيات الصفحة ${pageNumber.toArabicDigits()} والتفسير",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = IslamicGold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ayahs) { ayah ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectAyah(ayah) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "سورة ${ayah.surahNameAr} • آية ${ayah.numberInSurah.toArabicDigits()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IslamicGold,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = ayah.textAr,
                                    fontFamily = com.example.ui.theme.UthmanicHafsVer12FontFamily,
                                    fontSize = 16.sp,
                                    lineHeight = 24.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onSelectAyah(ayah) }) {
                                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "تفسير", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
