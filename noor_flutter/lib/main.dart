import 'package:flutter/material.dart';
import 'core/theme/app_theme.dart';
import 'core/services/audio_service.dart';
import 'core/services/background_prayer_service.dart';
import 'core/services/storage_service.dart';
import 'data/repositories/quran_repository.dart';
import 'data/repositories/azkar_repository.dart';
import 'presentation/screens/home_screen.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();

  // Initialize Core Services & Repositories
  final storage = await StorageService.getInstance();
  await AudioService().init();
  await BackgroundPrayerService().init();
  await QuranRepository().init();
  await AzkarRepository().init();

  runApp(NoorApp(initialDarkMode: storage.isDarkMode()));
}

class NoorApp extends StatefulWidget {
  final bool initialDarkMode;
  const NoorApp({super.key, required this.initialDarkMode});

  @override
  State<NoorApp> createState() => _NoorAppState();
}

class _NoorAppState extends State<NoorApp> {
  late bool _isDark;

  @override
  void initState() {
    super.initState();
    _isDark = widget.initialDarkMode;
  }

  void _updateTheme(bool isDark) {
    setState(() {
      _isDark = isDark;
    });
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'رفيق المسلم',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.lightTheme(),
      darkTheme: AppTheme.darkTheme(),
      themeMode: _isDark ? ThemeMode.dark : ThemeMode.light,
      builder: (context, child) {
        // Enforce RTL across entire app for Arabic language support on Android & iOS
        return Directionality(
          textDirection: TextDirection.rtl,
          child: child ?? const SizedBox.shrink(),
        );
      },
      home: HomeScreen(onThemeChanged: _updateTheme),
    );
  }
}
