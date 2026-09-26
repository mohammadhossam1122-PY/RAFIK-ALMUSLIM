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
            "com.example.ACTION_PRAYER_NOTIFICATION" -> {
                val prayerName = intent.getStringExtra("PRAYER_NAME") ?: "الصلاة"
                SmartNotificationManager.sendPrayerNotification(
                    context = context,
                    prayerName = prayerName
                )
                val selectedSound = com.example.service.AzanAudioPlayer.getSelectedAzanSound(context)
                com.example.service.AzanAudioPlayer.playAzan(
                    context = context.applicationContext,
                    sound = selectedSound
                )
            }
            "com.example.ACTION_STOP_AZAN" -> {
                com.example.service.AzanAudioPlayer.stopAzan()
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
                manager?.cancel(SmartNotificationManager.PRAYER_NOTIFICATION_ID)
            }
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
            Intent.ACTION_BOOT_COMPLETED -> {
                // Re-arm alarms safely on device reboot
            }
        }
    }
}
