package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.QuranDataIndex
import com.example.data.local.QuranSearchResult
import com.example.data.model.*
import com.example.data.repository.QuranRepository
import com.example.service.QuranAudioPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QuranUiState(
    val allSurahs: List<SurahMeta> = emptyList(),
    val filteredSurahs: List<SurahMeta> = emptyList(),
    val searchQuery: String = "",
    val ayahSearchResults: List<QuranSearchResult> = emptyList(),
    val isSearchingAyahs: Boolean = false,
    val selectedFilter: SurahFilter = SurahFilter.ALL,
    val activeSurahDetail: SurahDetail? = null,
    val isLoadingSurah: Boolean = false,
    val surahErrorMessage: String? = null,
    val currentMushafPage: Int = 1,
    val activeMushafPage: MushafPage? = null,
    val highlightedAyahNumber: Int? = null,
    val isLoadingPage: Boolean = false,
    val pageErrorMessage: String? = null,
    val isMushafPageMode: Boolean = true,
    val audioState: QuranAudioState = QuranAudioState(),
    val reciters: List<QuranReciter> = emptyList(),
    val selectedReciter: QuranReciter? = null,
    val bookmark: QuranBookmark? = null,
    val fontSizeSp: Float = 22f,
    val useBoldFont: Boolean = false,
    val isFullscreenReading: Boolean = true,
    val isFullPlayerOpen: Boolean = false,
    val isReciterSelectorOpen: Boolean = false
)

enum class SurahFilter(val titleAr: String) {
    ALL("الكل"),
    MECCAN("مكية"),
    MEDINAN("مدنية")
}

class QuranViewModel(
    private val application: Application,
    private val repository: QuranRepository = QuranRepository(application)
) : AndroidViewModel(application) {

    companion object {
        fun provideFactory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return QuranViewModel(application) as T
                }
            }
    }

    private val audioPlayer = QuranAudioPlayer(application) { finishedSurah ->
        // Auto-play next surah when current one ends
        playNextSurah(finishedSurah.number)
    }

    private val _uiState = MutableStateFlow(QuranUiState())
    val uiState: StateFlow<QuranUiState> = _uiState.asStateFlow()
    private var ayahSearchJob: Job? = null

    init {
        val surahs = repository.getAllSurahs()
        val reciters = repository.getReciters()
        val defaultReciter = repository.getDefaultReciter()
        val savedBookmark = repository.getBookmark()
        val savedFontSize = repository.getSavedFontSize()
        val savedBold = repository.getSavedBoldFont()
        val initialPage = savedBookmark?.pageNumber ?: 1

        _uiState.update {
            it.copy(
                allSurahs = surahs,
                filteredSurahs = surahs,
                reciters = reciters,
                selectedReciter = defaultReciter,
                bookmark = savedBookmark,
                fontSizeSp = savedFontSize,
                useBoldFont = savedBold,
                currentMushafPage = initialPage
            )
        }

        // Initialize Quran search index in background
        viewModelScope.launch {
            QuranDataIndex.ensureInitialized(application)
        }

        // Collect audio state changes
        viewModelScope.launch {
            audioPlayer.audioState.collect { audioState ->
                _uiState.update { it.copy(audioState = audioState) }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        val trimmed = query.trim()
        ayahSearchJob?.cancel()
        val filterResult = com.example.guardian.ContentFilterEngine.checkText(trimmed)
        if (filterResult.isViolating) {
            _uiState.update { state ->
                state.copy(
                    searchQuery = query,
                    filteredSurahs = emptyList(),
                    ayahSearchResults = emptyList(),
                    isSearchingAyahs = false
                )
            }
            return
        }

        val surahMatches = filterSurahs(_uiState.value.allSurahs, trimmed, _uiState.value.selectedFilter)
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                filteredSurahs = surahMatches,
                ayahSearchResults = emptyList(),
                isSearchingAyahs = trimmed.length >= 2
            )
        }

        if (trimmed.length < 2) return

        ayahSearchJob = viewModelScope.launch {
            delay(150)
            QuranDataIndex.ensureInitialized(application)
            val ayahMatches = withContext(Dispatchers.Default) {
                QuranDataIndex.searchAyahs(trimmed)
            }
            if (_uiState.value.searchQuery == query) {
                _uiState.update { state ->
                    state.copy(ayahSearchResults = ayahMatches, isSearchingAyahs = false)
                }
            }
        }
    }

    fun clearSearch() {
        onSearchQueryChanged("")
    }

    fun onFilterChanged(filter: SurahFilter) {
        _uiState.update { state ->
            val filtered = filterSurahs(state.allSurahs, state.searchQuery, filter)
            state.copy(selectedFilter = filter, filteredSurahs = filtered)
        }
    }

    private fun filterSurahs(
        list: List<SurahMeta>,
        query: String,
        filter: SurahFilter
    ): List<SurahMeta> {
        val trimmed = query.trim()
        return list.filter { surah ->
            val matchesFilter = when (filter) {
                SurahFilter.ALL -> true
                SurahFilter.MECCAN -> surah.revelationType == RevelationType.MECCAN
                SurahFilter.MEDINAN -> surah.revelationType == RevelationType.MEDINAN
            }
            val matchesQuery = if (trimmed.isEmpty()) {
                true
            } else {
                surah.nameAr.contains(trimmed, ignoreCase = true) ||
                        surah.nameEn.contains(trimmed, ignoreCase = true) ||
                        surah.number.toString() == trimmed
            }
            matchesFilter && matchesQuery
        }
    }

    fun openSurahReader(surahNumber: Int) {
        val meta = repository.getSurahMeta(surahNumber) ?: return
        val startPage = meta.pageNumber

        _uiState.update {
            it.copy(
                isLoadingSurah = true,
                surahErrorMessage = null,
                currentMushafPage = startPage,
                highlightedAyahNumber = null
            )
        }

        openMushafPage(startPage)

        viewModelScope.launch {
            repository.getSurahDetail(surahNumber).collect { result ->
                result.onSuccess { detail ->
                    _uiState.update {
                        it.copy(
                            activeSurahDetail = detail,
                            isLoadingSurah = false,
                            surahErrorMessage = null
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingSurah = false,
                            surahErrorMessage = error.localizedMessage ?: "تعذر تحميل نص السورة"
                        )
                    }
                }
            }
        }
    }

    fun navigateToAyah(pageNumber: Int, surahNumber: Int, ayahNumber: Int) {
        val meta = repository.getSurahMeta(surahNumber) ?: return
        _uiState.update {
            it.copy(
                currentMushafPage = pageNumber,
                highlightedAyahNumber = ayahNumber,
                searchQuery = "",
                ayahSearchResults = emptyList(),
                isSearchingAyahs = false
            )
        }
        openMushafPage(pageNumber)

        viewModelScope.launch {
            repository.getSurahDetail(surahNumber).collect { result ->
                result.onSuccess { detail ->
                    _uiState.update {
                        it.copy(
                            activeSurahDetail = detail,
                            isLoadingSurah = false,
                            surahErrorMessage = null
                        )
                    }
                }
            }
        }
    }

    fun openMushafPage(pageNumber: Int) {
        val targetPage = pageNumber.coerceIn(1, 604)
        _uiState.update {
            it.copy(
                currentMushafPage = targetPage,
                isLoadingPage = true,
                pageErrorMessage = null
            )
        }

        viewModelScope.launch {
            repository.getMushafPage(targetPage).collect { result ->
                result.onSuccess { page ->
                    _uiState.update {
                        it.copy(
                            activeMushafPage = page,
                            currentMushafPage = targetPage,
                            isLoadingPage = false,
                            pageErrorMessage = null
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingPage = false,
                            pageErrorMessage = error.localizedMessage ?: "تعذر تحميل صفحة المصحف"
                        )
                    }
                }
            }
        }
    }

    fun nextMushafPage() {
        val next = (_uiState.value.currentMushafPage + 1).coerceAtMost(604)
        openMushafPage(next)
    }

    fun previousMushafPage() {
        val prev = (_uiState.value.currentMushafPage - 1).coerceAtLeast(1)
        openMushafPage(prev)
    }

    fun toggleMushafViewMode() {
        _uiState.update { it.copy(isMushafPageMode = !it.isMushafPageMode) }
    }

    fun closeSurahReader() {
        _uiState.update { it.copy(activeSurahDetail = null, highlightedAyahNumber = null) }
    }

    fun playSurah(surahNumber: Int) {
        val meta = repository.getSurahMeta(surahNumber) ?: return
        val reciter = _uiState.value.selectedReciter ?: repository.getDefaultReciter()
        audioPlayer.playSurah(meta, reciter)
    }

    /**
     * الاستماع إلى الآية المحددة فقط
     */
    fun playSingleAyah(ayah: Ayah) {
        val reciter = _uiState.value.selectedReciter ?: repository.getDefaultReciter()
        audioPlayer.playSingleAyah(ayah, reciter)
    }

    /**
     * بدء الاستماع المتواصل انطلاقاً من هذه الآية
     */
    fun playFromAyah(ayah: Ayah) {
        val reciter = _uiState.value.selectedReciter ?: repository.getDefaultReciter()
        audioPlayer.playFromAyah(ayah, reciter)
    }

    fun playNextSurah(currentNumber: Int? = null) {
        val num = currentNumber ?: _uiState.value.audioState.currentSurah?.number ?: 1
        val nextNum = if (num < 114) num + 1 else 1
        playSurah(nextNum)
    }

    fun playPreviousSurah() {
        val num = _uiState.value.audioState.currentSurah?.number ?: 1
        val prevNum = if (num > 1) num - 1 else 114
        playSurah(prevNum)
    }

    fun togglePlayPause() {
        audioPlayer.togglePlayPause()
    }

    fun seekAudio(fraction: Float) {
        val dur = _uiState.value.audioState.durationMs
        if (dur > 0) {
            val targetMs = (dur * fraction).toInt()
            audioPlayer.seekTo(targetMs)
        }
    }

    fun playNext() {
        audioPlayer.playNext()
    }

    fun playPrevious() {
        audioPlayer.playPrevious()
    }

    fun toggleSingleAyahOnly() {
        audioPlayer.toggleSingleAyahOnly()
    }

    fun toggleRepeat() {
        audioPlayer.toggleRepeat()
    }

    fun stopAudio() {
        audioPlayer.stop()
    }

    fun skipForward10s() {
        audioPlayer.skipForward10s()
    }

    fun skipBackward10s() {
        audioPlayer.skipBackward10s()
    }

    fun selectReciter(reciter: QuranReciter) {
        repository.saveSelectedReciter(reciter.id)
        _uiState.update { it.copy(selectedReciter = reciter, isReciterSelectorOpen = false) }

        val currentSurah = _uiState.value.audioState.currentSurah
        if (currentSurah != null && _uiState.value.audioState.isPlaying) {
            audioPlayer.playSurah(currentSurah, reciter)
        }
    }

    fun saveBookmark(surahNumber: Int, surahName: String, ayahNumber: Int = 1, pageNumber: Int = 1) {
        repository.saveBookmark(surahNumber, surahName, ayahNumber, pageNumber)
        val newBookmark = QuranBookmark(surahNumber, surahName, ayahNumber, pageNumber)
        _uiState.update { it.copy(bookmark = newBookmark) }
    }

    fun increaseFontSize() {
        val newSize = (_uiState.value.fontSizeSp + 2f).coerceAtMost(36f)
        repository.saveFontSize(newSize)
        _uiState.update { it.copy(fontSizeSp = newSize) }
    }

    fun decreaseFontSize() {
        val newSize = (_uiState.value.fontSizeSp - 2f).coerceAtLeast(16f)
        repository.saveFontSize(newSize)
        _uiState.update { it.copy(fontSizeSp = newSize) }
    }

    fun openFullPlayer() {
        _uiState.update { it.copy(isFullPlayerOpen = true) }
    }

    fun closeFullPlayer() {
        _uiState.update { it.copy(isFullPlayerOpen = false) }
    }

    fun openReciterSelector() {
        _uiState.update { it.copy(isReciterSelectorOpen = true) }
    }

    fun closeReciterSelector() {
        _uiState.update { it.copy(isReciterSelectorOpen = false) }
    }

    fun toggleBoldFont() {
        val newBold = !_uiState.value.useBoldFont
        repository.saveBoldFont(newBold)
        _uiState.update { it.copy(useBoldFont = newBold) }
    }

    fun setFullscreenReading(enabled: Boolean) {
        _uiState.update { it.copy(isFullscreenReading = enabled) }
    }

    fun toggleFullscreenReading() {
        _uiState.update { it.copy(isFullscreenReading = !it.isFullscreenReading) }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}
