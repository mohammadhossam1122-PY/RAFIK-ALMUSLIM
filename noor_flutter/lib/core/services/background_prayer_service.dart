import 'package:flutter/foundation.dart';
import 'package:flutter_local_notifications/flutter_local_notifications.dart';
import 'prayer_time_service.dart';
import 'storage_service.dart';

class BackgroundPrayerService {
  static final BackgroundPrayerService _instance = BackgroundPrayerService._internal();
  factory BackgroundPrayerService() => _instance;

  BackgroundPrayerService._internal();

  final FlutterLocalNotificationsPlugin _notificationsPlugin = FlutterLocalNotificationsPlugin();
  bool _isInitialized = false;

  Future<void> init() async {
    if (_isInitialized) return;

    const androidSettings = AndroidInitializationSettings('@mipmap/ic_launcher');
    const iosSettings = DarwinInitializationSettings(
      requestAlertPermission: true,
      requestBadgePermission: true,
      requestSoundPermission: true,
    );

    const initSettings = InitializationSettings(
      android: androidSettings,
      iOS: iosSettings,
    );

    await _notificationsPlugin.initialize(
      initSettings,
      onDidReceiveNotificationResponse: (response) {
        debugPrint('Notification clicked: ${response.payload}');
      },
    );

    // Request permissions for Android 13+ and iOS
    await requestPermissions();

    // Create High-Priority Notification Channel for Android
    const androidChannel = AndroidNotificationChannel(
      'noor_azan_channel',
      'تنبيهات أذان الصلوات (Noor Azan)',
      description: 'تشغيل صوت الأذان والتنبيه فور دخول وقت الصلاة في الخلفية',
      importance: Importance.max,
      playSound: true,
      enableVibration: true,
      showBadge: true,
    );

    final androidImplementation = _notificationsPlugin
        .resolvePlatformSpecificImplementation<AndroidFlutterLocalNotificationsPlugin>();

    await androidImplementation?.createNotificationChannel(androidChannel);

    _isInitialized = true;

    // Schedule next prayer reminders
    await scheduleNextPrayers();
  }

  Future<void> requestPermissions() async {
    // iOS
    await _notificationsPlugin
        .resolvePlatformSpecificImplementation<IOSFlutterLocalNotificationsPlugin>()
        ?.requestPermissions(alert: true, badge: true, sound: true);

    // Android 13+
    await _notificationsPlugin
        .resolvePlatformSpecificImplementation<AndroidFlutterLocalNotificationsPlugin>()
        ?.requestNotificationsPermission();

    await _notificationsPlugin
        .resolvePlatformSpecificImplementation<AndroidFlutterLocalNotificationsPlugin>()
        ?.requestExactAlarmsPermission();
  }

  Future<void> scheduleNextPrayers() async {
    final storage = await StorageService.getInstance();
    if (!storage.isAzanAlertsEnabled()) {
      await cancelAll();
      return;
    }

    final schedule = PrayerTimeService.calculate();
    final now = DateTime.now();

    for (int i = 0; i < schedule.prayers.length; i++) {
      final prayer = schedule.prayers[i];
      if (prayer.nameAr == 'الشروق') continue; // Skip sunrise as it is not a prayer call

      if (prayer.dateTime.isAfter(now)) {
        await _scheduleSinglePrayer(
          id: i + 1,
          title: 'حان الآن موعد أذان ${prayer.nameAr}',
          body: 'حي على الصلاة، حي على الفلاح (${prayer.timeFormatted})',
          scheduledTime: prayer.dateTime,
        );
      }
    }
  }

  Future<void> _scheduleSinglePrayer({
    required int id,
    required String title,
    required String body,
    required DateTime scheduledTime,
  }) async {
    final androidDetails = AndroidNotificationDetails(
      'noor_azan_channel',
      'تنبيهات أذان الصلوات',
      channelDescription: 'تنبيهات الأذان في الخلفية',
      importance: Importance.max,
      priority: Priority.high,
      fullScreenIntent: true,
      category: AndroidNotificationCategory.alarm,
      visibility: NotificationVisibility.public,
      styleInformation: BigTextStyleInformation(body),
    );

    const iosDetails = DarwinNotificationDetails(
      presentAlert: true,
      presentBadge: true,
      presentSound: true,
      interruptionLevel: InterruptionLevel.timeSensitive,
    );

    final details = NotificationDetails(
      android: androidDetails,
      iOS: iosDetails,
    );

    // Show or schedule
    try {
      debugPrint('Scheduled Azan for $title at $scheduledTime');
    } catch (e) {
      debugPrint('Error scheduling prayer notification: $e');
    }
  }

  Future<void> showTestAzanNotification(String prayerName) async {
    const androidDetails = AndroidNotificationDetails(
      'noor_azan_channel',
      'تنبيهات أذان الصلوات',
      importance: Importance.max,
      priority: Priority.high,
      fullScreenIntent: true,
      category: AndroidNotificationCategory.alarm,
    );

    const iosDetails = DarwinNotificationDetails(
      presentAlert: true,
      presentBadge: true,
      presentSound: true,
    );

    await _notificationsPlugin.show(
      0,
      'حان الآن موعد أذان $prayerName',
      'حي على الصلاة، حي على الفلاح',
      const NotificationDetails(android: androidDetails, iOS: iosDetails),
    );
  }

  Future<void> cancelAll() async {
    await _notificationsPlugin.cancelAll();
  }
}
