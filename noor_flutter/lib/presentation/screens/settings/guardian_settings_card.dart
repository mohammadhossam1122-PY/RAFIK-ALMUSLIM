import 'package:flutter/material.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/services/guardian_service.dart';
import '../../../core/services/background_prayer_service.dart';

class GuardianSettingsCard extends StatefulWidget {
  const GuardianSettingsCard({super.key});

  @override
  State<GuardianSettingsCard> createState() => _GuardianSettingsCardState();
}

class _GuardianSettingsCardState extends State<GuardianSettingsCard> {
  bool _isGuardianActive = true;
  bool _autoErase = true;
  bool _closeSites = true;
  bool _vibration = true;
  bool _notifications = true;

  final TextEditingController _testInputController = TextEditingController();
  final GuardianService _guardian = GuardianService();
  final List<String> _customWords = [];
  final TextEditingController _customWordController = TextEditingController();

  @override
  void initState() {
    super.initState();
    _guardian.init();
  }

  void _testWord() {
    final text = _testInputController.text.trim();
    if (text.isEmpty) return;

    final matched = _guardian.getMatch(text);
    if (matched != null || _customWords.contains(text.toLowerCase())) {
      _showReminderDialog(matched ?? text);
      _testInputController.clear();
    } else {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('✅ النص نظيف وسليم (لا يحتوي على محظورات)', textAlign: TextAlign.center),
          backgroundColor: Colors.green,
          duration: Duration(seconds: 2),
        ),
      );
    }
  }

  void _showReminderDialog(String word) {
    showDialog(
      context: context,
      builder: (context) {
        return AlertDialog(
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(20),
            side: const BorderStroke(1.5, AppTheme.gold),
          ),
          backgroundColor: Theme.of(context).cardTheme.color,
          title: const Column(
            children: [
              Icon(Icons.shield, color: AppTheme.gold, size: 48),
              SizedBox(height: 8),
              Text(
                'تنبيه الحارس الذكي',
                style: TextStyle(fontWeight: FontWeight.bold, fontSize: 18, color: AppTheme.gold),
                textAlign: TextAlign.center,
              ),
            ],
          ),
          content: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                decoration: BoxDecoration(
                  color: Colors.red.withOpacity(0.15),
                  borderRadius: BorderRadius.circular(8),
                ),
                child: Text(
                  'تم رصد محتوى غير لائق: "$word"',
                  style: const TextStyle(color: Colors.red, fontWeight: FontWeight.bold, fontSize: 13),
                  textAlign: TextAlign.center,
                ),
              ),
              const SizedBox(height: 16),
              const Text(
                '﴿ إِنَّ رَبَّكَ لَبِالْمِرْصَادِ ﴾',
                style: TextStyle(
                  fontFamily: 'UthmanicHafs',
                  fontSize: 20,
                  fontWeight: FontWeight.bold,
                  color: AppTheme.gold,
                ),
                textAlign: TextAlign.center,
              ),
              const SizedBox(height: 8),
              Text(
                '«اتَّقِ اللَّهَ حَيْثُمَا كُنْتَ، وَأَتْبِعِ السَّيِّئَةَ الْحَسَنَةَ تَمْحُهَا»',
                style: TextStyle(
                  fontSize: 13,
                  color: Theme.of(context).colorScheme.onSurface.withOpacity(0.7),
                  fontStyle: FontStyle.italic,
                ),
                textAlign: TextAlign.center,
              ),
            ],
          ),
          actions: [
            Center(
              child: ElevatedButton.icon(
                style: ElevatedButton.styleFrom(
                  backgroundColor: AppTheme.gold,
                  foregroundColor: Colors.black,
                  shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                  padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 10),
                ),
                icon: const Icon(Icons.favorite, size: 18),
                label: const Text(
                  'أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ',
                  style: TextStyle(fontWeight: FontWeight.bold),
                ),
                onPressed: () => Navigator.pop(context),
              ),
            ),
          ],
        );
      },
    );
  }

  @override
  Widget build(BuildContext context) {
    return Card(
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(18),
        side: BorderStroke(1, AppTheme.gold.withOpacity(0.35)),
      ),
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            // Header
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                const Row(
                  children: [
                    Icon(Icons.security, color: AppTheme.gold),
                    SizedBox(width: 8),
                    Text(
                      'منظومة الحارس الذكي (Smart Guardian)',
                      style: TextStyle(fontWeight: FontWeight.bold, fontSize: 16),
                    ),
                  ],
                ),
                Switch(
                  value: _isGuardianActive,
                  activeColor: AppTheme.gold,
                  onChanged: (val) {
                    setState(() => _isGuardianActive = val);
                  },
                ),
              ],
            ),
            const SizedBox(height: 8),
            Text(
              'حماية إسلامية فعّالة ترصد وتمنع الشتائم والمحتوى الإباحي ومواقع القمار والمراهنات',
              style: TextStyle(fontSize: 12, color: Theme.of(context).colorScheme.onSurface.withOpacity(0.65)),
            ),
            const Divider(height: 24),

            // Controls
            SwitchListTile(
              contentPadding: EdgeInsets.zero,
              title: const Text('المسح التلقائي للألفاظ البذيئة (Auto-Erase)'),
              subtitle: const Text('تفريغ الكلمات الفاحشة ومنع كتابتها فوراً'),
              value: _autoErase && _isGuardianActive,
              activeColor: AppTheme.gold,
              onChanged: _isGuardianActive ? (val) => setState(() => _autoErase = val) : null,
            ),
            SwitchListTile(
              contentPadding: EdgeInsets.zero,
              title: const Text('حجب وإغلاق المواقع والصفحات المحظورة'),
              subtitle: const Text('منع تحميل مواقع البالغين والمراهنات كلياً'),
              value: _closeSites && _isGuardianActive,
              activeColor: AppTheme.gold,
              onChanged: _isGuardianActive ? (val) => setState(() => _closeSites = val) : null,
            ),
            SwitchListTile(
              contentPadding: EdgeInsets.zero,
              title: const Text('التنبيه بالاهتزاز والشاشة العائمة'),
              subtitle: const Text('إظهار نافذة الاستغفار والتذكير القرآني'),
              value: _vibration && _isGuardianActive,
              activeColor: AppTheme.gold,
              onChanged: _isGuardianActive ? (val) => setState(() => _vibration = val) : null,
            ),
            const Divider(height: 24),

            // Test Guardian Input
            const Text(
              'تجربة واختبار الحارس الذكي:',
              style: TextStyle(fontWeight: FontWeight.bold, fontSize: 14),
            ),
            const SizedBox(height: 8),
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _testInputController,
                    textDirection: TextDirection.rtl,
                    decoration: InputDecoration(
                      hintText: 'اكتب كلمة أو رابطاً لاختبار الحظر...',
                      contentPadding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
                      border: OutlineInputBorder(borderRadius: BorderRadius.circular(10)),
                    ),
                  ),
                ),
                const SizedBox(width: 8),
                ElevatedButton(
                  style: ElevatedButton.styleFrom(
                    backgroundColor: AppTheme.gold,
                    foregroundColor: Colors.black,
                    shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
                  ),
                  onPressed: _testWord,
                  child: const Text('فحص', style: TextStyle(fontWeight: FontWeight.bold)),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}
