package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Non-exported BroadcastReceiver compliant with OWASP M1 (Improper Platform Usage).
 * Only internal explicit intents can trigger this receiver.
 */
class PrayerNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return

        when (intent.action) {
            SmartNotificationManager.ACTION_PRAYER,
            "com.example.ACTION_PRAYER_NOTIFICATION" -> {
                val prayerName = intent.getStringExtra("PRAYER_NAME") ?: "الصلاة"
                val prayerKey = intent.getStringExtra("PRAYER_KEY") ?: ""
                val prayerTime = intent.getStringExtra("PRAYER_TIME") ?: ""

                // 1. Send High-Priority Prayer Notification with Stop Action
                SmartNotificationManager.sendPrayerNotification(
                    context = context,
                    prayerName = prayerName
                )

                // 2. Play Selected Azan Audio with WakeLock (never for sunrise)
                if (!prayerName.contains("شروق")) {
                    val selectedSound = com.example.service.AzanAudioPlayer.getSelectedAzanSound(context)
                    com.example.service.AzanAudioPlayer.playAzan(
                        context = context.applicationContext,
                        sound = selectedSound
                    )
                }

                // 3. Reschedule tomorrow's alarm for this prayer so it rings daily
                if (prayerTime.isNotBlank()) {
                    SmartNotificationManager.rescheduleSinglePrayerTomorrow(
                        context = context,
                        prayerName = prayerName,
                        prayerKey = prayerKey,
                        timeString = prayerTime
                    )
                }
            }
            SmartNotificationManager.ACTION_STOP_AZAN,
            "com.example.ACTION_STOP_AZAN" -> {
                com.example.service.AzanAudioPlayer.stopAzan()
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
                manager?.cancel(SmartNotificationManager.PRAYER_NOTIFICATION_ID)
            }
            SmartNotificationManager.ACTION_ADHKAR,
            "com.example.ACTION_ADHKAR_NOTIFICATION" -> {
                val isMorning = intent.getBooleanExtra("IS_MORNING", true)
                val title = if (isMorning) "أذكار الصباح المباركة" else "أذكار المساء وحفظ النفس"
                val body = if (isMorning) {
                    "أصبحنا وأصبح الملك لله.. ابدأ يومك بذكر الله وتلاوة أذكار الصباح"
                } else {
                    "أمسينا وأمسى الملك لله.. حصن نفسك وأهلك بأذكار المساء المباركة"
                }
                SmartNotificationManager.sendTestNotification(
                    context = context,
                    title = title,
                    body = body,
                    isPrayer = false
                )
            }
        }
    }
}
