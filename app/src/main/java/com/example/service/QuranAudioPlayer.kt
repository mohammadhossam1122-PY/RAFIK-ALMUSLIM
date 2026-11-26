package com.example.service

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.example.data.model.AudioPlaybackStatus
import com.example.data.model.QuranAudioState
import com.example.data.model.QuranReciter
import com.example.data.model.Ayah
import com.example.data.model.SurahMeta
import com.example.data.local.QuranDataIndex
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class QuranAudioPlayer(
    private val context: Context,
    private val onNextSurahAutoPlay: ((SurahMeta) -> Unit)? = null
) {
    private val TAG = "QuranAudioPlayer"
    private var mediaPlayer: MediaPlayer? = null

    private val playerScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var progressJob: Job? = null

    private val _audioState = MutableStateFlow(QuranAudioState())
    val audioState: StateFlow<QuranAudioState> = _audioState.asStateFlow()

    private fun initMediaPlayer(): MediaPlayer {
        mediaPlayer?.release()
        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )

            setOnPreparedListener { mp ->
                try {
                    val dur = mp.duration
                    mp.start()
                    _audioState.update {
                        it.copy(
                            status = AudioPlaybackStatus.PLAYING,
                            durationMs = if (dur > 0) dur else it.durationMs,
                            currentPositionMs = mp.currentPosition,
                            errorMessage = null
                        )
                    }
                    startProgressTracking()
                } catch (e: Exception) {
                    Log.e(TAG, "Error starting playback after prepare", e)
                }
            }

            setOnCompletionListener {
                stopProgressTracking()
                val state = _audioState.value

                // 1. Repeat mode (تكرار الآية)
                if (state.isRepeatEnabled && state.currentAyah != null && state.reciter != null) {
                    playAyahInternal(state.currentAyah, state.reciter)
                    return@setOnCompletionListener
                }

                // 2. Single Ayah only mode (الاستماع للآية فقط)
                if (state.isSingleAyahOnly || !state.isContinuousFromAyah) {
                    _audioState.update {
                        it.copy(
                            status = AudioPlaybackStatus.IDLE,
                            currentPositionMs = 0
                        )
                    }
                    return@setOnCompletionListener
                }

                // 3. Continuous recitation from Ayah
                if (state.isContinuousFromAyah && state.currentAyah != null && state.reciter != null) {
                    val nextAyah = QuranDataIndex.getAyahByQuranNumber(state.currentAyah.numberInQuran + 1)
                    if (nextAyah != null) {
                        val nextSurah = com.example.data.repository.QuranBuiltinData.findSurahByNumber(nextAyah.surahNumber)
                        _audioState.update {
                            it.copy(
                                currentAyah = nextAyah,
                                currentSurah = nextSurah,
                                status = AudioPlaybackStatus.BUFFERING,
                                currentPositionMs = 0,
                                durationMs = 0
                            )
                        }
                        playAyahInternal(nextAyah, state.reciter)
                        return@setOnCompletionListener
                    }
                }

                _audioState.update {
                    it.copy(
                        status = AudioPlaybackStatus.IDLE,
                        currentPositionMs = 0
                    )
                }
                // Notify for auto-play of next surah
                _audioState.value.currentSurah?.let { surah ->
                    onNextSurahAutoPlay?.invoke(surah)
                }
            }

            setOnErrorListener { _, what, extra ->
                Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                stopProgressTracking()
                _audioState.update {
                    it.copy(
                        status = AudioPlaybackStatus.ERROR,
                        errorMessage = "تعذر تشغيل الصوت، تحقق من اتصال الإنترنت"
                    )
                }
                true
            }
        }
        mediaPlayer = player
        return player
    }

    
    fun playSingleAyah(ayah: Ayah, reciter: QuranReciter) {
        stopProgressTracking()
        val surah = com.example.data.repository.QuranBuiltinData.findSurahByNumber(ayah.surahNumber)
        _audioState.update {
            it.copy(
                currentSurah = surah,
                currentAyah = ayah,
                isContinuousFromAyah = false,
                isSingleAyahOnly = true,
                reciter = reciter,
                status = AudioPlaybackStatus.BUFFERING,
                currentPositionMs = 0,
                durationMs = 0,
                errorMessage = null
            )
        }
        playAyahInternal(ayah, reciter)
    }

    fun playFromAyah(startAyah: Ayah, reciter: QuranReciter) {
        stopProgressTracking()
        val surah = com.example.data.repository.QuranBuiltinData.findSurahByNumber(startAyah.surahNumber)
        _audioState.update {
            it.copy(
                currentSurah = surah,
                currentAyah = startAyah,
                isContinuousFromAyah = true,
                isSingleAyahOnly = false,
                reciter = reciter,
                status = AudioPlaybackStatus.BUFFERING,
                currentPositionMs = 0,
                durationMs = 0,
                errorMessage = null
            )
        }
        playAyahInternal(startAyah, reciter)
    }

    private fun playAyahInternal(ayah: Ayah, reciter: QuranReciter) {
        try {
            val player = initMediaPlayer()
            val streamUrl = reciter.getAyahAudioUrl(ayah.surahNumber, ayah.numberInSurah)
            player.setDataSource(streamUrl)
            player.prepareAsync()
        } catch (e: Exception) {
            Log.e(TAG, "Error playing ayah: ${e.message}", e)
            _audioState.update {
                it.copy(
                    status = AudioPlaybackStatus.ERROR,
                    errorMessage = "تعذر تشغيل الآية: ${e.message}"
                )
            }
        }
    }

    fun playNext() {
        val state = _audioState.value
        val reciter = state.reciter ?: return
        if (state.currentAyah != null) {
            val next = QuranDataIndex.getAyahByQuranNumber(state.currentAyah.numberInQuran + 1)
            if (next != null) {
                if (state.isSingleAyahOnly) {
                    playSingleAyah(next, reciter)
                } else {
                    playFromAyah(next, reciter)
                }
            }
        } else if (state.currentSurah != null) {
            val nextNum = if (state.currentSurah.number < 114) state.currentSurah.number + 1 else 1
            val nextSurah = com.example.data.repository.QuranBuiltinData.findSurahByNumber(nextNum)
            playSurah(nextSurah, reciter)
        }
    }

    fun playPrevious() {
        val state = _audioState.value
        val reciter = state.reciter ?: return
        if (state.currentAyah != null) {
            val prev = QuranDataIndex.getAyahByQuranNumber(state.currentAyah.numberInQuran - 1)
            if (prev != null) {
                if (state.isSingleAyahOnly) {
                    playSingleAyah(prev, reciter)
                } else {
                    playFromAyah(prev, reciter)
                }
            }
        } else if (state.currentSurah != null) {
            val prevNum = if (state.currentSurah.number > 1) state.currentSurah.number - 1 else 114
            val prevSurah = com.example.data.repository.QuranBuiltinData.findSurahByNumber(prevNum)
            playSurah(prevSurah, reciter)
        }
    }

    fun toggleSingleAyahOnly() {
        _audioState.update {
            val newSingle = !it.isSingleAyahOnly
            it.copy(
                isSingleAyahOnly = newSingle,
                isContinuousFromAyah = !newSingle
            )
        }
    }

    fun toggleRepeat() {
        _audioState.update { it.copy(isRepeatEnabled = !it.isRepeatEnabled) }
    }

    fun stop() {
        try {
            stopProgressTracking()
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
            _audioState.update {
                it.copy(
                    status = AudioPlaybackStatus.IDLE,
                    currentPositionMs = 0
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping media player", e)
        }
    }

    fun playSurah(surah: SurahMeta, reciter: QuranReciter) {
        val currentSurah = _audioState.value.currentSurah
        val currentReciter = _audioState.value.reciter
        val currentStatus = _audioState.value.status

        // If same surah and same reciter is paused, resume
        if (currentSurah?.number == surah.number &&
            _audioState.value.currentAyah == null &&
            currentReciter?.id == reciter.id &&
            currentStatus == AudioPlaybackStatus.PAUSED
        ) {
            resume()
            return
        }

        stopProgressTracking()

        _audioState.update {
            it.copy(
                currentSurah = surah,
                currentAyah = null,
                isContinuousFromAyah = false,
                isSingleAyahOnly = false,
                reciter = reciter,
                status = AudioPlaybackStatus.BUFFERING,
                currentPositionMs = 0,
                durationMs = 0,
                errorMessage = null
            )
        }

        try {
            val player = initMediaPlayer()
            val streamUrl = reciter.getAudioUrl(surah.number)
            player.setDataSource(streamUrl)
            player.prepareAsync()
        } catch (e: Exception) {
            Log.e(TAG, "Error setting data source: ${e.message}", e)
            _audioState.update {
                it.copy(
                    status = AudioPlaybackStatus.ERROR,
                    errorMessage = "فشل بدء التلاوة: ${e.localizedMessage ?: "خطأ غير متوقع"}"
                )
            }
        }
    }

    fun pause() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.pause()
                    stopProgressTracking()
                    _audioState.update { state ->
                        state.copy(
                            status = AudioPlaybackStatus.PAUSED,
                            currentPositionMs = it.currentPosition
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error pausing player", e)
        }
    }

    fun resume() {
        try {
            mediaPlayer?.let {
                it.start()
                _audioState.update { state ->
                    state.copy(
                        status = AudioPlaybackStatus.PLAYING,
                        durationMs = if (it.duration > 0) it.duration else state.durationMs
                    )
                }
                startProgressTracking()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error resuming player", e)
        }
    }

    fun togglePlayPause() {
        when (_audioState.value.status) {
            AudioPlaybackStatus.PLAYING -> pause()
            AudioPlaybackStatus.PAUSED -> resume()
            else -> {
                val s = _audioState.value.currentSurah
                val r = _audioState.value.reciter
                if (s != null && r != null) {
                    playSurah(s, r)
                }
            }
        }
    }

    fun seekTo(positionMs: Int) {
        try {
            mediaPlayer?.let {
                val targetPos = positionMs.coerceIn(0, it.duration.coerceAtLeast(0))
                it.seekTo(targetPos)
                _audioState.update { state -> state.copy(currentPositionMs = targetPos) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error seeking", e)
        }
    }

    fun skipForward10s() {
        mediaPlayer?.let {
            val newPos = (it.currentPosition + 10_000).coerceAtMost(it.duration)
            seekTo(newPos)
        }
    }

    fun skipBackward10s() {
        mediaPlayer?.let {
            val newPos = (it.currentPosition - 10_000).coerceAtLeast(0)
            seekTo(newPos)
        }
    }


    private fun startProgressTracking() {
        progressJob?.cancel()
        progressJob = playerScope.launch {
            while (isActive) {
                try {
                    mediaPlayer?.let { player ->
                        if (player.isPlaying) {
                            val cur = player.currentPosition
                            val dur = player.duration
                            _audioState.update {
                                it.copy(
                                    currentPositionMs = cur,
                                    durationMs = if (dur > 0) dur else it.durationMs
                                )
                            }
                        }
                    }
                } catch (e: Exception) {
                    // Ignore transient exceptions during seek/state change
                }
                delay(500)
            }
        }
    }

    private fun stopProgressTracking() {
        progressJob?.cancel()
        progressJob = null
    }

    fun release() {
        stopProgressTracking()
        playerScope.cancel()
        try {
            mediaPlayer?.release()
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing", e)
        }
        mediaPlayer = null
    }
}
