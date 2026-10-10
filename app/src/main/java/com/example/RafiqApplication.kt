package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.repository.DhikrRepository
import com.example.notifications.SmartNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RafiqApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database by lazy { AppDatabase.getDatabase(this, applicationScope) }
    val repository by lazy { DhikrRepository(database.dhikrDao(), this) }

    override fun onCreate() {
        super.onCreate()
        // Initialize Notification Channels
        SmartNotificationManager.initNotificationChannels(this)

        // Schedule all 5 daily prayer alarms with AlarmManager
        try {
            SmartNotificationManager.rescheduleFromSavedLocation(this)
        } catch (_: Exception) {}

        // Asynchronously initialize content filter and pre-warm Quran datasets on background IO thread
        applicationScope.launch(Dispatchers.IO) {
            com.example.guardian.ContentFilterEngine.init(this@RafiqApplication)
            com.example.data.local.VerifiedWordDocQuranDataSource.getPageLinesSync(this@RafiqApplication, 1)
            com.example.data.local.QuranDataIndex.ensureInitialized(this@RafiqApplication)
            repository.checkAndSeedDefaults()
        }
    }
}
