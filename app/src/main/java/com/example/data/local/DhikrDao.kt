package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.DhikrEntity
import com.example.data.model.PrayerSettingsEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object with 100% parameterized queries.
 * Safe from SQL Injection vulnerabilities.
 */
@Dao
interface DhikrDao {

    @Query("SELECT * FROM adhkar WHERE category = :category ORDER BY orderIndex ASC, id ASC")
    fun getAdhkarByCategory(category: String): Flow<List<DhikrEntity>>

    @Query("SELECT * FROM adhkar ORDER BY orderIndex ASC, id ASC")
    fun getAllAdhkar(): Flow<List<DhikrEntity>>

    @Query("SELECT * FROM adhkar WHERE isFavorite = 1 ORDER BY orderIndex ASC")
    fun getFavoriteAdhkar(): Flow<List<DhikrEntity>>

    @Query("SELECT * FROM adhkar WHERE id = :id LIMIT 1")
    suspend fun getDhikrById(id: Int): DhikrEntity?

    @Query("SELECT COUNT(*) FROM adhkar")
    suspend fun getAdhkarCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(adhkar: List<DhikrEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDhikr(dhikr: DhikrEntity): Long

    @Update
    suspend fun updateDhikr(dhikr: DhikrEntity)

    @Query("UPDATE adhkar SET currentCount = :count, isCompleted = :isCompleted WHERE id = :id")
    suspend fun updateDhikrProgress(id: Int, count: Int, isCompleted: Boolean)

    @Query("UPDATE adhkar SET currentCount = 0, isCompleted = 0 WHERE category = :category")
    suspend fun resetCategoryProgress(category: String)

    @Query("UPDATE adhkar SET currentCount = 0, isCompleted = 0")
    suspend fun resetAllProgress()

    @Query("UPDATE adhkar SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: Int, isFavorite: Boolean)

    @Query("DELETE FROM adhkar WHERE id = :id")
    suspend fun deleteDhikrById(id: Int)

    @Query("DELETE FROM adhkar")
    suspend fun deleteAllAdhkar()

    // Settings
    @Query("SELECT * FROM prayer_settings WHERE id = 1 LIMIT 1")
    fun getSettingsFlow(): Flow<PrayerSettingsEntity?>

    @Query("SELECT * FROM prayer_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): PrayerSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateSettings(settings: PrayerSettingsEntity)

    @androidx.room.Transaction
    suspend fun updatePrayerConfiguration(
        cityName: String,
        latitude: Double,
        longitude: Double,
        calculationMethod: String,
        hijriAdjustment: Int
    ) {
        val current = getSettings() ?: PrayerSettingsEntity()
        insertOrUpdateSettings(
            current.copy(
                cityName = cityName,
                latitude = latitude,
                longitude = longitude,
                calculationMethod = calculationMethod,
                hijriAdjustment = hijriAdjustment.coerceIn(-3, 3)
            )
        )
    }

    @Query("UPDATE prayer_settings SET hijriAdjustment = :adjustment WHERE id = 1")
    suspend fun updateHijriAdjustment(adjustment: Int)

    @Query("UPDATE prayer_settings SET calculationMethod = :method WHERE id = 1")
    suspend fun updateCalculationMethod(method: String)

    @Query("UPDATE prayer_settings SET cityName = :cityName, latitude = :lat, longitude = :lng WHERE id = 1")
    suspend fun updateLocation(cityName: String, lat: Double, lng: Double)
}
