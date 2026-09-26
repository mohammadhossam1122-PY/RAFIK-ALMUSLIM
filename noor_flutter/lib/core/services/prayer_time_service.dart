import 'dart:async';
import 'package:adhan/adhan.dart';
import 'package:flutter/foundation.dart';
import 'package:intl/intl.dart';

class PrayerDisplayItem {
  final String nameAr;
  final String timeFormatted;
  final DateTime dateTime;
  final bool isNext;

  const PrayerDisplayItem({
    required this.nameAr,
    required this.timeFormatted,
    required this.dateTime,
    this.isNext = false,
  });
}

class PrayerSchedule {
  final List<PrayerDisplayItem> prayers;
  final String nextPrayerName;
  final String timeRemaining;
  final double qiblaAngle;
  final String cityName;

  const PrayerSchedule({
    required this.prayers,
    required this.nextPrayerName,
    required this.timeRemaining,
    required this.qiblaAngle,
    required this.cityName,
  });
}

class PrayerTimeService {
  static PrayerSchedule calculate({
    double latitude = 24.7136, // Default: Riyadh
    double longitude = 46.6753,
    String cityName = 'الرياض، المملكة العربية السعودية',
  }) {
    final coordinates = Coordinates(latitude, longitude);
    final params = CalculationMethod.umm_al_qura.getParameters();
    params.madhab = Madhab.shafi;

    final date = DateComponents.from(DateTime.now());
    final prayerTimes = PrayerTimes(coordinates, date, params);
    final qibla = Qibla(coordinates);

    final now = DateTime.now();
    final formatter = DateFormat('hh:mm a', 'ar');

    final next = prayerTimes.nextPrayer();
    final nextTime = prayerTimes.timeForPrayer(next) ?? now;
    final diff = nextTime.difference(now);

    final hours = diff.inHours.abs();
    final minutes = (diff.inMinutes.abs() % 60);
    final timeRemainingStr = '$hours س و $minutes د';

    final items = [
      PrayerDisplayItem(
        nameAr: 'الفجر',
        timeFormatted: formatter.format(prayerTimes.fajr),
        dateTime: prayerTimes.fajr,
        isNext: next == Prayer.fajr,
      ),
      PrayerDisplayItem(
        nameAr: 'الشروق',
        timeFormatted: formatter.format(prayerTimes.sunrise),
        dateTime: prayerTimes.sunrise,
        isNext: next == Prayer.sunrise,
      ),
      PrayerDisplayItem(
        nameAr: 'الظهر',
        timeFormatted: formatter.format(prayerTimes.dhuhr),
        dateTime: prayerTimes.dhuhr,
        isNext: next == Prayer.dhuhr,
      ),
      PrayerDisplayItem(
        nameAr: 'العصر',
        timeFormatted: formatter.format(prayerTimes.asr),
        dateTime: prayerTimes.asr,
        isNext: next == Prayer.asr,
      ),
      PrayerDisplayItem(
        nameAr: 'المغرب',
        timeFormatted: formatter.format(prayerTimes.maghrib),
        dateTime: prayerTimes.maghrib,
        isNext: next == Prayer.maghrib,
      ),
      PrayerDisplayItem(
        nameAr: 'العشاء',
        timeFormatted: formatter.format(prayerTimes.isha),
        dateTime: prayerTimes.isha,
        isNext: next == Prayer.isha,
      ),
    ];

    String nextNameAr = 'الفجر';
    switch (next) {
      case Prayer.fajr:
        nextNameAr = 'الفجر';
        break;
      case Prayer.sunrise:
        nextNameAr = 'الشروق';
        break;
      case Prayer.dhuhr:
        nextNameAr = 'الظهر';
        break;
      case Prayer.asr:
        nextNameAr = 'العصر';
        break;
      case Prayer.maghrib:
        nextNameAr = 'المغرب';
        break;
      case Prayer.isha:
        nextNameAr = 'العشاء';
        break;
      default:
        nextNameAr = 'الفجر القادم';
    }

    return PrayerSchedule(
      prayers: items,
      nextPrayerName: nextNameAr,
      timeRemaining: timeRemainingStr,
      qiblaAngle: qibla.direction,
      cityName: cityName,
    );
  }
}
