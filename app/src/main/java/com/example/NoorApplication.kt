package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.repository.DhikrRepository
import com.example.notifications.SmartNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NoorApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database by lazy { AppDatabase.getDatabase(this, applicationScope) }
    val repository by lazy { DhikrRepository(database.dhikrDao(), this) }

    override fun onCreate() {
        super.onCreate()
        // Initialize Notification Channels
        SmartNotificationManager.initNotificationChannels(this)

        // Initialize Content Filter Engine with Blacklist from assets
        com.example.guardian.ContentFilterEngine.init(this)

        // Seed initial adhkar data in background
        applicationScope.launch {
            repository.checkAndSeedDefaults()
        }
    }
}
