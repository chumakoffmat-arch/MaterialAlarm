package com.example.materialalarm

import android.content.Context
import org.json.JSONObject

object WeatherCache {
    private const val PREF = "weather_cache_pref"
    private const val KEY = "last"

    fun save(context: Context, w: WeatherData) {
        val o = JSONObject().apply {
            put("city", w.city)
            put("temp", w.temp)
            put("feels", w.feelsLike)
            put("code", w.weatherCode)
            put("isDay", w.isDay)
            put("humidity", w.humidity)
            put("wind", w.windSpeed)
            put("sunrise", w.sunrise)
            put("sunset", w.sunset)
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString(KEY, o.toString()).apply()
    }

    fun load(context: Context): WeatherData? {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return null
        return try {
            val o = JSONObject(raw)
            WeatherData(
                city = o.optString("city", ""),
                temp = o.optInt("temp", 0),
                feelsLike = o.optInt("feels", 0),
                humidity = o.optInt("humidity", 0),
                windSpeed = o.optDouble("wind", 0.0),
                weatherCode = o.optInt("code", 0),
                isDay = o.optBoolean("isDay", true),
                sunrise = o.optString("sunrise", ""),
                sunset = o.optString("sunset", ""),
                forecast = emptyList()
            )
        } catch (_: Exception) {
            null
        }
    }

    fun line(context: Context): String? {
        val w = load(context) ?: return null
        val (emoji, desc) = weatherInfo(w.weatherCode, w.isDay)
        val city = if (w.city.isNotBlank()) "${w.city}: " else ""
        return "$city$emoji ${w.temp}°, $desc"
    }
}
