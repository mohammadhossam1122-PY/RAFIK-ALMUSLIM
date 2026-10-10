package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val MidnightNavyColorScheme = darkColorScheme(
  primary = NavyPrimary,
  onPrimary = NavyOnPrimary,
  primaryContainer = NavyPrimaryContainer,
  onPrimaryContainer = NavyOnPrimaryContainer,
  secondary = NavySecondary,
  onSecondary = NavyOnSecondary,
  secondaryContainer = NavySecondaryContainer,
  onSecondaryContainer = NavyOnSecondaryContainer,
  tertiary = NavyTertiary,
  onTertiary = NavyOnTertiary,
  background = NavyMidnightBackground,
  surface = NavySurfaceDark,
  surfaceVariant = NavySurfaceVariantDark,
  onBackground = NavyOnBackground,
  onSurface = NavyOnSurface,
  onSurfaceVariant = NavyOnSurfaceVariant
)

private val EmeraldColorScheme = darkColorScheme(
  primary = EmeraldPrimaryDark,
  onPrimary = EmeraldOnPrimaryDark,
  primaryContainer = EmeraldPrimaryContainerDark,
  onPrimaryContainer = EmeraldOnPrimaryContainerDark,
  secondary = GoldSecondaryDark,
  onSecondary = GoldOnSecondaryDark,
  secondaryContainer = GoldSecondaryContainerDark,
  onSecondaryContainer = GoldOnSecondaryContainerDark,
  tertiary = AmberTertiaryDark,
  onTertiary = AmberOnTertiaryDark,
  background = DarkBackground,
  surface = DarkSurface,
  surfaceVariant = DarkSurfaceVariant,
  onBackground = DarkOnBackground,
  onSurface = DarkOnSurface,
  onSurfaceVariant = DarkOnSurfaceVariant
)

private val SandColorScheme = darkColorScheme(
  primary = SandPrimary,
  onPrimary = SandOnPrimary,
  primaryContainer = SandPrimaryContainer,
  onPrimaryContainer = SandOnPrimaryContainer,
  secondary = SandSecondary,
  onSecondary = SandOnSecondary,
  tertiary = AmberTertiaryDark,
  onTertiary = AmberOnTertiaryDark,
  background = SandBackground,
  surface = SandSurfaceDark,
  surfaceVariant = SandSurfaceVariantDark,
  onBackground = SandOnBackground,
  onSurface = SandOnSurface,
  onSurfaceVariant = SandOnSurfaceVariant
)

private val OledColorScheme = darkColorScheme(
  primary = OledPrimary,
  onPrimary = OledOnPrimary,
  primaryContainer = OledPrimaryContainer,
  onPrimaryContainer = OledOnPrimaryContainer,
  secondary = OledSecondary,
  onSecondary = OledOnSecondary,
  tertiary = AmberTertiaryDark,
  onTertiary = AmberOnTertiaryDark,
  background = OledBackground,
  surface = OledSurfaceDark,
  surfaceVariant = OledSurfaceVariantDark,
  onBackground = OledOnBackground,
  onSurface = OledOnSurface,
  onSurfaceVariant = OledOnSurfaceVariant
)

private val LightColorScheme = lightColorScheme(
  primary = EmeraldPrimaryLight,
  onPrimary = EmeraldOnPrimaryLight,
  primaryContainer = EmeraldPrimaryContainerLight,
  onPrimaryContainer = EmeraldOnPrimaryContainerLight,
  secondary = GoldSecondaryLight,
  onSecondary = GoldOnSecondaryLight,
  secondaryContainer = GoldSecondaryContainerLight,
  onSecondaryContainer = GoldOnSecondaryContainerLight,
  tertiary = AmberTertiaryLight,
  onTertiary = AmberOnTertiaryLight,
  background = LightBackground,
  surface = LightSurface,
  surfaceVariant = LightSurfaceVariant,
  onBackground = LightOnBackground,
  onSurface = LightOnSurface,
  onSurfaceVariant = LightOnSurfaceVariant
)

enum class AppThemeMode(val titleAr: String, val subtitleAr: String) {
    SYSTEM("تلقائي (حسب نظام الهاتف)", "يتغير تلقائياً مع وضع هاتفك"),
    LIGHT("نهاري (فاتح)", "ألوان فاتحة ومريحة للقراءة في النهار"),
    DARK("ليلي (داكن)", "ألوان داكنة مريحة للعين وموفرة للبطارية")
}

val LocalThemeIsDark = compositionLocalOf { false }
val LocalAppThemeMode = compositionLocalOf { AppThemeMode.SYSTEM }
val LocalAppThemePreset = compositionLocalOf { AppThemePreset.MIDNIGHT_NAVY }

fun buildCustomColorScheme(
    primaryColor: Color,
    accentColor: Color,
    bgMode: CustomBackgroundMode,
    isDark: Boolean = true
): androidx.compose.material3.ColorScheme {
    val isLightBg = bgMode == CustomBackgroundMode.LIGHT_IVORY || !isDark

    return if (isLightBg) {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = primaryColor.copy(alpha = 0.15f),
            onPrimaryContainer = primaryColor,
            secondary = accentColor,
            onSecondary = Color(0xFF141F1A),
            secondaryContainer = accentColor.copy(alpha = 0.18f),
            onSecondaryContainer = Color(0xFF241A00),
            tertiary = primaryColor,
            onTertiary = Color.White,
            background = Color(0xFFF9FBF9),
            surface = Color.White,
            surfaceVariant = Color(0xFFE5EDE7),
            onBackground = Color(0xFF141F1A),
            onSurface = Color(0xFF141F1A),
            onSurfaceVariant = Color(0xFF404E46),
            outline = primaryColor.copy(alpha = 0.35f)
        )
    } else {
        val bg = Color(bgMode.colorLong)
        val surface = Color(bgMode.surfaceLong)
        val surfaceVariant = Color(bgMode.surfaceLong).copy(alpha = 0.85f)

        darkColorScheme(
            primary = accentColor,
            onPrimary = if (isLightColor(accentColor)) Color(0xFF121212) else Color.White,
            primaryContainer = primaryColor,
            onPrimaryContainer = Color.White,
            secondary = accentColor,
            onSecondary = if (isLightColor(accentColor)) Color(0xFF121212) else Color.White,
            secondaryContainer = primaryColor.copy(alpha = 0.25f),
            onSecondaryContainer = Color.White,
            tertiary = primaryColor.copy(alpha = 0.85f),
            onTertiary = Color.White,
            background = bg,
            surface = surface,
            surfaceVariant = surfaceVariant,
            onBackground = Color(0xFFF1F5F9),
            onSurface = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = accentColor.copy(alpha = 0.35f)
        )
    }
}

fun isLightColor(color: Color): Boolean {
    val lum = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
    return lum > 0.55f
}

@Composable
fun RafiqTheme(
  themeMode: AppThemeMode = AppThemeMode.SYSTEM,
  themePreset: AppThemePreset = AppThemePreset.MIDNIGHT_NAVY,
  customPrimaryColor: Color = Color(0xFF0F603E),
  customAccentColor: Color = Color(0xFFF5C757),
  customBgMode: CustomBackgroundMode = CustomBackgroundMode.MIDNIGHT_NAVY,
  darkTheme: Boolean = when (themeMode) {
    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
  },
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val context = LocalContext.current
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    darkTheme -> when (themePreset) {
      AppThemePreset.MIDNIGHT_NAVY -> MidnightNavyColorScheme
      AppThemePreset.EMERALD -> EmeraldColorScheme
      AppThemePreset.WARM_SAND -> SandColorScheme
      AppThemePreset.OLED_BLACK -> OledColorScheme
      AppThemePreset.CUSTOM -> buildCustomColorScheme(customPrimaryColor, customAccentColor, customBgMode, isDark = true)
    }
    else -> when (themePreset) {
      AppThemePreset.CUSTOM -> buildCustomColorScheme(customPrimaryColor, customAccentColor, customBgMode, isDark = false)
      else -> LightColorScheme
    }
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography
  ) {
    CompositionLocalProvider(
      LocalLayoutDirection provides LayoutDirection.Rtl,
      LocalThemeIsDark provides darkTheme,
      LocalAppThemeMode provides themeMode,
      LocalAppThemePreset provides themePreset
    ) {
      content()
    }
  }
}
