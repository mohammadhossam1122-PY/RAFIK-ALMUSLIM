package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val UthmanicHafsVer12FontFamily = FontFamily(
    Font(R.font.uthmanic_hafs_ver12, FontWeight.Normal),
    Font(R.font.uthmanic_hafs_bold_ver12, FontWeight.Bold)
)

val KfgqpcHafsFontFamily = UthmanicHafsVer12FontFamily
val AmiriQuranFontFamily = UthmanicHafsVer12FontFamily
val ScheherazadeFontFamily = FontFamily(
    Font(R.font.scheherazade_new, FontWeight.Normal)
)

val Typography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp,
    )
)
