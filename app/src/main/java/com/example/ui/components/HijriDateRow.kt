package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.service.HijriDate

/**
 * Renders the Hijri Date in a guaranteed visual order:
 * [Day Number] [Month Name] [Year Number] [هـ]
 * Each part is an individual Text component in a Row, so Android Bidirectional (Bidi) text
 * algorithm cannot reverse or scramble digits regardless of system language, locale, or font.
 *
 * Example in RTL:
 * (Right)  ١٢  |  ربيع الآخر  |  ١٤٤٨  |  هـ  (Left)
 */
@Composable
fun HijriDateRow(
    hijriDate: HijriDate?,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.headlineSmall.copy(
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        letterSpacing = 0.5.sp
    ),
    textColor: Color = MaterialTheme.colorScheme.primary
) {
    val day = hijriDate?.day ?: 1
    val monthName = hijriDate?.monthNameAr ?: "رمضان"
    val year = hijriDate?.year ?: 1448

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Day on the right (first element in RTL)
        Text(
            text = "$day",
            style = textStyle,
            color = textColor
        )

        // 2. Month name in the middle
        Text(
            text = monthName,
            style = textStyle,
            color = textColor
        )

        // 3. Year
        Text(
            text = "$year",
            style = textStyle,
            color = textColor
        )

        // 4. Hijri suffix "هـ"
        Text(
            text = "هـ",
            style = textStyle,
            color = textColor
        )
    }
}
