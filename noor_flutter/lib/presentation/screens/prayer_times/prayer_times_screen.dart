import 'dart:async';
import 'package:flutter/material.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/services/prayer_time_service.dart';

class PrayerTimesScreen extends StatefulWidget {
  const PrayerTimesScreen({super.key});

  @override
  State<PrayerTimesScreen> createState() => _PrayerTimesScreenState();
}

class _PrayerTimesScreenState extends State<PrayerTimesScreen> {
  late PrayerSchedule _schedule;
  Timer? _timer;

  @override
  void initState() {
    super.initState();
    _refreshTimes();
    _timer = Timer.periodic(const Duration(minutes: 1), (_) => _refreshTimes());
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  void _refreshTimes() {
    setState(() {
      _schedule = PrayerTimeService.calculate();
    });
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('مواقيت الصلاة', style: TextStyle(fontWeight: FontWeight.bold)),
        actions: [
          IconButton(
            icon: const Icon(Icons.refresh, color: AppTheme.gold),
            tooltip: 'تحديث الموقع',
            onPressed: () {
              _refreshTimes();
              ScaffoldMessenger.of(context).showSnackBar(
                const SnackBar(
                  content: Text('تم تحديث مواقيت الصلاة للموقع الحالي', textAlign: TextAlign.center),
                  duration: Duration(seconds: 2),
                ),
              );
            },
          ),
        ],
      ),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          // Hero Card for Next Prayer
          Card(
            elevation: 3,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(20),
              side: const BorderStroke(1.2, AppTheme.gold),
            ),
            child: Container(
              padding: const EdgeInsets.all(20),
              decoration: BoxDecoration(
                borderRadius: BorderRadius.circular(20),
                gradient: LinearGradient(
                  colors: [
                    AppTheme.gold.withOpacity(0.18),
                    AppTheme.gold.withOpacity(0.04),
                  ],
                  begin: Alignment.topRight,
                  end: Alignment.bottomLeft,
                ),
              ),
              child: Column(
                children: [
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Row(
                        children: [
                          const Icon(Icons.location_on, color: AppTheme.gold, size: 20),
                          const SizedBox(width: 4),
                          Text(
                            _schedule.cityName,
                            style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 13),
                          ),
                        ],
                      ),
                      Container(
                        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                        decoration: BoxDecoration(
                          color: AppTheme.gold.withOpacity(0.2),
                          borderRadius: BorderRadius.circular(12),
                        ),
                        child: const Text(
                          'توقيت أم القرى',
                          style: TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: AppTheme.gold),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 20),
                  Text(
                    'الصلاة القادمة: ${_schedule.nextPrayerName}',
                    style: const TextStyle(fontSize: 22, fontWeight: FontWeight.bold),
                  ),
                  const SizedBox(height: 8),
                  Text(
                    'متبقي على الأذان: ${_schedule.timeRemaining}',
                    style: const TextStyle(fontSize: 15, color: AppTheme.gold, fontWeight: FontWeight.w600),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 20),

          // Daily Prayer Times List
          const Text(
            'صلوات اليوم',
            style: TextStyle(fontWeight: FontWeight.bold, fontSize: 16),
          ),
          const SizedBox(height: 10),
          ..._schedule.prayers.map((prayer) {
            final isNext = prayer.isNext;

            return Card(
              color: isNext ? AppTheme.gold.withOpacity(0.15) : null,
              margin: const EdgeInsets.symmetric(vertical: 4),
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(14),
                side: BorderStroke(
                  isNext ? 1.5 : 0.6,
                  isNext ? AppTheme.gold : AppTheme.goldBorder.withOpacity(0.25),
                ),
              ),
              child: ListTile(
                leading: Container(
                  width: 40,
                  height: 40,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    color: isNext ? AppTheme.gold : AppTheme.gold.withOpacity(0.1),
                  ),
                  child: Icon(
                    _getPrayerIcon(prayer.nameAr),
                    color: isNext ? Colors.black : AppTheme.gold,
                    size: 20,
                  ),
                ),
                title: Text(
                  prayer.nameAr,
                  style: TextStyle(
                    fontWeight: isNext ? FontWeight.bold : FontWeight.w600,
                    fontSize: 16,
                    color: isNext ? AppTheme.gold : null,
                  ),
                ),
                trailing: Text(
                  prayer.timeFormatted,
                  style: TextStyle(
                    fontWeight: FontWeight.bold,
                    fontSize: 16,
                    color: isNext ? AppTheme.gold : null,
                  ),
                ),
              ),
            );
          }),
        ],
      ),
    );
  }

  IconData _getPrayerIcon(String name) {
    switch (name) {
      case 'الفجر':
        return Icons.nights_stay;
      case 'الشروق':
        return Icons.wb_twilight;
      case 'الظهر':
        return Icons.wb_sunny;
      case 'العصر':
        return Icons.sunny_snowing;
      case 'المغرب':
        return Icons.bedtime;
      case 'العشاء':
        return Icons.dark_mode;
      default:
        return Icons.access_time;
    }
  }
}
