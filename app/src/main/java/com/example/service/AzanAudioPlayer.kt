package com.example.service

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.PowerManager
import android.util.Log
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AzanSound(
    val id: String,
    val titleAr: String,
    val muezzinAr: String,
    val rawResId: Int
) {
    MAKKAH(
        id = "MAKKAH",
        titleAr = "أذان الحرم المكي الشريف",
        muezzinAr = "الشيخ علي بن أحمد ملا",
        rawResId = R.raw.adhan_makkah
    ),
    MADINAH(
        id = "MADINAH",
        titleAr = "أذان المسجد النبوي الشريف",
        muezzinAr = "الحرم النبوي بالمدينة المنورة",
        rawResId = R.raw.adhan_madinah
    ),
    AQSA(
        id = "AQSA",
        titleAr = "أذان المسجد الأقصى المبارك",
        muezzinAr = "المسجد الأقصى - القدس الشريف",
        rawResId = R.raw.adhan_aqsa
    ),
    AFASY(
        id = "AFASY",
        titleAr = "أذان بصوت مشاري العفاسي",
        muezzinAr = "الشيخ مشاري راشد العفاسي",
        rawResId = R.raw.adhan_afasy
    ),
    ABDULBASIT(
        id = "ABDULBASIT",
        titleAr = "أذان بصوت عبد الباسط عبد الصمد",
        muezzinAr = "فضيلة الشيخ عبد الباسط عبد الصمد",
        rawResId = R.raw.adhan_abdulbasit
    ),
    NAFEES(
        id = "NAFEES",
        titleAr = "أذان بصوت أحمد النفيس",
        muezzinAr = "الشيخ أحمد النفيس",
        rawResId = R.raw.adhan_nafees
    );

    companion object {
        fun fromId(id: String?): AzanSound {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MAKKAH
        }
    }
}

/**
 * Service to manage authentic Azan audio playback directly from bundled high-fidelity MP3s
 * with user preference selection for prayer notification alerts.
 */

object AzanAudioPlayer {

    private const val TAG = "AzanAudioPlayer"
    private const val PREFS_NAME = "rafiq_azan_prefs"
    private const val KEY_SELECTED_AZAN = "selected_azan_sound"

    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _activeSound = MutableStateFlow<AzanSound?>(null)
    val activeSound: StateFlow<AzanSound?> = _activeSound.asStateFlow()

    fun getSelectedAzanSound(context: Context): AzanSound {
        val oldPrefs = context.getSharedPreferences("noor_azan_prefs", Context.MODE_PRIVATE)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (oldPrefs.contains(KEY_SELECTED_AZAN) && !prefs.contains(KEY_SELECTED_AZAN)) {
            val oldVal = oldPrefs.getString(KEY_SELECTED_AZAN, AzanSound.MAKKAH.id)
            prefs.edit().putString(KEY_SELECTED_AZAN, oldVal).apply()
        }
        val id = prefs.getString(KEY_SELECTED_AZAN, AzanSound.MAKKAH.id)
        return AzanSound.fromId(id)
    }

    fun setSelectedAzanSound(context: Context, sound: AzanSound) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SELECTED_AZAN, sound.id).apply()
    }

    fun playAzan(
        context: Context,
        sound: AzanSound = getSelectedAzanSound(context),
        onComplete: (() -> Unit)? = null
    ) {
        stopAzan()

        try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "rafiq:AzanWakeLock")?.apply {
                acquire(5 * 60 * 1000L) // 5 minutes max
            }

            val afd = context.resources.openRawResourceFd(sound.rawResId)
            val player = MediaPlayer().apply {
                setWakeMode(context.applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnCompletionListener {
                    _isPlaying.value = false
                    _activeSound.value = null
                    releaseWakeLock()
                    onComplete?.invoke()
                    release()
                    mediaPlayer = null
                }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                    _isPlaying.value = false
                    _activeSound.value = null
                    releaseWakeLock()
                    false
                }
                prepare()
                start()
            }
            mediaPlayer = player
            _isPlaying.value = true
            _activeSound.value = sound
        } catch (e: Exception) {
            Log.e(TAG, "Error playing azan audio: ${e.message}", e)
            _isPlaying.value = false
            _activeSound.value = null
            releaseWakeLock()
        }
    }

    fun stopAzan() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping azan: ${e.message}", e)
        } finally {
            mediaPlayer = null
            _isPlaying.value = false
            _activeSound.value = null
            releaseWakeLock()
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {}
        wakeLock = null
    }
}
