package com.example.materialalarm

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object ScheduleStorage {
    private const val PREF = "schedule_pref"
    private const val KEY = "schedule_json"

    fun load(context: Context): Map<Int, List<Lesson>> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null)
        if (raw.isNullOrBlank()) return ScheduleData.defaultSchedule
        return try {
            val obj = JSONObject(raw)
            val result = mutableMapOf<Int, List<Lesson>>()
            for (day in 0..6) {
                val arr = obj.optJSONArray(day.toString()) ?: JSONArray()
                val list = mutableListOf<Lesson>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        Lesson(
                            name = o.optString("name", o.optString("short", "")),
                            short = o.optString("short", ""),
                            time = o.optString("time", ""),
                            start = o.optString("start", "08:00"),
                            end = o.optString("end", "08:45"),
                            symbol = o.optString("symbol", ""),
                            room = o.optString("room", ""),
                            icon = o.optString("icon", "📘")
                        )
                    )
                }
                result[day] = list
            }
            result
        } catch (_: Exception) {
            ScheduleData.defaultSchedule
        }
    }

    fun save(context: Context, schedule: Map<Int, List<Lesson>>) {
        val obj = JSONObject()
        for (day in 0..6) {
            val arr = JSONArray()
            schedule[day]?.forEach { l ->
                arr.put(JSONObject().apply {
                    put("name", l.name)
                    put("short", l.short)
                    put("time", l.time)
                    put("start", l.start)
                    put("end", l.end)
                    put("symbol", l.symbol)
                    put("room", l.room)
                    put("icon", l.icon)
                })
            }
            obj.put(day.toString(), arr)
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString(KEY, obj.toString()).apply()
    }

    fun reset(context: Context) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
