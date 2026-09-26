import 'package:shared_preferences/shared_preferences.dart';

class StorageService {
  static StorageService? _instance;
  static SharedPreferences? _prefs;

  StorageService._();

  static Future<StorageService> getInstance() async {
    _instance ??= StorageService._();
    _prefs ??= await SharedPreferences.getInstance();
    return _instance!;
  }

  // Muezzin
  String getSelectedMuezzinId() {
    return _prefs?.getString('selected_muezzin_id') ?? 'makkah';
  }

  Future<void> setSelectedMuezzinId(String id) async {
    await _prefs?.setString('selected_muezzin_id', id);
  }

  // Theme
  bool isDarkMode() {
    return _prefs?.getBool('is_dark_mode') ?? true;
  }

  Future<void> setDarkMode(bool value) async {
    await _prefs?.setBool('is_dark_mode', value);
  }

  // Font
  bool useBoldFont() {
    return _prefs?.getBool('use_bold_font') ?? false;
  }

  Future<void> setUseBoldFont(bool value) async {
    await _prefs?.setBool('use_bold_font', value);
  }

  // Quran Page & Khatma
  int getLastReadPage() {
    return _prefs?.getInt('last_read_page') ?? 1;
  }

  Future<void> setLastReadPage(int page) async {
    await _prefs?.setInt('last_read_page', page);
  }

  int getKhatmaCurrentPage() {
    return _prefs?.getInt('khatma_current_page') ?? 1;
  }

  Future<void> setKhatmaCurrentPage(int page) async {
    await _prefs?.setInt('khatma_current_page', page);
  }

  // Azan Notifications
  bool isAzanAlertsEnabled() {
    return _prefs?.getBool('azan_alerts_enabled') ?? true;
  }

  Future<void> setAzanAlertsEnabled(bool value) async {
    await _prefs?.setBool('azan_alerts_enabled', value);
  }
}
