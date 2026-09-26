package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

/**
 * Tajweed rule colors adhering to standard Quran Mushaf color conventions.
 */
object TajweedColors {
    val Madd = Color(0xFFD32F2F)      // Red for Madd (مد)
    val Ghunnah = Color(0xFF2E7D32)   // Green for Ghunnah & Ikhfa (غنة وإخفاء)
    val Qalqalah = Color(0xFF1565C0)  // Blue for Qalqalah (قلقلة: ق ط ب ج د)
    val Idgham = Color(0xFFE65100)    // Amber/Orange for Idgham (إدغام)
}

object TajweedAnnotator {

    private val QALQALAH_CHARS = setOf('ق', 'ط', 'ب', 'ج', 'د')
    private val MADD_CHARS = setOf('آ', 'ٓ', 'ۥ', 'ۦ')

    fun formatTajweed(
        text: String,
        defaultColor: Color,
        isTajweedEnabled: Boolean = true
    ): AnnotatedString {
        if (!isTajweedEnabled) {
            return AnnotatedString(text)
        }

        return buildAnnotatedString {
            var i = 0
            while (i < text.length) {
                val c = text[i]

                // Check for Madd marks
                if (c == 'ٓ' || c in MADD_CHARS || (i + 1 < text.length && text[i + 1] == 'ٓ')) {
                    pushStyle(SpanStyle(color = TajweedColors.Madd, fontWeight = FontWeight.Bold))
                    append(c)
                    pop()
                }
                // Check for Ghunnah (Noon/Meem with shaddah)
                else if ((c == 'ن' || c == 'م') && (i + 1 < text.length && text[i + 1] == 'ّ')) {
                    pushStyle(SpanStyle(color = TajweedColors.Ghunnah, fontWeight = FontWeight.Bold))
                    append(c)
                    if (i + 1 < text.length) {
                        append(text[i + 1])
                        i++
                    }
                    pop()
                }
                // Check for Qalqalah letters with sukun
                else if (c in QALQALAH_CHARS && (i + 1 < text.length && (text[i + 1] == 'ْ' || text[i + 1] == 'ۡ'))) {
                    pushStyle(SpanStyle(color = TajweedColors.Qalqalah, fontWeight = FontWeight.Bold))
                    append(c)
                    if (i + 1 < text.length) {
                        append(text[i + 1])
                        i++
                    }
                    pop()
                } else {
                    append(c)
                }
                i++
            }
        }
    }
}
