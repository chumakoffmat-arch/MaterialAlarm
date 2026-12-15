package com.example.materialalarm

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class TrackerEvent(
    val timestamp: Long,
    val type: String, // ring, snooze, stop
    val alarmId: Int,
    val label: String,
    val hour: Int,
    val minute: Int
)

object TrackerStorage {
    private const val PREF = "alarm_tracker_pref"
    private const val KEY = "events_json"
    private const val MAX_EVENTS = 500

    fun load(context: Context): List<TrackerEvent> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = mutableListOf<TrackerEvent>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                TrackerEvent(
                    timestamp = o.optLong("ts", 0L),
                    type = o.optString("type", "ring"),
                    alarmId = o.optInt("id", 0),
                    label = o.optString("label", "Будильник"),
                    hour = o.optInt("hour", 0),
                    minute = o.optInt("minute", 0)
                )
            )
        }
        return list
    }

    fun save(context: Context, events: List<TrackerEvent>) {
        val arr = JSONArray()
        events.forEach { e ->
            arr.put(JSONObject().apply {
                put("ts", e.timestamp)
                put("type", e.type)
                put("id", e.alarmId)
                put("label", e.label)
                put("hour", e.hour)
                put("minute", e.minute)
            })
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, arr.toString())
            .apply()
    }

    fun add(context: Context, event: TrackerEvent) {
        val list = load(context).toMutableList()
        list.add(0, event)
        while (list.size > MAX_EVENTS) list.removeAt(list.size - 1)
        save(context, list)
    }
}

data class TrackerStats(
    val lastStopTime: Long?,
    val snoozesToday: Int,
    val snoozesTotal: Int,
    val streakDays: Int,
    val ringsTotal: Int
) {
    companion object {
        private fun startOfDay(time: Long): Long {
            val cal = Calendar.getInstance().apply {
                timeInMillis = time
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }

        private fun dayKey(time: Long): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return fmt.format(Date(time))
        }

        fun compute(events: List<TrackerEvent>): TrackerStats {
            val now = System.currentTimeMillis()
            val todayStart = startOfDay(now)
            val todayEnd = todayStart + 86400000L
            val todayEvents = events.filter { it.timestamp in todayStart until todayEnd }

            val lastStop = todayEvents.filter { it.type == "stop" }
                .maxByOrNull { it.timestamp }?.timestamp
            val snoozesToday = todayEvents.count { it.type == "snooze" }
            val snoozesTotal = events.count { it.type == "snooze" }
            val ringsTotal = events.count { it.type == "ring" }

            val stopDays = events.filter { it.type == "stop" }
                .map { dayKey(it.timestamp) }.toSet()

            var streak = 0
            var day = todayStart
            if (!stopDays.contains(dayKey(day))) day -= 86400000L
            while (stopDays.contains(dayKey(day))) {
                streak++
                day -= 86400000L
            }

            return TrackerStats(
                lastStopTime = lastStop,
                snoozesToday = snoozesToday,
                snoozesTotal = snoozesTotal,
                streakDays = streak,
                ringsTotal = ringsTotal
            )
        }

        fun last7Days(events: List<TrackerEvent>): List<Pair<String, Int>> {
            val result = mutableListOf<Pair<String, Int>>()
            val dayFmt = SimpleDateFormat("EEE", Locale("ru"))
            for (i in 6 downTo 0) {
                val c = Calendar.getInstance().apply {
                    timeInMillis = System.currentTimeMillis()
                    add(Calendar.DAY_OF_YEAR, -i)
                }
                val start = startOfDay(c.timeInMillis)
                val end = start + 86400000L
                val count = events.count {
                    it.timestamp in start until end &&
                        (it.type == "snooze" || it.type == "stop")
                }
                val label = dayFmt.format(Date(start))
                    .replaceFirstChar { it.uppercase() }
                result.add(label to count)
            }
            return result
        }
    }
}
