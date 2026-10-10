package com.example.guardian

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.example.security.SecurityManager

/**
 * High-level coordinator for the Content Guardian system.
 * Handles permission verification, deep-links to system settings,
 * and salted PIN protection.
 */
object GuardianManager {

    private const val PREFS_NAME = "rafiq_guardian_security"
    private const val KEY_PIN_HASH = "guardian_pin_hash"
    private const val KEY_PIN_SALT = "guardian_pin_salt"

    private fun getPrefs(context: Context): android.content.SharedPreferences {
        val oldPrefs = context.getSharedPreferences("noor_guardian_security", Context.MODE_PRIVATE)
        val newPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (oldPrefs.contains(KEY_PIN_HASH) && !newPrefs.contains(KEY_PIN_HASH)) {
            newPrefs.edit()
                .putString(KEY_PIN_HASH, oldPrefs.getString(KEY_PIN_HASH, null))
                .putString(KEY_PIN_SALT, oldPrefs.getString(KEY_PIN_SALT, null))
                .apply()
        }
        return newPrefs
    }

    /**
     * Checks if the Guardian Accessibility Service is currently enabled and active in Android Settings.
     */
    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return false
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        val expectedServiceName = "${context.packageName}/${GuardianAccessibilityService::class.java.canonicalName}"
        return enabledServices.any {
            it.resolveInfo.serviceInfo.packageName == context.packageName &&
                    it.resolveInfo.serviceInfo.name == GuardianAccessibilityService::class.java.name
        }
    }

    /**
     * Checks if Draw Over Other Apps permission is granted.
     */
    fun canDrawOverlays(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    /**
     * Creates an intent to navigate directly to Accessibility Settings.
     */
    fun createAccessibilitySettingsIntent(): Intent {
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    }

    /**
     * Creates an intent to open App Info settings (required on Android 13+ to allow restricted settings).
     */
    fun createAppDetailsSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    }

    /**
     * Creates an intent to request Overlay permission.
     */
    fun createOverlaySettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        } else {
            createAccessibilitySettingsIntent()
        }
    }

    /**
     * Checks if a master PIN has been set for Guardian settings.
     */
    fun hasMasterPin(context: Context): Boolean {
        val prefs = getPrefs(context)
        return prefs.contains(KEY_PIN_HASH) && prefs.getString(KEY_PIN_HASH, null)?.isNotBlank() == true
    }

    /**
     * Sets or updates the Master PIN with SHA-256 + cryptographic Salt.
     */
    fun setMasterPin(context: Context, newPin: String): Boolean {
        if (newPin.length < 4) return false
        val salt = SecurityManager.generateSalt()
        val hash = SecurityManager.hashPin(newPin, salt)
        val prefs = getPrefs(context)
        prefs.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash)
            .apply()
        return true
    }

    /**
     * Verifies the entered PIN against the salted SHA-256 hash.
     */
    fun verifyPin(context: Context, enteredPin: String): Boolean {
        val prefs = getPrefs(context)
        val salt = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val storedHash = prefs.getString(KEY_PIN_HASH, null) ?: return false

        val testHash = SecurityManager.hashPin(enteredPin, salt)
        if (testHash == storedHash) return true
        return SecurityManager.hashPinLegacy(enteredPin, salt) == storedHash
    }

    /**
     * Removes the master PIN.
     */
    fun removeMasterPin(context: Context) {
        val prefs = getPrefs(context)
        prefs.edit().remove(KEY_PIN_HASH).remove(KEY_PIN_SALT).apply()
    }
}
