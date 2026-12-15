package com.example.materialalarm

import android.content.Context
import org.json.JSONObject

object BackupManager {
    private val PREFS = listOf(
        "app_settings_pref", "alarms_pref", "world_clocks_pref",
        "schedule_pref", "schedule_widget_style_pref",
        "timer_pref", "alarm_tracker_pref", "weather_pref", "weather_cache_pref"
    )

    fun export(context: Context): String {
        val root = JSONObject()
        PREFS.forEach { name ->
            val sp = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val obj = JSONObject()
            sp.all.forEach { (k, v) -> obj.put(k, v) }
            root.put(name, obj)
        }
        return root.toString(2)
    }

    fun import(context: Context, json: String) {
        val root = JSONObject(json)
        PREFS.forEach { name ->
            val obj = root.optJSONObject(name) ?: return@forEach
            val sp = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val ed = sp.edit()
            ed.clear()
            obj.keys().forEach { k ->
                val v = obj.get(k)
                when (v) {
                    is Boolean -> ed.putBoolean(k, v)
                    is Int -> ed.putInt(k, v)
                    is Long -> ed.putLong(k, v)
                    is Double -> ed.putFloat(k, v.toFloat())
                    is Float -> ed.putFloat(k, v)
                    is String -> ed.putString(k, v)
                    else -> ed.putString(k, v.toString())
                }
            }
            ed.apply()
        }
    }
}
