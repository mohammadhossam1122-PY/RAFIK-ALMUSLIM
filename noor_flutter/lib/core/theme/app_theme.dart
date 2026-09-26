import 'package:flutter/material.dart';

class AppTheme {
  static const Color gold = Color(0xFFD4AF37);
  static const Color darkGold = Color(0xFF9E7728);
  static const Color lightGold = Color(0xFFF5EFE0);
  static const Color goldBorder = Color(0xFFC49A45);

  // Light Mode Colors
  static const Color lightBg = Color(0xFFFCFAF3);
  static const Color lightCard = Color(0xFFFFFFFF);
  static const Color lightInk = Color(0xFF1F1A14);
  static const Color lightSecondaryText = Color(0xFF6B655B);

  // Dark Mode (AMOLED) Colors
  static const Color darkBg = Color(0xFF000000);
  static const Color darkCard = Color(0xFF141414);
  static const Color darkInk = Color(0xFFFFFFFF);
  static const Color darkSecondaryText = Color(0xFFA0A0A0);

  static ThemeData lightTheme() {
    return ThemeData(
      useMaterial3: true,
      brightness: Brightness.light,
      scaffoldBackgroundColor: lightBg,
      colorScheme: const ColorScheme.light(
        primary: gold,
        onPrimary: Colors.white,
        secondary: darkGold,
        surface: lightCard,
        onSurface: lightInk,
      ),
      appBarTheme: const AppBarTheme(
        backgroundColor: lightBg,
        foregroundColor: lightInk,
        elevation: 0,
        centerTitle: true,
      ),
      cardTheme: CardTheme(
        color: lightCard,
        elevation: 1,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(16),
          side: BorderStroke(0.8, goldBorder.withOpacity(0.3)),
        ),
      ),
    );
  }

  static ThemeData darkTheme() {
    return ThemeData(
      useMaterial3: true,
      brightness: Brightness.dark,
      scaffoldBackgroundColor: darkBg,
      colorScheme: const ColorScheme.dark(
        primary: gold,
        onPrimary: Colors.black,
        secondary: darkGold,
        surface: darkCard,
        onSurface: darkInk,
      ),
      appBarTheme: const AppBarTheme(
        backgroundColor: darkBg,
        foregroundColor: darkInk,
        elevation: 0,
        centerTitle: true,
      ),
      cardTheme: CardTheme(
        color: darkCard,
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(16),
          side: BorderStroke(0.8, goldBorder.withOpacity(0.35)),
        ),
      ),
    );
  }
}
