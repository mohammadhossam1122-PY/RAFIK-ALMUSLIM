package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.PrayerSettingsEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrayerSettingsPersistenceTest {

    @Test
    fun prayerConfigurationUpdatePreservesAlertPreferencesAndClampsHijriAdjustment() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val dao = database.dhikrDao()
            dao.insertOrUpdateSettings(
                PrayerSettingsEntity(
                    fajrAlert = false,
                    eveningAdhkarAlert = false,
                    hijriAdjustment = 1
                )
            )

            dao.updatePrayerConfiguration(
                cityName = "القاهرة",
                latitude = 30.0444,
                longitude = 31.2357,
                calculationMethod = "EGYPT",
                hijriAdjustment = 9
            )

            val saved = dao.getSettings()!!
            assertEquals("القاهرة", saved.cityName)
            assertEquals(30.0444, saved.latitude, 0.000001)
            assertEquals(31.2357, saved.longitude, 0.000001)
            assertEquals("EGYPT", saved.calculationMethod)
            assertEquals(3, saved.hijriAdjustment)
            assertFalse(saved.fajrAlert)
            assertFalse(saved.eveningAdhkarAlert)
        } finally {
            database.close()
        }
    }
}
