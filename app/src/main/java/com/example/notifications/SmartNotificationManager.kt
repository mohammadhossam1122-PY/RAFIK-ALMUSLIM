package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

object SmartNotificationManager {

    const val CHANNEL_PRAYER_ID = "rafiq_prayer_notifications_channel"
    const val CHANNEL_ADHKAR_ID = "rafiq_adhkar_reminders_channel"
    const val CHANNEL_GUARDIAN_ID = "rafiq_guardian_alerts_channel"

    const val ACTION_PRAYER = "com.rafiqalmuslim.ACTION_PRAYER_NOTIFICATION"
    const val ACTION_ADHKAR = "com.rafiqalmuslim.ACTION_ADHKAR_NOTIFICATION"

    fun initNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val prayerChannel = NotificationChannel(
                CHANNEL_PRAYER_ID,
                "مواقيت الصلاة والأذان",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات دخول أوقات الصلاة والصلوات الخمس"
                enableVibration(true)
            }

            val adhkarChannel = NotificationChannel(
                CHANNEL_ADHKAR_ID,
                "أذكار الصباح والمساء",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "تذكير يومي بأذكار الصباح والمساء"
                enableVibration(true)
            }

            val guardianChannel = NotificationChannel(
                CHANNEL_GUARDIAN_ID,
                "الحارس الذكي والتنبيهات الأخلاقية",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات الحارس الذكي لحماية المحتوى ورصد الألفاظ والمواقع"
                enableVibration(true)
            }

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(prayerChannel)
            manager.createNotificationChannel(adhkarChannel)
            manager.createNotificationChannel(guardianChannel)
        }
    }

    const val ACTION_STOP_AZAN = "com.rafiqalmuslim.ACTION_STOP_AZAN"
    const val PRAYER_NOTIFICATION_ID = 1001

    /**
     * Sends a full prayer notification with an "إيقاف الأذان" action button (not shown for sunrise).
     */
    fun sendPrayerNotification(
        context: Context,
        prayerName: String
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            PRAYER_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            action = ACTION_STOP_AZAN
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            999,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isSunrise = prayerName.contains("شروق")
        val title = if (isSunrise) "حان الآن موعد شروق الشمس" else "حان الآن موعد صلاة $prayerName"
        val body = if (isSunrise) "أشرقت الشمس.. انتهى وقت صلاة الفجر، وتقبل الله طاعتكم" else "حي على الصلاة، حي على الفلاح.. أقم صلاتك يرحمك الله"

        val builder = NotificationCompat.Builder(context, CHANNEL_PRAYER_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)

        if (!isSunrise) {
            builder.addAction(android.R.drawable.ic_media_pause, "إيقاف الأذان", stopPendingIntent)
        }

        try {
            val manager = NotificationManagerCompat.from(context)
            manager.notify(PRAYER_NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
        }
    }

    /**
     * OWASP-compliant test notification with explicit PendingIntent and FLAG_IMMUTABLE.
     */
    fun sendTestNotification(
        context: Context,
        title: String,
        body: String,
        isPrayer: Boolean = true
    ) {
        val channelId = if (isPrayer) CHANNEL_PRAYER_ID else CHANNEL_ADHKAR_ID
        val notificationId = if (isPrayer) PRAYER_NOTIFICATION_ID else 1002

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        // FLAG_IMMUTABLE is strictly enforced for OWASP Mobile Top 10 (M1)
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            action = ACTION_STOP_AZAN
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            999,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (isPrayer) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        if (isPrayer) {
            builder.addAction(android.R.drawable.ic_media_pause, "إيقاف الأذان", stopPendingIntent)
            // Play Azan audio preview on test
            com.example.service.AzanAudioPlayer.playAzan(context, com.example.service.AzanSound.MAKKAH)
        }

        try {
            val manager = NotificationManagerCompat.from(context)
            manager.notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Handled when notification permission is not granted yet
        }
    }

    const val GUARDIAN_NOTIFICATION_ID = 2001

    /**
     * Sends an immediate Islamic reminder notification when Guardian detects a violation
     * but overlay permission is not granted or floating window is suppressed.
     */
    fun sendGuardianNotification(
        context: Context,
        title: String,
        body: String
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            GUARDIAN_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_GUARDIAN_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            val manager = NotificationManagerCompat.from(context)
            manager.notify(GUARDIAN_NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
        }
    }

    const val PREFS_PRAYER_ALERTS = "rafiq_prayer_alerts_prefs"

    private fun getPrayerAlertsPrefs(context: Context): android.content.SharedPreferences {
        val oldPrefs = context.getSharedPreferences("noor_prayer_alerts_prefs", Context.MODE_PRIVATE)
        val newPrefs = context.getSharedPreferences(PREFS_PRAYER_ALERTS, Context.MODE_PRIVATE)
        if (oldPrefs.all.isNotEmpty() && newPrefs.all.isEmpty()) {
            val editor = newPrefs.edit()
            oldPrefs.all.forEach { (k, v) ->
                if (v is Boolean) editor.putBoolean(k, v)
            }
            editor.apply()
        }
        return newPrefs
    }

    fun isPrayerAlertEnabled(context: Context, prayerKey: String): Boolean {
        val prefs = getPrayerAlertsPrefs(context)
        return prefs.getBoolean("alert_$prayerKey", true)
    }

    fun setPrayerAlertEnabled(context: Context, prayerKey: String, enabled: Boolean) {
        val prefs = getPrayerAlertsPrefs(context)
        prefs.edit().putBoolean("alert_$prayerKey", enabled).apply()
    }

    data class ScheduledPrayer(
        val key: String,
        val nameAr: String,
        val timeString: String,
        val requestCode: Int
    )

    fun cancelPrayerAlarm(context: Context, requestCode: Int) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, PrayerNotificationReceiver::class.java).apply {
                action = ACTION_PRAYER
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        } catch (_: Exception) {}
    }

    fun scheduleAllPrayers(
        context: Context,
        fajr: String,
        dhuhr: String,
        asr: String,
        maghrib: String,
        isha: String
    ) {
        val prayers = listOf(
            ScheduledPrayer("FAJR", "الفجر", com.example.data.model.PrayerTimesData.cleanTimeString(fajr), 1001),
            ScheduledPrayer("DHUHR", "الظهر", com.example.data.model.PrayerTimesData.cleanTimeString(dhuhr), 1002),
            ScheduledPrayer("ASR", "العصر", com.example.data.model.PrayerTimesData.cleanTimeString(asr), 1003),
            ScheduledPrayer("MAGHRIB", "المغرب", com.example.data.model.PrayerTimesData.cleanTimeString(maghrib), 1004),
            ScheduledPrayer("ISHA", "العشاء", com.example.data.model.PrayerTimesData.cleanTimeString(isha), 1005)
        )

        val now = System.currentTimeMillis()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        for (prayer in prayers) {
            if (!isPrayerAlertEnabled(context, prayer.key)) {
                cancelPrayerAlarm(context, prayer.requestCode)
                continue
            }

            val parts = prayer.timeString.split(":")
            if (parts.size < 2) continue
            val hour = parts[0].toIntOrNull() ?: continue
            val minute = parts[1].toIntOrNull() ?: continue

            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now) {
                    add(Calendar.DAY_OF_MONTH, 1)
                }
            }

            val intent = Intent(context, PrayerNotificationReceiver::class.java).apply {
                action = ACTION_PRAYER
                putExtra("PRAYER_NAME", prayer.nameAr)
                putExtra("PRAYER_KEY", prayer.key)
                putExtra("PRAYER_TIME", prayer.timeString)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                prayer.requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            cal.timeInMillis,
                            pendingIntent
                        )
                    } else {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            cal.timeInMillis,
                            pendingIntent
                        )
                    }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        cal.timeInMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        cal.timeInMillis,
                        pendingIntent
                    )
                }
                android.util.Log.d("SmartNotificationMgr", "Scheduled ${prayer.nameAr} at ${cal.time}")
            } catch (e: Exception) {
                android.util.Log.e("SmartNotificationMgr", "Error scheduling ${prayer.nameAr}: ${e.message}")
            }
        }
    }

    fun rescheduleSinglePrayerTomorrow(
        context: Context,
        prayerName: String,
        prayerKey: String,
        timeString: String
    ) {
        val parts = timeString.split(":")
        if (parts.size < 2) return
        val hour = parts[0].toIntOrNull() ?: return
        val minute = parts[1].toIntOrNull() ?: return

        val requestCode = when (prayerKey) {
            "FAJR" -> 1001
            "DHUHR" -> 1002
            "ASR" -> 1003
            "MAGHRIB" -> 1004
            "ISHA" -> 1005
            else -> 1000
        }

        if (!isPrayerAlertEnabled(context, prayerKey)) {
            cancelPrayerAlarm(context, requestCode)
            return
        }

        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            action = ACTION_PRAYER
            putExtra("PRAYER_NAME", prayerName)
            putExtra("PRAYER_KEY", prayerKey)
            putExtra("PRAYER_TIME", timeString)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
            }
        } catch (_: Exception) {}
    }

    fun rescheduleFromSavedLocation(context: Context) {
        val prefs = context.getSharedPreferences(com.example.ui.PrayerTimesViewModel.PREFS_LOCATION, Context.MODE_PRIVATE)
        val lat = prefs.getFloat(com.example.ui.PrayerTimesViewModel.KEY_LAT, 21.4225f).toDouble()
        val lng = prefs.getFloat(com.example.ui.PrayerTimesViewModel.KEY_LNG, 39.8262f).toDouble()
        val methodName = prefs.getString(com.example.ui.PrayerTimesViewModel.KEY_METHOD, com.example.service.CalculationMethod.UMM_AL_QURA.name)
        val method = try {
            com.example.service.CalculationMethod.valueOf(methodName ?: com.example.service.CalculationMethod.UMM_AL_QURA.name)
        } catch (_: Exception) {
            com.example.service.CalculationMethod.UMM_AL_QURA
        }

        val cal = Calendar.getInstance()
        val calculated = com.example.service.PrayerTimesCalculator.calculate(
            latitude = lat,
            longitude = lng,
            date = cal,
            method = method
        )
        scheduleAllPrayers(
            context = context,
            fajr = calculated.fajr,
            dhuhr = calculated.dhuhr,
            asr = calculated.asr,
            maghrib = calculated.maghrib,
            isha = calculated.isha
        )
    }

    fun scheduleAdhkarReminder(
        context: Context,
        isMorning: Boolean,
        hour: Int,
        minute: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        val intent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            action = ACTION_ADHKAR
            putExtra("IS_MORNING", isMorning)
        }

        val requestCode = if (isMorning) 2001 else 2002
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        } catch (_: SecurityException) {
            // Handled
        }
    }
}
