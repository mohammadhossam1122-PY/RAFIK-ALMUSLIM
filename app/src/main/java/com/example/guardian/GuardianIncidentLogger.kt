package com.example.guardian

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class IncidentRecord(
    val timestamp: Long,
    val formattedTime: String,
    val appPackage: String,
    val matchedWord: String,
    val category: String
)

/**
 * Stores and manages filtered incident logs privately on device.
 */
object GuardianIncidentLogger {

    private const val PREFS_NAME = "rafiq_guardian_incidents"
    private const val KEY_INCIDENTS = "incident_logs"
    private const val MAX_LOGS = 100

    private fun getPrefs(context: Context): android.content.SharedPreferences {
        val oldPrefs = context.getSharedPreferences("noor_guardian_incidents", Context.MODE_PRIVATE)
        val newPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (oldPrefs.contains(KEY_INCIDENTS) && !newPrefs.contains(KEY_INCIDENTS)) {
            newPrefs.edit().putString(KEY_INCIDENTS, oldPrefs.getString(KEY_INCIDENTS, "[]")).apply()
        }
        return newPrefs
    }

    fun logIncident(context: Context, appPackage: String, matchedWord: String, category: String) {
        try {
            val prefs = getPrefs(context)
            val jsonStr = prefs.getString(KEY_INCIDENTS, "[]") ?: "[]"
            val array = JSONArray(jsonStr)

            val time = System.currentTimeMillis()
            val sdf = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
            val formatted = sdf.format(Date(time))

            val obj = JSONObject().apply {
                put("timestamp", time)
                put("formattedTime", formatted)
                put("appPackage", appPackage)
                put("matchedWord", matchedWord)
                put("category", category)
            }

            // Insert at beginning
            val newArray = JSONArray()
            newArray.put(obj)
            val copyCount = (array.length()).coerceAtMost(MAX_LOGS - 1)
            for (i in 0 until copyCount) {
                newArray.put(array.getJSONObject(i))
            }

            prefs.edit().putString(KEY_INCIDENTS, newArray.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getIncidents(context: Context): List<IncidentRecord> {
        val list = mutableListOf<IncidentRecord>()
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val jsonStr = prefs.getString(KEY_INCIDENTS, "[]") ?: "[]"
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    IncidentRecord(
                        timestamp = obj.optLong("timestamp"),
                        formattedTime = obj.optString("formattedTime"),
                        appPackage = obj.optString("appPackage"),
                        matchedWord = obj.optString("matchedWord"),
                        category = obj.optString("category")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    fun clearLogs(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_INCIDENTS).apply()
    }
}
