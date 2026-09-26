package com.example.data.model

enum class RevelationType(val titleAr: String, val titleEn: String) {
    MECCAN("مكية", "Meccan"),
    MEDINAN("مدنية", "Medinan")
}

data class SurahMeta(
    val number: Int,
    val nameAr: String,
    val nameEn: String,
    val revelationType: RevelationType,
    val numberOfAyahs: Int,
    val pageNumber: Int = 1
) {
    val displayName: String
        get() = "سورة $nameAr"
}

fun Int.toArabicDigits(): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return this.toString().map { char ->
        if (char in '0'..'9') arabicDigits[char - '0'] else char
    }.joinToString("")
}

/**
 * Cleans BOM characters only, preserving the authentic Quranic text exactly as is
 * without any alterations or conversions, as rendered natively by the King Fahd Complex font.
 */
object UthmaniTextAdjuster {
    fun adjust(text: String): String {
        if (text.isEmpty()) return text
        return text.removePrefix("\uFEFF").replace("\uFEFF", "")
    }
}

fun String.adjustUthmani(): String = UthmaniTextAdjuster.adjust(this)

data class Ayah(
    val numberInSurah: Int,
    val textAr: String,
    val numberInQuran: Int = 0,
    val juz: Int = 1,
    val page: Int = 1,
    val surahNumber: Int = 1,
    val surahNameAr: String = ""
) {
    val adjustedTextAr: String
        get() = textAr.removePrefix("\uFEFF").replace("\uFEFF", "")
}

data class MushafPage(
    val pageNumber: Int,
    val juzNumber: Int,
    val juzNameAr: String,
    val ayahs: List<Ayah>,
    val mainSurahName: String = "",
    val hizbQuarter: Int = 1,
    val pageLines: List<String> = emptyList()
)

data class SurahDetail(
    val surah: SurahMeta,
    val ayahs: List<Ayah>,
    val bismillahPre: Boolean = true
)

data class QuranReciter(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val riwayah: String = "حفص عن عاصم",
    val audioBaseUrl: String, // Template like "https://server8.mp3quran.net/afs/%03d.mp3"
    val ayahAudioSubfolder: String = "Alafasy_128kbps"
) {
    fun getAudioUrl(surahNumber: Int): String {
        return if (audioBaseUrl.contains("%03d")) {
            String.format(java.util.Locale.ENGLISH, audioBaseUrl, surahNumber)
        } else if (audioBaseUrl.contains("%d")) {
            String.format(java.util.Locale.ENGLISH, audioBaseUrl, surahNumber)
        } else {
            "$audioBaseUrl/$surahNumber.mp3"
        }
    }

    fun getAyahAudioUrl(surahNumber: Int, ayahNumber: Int): String {
        val surahStr = String.format(java.util.Locale.ENGLISH, "%03d", surahNumber)
        val ayahStr = String.format(java.util.Locale.ENGLISH, "%03d", ayahNumber)
        return "https://everyayah.com/data/$ayahAudioSubfolder/$surahStr$ayahStr.mp3"
    }
}

data class QuranBookmark(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int = 1,
    val pageNumber: Int = 1,
    val timestamp: Long = System.currentTimeMillis()
)

enum class AudioPlaybackStatus {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    ERROR
}

data class QuranAudioState(
    val currentSurah: SurahMeta? = null,
    val reciter: QuranReciter? = null,
    val currentAyah: Ayah? = null,
    val isContinuousFromAyah: Boolean = false,
    val isSingleAyahOnly: Boolean = false,
    val isRepeatEnabled: Boolean = false,
    val status: AudioPlaybackStatus = AudioPlaybackStatus.IDLE,
    val currentPositionMs: Int = 0,
    val durationMs: Int = 0,
    val errorMessage: String? = null
) {
    val isPlaying: Boolean
        get() = status == AudioPlaybackStatus.PLAYING

    val isBuffering: Boolean
        get() = status == AudioPlaybackStatus.BUFFERING

    val progressFraction: Float
        get() = if (durationMs > 0) (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val formattedCurrentPosition: String
        get() = formatDuration(currentPositionMs)

    val formattedDuration: String
        get() = formatDuration(durationMs)

    val displayTitle: String
        get() = if (currentAyah != null) {
            "سورة ${currentAyah.surahNameAr} • آية ${currentAyah.numberInSurah}"
        } else if (currentSurah != null) {
            "سورة ${currentSurah.nameAr}"
        } else {
            "تلاوة القرآن الكريم"
        }

    val displaySubtitle: String
        get() = reciter?.nameAr ?: "القارئ مشاري العفاسي"

    companion object {
        fun formatDuration(ms: Int): String {
            val totalSeconds = (ms / 1000).coerceAtLeast(0)
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return String.format(java.util.Locale.ENGLISH, "%02d:%02d", minutes, seconds)
        }
    }
}
