import 'dart:math' as math;
import 'package:flutter/material.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/services/prayer_time_service.dart';

class QiblaScreen extends StatefulWidget {
  const QiblaScreen({super.key});

  @override
  State<QiblaScreen> createState() => _QiblaScreenState();
}

class _QiblaScreenState extends State<QiblaScreen> with SingleTickerProviderStateMixin {
  double _qiblaDirection = 0.0;
  double _deviceHeading = 0.0;

  @override
  void initState() {
    super.initState();
    final schedule = PrayerTimeService.calculate();
    _qiblaDirection = schedule.qiblaAngle;
  }

  @override
  Widget build(BuildContext context) {
    // Relative angle between current heading and Qibla
    final relativeAngle = (_qiblaDirection - _deviceHeading) * (math.pi / 180.0);

    return Scaffold(
      appBar: AppBar(
        title: const Text('اتجاه القبلة الشريفة', style: TextStyle(fontWeight: FontWeight.bold)),
      ),
      body: Center(
        child: Padding(
          padding: const EdgeInsets.all(24.0),
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                decoration: BoxDecoration(
                  color: AppTheme.gold.withOpacity(0.15),
                  borderRadius: BorderRadius.circular(20),
                  border: Border.all(color: AppTheme.gold.withOpacity(0.4)),
                ),
                child: Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    const Icon(Icons.explore, color: AppTheme.gold, size: 20),
                    const SizedBox(width: 8),
                    Text(
                      'زاوية القبلة: ${_qiblaDirection.toStringAsFixed(1)}° بالنسبة للشمال',
                      style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 14),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 36),

              // Animated Compass Dial
              Stack(
                alignment: Alignment.center,
                children: [
                  // Outer Dial Ring
                  Container(
                    width: 280,
                    height: 280,
                    decoration: BoxDecoration(
                      shape: BoxShape.circle,
                      border: Border.all(color: AppTheme.gold.withOpacity(0.35), width: 3),
                      boxShadow: [
                        BoxShadow(
                          color: AppTheme.gold.withOpacity(0.1),
                          blurRadius: 20,
                          spreadRadius: 4,
                        ),
                      ],
                    ),
                    child: Stack(
                      children: [
                        const Align(
                          alignment: Alignment.topCenter,
                          child: Padding(
                            padding: EdgeInsets.all(8.0),
                            child: Text('ش (N)', style: TextStyle(fontWeight: FontWeight.bold, color: Colors.red)),
                          ),
                        ),
                        const Align(
                          alignment: Alignment.bottomCenter,
                          child: Padding(
                            padding: EdgeInsets.all(8.0),
                            child: Text('ج (S)', style: TextStyle(fontWeight: FontWeight.bold)),
                          ),
                        ),
                        const Align(
                          alignment: Alignment.centerRight,
                          child: Padding(
                            padding: EdgeInsets.all(8.0),
                            child: Text('ق (E)', style: TextStyle(fontWeight: FontWeight.bold)),
                          ),
                        ),
                        const Align(
                          alignment: Alignment.centerLeft,
                          child: Padding(
                            padding: EdgeInsets.all(8.0),
                            child: Text('غ (W)', style: TextStyle(fontWeight: FontWeight.bold)),
                          ),
                        ),
                      ],
                    ),
                  ),

                  // Rotating Qibla Pointer
                  Transform.rotate(
                    angle: relativeAngle,
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        // Kaaba Icon at top
                        Container(
                          padding: const EdgeInsets.all(6),
                          decoration: const BoxDecoration(
                            color: Colors.black,
                            shape: BoxShape.circle,
                            border: Border.fromBorderSide(BorderSide(color: AppTheme.gold, width: 2)),
                          ),
                          child: const Icon(Icons.mosque, color: AppTheme.gold, size: 28),
                        ),
                        const SizedBox(height: 4),
                        // Golden Needle
                        Container(
                          width: 4,
                          height: 90,
                          decoration: BoxDecoration(
                            color: AppTheme.gold,
                            borderRadius: BorderRadius.circular(2),
                          ),
                        ),
                        // Center Pivot Dot
                        Container(
                          width: 16,
                          height: 16,
                          decoration: const BoxDecoration(
                            color: AppTheme.gold,
                            shape: BoxShape.circle,
                          ),
                        ),
                        Container(
                          width: 4,
                          height: 50,
                          decoration: BoxDecoration(
                            color: Colors.grey.withOpacity(0.5),
                            borderRadius: BorderRadius.circular(2),
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 36),

              Text(
                'وجّه هاتفك نحو الكعبة المشرفة بمحاذاة السهم الذهبي',
                textAlign: TextAlign.center,
                style: TextStyle(
                  fontSize: 13,
                  color: Theme.of(context).colorScheme.onSurface.withOpacity(0.7),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
