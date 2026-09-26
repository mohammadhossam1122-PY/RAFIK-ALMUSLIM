import 'package:flutter/material.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/services/storage_service.dart';
import '../../../data/models/muezzin_model.dart';
import 'muezzin_selector_dialog.dart';
import 'guardian_settings_card.dart';

class SettingsScreen extends StatefulWidget {
  final ValueChanged<bool>? onThemeChanged;
  const SettingsScreen({super.key, this.onThemeChanged});

  @override
  State<SettingsScreen> createState() => _SettingsScreenState();
}

class _SettingsScreenState extends State<SettingsScreen> {
  bool _isDark = true;
  bool _useBoldFont = false;
  bool _azanAlerts = true;
  String _selectedMuezzinId = 'makkah';
  int _khatmaPage = 1;

  @override
  void initState() {
    super.initState();
    _loadData();
  }

  Future<void> _loadData() async {
    final storage = await StorageService.getInstance();
    setState(() {
      _isDark = storage.isDarkMode();
      _useBoldFont = storage.useBoldFont();
      _azanAlerts = storage.isAzanAlertsEnabled();
      _selectedMuezzinId = storage.getSelectedMuezzinId();
      _khatmaPage = storage.getKhatmaCurrentPage();
    });
  }

  Muezzin get _currentMuezzin {
    return Muezzin.availableMuezzins.firstWhere(
      (m) => m.id == _selectedMuezzinId,
      orElse: () => Muezzin.availableMuezzins.first,
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('الإعدادات', style: TextStyle(fontWeight: FontWeight.bold)),
      ),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          // Section 1: Azan & Notification System
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Row(
                    children: [
                      Icon(Icons.notifications_active, color: AppTheme.gold),
                      SizedBox(width: 8),
                      Text(
                        'نظام التنبيهات والأذان',
                        style: TextStyle(fontWeight: FontWeight.bold, fontSize: 16),
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  SwitchListTile(
                    contentPadding: EdgeInsets.zero,
                    title: const Text('تفعيل تنبيهات الأذان'),
                    subtitle: const Text('تشغيل صوت الأذان كاملاً عند دخول وقت كل صلاة'),
                    value: _azanAlerts,
                    activeColor: AppTheme.gold,
                    onChanged: (val) async {
                      setState(() => _azanAlerts = val);
                      final storage = await StorageService.getInstance();
                      await storage.setAzanAlertsEnabled(val);
                    },
                  ),
                  const Divider(),
                  const SizedBox(height: 8),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          const Text(
                            'المؤذن المعتمد حالياً:',
                            style: TextStyle(fontSize: 12, color: Colors.grey),
                          ),
                          const SizedBox(height: 2),
                          Text(
                            _currentMuezzin.name,
                            style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 15),
                          ),
                          Text(
                            _currentMuezzin.location,
                            style: TextStyle(
                              fontSize: 12,
                              color: Theme.of(context).colorScheme.onSurface.withOpacity(0.6),
                            ),
                          ),
                        ],
                      ),
                      ElevatedButton.icon(
                        style: ElevatedButton.styleFrom(
                          backgroundColor: AppTheme.gold,
                          foregroundColor: Colors.black,
                          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
                        ),
                        icon: const Icon(Icons.record_voice_over, size: 18),
                        label: const Text('اختيار المؤذن', style: TextStyle(fontWeight: FontWeight.bold)),
                        onPressed: () {
                          MuezzinSelectorDialog.show(
                            context,
                            currentMuezzinId: _selectedMuezzinId,
                            onSelected: (newId) {
                              setState(() => _selectedMuezzinId = newId);
                            },
                          );
                        },
                      ),
                    ],
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 16),

          // Section 2: Smart Guardian System (الحارس الذكي)
          const GuardianSettingsCard(),
          const SizedBox(height: 16),

          // Section 3: App Theme & Mushaf Typography
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Row(
                    children: [
                      Icon(Icons.palette, color: AppTheme.gold),
                      SizedBox(width: 8),
                      Text(
                        'المظهر وخط المصحف',
                        style: TextStyle(fontWeight: FontWeight.bold, fontSize: 16),
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  SwitchListTile(
                    contentPadding: EdgeInsets.zero,
                    title: const Text('الوضع الداكن الفاخر (AMOLED Black)'),
                    subtitle: const Text('خلفية سوداء نقية لراحة العين وحفظ البطارية'),
                    value: _isDark,
                    activeColor: AppTheme.gold,
                    onChanged: (val) async {
                      setState(() => _isDark = val);
                      final storage = await StorageService.getInstance();
                      await storage.setDarkMode(val);
                      widget.onThemeChanged?.call(val);
                    },
                  ),
                  const Divider(),
                  SwitchListTile(
                    contentPadding: EdgeInsets.zero,
                    title: const Text('خط الرسم العثماني العريض (Bold)'),
                    subtitle: const Text('زيادة وضوح وسماكة كلمات المصحف الشريف'),
                    value: _useBoldFont,
                    activeColor: AppTheme.gold,
                    onChanged: (val) async {
                      setState(() => _useBoldFont = val);
                      final storage = await StorageService.getInstance();
                      await storage.setUseBoldFont(val);
                    },
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 16),

          // Section 3: Khatma Tracker
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Row(
                    children: [
                      Icon(Icons.auto_stories, color: AppTheme.gold),
                      SizedBox(width: 8),
                      Text(
                        'متابعة الختمة القرآنية',
                        style: TextStyle(fontWeight: FontWeight.bold, fontSize: 16),
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Text('الصفحة الحالية: $_khatmaPage من 604'),
                      Text(
                        '${((_khatmaPage / 604) * 100).toStringAsFixed(1)}%',
                        style: const TextStyle(fontWeight: FontWeight.bold, color: AppTheme.gold),
                      ),
                    ],
                  ),
                  const SizedBox(height: 8),
                  LinearProgressIndicator(
                    value: _khatmaPage / 604.0,
                    backgroundColor: AppTheme.gold.withOpacity(0.2),
                    color: AppTheme.gold,
                    minHeight: 8,
                    borderRadius: BorderRadius.circular(4),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 16),

          // Section 4: App Info
          Center(
            child: Column(
              children: [
                const Text(
                  'رفيق المسلم (Noor)',
                  style: TextStyle(fontWeight: FontWeight.bold, fontSize: 14, color: AppTheme.gold),
                ),
                const SizedBox(height: 4),
                Text(
                  'نسخة موحدة لـ Android و iOS عبر Flutter',
                  style: TextStyle(fontSize: 12, color: Theme.of(context).colorScheme.onSurface.withOpacity(0.5)),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
