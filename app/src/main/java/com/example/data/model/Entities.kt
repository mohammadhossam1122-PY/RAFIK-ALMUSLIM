package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "adhkar")
data class DhikrEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val category: String, // "MORNING", "EVENING", "AFTER_PRAYER", "TASBIH"
    val arabicText: String,
    val transliteration: String = "",
    val virtue: String = "",
    val reference: String = "",
    val targetCount: Int = 1,
    val currentCount: Int = 0,
    val isCompleted: Boolean = false,
    val isFavorite: Boolean = false,
    val orderIndex: Int = 0
)

@Entity(tableName = "prayer_settings")
data class PrayerSettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    val cityName: String = "مكة المكرمة",
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val calculationMethod: String = "UMM_AL_QURA", // EGYPT, MWL, ISNA, KARACHI, GULF
    val hijriAdjustment: Int = 0, // -2 to +2 days
    val fajrAlert: Boolean = true,
    val sunriseAlert: Boolean = false,
    val dhuhrAlert: Boolean = true,
    val asrAlert: Boolean = true,
    val maghribAlert: Boolean = true,
    val ishaAlert: Boolean = true,
    val morningAdhkarAlert: Boolean = true,
    val eveningAdhkarAlert: Boolean = true,
    val morningReminderHour: Int = 6,
    val morningReminderMinute: Int = 0,
    val eveningReminderHour: Int = 17,
    val eveningReminderMinute: Int = 30,
    val reminderOffsetMinutes: Int = 0,
    val isSecurityPinEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = ""
)
