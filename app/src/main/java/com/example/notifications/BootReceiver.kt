package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.RafiqApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * System-level broadcast receiver for device reboot and timezone changes.
 * Protected by android.permission.RECEIVE_BOOT_COMPLETED in the manifest.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return

        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.intent.action.TIME_SET" -> {
                val pendingResult = goAsync()
                val app = context.applicationContext as? RafiqApplication
                if (app == null) {
                    pendingResult.finish()
                    return
                }
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val settings = app.repository.settingsFlow.filterNotNull().first()
                        SmartNotificationManager.rescheduleFromSettings(context, settings)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
