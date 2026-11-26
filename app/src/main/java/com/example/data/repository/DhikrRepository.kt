package com.example.data.repository

import android.content.Context
import com.example.data.DefaultAdhkar
import com.example.data.local.DhikrDao
import com.example.data.model.DhikrEntity
import com.example.data.model.PrayerSettingsEntity
import com.example.security.SecurityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class DhikrRepository(
    private val dao: DhikrDao,
    private val context: Context? = null
) {

    val allAdhkar: Flow<List<DhikrEntity>> = dao.getAllAdhkar()
    val settingsFlow: Flow<PrayerSettingsEntity?> = dao.getSettingsFlow()

    fun getAdhkarByCategory(category: String): Flow<List<DhikrEntity>> {
        return dao.getAdhkarByCategory(category)
    }

    /**
     * Completely clear old data and seed the full authentic 132 chapters of Hisn al-Muslim.
     */
    suspend fun renewAllAdhkarFromBook() = withContext(Dispatchers.IO) {
        val fullList = if (context != null) {
            DefaultAdhkar.loadAllAdhkar(context)
        } else {
            DefaultAdhkar.getInitialAdhkar()
        }
        dao.deleteAllAdhkar()
        dao.insertAll(fullList)
        val currentSettings = dao.getSettings()
        if (currentSettings == null) {
            dao.insertOrUpdateSettings(PrayerSettingsEntity())
        }
    }

    suspend fun checkAndSeedDefaults() = withContext(Dispatchers.IO) {
        val count = dao.getAdhkarCount()
        // If empty or less than 200 items (old dataset had fewer), renew with the complete Hisn al-Muslim book
        if (count < 200) {
            renewAllAdhkarFromBook()
        }
        val currentSettings = dao.getSettings()
        if (currentSettings == null) {
            dao.insertOrUpdateSettings(PrayerSettingsEntity())
        }
    }

    suspend fun incrementDhikrCount(id: Int, current: Int, target: Int) = withContext(Dispatchers.IO) {
        val newCount = current + 1
        val isCompleted = newCount >= target
        dao.updateDhikrProgress(id, newCount, isCompleted)
    }

    suspend fun resetDhikr(id: Int) = withContext(Dispatchers.IO) {
        dao.updateDhikrProgress(id, 0, false)
    }

    suspend fun resetCategory(category: String) = withContext(Dispatchers.IO) {
        dao.resetCategoryProgress(category)
    }

    suspend fun resetAll() = withContext(Dispatchers.IO) {
        dao.resetAllProgress()
    }

    suspend fun toggleFavorite(id: Int, currentFavorite: Boolean) = withContext(Dispatchers.IO) {
        dao.updateFavorite(id, !currentFavorite)
    }

    suspend fun addNewDhikr(
        category: String,
        arabicText: String,
        virtue: String,
        targetCount: Int
    ) = withContext(Dispatchers.IO) {
        // Sanitize input to prevent XSS / malicious injection
        val safeText = SecurityManager.sanitizeInput(arabicText)
        val safeVirtue = SecurityManager.sanitizeInput(virtue)
        val count = targetCount.coerceIn(1, 1000)

        val entity = DhikrEntity(
            category = category,
            arabicText = safeText,
            virtue = safeVirtue,
            targetCount = count,
            currentCount = 0,
            isCompleted = false
        )
        dao.insertDhikr(entity)
    }

    suspend fun deleteDhikr(id: Int) = withContext(Dispatchers.IO) {
        dao.deleteDhikrById(id)
    }

    suspend fun updateSettings(settings: PrayerSettingsEntity) = withContext(Dispatchers.IO) {
        dao.insertOrUpdateSettings(settings)
    }

    suspend fun updateHijriAdjustment(adjustment: Int) = withContext(Dispatchers.IO) {
        val safeAdjustment = adjustment.coerceIn(-3, 3)
        dao.updateHijriAdjustment(safeAdjustment)
    }

    suspend fun updateCalculationMethod(method: String) = withContext(Dispatchers.IO) {
        dao.updateCalculationMethod(method)
    }

    suspend fun updateLocation(cityName: String, lat: Double, lng: Double) = withContext(Dispatchers.IO) {
        dao.updateLocation(cityName, lat, lng)
    }

    suspend fun updatePrayerConfiguration(
        cityName: String,
        latitude: Double,
        longitude: Double,
        calculationMethod: String,
        hijriAdjustment: Int
    ) = withContext(Dispatchers.IO) {
        dao.updatePrayerConfiguration(
            cityName = cityName,
            latitude = latitude,
            longitude = longitude,
            calculationMethod = calculationMethod,
            hijriAdjustment = hijriAdjustment
        )
    }
}
