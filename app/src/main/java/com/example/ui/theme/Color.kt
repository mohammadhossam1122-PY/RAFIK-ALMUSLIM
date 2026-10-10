package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Islamic Emerald & Gold Palette
val EmeraldPrimaryDark = Color(0xFF5EDCA3)
val EmeraldOnPrimaryDark = Color(0xFF003822)
val EmeraldPrimaryContainerDark = Color(0xFF005234)
val EmeraldOnPrimaryContainerDark = Color(0xFF7DF8BE)

val GoldSecondaryDark = Color(0xFFF3C757)
val GoldOnSecondaryDark = Color(0xFF3F2E00)
val GoldSecondaryContainerDark = Color(0xFF5A4400)
val GoldOnSecondaryContainerDark = Color(0xFFFFE08D)

val AmberTertiaryDark = Color(0xFFFFB77C)
val AmberOnTertiaryDark = Color(0xFF4D2600)

val DarkBackground = Color(0xFF0C1612)
val DarkSurface = Color(0xFF13201A)
val DarkSurfaceVariant = Color(0xFF1B2C24)
val DarkOnBackground = Color(0xFFE4EDE7)
val DarkOnSurface = Color(0xFFE4EDE7)
val DarkOnSurfaceVariant = Color(0xFFC0CEC5)

// Light Theme
val EmeraldPrimaryLight = Color(0xFF0F603E)
val EmeraldOnPrimaryLight = Color(0xFFFFFFFF)
val EmeraldPrimaryContainerLight = Color(0xFF85F7BF)
val EmeraldOnPrimaryContainerLight = Color(0xFF002113)

val GoldSecondaryLight = Color(0xFF755B00)
val GoldOnSecondaryLight = Color(0xFFFFFFFF)
val GoldSecondaryContainerLight = Color(0xFFFFE08D)
val GoldOnSecondaryContainerLight = Color(0xFF241A00)

val AmberTertiaryLight = Color(0xFF8C4F00)
val AmberOnTertiaryLight = Color(0xFFFFFFFF)

val LightBackground = Color(0xFFF8FBF8)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE2EFE7)
val LightOnBackground = Color(0xFF141F1A)
val LightOnSurface = Color(0xFF141F1A)
val LightOnSurfaceVariant = Color(0xFF404E46)

// Gold Accents
val IslamicGold = Color(0xFFD4AF37)
val IslamicGoldDark = Color(0xFFB58E22)
val IslamicEmerald = Color(0xFF0F5A3B)
val IslamicDeepGreen = Color(0xFF07301F)

// Midnight Navy & Luminous Gold Palette (Default Luxury Islamic Theme)
val NavyMidnightBackground = Color(0xFF061320)
val NavySurfaceDark = Color(0xFF0E2740)
val NavySurfaceVariantDark = Color(0xFF133658)
val NavyPrimary = Color(0xFFF5C757) // Luminous Gold
val NavyOnPrimary = Color(0xFF382A00)
val NavyPrimaryContainer = Color(0xFF1E3854)
val NavyOnPrimaryContainer = Color(0xFFFFE699)
val NavySecondary = Color(0xFFD4AF37) // Royal Gold
val NavyOnSecondary = Color(0xFF221A00)
val NavySecondaryContainer = Color(0xFF1C3A5A)
val NavyOnSecondaryContainer = Color(0xFFFFEFA7)
val NavyTertiary = Color(0xFF64B5F6) // Soft spiritual blue
val NavyOnTertiary = Color(0xFF002B4D)
val NavyOnBackground = Color(0xFFF0F6FC)
val NavyOnSurface = Color(0xFFF0F6FC)
val NavyOnSurfaceVariant = Color(0xFF93A6BA)
val NavyBorderGold = Color(0x59F5C757) // 35% alpha gold border
val NavyGlassBg = Color(0xBF0E2740) // 75% alpha glassmorphism

// Warm Sand & Gold Palette
val SandBackground = Color(0xFF181512)
val SandSurfaceDark = Color(0xFF25211B)
val SandSurfaceVariantDark = Color(0xFF352F26)
val SandPrimary = Color(0xFFE5B869)
val SandOnPrimary = Color(0xFF3D2A00)
val SandPrimaryContainer = Color(0xFF4A3C28)
val SandOnPrimaryContainer = Color(0xFFFFE2B3)
val SandSecondary = Color(0xFFD4AF37)
val SandOnSecondary = Color(0xFF2A2000)
val SandOnBackground = Color(0xFFF7F2E9)
val SandOnSurface = Color(0xFFF7F2E9)
val SandOnSurfaceVariant = Color(0xFFC7BBAE)

// OLED Black & Pure Gold Palette
val OledBackground = Color(0xFF000000)
val OledSurfaceDark = Color(0xFF0D0D0D)
val OledSurfaceVariantDark = Color(0xFF1A1A1A)
val OledPrimary = Color(0xFFFFD700)
val OledOnPrimary = Color(0xFF000000)
val OledPrimaryContainer = Color(0xFF332B00)
val OledOnPrimaryContainer = Color(0xFFFFE875)
val OledSecondary = Color(0xFFE5C158)
val OledOnSecondary = Color(0xFF1F1700)
val OledOnBackground = Color(0xFFFFFFFF)
val OledOnSurface = Color(0xFFFFFFFF)
val OledOnSurfaceVariant = Color(0xFFAAAAAA)

// Theme Presets enum
enum class AppThemePreset(
    val idName: String,
    val titleAr: String,
    val subtitleAr: String,
    val previewColor: Color,
    val accentColor: Color
) {
    MIDNIGHT_NAVY("MIDNIGHT_NAVY", "الكحلي الملكي والذهب الساطع", "مظهر ليلي فاخر ومريح للعين والقلب", Color(0xFF061320), Color(0xFFF5C757)),
    EMERALD("EMERALD", "الزمردي الإسلامي والذهب", "مستوحى من رياض الجنة وكسوة الروضة الشريفة", Color(0xFF0C1612), Color(0xFF5EDCA3)),
    WARM_SAND("WARM_SAND", "التراثي الدافئ والبيج الرملي", "مستوحى من رمال الحجاز والتراث العريق", Color(0xFF181512), Color(0xFFE5B869)),
    OLED_BLACK("OLED_BLACK", "الأسود الفاحم والذهب النقي", "تباين فائق وتوفير مثالي لبطارية شاشات OLED", Color(0xFF000000), Color(0xFFFFD700)),
    CUSTOM("CUSTOM", "ثيم مخصص (من تصميمك)", "اختر ألوانك المفضلة للمصحف والواجهة بحرية تامة", Color(0xFF1E293B), Color(0xFFD4AF37));

    companion object {
        fun fromId(id: String?): AppThemePreset {
            return entries.firstOrNull { it.idName == id } ?: MIDNIGHT_NAVY
        }
    }
}

// Curated Custom Palette Swatches
data class ThemeColorSwatch(val nameAr: String, val colorLong: Long)

val CURATED_PRIMARY_SWATCHES = listOf(
    ThemeColorSwatch("الزمرد النبوي", 0xFF0F603E),
    ThemeColorSwatch("الكحلي الملكي", 0xFF0F2C59),
    ThemeColorSwatch("العنابي الفاخر", 0xFF800020),
    ThemeColorSwatch("البنفسجي الأندلسي", 0xFF4A154B),
    ThemeColorSwatch("الفيروزي العثماني", 0xFF008080),
    ThemeColorSwatch("الكهرمان الدافئ", 0xFFD97706),
    ThemeColorSwatch("الذهب الخالص", 0xFFD4AF37),
    ThemeColorSwatch("الأخضر الزيتوني", 0xFF2E5A36),
    ThemeColorSwatch("الرمادي الأردوازي", 0xFF334155),
    ThemeColorSwatch("النحاسي الحجازي", 0xFFB45309),
    ThemeColorSwatch("الياقوت القرمزي", 0xFF991B1B),
    ThemeColorSwatch("الأزرق السماوي", 0xFF0284C7)
)

val CURATED_ACCENT_SWATCHES = listOf(
    ThemeColorSwatch("ذهب ساطع", 0xFFF5C757),
    ThemeColorSwatch("ذهب خالص", 0xFFFFD700),
    ThemeColorSwatch("برونز دافئ", 0xFFE5B869),
    ThemeColorSwatch("زمرد مشرق", 0xFF5EDCA3),
    ThemeColorSwatch("لؤلؤ فضي", 0xFFE2E8F0),
    ThemeColorSwatch("روز جولد", 0xFFF472B6)
)

enum class CustomBackgroundMode(val id: String, val titleAr: String, val colorLong: Long, val surfaceLong: Long) {
    OLED_BLACK("OLED_BLACK", "أسود فاحم (OLED)", 0xFF000000, 0xFF0F0F0F),
    MIDNIGHT_NAVY("MIDNIGHT_NAVY", "كحلي ليلي داكن", 0xFF061320, 0xFF0D233A),
    CHARCOAL("CHARCOAL", "فحمي عميق", 0xFF121212, 0xFF1E1E1E),
    WARM_EARTH("WARM_EARTH", "ترابي حجازي", 0xFF181512, 0xFF26211C),
    LIGHT_IVORY("LIGHT_IVORY", "عاجي نهاري ناصع", 0xFFF8F9FA, 0xFFFFFFFF);

    companion object {
        fun fromId(id: String?): CustomBackgroundMode {
            return entries.firstOrNull { it.id == id } ?: MIDNIGHT_NAVY
        }
    }
}

// Madinah Mushaf Authentic Palette (Cyan-Blue & Royal Gold)
val MadinahCyan = Color(0xFF0F7A9D)
val MadinahDarkCyan = Color(0xFF094E64)
val MadinahLightCyan = Color(0xFFE1F1F5)
val MadinahGold = Color(0xFFC59A27)
val MadinahDeepNavy = Color(0xFF063342)
val MadinahSoftPaper = Color(0xFFFAF8F3)

